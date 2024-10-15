package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.engines.EnginesManager;
import org.bioimageanalysis.icy.deepicy.gui.Gui;

import icy.gui.dialog.MessageDialog;
import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptorFactory;
import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker.TwoParameterConsumer;
import io.bioimage.modelrunner.engine.installation.EngineInstall;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarBoolean;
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
	 * VARIABLES FOR THE ICY PLUGIN GIU
	 */
	
	private static final String MODELS_DIR = new File("engines").getAbsolutePath();

	private Map<String, TwoParameterConsumer<String, Double>> consumersMap;
    
    ///////////////////////////////////////////////////
    
    /**
     * VARIABLES FOR THE DEEPICY PROTOCOL BLOCK
     */
    /**
     * Differentiates whether the plugin is being executed in GUI mode or in Protocol Block mode
     */
	private boolean isProtocolBlock = false;
	/**
	 * Models that are downloaded locally with their corresponding path and specs
	 */
	private List<Entry<Path, ModelDescriptor>> availableLocalModels;
	/**
	 * List of models downloaded locally
	 */
	private String[] modelList;
	
	/**
	 * Protocol Block GUI component that allows the user selecting the wanted model
	 */
    private EzVarText selectModelFolder;
    /**
     * Protocol Block GUI component that displays the selected model
     */
    private EzVarText selectModelName;
    /**
     * Protocol Block GUI component that allows the user to run the model locally or on the bioengine if possible
     */
    private EzVarBoolean selectEngine;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private EzVarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;
	/**
	 * Protocol Block GUI component where the user selects the wanted tile size to process the image
	 */
	private EzVarText inputSizeSelection;
	/**
	 * Protocol Block GUI component that displays the axes of the input tensor
	 */
	private EzVarText dimensionsInfo;

	final private static String LOADING_MODELS_STR = "Loading models...";
	final private static String SELECT_MODEL_STR = "Please select a model";

	final private static String IMAGE_NOT_SELECTED_HEADER = "Please select an image";
	final private static String IMAGE_NOT_SELECTED_MSG = "In order to run the Protocol, and image must be selected as input tensor";
	
	final private static String ENGINE_ERROR_HEADER = "Error in the engine selection";
	final private static String ENGINE_PROBLEMS_MSG = "The available weights for the engine selected encounter the following problems:";
	
	
	final private static String MODEL_EXECUTION_HEADER = "Error during the execution of the model";
    
	
	/**
	 * Listener that updates the Protocol Block when a model is selected
	 */
    VarListener<String> modelListener = new VarListener<String>()
		{

			@Override
			public void valueChanged(Var<String> source, String oldValue, String newValue) {
				if (!oldValue.equals(newValue) && !newValue.equals(SELECT_MODEL_STR)) {
					ModelDescriptor model = availableLocalModels.stream()
							.filter(i -> i.getKey().getFileName().toString().equals(newValue))
							.collect(Collectors.toList()).get(0).getValue();
					updateBlockForModel(model);
				} else if (!oldValue.equals(newValue) && newValue.equals(SELECT_MODEL_STR)) {
					setDefaultBlock();
				}
			}
	
			@Override
			public void referenceChanged(Var<String> source, Var<? extends String> oldReference,
					Var<? extends String> newReference) {
			}
		};
	/**
	 * Listener that updates the Protocol Block components when an image is selected
	 */
    VarListener<Sequence> imageListener = new VarListener<Sequence>()
		{

			@Override
			public void valueChanged(Var<Sequence> source, Sequence oldValue, Sequence newValue) {
				if (newValue != null && oldValue != null && !oldValue.equals(newValue)) {
					updateBlockForImage();
				} else if (newValue != null && oldValue == null) {
					updateBlockForImage();
				} else if (newValue == null && oldValue != null) {
					setDefaultBlock();
				}
			}
	
			@Override
			public void referenceChanged(Var<Sequence> source, Var<? extends Sequence> oldReference,
					Var<? extends Sequence> newReference) {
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
		long tt = System.currentTimeMillis();
		File modelsDir = new File("models");
		if (!modelsDir.isDirectory() && !modelsDir.mkdir())
			throw new RuntimeException("Unable to create 'models' folder inside ImageJ/Fiji directory. Please create it yourself.");
	    final Gui[] guiRef = new Gui[1];
	    if (SwingUtilities.isEventDispatchThread()) {
	    	guiRef[0] = new Gui();
	        addIcyFrame(guiRef[0]);
	    } else {
		    SwingUtilities.invokeLater(() -> {
		        guiRef[0] = new Gui();
		        addIcyFrame(guiRef[0]);
		    });
	    }

	    new Thread(() -> {
	        List<ModelDescriptor> models = ModelDescriptorFactory.getModelsAtLocalRepo(modelsDir.getAbsolutePath());
            if (guiRef[0] != null)
                guiRef[0].setModels(models);
            System.out.println(System.currentTimeMillis() - tt);
	    }).start();
	    
	    

	    new Thread(() -> {
	        EngineInstall installer = EngineInstall.createInstaller(MODELS_DIR);
	        installer.checkBasicEngineInstallation();
	        consumersMap = installer.getBasicEnginesProgress();
	        installer.basicEngineInstallation();
	    }).start();
	    
	    new Thread(() -> {
	    	while (guiRef[0] == null || consumersMap == null) {
	    		try {
					Thread.sleep(100);
				} catch (InterruptedException e) {
					return;
				}
	    	}
	        guiRef[0].trackEngineInstallation(consumersMap);
	    }).start();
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
		selectImage.getVariable().addListener(imageListener);
		selectModelFolder.getVariable().addListener(modelListener);
		inputMap.add("inputImageSelector", selectImage.getVariable());
		inputMap.add("modelFolderSelector", selectModelFolder.getVariable());
		inputMap.add("modelNameSelector", selectModelName.getVariable());
		inputMap.add("engineSelector", selectEngine.getVariable());
		inputMap.add("defaultDimensions", dimensionsInfo.getVariable());
		inputMap.add("inputSizeSelector", inputSizeSelection.getVariable());
		inputSizeSelection.getVariable().setEnabled(false);
		dimensionsInfo.getVariable().setEnabled(false);
		selectModelName.getVariable().setEnabled(false);
	}
	
	
	private void initializeBlockVars() {
		selectModelFolder = new EzVarText("Model folder", new String[] {LOADING_MODELS_STR}, 0, false);
		selectEngine = new EzVarBoolean("Remote run (BioEngine)", false);
		
		Runnable findModelsRunnable = new Runnable() {
			@Override
			public void run() {
				// TODO
			}
		};
		Thread t1 = new Thread(findModelsRunnable);
		t1.start();
		try {
			t1.join();
		} catch (InterruptedException e) {
		}
		String[] auxModelList = new String[availableLocalModels.size()];
		modelList = new String[availableLocalModels.size() + 1];
		availableLocalModels.stream().map(i -> i.getKey().getFileName().toString())
				.collect(Collectors.toList()).toArray(auxModelList);
		modelList[0] = SELECT_MODEL_STR;
		IntStream.range(1, modelList.length).forEach(i -> modelList[i] = auxModelList[i - 1]);
		selectModelFolder.setDefaultValues(modelList, 0, false);

		inputSizeSelection = new EzVarText("Patch size", "", 1);
		dimensionsInfo = new EzVarText("Input axes", "", 1);
		selectModelName = new EzVarText("Model name", "", 1);
		selectImage = new EzVarSequence("Input image");
	}

	@Override
	public void declareOutput(VarList outputMap) {
		// TODO is the next line correct??
		outputImage = new VarSequence("Output image", null);
		outputMap.add("outputImageSelector", outputImage);
	}
	
	/**
	 * Update the Protocol Block interface to default when there is no model selected
	 */
	private void setDefaultBlock() {
		selectModelName.getVariable().setValue("");
		selectEngine.getVariable().setValue(false);
		dimensionsInfo.getVariable().setValue("");
		inputSizeSelection.setValue("");
	}
	
	/**
	 * Update the Protocol Block interface with info from the newly selected model
	 * @param model
	 * 	newly selected model
	 */
	private void updateBlockForModel(ModelDescriptor model) {
		selectModelName.getVariable().setValue(model.getName());
		selectEngine.getVariable().setValue(false);
		// TODO
	}
	
	/**
	 * Update the Protocol Block interface when a new image is selected
	 */
	private void updateBlockForImage() {
		if (selectModelFolder.getValue().equals(SELECT_MODEL_STR))
			return;
		ModelDescriptor model = availableLocalModels.stream()
				.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
				.collect(Collectors.toList()).get(0).getValue();
		Sequence seq = selectImage.getValue();
		int[] seqSize = new int[] {seq.getWidth(), seq.getHeight(), seq.getDimension5D().sizeC,
    			seq.getDimension5D().sizeZ, seq.getDimension5D().sizeT};
		// TODO
	}
	
	/**
	 * Check if the introduced inputs to the block are correct
	 * @return true if they are or false otherwise
	 */
	private boolean checkBlockInputs() {
		return checkImageIsSelected() 
				&& checkEngineBlockInput();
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
	
	/**
	 * Check if the option selected for the engine is compatible with the model engines
	 * @return true if compatible, false otherwise
	 */
	private boolean checkEngineBlockInput() {
		ModelDescriptor model = availableLocalModels.stream()
				.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
				.collect(Collectors.toList()).get(0).getValue();
		return checkEngineVersionReady(model);
	}
	
	/**
	 * Check if the engine selected in the Block is supported by the OS and DeepIcy and if
	 * the engine is installed
	 * @param model
	 * @return
	 */
	private boolean checkEngineVersionReady(ModelDescriptor model) {
		Boolean isBioengine = selectEngine.getValue();
		if (isBioengine && model.canRunOnBioengine()) {
			model.getWeights().setSelectedWeightsFormat(ModelWeight.getBioengineID(), null);
			return true;
		}

		List<String> listPossibleEngines = model.getWeights().getSupportedWeightNamesAndVersion().stream()
				.filter(i -> !i.endsWith(EnginesManager.getNotSupportedEngineTag())
						&& !i.endsWith(EnginesManager.getMissingEngineTag())
						&& !i.endsWith(EnginesManager.getAlreadyLoadedEngineTag())).collect(Collectors.toList());
		String errMsg = "";
		for (String eng : listPossibleEngines) {
			String weightsNameDeepIcy = eng.substring(0, eng.indexOf("_v")).trim();
	    	String version = eng.substring(weightsNameDeepIcy.length() + "_v".length()).trim();
	    	model.getWeights().setSelectedWeightsFormat(weightsNameDeepIcy, version);
	    	
			return true;
		}
		for (int i = 0; i < listPossibleEngines.size(); i ++) {
			if (listPossibleEngines.contains(listPossibleEngines.get(i)))
				continue;
			if (listPossibleEngines.get(i).endsWith(EnginesManager.getMissingEngineTag())) {
				errMsg += System.lineSeparator() + listPossibleEngines.get(i) + " -> not installed";
				continue;
			} else if (listPossibleEngines.get(i).endsWith(EnginesManager.getNotSupportedEngineTag())) {
				errMsg += System.lineSeparator() + listPossibleEngines.get(i) + " -> not supported by DeepIcy";
				continue;
			}
		}
		errMsg = ENGINE_PROBLEMS_MSG + errMsg;
		MessageDialog.showDialog(ENGINE_ERROR_HEADER, errMsg, MessageDialog.ERROR_MESSAGE);
		return false;
	}
    
    private void runProtocolBlock() {
    	Entry<Path, ModelDescriptor> modelAndPath = availableLocalModels.stream()
				.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
				.findFirst().orElse(null);
    	try {
	    	runProtocolBlockModelLocally(modelAndPath.getValue(), modelAndPath.getKey());
    	} catch(Exception ex) {
    		MessageDialog.showDialog(MODEL_EXECUTION_HEADER, ex.toString(), MessageDialog.ERROR_MESSAGE);
    	}
    }
    
    /**
     * MEthod executed when the Protocol specifies that the model has to be run on locally
     * @param model
     * 	specs of the model
     * @throws Exception if any error happens during the execution of the model locally
     */
    private void runProtocolBlockModelLocally(ModelDescriptor model, Path basePath) throws Exception {
    	if (Thread.interrupted())
            throw new InterruptedException("Interrupted before model loading");
    	try {
        	initModel(model, basePath);
            // TODO
        	retrieveResults();
    	} catch (Exception ex) {
            // TODO
    		throw ex;
    	}
    }

    /** 
     * MEthod that calls the needed actions to load a model if necessary or to revocer it
     * from memory if it is already loaded
     * @throws Exception if any error happens when loading or unloading the model
     */
    private void initModel(ModelDescriptor model, Path basePath) throws Exception
    {
        // TODO
    }

    /**
     * TODO modify when the plugin is adapted for more than one output
     * Method that sets the output of the model as the output of the protocol block
     */
    private void retrieveResults()
    {
        // TODO
    }
}
