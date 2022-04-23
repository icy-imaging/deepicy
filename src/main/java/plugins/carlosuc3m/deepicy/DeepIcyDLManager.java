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
import org.bioimageanalysis.icy.deeplearning.exceptions.RunModelException;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.bioimageanalysis.icy.deeplearning.tensor.TensorManager;
import org.bioimageanalysis.icy.deeplearning.utils.EngineInfo;
import org.bioimageanalysis.icy.deeplearning.utils.EngineLoader;
import org.msgpack.jackson.dataformat.MessagePackFactory;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ai.djl.ndarray.NDArray;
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
    List<Tensor> outputs;
    TensorManager manager;
    
    private void setInput() throws Exception
    {
    	manager = TensorManager.build();
    	NDArray input = SequenceToNDArray.build(sequence, "bcyx", manager);
    	Tensor inp = manager.createTensor("input", "bcyx", input);
    	inputs = new ArrayList<Tensor>();
    	inputs.add(inp);
    	Tensor out = Tensor.buildEmptyTensor("output", "bcyx", manager);
    	outputs = new ArrayList<Tensor>();
    	outputs.add(out);
    }

    private void runModel() throws RunModelException   
    {
    	model.runModel(inputs, outputs);
    	System.out.print("");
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
