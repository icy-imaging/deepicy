package plugins.carlosuc3m.deepicy;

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
import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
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
 * @author Carlos
 */
public class DeepIcyBioEngine extends EzPlug
{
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

    private BioEngineServer server;
    String modelName = "bioengine-model-runner";
    String modelName2 = "cellpose-python";
    ModelDescriptor modelDescriptor;
    
    private void loadModel() throws Exception
    {
    	server = BioEngineServer.build("https://ai.imjoy.io");
    	//modelDescriptor = server.getModelDescriptor(modelName);
    }
    
    BioEngineInput inputs;
    
    private void setInput() throws Exception
    {
    	inputs = BioEngineInput.build(modelName2);
    	inputs.addArrayInput(sequence, "cyx");
    	//inputs.addParameterInput("model_id", "10.5281/zenodo.6200999");
    	//inputs.addParameterInput("serialization", "imjoy");
    	inputs.addParameterInput("diameter", 30);
    	inputs.setAllInputs();
    }

    private void runModel() throws JsonParseException, JsonMappingException, IOException 
    {
    	byte[] respon = server.executeModelOnBioEngine(inputs.serializeAndCompress());
    	BioEngineOutput bioengineOutput = BioEngineOutput.build(respon);
    	for (BioEngineOutputArray outArr : bioengineOutput.getArrayOutputs()) {
    		Sequence seq = SequenceBuilder.build(outArr, "bcyx");
    		seq.updateChannelsBounds();
    		addSequence(seq);
    	}		
    }
    

    @Override
    public void clean()
    {

    }

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcyBioEngine.class.getName()));
    }

}
