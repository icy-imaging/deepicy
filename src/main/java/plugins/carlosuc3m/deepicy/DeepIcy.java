package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.engines.Runner;
import org.bioimageanalysis.icy.deepicy.gui.Gui;
import org.bioimageanalysis.icy.deepicy.gui.GuiUtils;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.IcyAdapter;

import icy.gui.dialog.MessageDialog;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.apposed.appose.Types;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptorFactory;
import io.bioimage.modelrunner.bioimageio.description.exceptions.ModelSpecsException;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.tensor.Tensor;
import io.bioimage.modelrunner.utils.Constants;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarBoolean;
import plugins.adufour.ezplug.EzVarFolder;
import plugins.adufour.ezplug.EzVarSequence;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.Var;
import plugins.adufour.vars.lang.VarSequence;
import plugins.adufour.vars.util.VarListener;

/**
 * TODO ADAPT PROTOCOL BLOCK FOR SEVERAL INPUTS
 * 
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando
 */
public class DeepIcy extends PluginActionable implements Block
{
    /**
     * Differentiates whether the plugin is being executed in GUI mode or in Protocol Block mode
     */
	private boolean isProtocolBlock = false;
	
	private Map<String, ModelDescriptor> modelsMap;
	
	/**
	 * Protocol Block GUI component that allows the user selecting the wanted model
	 */
    private EzVarText selectModelFolder;
    /**
     * Protocol Block GUI component that displays the selected model
     */
    private EzVarText selectModelName;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private EzVarSequence selectImage;
    /**
     * Protocol Block GUI component that allows the user select the input folder with images to apply the model
     */
    private EzVarFolder folderInput;
    /**
     * Protocol Block GUI component that allows the user select the input folder with images to apply the model
     */
    private EzVarBoolean isSequence;
    /**
     * Protocol Block GUI component that allows the user select the input folder with images to apply the model
     */
    private EzVarBoolean install;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;

	final private static String LOADING_MODELS_STR = "Loading models...";
	final private static String SELECT_MODEL_STR = "Please select a model";

	final private static String IMAGE_NOT_SELECTED_HEADER = "Please select an image";
	final private static String IMAGE_NOT_SELECTED_MSG = "In order to run the Protocol, and image must be selected as input tensor";
	
	final private static String MODEL_EXECUTION_HEADER = "Error during the execution of the model";
	
	/**
	 * Listener that updates the Protocol Block when a model is selected
	 */
    final private VarListener<String> modelListener = new VarListener<String>()
		{

			@Override
			public void valueChanged(Var<String> source, String oldValue, String newValue) {
				if (!oldValue.equals(newValue) && !newValue.equals(SELECT_MODEL_STR)) {
					ModelDescriptor descriptor = modelsMap.get(DeepIcy.this.selectModelFolder.getValue());
					DeepIcy.this.selectModelName.setValue(descriptor.getName());;
				} else if (!oldValue.equals(newValue) && newValue.equals(SELECT_MODEL_STR)) {
					DeepIcy.this.selectModelName.setValue("");;
				}
			}
	
			@Override
			public void referenceChanged(Var<String> source, Var<? extends String> oldReference,
					Var<? extends String> newReference) {
			}
		};
	
	

    @Override
    public void run()
    {
    	if (!isProtocolBlock) {
    		display();
    	} else {
    		if (!checkBlockInputs())
    			return;
    		runProtocolBlock();
    	}
    }
    
    private void display() {
		File modelsDir = new File("models");
		if (!modelsDir.isDirectory() && !modelsDir.mkdir())
			throw new RuntimeException("Unable to create 'models' folder inside ImageJ/Fiji directory. Please create it yourself.");
		final Gui[] guiRef = new Gui[1];
	    if (SwingUtilities.isEventDispatchThread()) {
	    	guiRef[0] = new Gui(new IcyAdapter());
	        addIcyFrame(guiRef[0]);
	    } else {
		    SwingUtilities.invokeLater(() -> {
		        guiRef[0] = new Gui(new IcyAdapter());
		        addIcyFrame(guiRef[0]);
		    });
	    }
    }

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcy.class.getName()));
    }

	@Override
	public void declareInput(VarList inputMap) {
		isProtocolBlock = true;
		initializeBlockVars();
		selectModelFolder.getVariable().addListener(modelListener);
		inputMap.add("inputImageSelector", selectImage.getVariable());
		inputMap.add("folderInput", folderInput.getVariable());
		inputMap.add("runOnSequence", isSequence.getVariable());
		inputMap.add("modelFolderSelector", selectModelFolder.getVariable());
		inputMap.add("modelNameSelector", selectModelName.getVariable());
		inputMap.add("installRequired", install.getVariable());
	}
	
	
	private void initializeBlockVars() {
		selectModelFolder = new EzVarText("Model folder", new String[] {LOADING_MODELS_STR}, 0, false);
		
		List<ModelDescriptor> models = ModelDescriptorFactory.getModelsAtLocalRepo(new File("models").getAbsolutePath());
		List<String> modelsList = new ArrayList<String>();
		modelsList.add(SELECT_MODEL_STR);
		modelsList.addAll(models.stream().map(i -> new File(i.getModelPath()).getName()).collect(Collectors.toList()));
		String[] modelsArr = modelsList.toArray(new String[modelsList.size()]);
		selectModelFolder.setDefaultValues(modelsArr, 0, false);
		selectModelName = new EzVarText("Model name", "", 1);
		selectImage = new EzVarSequence("Input image");
		folderInput = new EzVarFolder("Images folder", "Select folder");
		install = new EzVarBoolean("Install if needed", true);
		isSequence = new EzVarBoolean("Run on sequence", true);
		
		modelsMap = new HashMap<String, ModelDescriptor>();
		for (ModelDescriptor md : models) {
			modelsMap.put(new File(md.getModelPath()).getName(), md);
		}
		selectModelName.getVariable().setEnabled(false);
	}

	@Override
	public void declareOutput(VarList outputMap) {
		// TODO is the next line correct??
		outputImage = new VarSequence("Output image", null);
		outputMap.add("outputImageSelector", outputImage);
	}
	
	/**
	 * Check if the introduced inputs to the block are correct
	 * @return true if they are or false otherwise
	 */
	private boolean checkBlockInputs() {
		return checkImageIsSelected();
	}
	
	/**
	 * Method to check that there is an image selected for the protocol
	 * @return true if there is an image selected and false otherwise
	 */
	private boolean checkImageIsSelected() {
		if (this.selectImage.getValue() != null)
			return true;
		MessageDialog.showDialog(IMAGE_NOT_SELECTED_HEADER, IMAGE_NOT_SELECTED_MSG, 
				MessageDialog.ERROR_MESSAGE);
		return false;
	}
    
    private void runProtocolBlock() {
    	try {
    		if (modelsMap.get(selectModelFolder.getValue()) != null)
    			runProtocolBlockModelLocally(modelsMap.get(selectModelFolder.getValue()));
    		else {
    			ModelDescriptor md = ModelDescriptorFactory.readFromLocalFile(selectModelFolder.getValue() + File.separator + Constants.RDF_FNAME);
    			runProtocolBlockModelLocally(md);
    		}
    	} catch(Exception ex) {
    		MessageDialog.showDialog(MODEL_EXECUTION_HEADER, Types.stackTrace(ex), MessageDialog.ERROR_MESSAGE);
    	}
    }
    
    /**
     * MEthod executed when the Protocol specifies that the model has to be run on locally
     * @param model
     * 	specs of the model
     * @throws Exception if any error happens during the execution of the model locally
     */
    private <T extends RealType<T> & NativeType<T>>
    void runProtocolBlockModelLocally(ModelDescriptor model) throws Exception {
    	if (Thread.interrupted())
            throw new InterruptedException("Interrupted before model loading");
		Runner runner = Runner.create(model);
		try {
			runner.load();
			List<Tensor<T>> list = new IcyAdapter().getInputTensors(runner.getDescriptor());
			List<Tensor<T>> outs = runner.run(list);
			for (Tensor<T> tt : outs) {
				if (!GuiUtils.isEDTAlive())
        			return;
				Sequence im = SequenceRaiManager.convert(tt.getData(), tt.getAxesOrderString());
				this.outputImage.setValue(im);
				if (!GuiUtils.isEDTAlive())
        			return;
				SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(im));
			}
		} catch (LoadModelException | ModelSpecsException | RunModelException | IOException e) {
			e.printStackTrace();
		}
    }
}
