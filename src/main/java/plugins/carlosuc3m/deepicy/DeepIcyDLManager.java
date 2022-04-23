package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.bioimageanalysis.icy.deepicy.model.bioimageio.BioEngineInput;
import org.bioimageanalysis.icy.deepicy.model.bioimageio.BioEngineOutput;
import org.bioimageanalysis.icy.deepicy.model.bioimageio.BioEngineOutputArray;
import org.bioimageanalysis.icy.deepicy.model.bioimageio.BioEngineServer;
import org.bioimageanalysis.icy.deepicy.model.bioimageio.SequenceBuilder;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToNDArray;
import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deeplearning.Model;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.bioimageanalysis.icy.deeplearning.utils.EngineInfo;
import org.bioimageanalysis.icy.deeplearning.utils.EngineLoader;
import org.msgpack.jackson.dataformat.MessagePackFactory;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import icy.image.IcyBufferedImage;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;
import icy.system.IcyHandledException;
import plugins.adufour.ezplug.EzPlug;
import plugins.adufour.ezplug.EzVarSequence;

/**
 * PLugin to test that the Deep LEarning manager works well transmiting NDArrays from 
 * one API version to another
 * @author Carlos
 */
public class DeepIcyDLManager extends EzPlug
{
	/**
	 * Name of the folder containing the Deep Learning frameworks
	 * available
	 */
	private static String ENGINES_PATH = new File("engines").getAbsolutePath();
    private EzVarSequence varInSequence;

    @Override
    protected void initialize()
    {

        varInSequence = new EzVarSequence("Sequence");

        addEzComponent(varInSequence);
    }

    @Override
    protected void execute()
    {
        try
        {
            readInput();
            try
            {
                loadModel(); // Downloads TF model and loads it in memory
                setInput(); // Sets model input on execution environment
                runModel(); 
            }
            finally
            {

            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            throw new IcyHandledException("Error processing model: " + e.getMessage(), e);
        }
    }

    private Sequence sequence;

    private void readInput() throws IOException
    {
        sequence = varInSequence.getValue(true);
    }

    Model model;
    String basePath = "C:\\Users\\angel\\OneDrive\\Documentos\\pasteur\\git\\deep-icy\\models\\arabidopsis-ovules-boundarymodel";
    String modelSource = "C:\\Users\\angel\\OneDrive\\Documentos\\pasteur\\git\\deep-icy\\models\\arabidopsis-ovules-boundarymodel\\weights-torchscript.pt";
    
    private void loadModel() throws Exception
    {
    	EngineInfo.setStaticJarsDirectory(ENGINES_PATH);
    	EngineInfo engineInfo = EngineInfo.defineDLEngine("torchscript", "1.7.1");
    	model = Model.createDeepLearningModel(basePath, modelSource, engineInfo);
    }
    
    List<Tensor> inputs;
    
    private void setInput() throws Exception
    {
    	NDArray input = SequenceToNDArray.build(sequence, ENGINES_PATH, null)
    	inputs.addArrayInput(sequence, "cyx");
    	inputs.addParameterInput("diameter", 30);
    	inputs.setAllInputs();
    }

    private void runModel() throws JsonParseException, JsonMappingException, IOException 
    {
    	byte[] respon = server.executeModelOnBioEngine(inputs.serializeAndCompress());
    	BioEngineOutput bioengineOutput = BioEngineOutput.build(respon);
    	for (BioEngineOutputArray outArr : bioengineOutput.getArrayOutputs()) {
    		Sequence seq = SequenceBuilder.build(outArr, new int[] {2, 1 ,0});
    		seq.updateChannelsBounds();
    		addSequence(seq);
    	}		
    }
    
    private static Sequence buildFromTensorInt(int[] seqDimOrder, float[] flatImageArray) {
		// Get the sequence size using Icy's axes order
        int[] seqSize = new int[] {256,256,1,1,3};
        // Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.FLOAT);
        // Fill the sequence with the NDArray data using cursors
		SequenceCursor cursor = new SequenceCursor(sequence);
        // Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [xyztc] but in this plugin
        // to keep the convention with ImageJ and Fiji, we will always act as
        // they were [xyczt]. That is why in the following command, after
        // tensorSize[seqDimOrder[1]], it goes tensorSize[seqDimOrder[4]],
        // instead of tensorSize[seqDimOrder[2]], because seqSize uses 
        // Icy axes, but seqDimOrder refers to the tensor from ImageJ axes
        int[] tensorShape = {seqSize[seqDimOrder[0]], seqSize[seqDimOrder[1]], seqSize[seqDimOrder[2]], seqSize[seqDimOrder[3]], seqSize[seqDimOrder[4]]};
		int pos = 0;
		int[] auxInd = {0, 0, 0, 0, 0};
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			auxInd[0] = i0;
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				auxInd[1] = i1;
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					auxInd[2] = i2;
					for (int i3 = 0; i3 < tensorShape[3]; i3 ++) {
						auxInd[3] = i3;
						for (int i4 = 0; i4 < tensorShape[4]; i4 ++) {
							auxInd[4] = i4;
							cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], (float) flatImageArray[pos ++]);
						}
					}
				}
			}
		}
		cursor.commitChanges();
		return sequence;
	}
    
    private static Sequence buildFromTensorInt(int[] seqDimOrder, int[] flatImageArray) {
		// Get the sequence size using Icy's axes order
        int[] seqSize = new int[] {256,256,1,1,1};
        // Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.INT);
        // Fill the sequence with the NDArray data using cursors
		SequenceCursor cursor = new SequenceCursor(sequence);
        // Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [xyztc] but in this plugin
        // to keep the convention with ImageJ and Fiji, we will always act as
        // they were [xyczt]. That is why in the following command, after
        // tensorSize[seqDimOrder[1]], it goes tensorSize[seqDimOrder[4]],
        // instead of tensorSize[seqDimOrder[2]], because seqSize uses 
        // Icy axes, but seqDimOrder refers to the tensor from ImageJ axes
        int[] tensorShape = {seqSize[seqDimOrder[0]], seqSize[seqDimOrder[1]], seqSize[seqDimOrder[2]], seqSize[seqDimOrder[3]], seqSize[seqDimOrder[4]]};
		int pos = 0;
		int[] auxInd = {0, 0, 0, 0, 0};
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			auxInd[0] = i0;
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				auxInd[1] = i1;
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					auxInd[2] = i2;
					for (int i3 = 0; i3 < tensorShape[3]; i3 ++) {
						auxInd[3] = i3;
						for (int i4 = 0; i4 < tensorShape[4]; i4 ++) {
							auxInd[4] = i4;
							cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], (int) flatImageArray[pos ++]);
						}
					}
				}
			}
		}
		cursor.commitChanges();
		return sequence;
	}

    private static Sequence createSequence(int[] size, icy.type.DataType type)
    {
        Sequence seq = new Sequence();
        int t, z;
        for (t = 0; t < size[4]; t++)
        {
            for (z = 0; z < size[3]; z++)
            {
                seq.setImage(t, z, new IcyBufferedImage(size[0], size[1], size[2], type));
            }
        }
        return seq;
    }
    

    @Override
    public void clean()
    {

    }

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcyDLManager.class.getName()));
    }

}
