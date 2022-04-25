package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.NDArrayToSequence;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToNDArray;
import org.bioimageanalysis.icy.deeplearning.Model;
import org.bioimageanalysis.icy.deeplearning.exceptions.RunModelException;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.bioimageanalysis.icy.deeplearning.tensor.TensorManager;
import org.bioimageanalysis.icy.deeplearning.utils.EngineInfo;

import ai.djl.ndarray.NDArray;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.sequence.Sequence;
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
    	model.loadModel();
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

    private void runModel() throws RunModelException , Exception 
    {
    	List<Tensor> aa = model.runModel(inputs, outputs);
    	Icy.getMainInterface().addSequence(NDArrayToSequence.build(aa.get(0)));
    	inputs.stream().forEach(tt -> tt.close());
    	outputs.stream().forEach(tt -> tt.close());
    	System.out.print("");
    	manager.close();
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
