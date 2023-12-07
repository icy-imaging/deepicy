package plugins.carlosuc3m.deepicy;

import java.awt.Dimension;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.bioimageanalysis.icy.deepicy.engines.EnginesManager;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.DeepLearningModel;
import org.bioimageanalysis.icy.deepicy.model.execution.deeplearning.DeepLearningExecutionEnvironment;
import org.bioimageanalysis.icy.deepicy.model.execution.deeplearning.DeepLearningExecutionResult;
import org.bioimageanalysis.icy.deepicy.tools.GPUInfo;
import org.bioimageanalysis.icy.deepicy.tools.YAMLUtils;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_execution.ModelExecutionPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_parameters.ModelParameterSelectionPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_selection.ModelSelectionPanelController;

import icy.gui.dialog.MessageDialog;
import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.bioengine.BioEngineAvailableModels;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.bioimageio.description.TransformSpec;
import io.bioimage.modelrunner.bioimageio.description.deepimagej.DeepImageJProcessing;
import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.system.PlatformDetection;
import io.bioimage.modelrunner.transformations.PythonTransformation;
import io.bioimage.modelrunner.versionmanagement.AvailableEngines;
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
    /**
     * Plugin frame for DeepIcy
     */
    private IcyFrame pluginIcyFrame;
    /**
     * Panel containing all teh DeepIcy possibilities
     */
    private DeepIcyPanel deepIcyPanel;
    /**
     * Controller of the DeepIcy GUI actions
     */
    private DeepIcyPanelController deepIcyPanelController;
    
    ///////////////////////////////////////////////////
    
    /**
     * VARIABLES FOR THE DEEPICY PROTOCOL BLOCK
     */
    /**
     * Differentiates whether the plugin is being executed in GUI mode or in Protocol Block mode
     */
	private boolean isProtocolBlock = false;
    /**
     * Class that retrieves the results of the execution for the Protocol Block
     */
    private DeepLearningExecutionResult modelExecutionResult;
    /**
     * Object that stores the info needed to execute the model
     */
    private DeepLearningExecutionEnvironment modelExecution;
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
     * Protocol Block GUI component that allows the user selecting the wanted DL framework
     */
    private EzVarText selectEngine;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private EzVarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;
    /**
     * Protocol Block GUI button. When pressed, the {@link #inputSizeSelection} is updated with an
     * pre-calculated valid size
     */
	private EzVarBoolean automaticSizeSelection;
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
	final private static String SELECT_ENGINE_STR = "Please select an engine";

	final private static String IMAGE_NOT_SELECTED_HEADER = "Please select an image";
	final private static String IMAGE_NOT_SELECTED_MSG = "In order to run the Protocol, and image must be selected as input tensor";
	
	final private static String MODEL_NOT_SELECTED_HEADER = "Please select a model";
	final private static String MODEL_NOT_SELECTED_MSG = "In order to run the Protocol, a model to apply must be selected";
	
	final private static String ENGINE_ERROR_HEADER = "Error in the engine selection";
	final private static String ENGINE_INCOMPATIBLE_MSG = "The selected Deep Learning framework is not compatible with this model."
													+ System.lineSeparator() + "The compatible engines are:";
	final private static String ENGINE_PROBLEMS_MSG = "The available weights for the engine selected encounter the following problems:";
	
	final private static String INVALID_SIZE_HEADER = "Error regarding the introduced 'tile size' parameter";
	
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
	        prepareUI();
	        openUI();
    	} else {
    		if (!checkBlockInputs())
    			return;
    		runProtocolBlock();
    	}
    }

    /**
     * Method that prepares the GUI of the DeepIcy plugin
     */
    private void prepareUI()
    {
        pluginIcyFrame = new IcyFrame("DeepIcy", true, false);
        deepIcyPanel = new DeepIcyPanel();
        deepIcyPanelController = new DeepIcyPanelController.Builder(deepIcyPanel).build();
        
        // Add event listeners on main panel
        deepIcyPanelController.addCancelEventListener((e) -> pluginIcyFrame.close());

        Dimension prefSize = deepIcyPanel.getPreferredSize();
        pluginIcyFrame.add(deepIcyPanel);
        pluginIcyFrame.setPreferredSize(prefSize);
        pluginIcyFrame.setMinimumSize(new Dimension(prefSize.width - 50, prefSize.height / 2));
    }

    private void openUI()
    {
        pluginIcyFrame.pack();
        pluginIcyFrame.center();
        pluginIcyFrame.setVisible(true);
        
        addIcyFrame(pluginIcyFrame);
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
		dimensionsInfo.getVariable().setEnabled(false);
		selectModelName.getVariable().setEnabled(false);
	}
	
	
	private void initializeBlockVars() {
		selectModelFolder = new EzVarText("Model folder", new String[] {LOADING_MODELS_STR}, 0, false);
		selectEngine = new EzVarText("Engine", new String[] {SELECT_ENGINE_STR, 
				AvailableEngines.bioimageioToModelRunnerKeysMap().get(ModelWeight.getTensorflowID()),
				AvailableEngines.bioimageioToModelRunnerKeysMap().get(ModelWeight.getTorchscriptID()),
				AvailableEngines.bioimageioToModelRunnerKeysMap().get(ModelWeight.getOnnxID()), 
				ModelWeight.getBioengineID()}, 0, false);
		
		Runnable findModelsRunnable = new Runnable() {
			@Override
			public void run() {
				Path modelsPath = ModelSelectionPanelController.getLocalModelsPath();
				availableLocalModels = ModelSelectionPanelController.retrieveLocalModelsAndInfo(modelsPath);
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
		selectEngine.getVariable().setValue(SELECT_ENGINE_STR);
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
		selectEngine.getVariable().setValue(SELECT_ENGINE_STR);
		// TODO adapt for several inputs
		dimensionsInfo.getVariable().setValue(model.getInputTensors().get(0).getDisplayableAxesOrder());
		if (selectImage.getValue() != null) {
			Sequence seq = selectImage.getValue();
			int[] seqSize = new int[] {seq.getWidth(), seq.getHeight(), seq.getDimension5D().sizeC,
        			seq.getDimension5D().sizeZ, seq.getDimension5D().sizeT};
			inputSizeSelection.setValue(model.getInputTensors().get(0)
					.getDisplayableOptimalTile(seqSize, "xyzbc"));
		}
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
		inputSizeSelection.setValue(
				model.getInputTensors().get(0).getDisplayableOptimalTile(seqSize, "xyzbc"));
	}
	
	/**
	 * Check if the introduced inputs to the block are correct
	 * @return true if they are or false otherwise
	 */
	private boolean checkBlockInputs() {
		return checkModelInputsAndOutputs() &&checkImageIsSelected() 
				&& checkEngineBlockInput() && checkDimsBlockInput();
	}
	
	/**
	 * TODO fix when the funciotnality is improved
	 * Check if the model only has one image input and one image output. The rest of 
	 * models are not supported at the moment.
	 * @return true if compatible, false otherwise
	 */
	private boolean checkModelInputsAndOutputs() {
		ModelDescriptor model = availableLocalModels.stream()
				.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
				.collect(Collectors.toList()).get(0).getValue();
		if (model.getInputTensors().size() != 1) {
			MessageDialog.showDialog(ENGINE_ERROR_HEADER, "The Protocol Block for DeepIcy only supports "
					+ "models with one image input.", MessageDialog.ERROR_MESSAGE);
			return false;
		} else if (model.getOutputTensors().size() != 1) {
			MessageDialog.showDialog(ENGINE_ERROR_HEADER, "The Protocol Block for DeepIcy only supports "
					+ "models with one image output.", MessageDialog.ERROR_MESSAGE);
			return false;
		}
		boolean outputIsImage = model.getOutputTensors().get(0).isImage();
		if (!outputIsImage) {
			MessageDialog.showDialog(ENGINE_ERROR_HEADER, "The Protocol Block for DeepIcy only supports "
					+ "models with one image output.", MessageDialog.ERROR_MESSAGE);
			return false;
		}
		return true;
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
		return checkEngineCompatible(model) && checkEngineVersionReady(model);
	}
	
	/**
	 * Method that checks if the engine selected is compatible with the weights specified in the yaml file
	 * @param model
	 * 	the {@link ModelDecriptor} of the selected model
	 * @return true if compatible, false otherwise
	 */
	private boolean checkEngineCompatible(ModelDescriptor model) {
		String selectedEngine = selectEngine.getValue();
		if (selectedEngine.equals(ModelWeight.getBioengineID()) && model.canRunOnBioengine())
			return true;
		else if (selectedEngine.equals(ModelWeight.getBioengineID())) {
			MessageDialog.showDialog(ENGINE_ERROR_HEADER, "The selected model is not supported by the BioEngine.", MessageDialog.ERROR_MESSAGE);
			return false;
		}
			
		List<String> allowedEngines = model.getWeights().getAllSuportedWeightNames();
		boolean compatibleEngine = allowedEngines.stream().anyMatch(i -> i.startsWith(selectedEngine));
		
		if (!compatibleEngine) {
			String errMsg = ENGINE_INCOMPATIBLE_MSG;
			for (String ii : allowedEngines)
				errMsg += System.lineSeparator() + ii;
			MessageDialog.showDialog(ENGINE_ERROR_HEADER, errMsg, MessageDialog.ERROR_MESSAGE);
			return false;
		}
		return true;
	}
	
	/**
	 * Check if the engine selected in the Block is supported by the OS and DeepIcy and if
	 * the engine is installed
	 * @param model
	 * @return
	 */
	private boolean checkEngineVersionReady(ModelDescriptor model) {
		String selectedEngine = AvailableEngines.modelRunnerToBioimageioKeysMap().get(selectEngine.getValue());
		if (selectedEngine.equals(ModelWeight.getBioengineID())) {
			model.getWeights().setSelectedWeightsFormat(selectedEngine, null);
			return true;
		}
		List<String> selectedEngineWithVersion = model.getWeights().getSupportedWeightNamesAndVersion().stream()
				.filter(i -> i.startsWith(selectedEngine)).collect(Collectors.toList());
		List<String> listPossibleEngines = selectedEngineWithVersion.stream()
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
		for (int i = 0; i < selectedEngineWithVersion.size(); i ++) {
			if (listPossibleEngines.contains(selectedEngineWithVersion.get(i)))
				continue;
			if (selectedEngineWithVersion.get(i).endsWith(EnginesManager.getMissingEngineTag())) {
				errMsg += System.lineSeparator() + selectedEngineWithVersion.get(i) + " -> not installed";
				continue;
			} else if (selectedEngineWithVersion.get(i).endsWith(EnginesManager.getNotSupportedEngineTag())) {
				errMsg += System.lineSeparator() + selectedEngineWithVersion.get(i) + " -> not supported by DeepIcy";
				continue;
			} else if (selectedEngineWithVersion.get(i).endsWith(EnginesManager.getAlreadyLoadedEngineTag())) {
				errMsg += System.lineSeparator() + selectedEngineWithVersion.get(i) + " -> another version of the same engine was loaded, please restart Icy.";
				continue;
			}
		}
		errMsg = ENGINE_PROBLEMS_MSG + errMsg;
		MessageDialog.showDialog(ENGINE_ERROR_HEADER, errMsg, MessageDialog.ERROR_MESSAGE);
		return false;
	}
	
	/**
	 * Check if the dimensions selected are compatible with the model specs.
     * Method that validates if patching information has been introduced and that it 
     * follows the tensor specifications
	 * @return true if compatible, false otherwise
     * @throws Exception if no patch is introduced or if it is incorrect
     */
    private boolean checkDimsBlockInput() {
    	try {
	    	ModelDescriptor modelDescriptor = availableLocalModels.stream()
					.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
					.collect(Collectors.toList()).get(0).getValue();
	    	TensorSpec tensor = modelDescriptor.getInputTensors().get(0);
	    	String patch = inputSizeSelection.getValue();
	        if (patch == null || patch.trim().equals(""))
	        	throw new Exception("Please introduce a valid numeric axes size.");
	        int[] patchArr = tensor.getTileSizeFromStr(patch);
	        if (patchArr.length != tensor.getAxesOrder().length())
	        	throw new Exception("Please introduce one value per dimension specified.");
	        // Check if the patch is fine, if it is the method sets it for the tensor
	        // For the BioEngine, check if the dimensions fulfil the yaml constraints, for local
	        // execution this check is done right before inference after pre-processing
	        if (modelDescriptor.getWeights().getSelectedWeightsIdentifier().equals(ModelWeight.getBioengineID())) {
	        	Sequence seq = selectImage.getValue();
	        	int[] seqSize = new int[] {seq.getWidth(), seq.getHeight(), seq.getDimension5D().sizeC,
	        			seq.getDimension5D().sizeZ, seq.getDimension5D().sizeT};
	        	tensor.setTileSizeForTensorAndImageSize(patchArr, 
	        			modelDescriptor.getInputTensors().get(0).getAxesOrder(), 
	        			seqSize, "xyczb");
	        }
	        tensor.setTileSize(patchArr);
    	} catch (Exception ex) {
    		MessageDialog.showDialog(INVALID_SIZE_HEADER, ex.getCause().toString(), MessageDialog.ERROR_MESSAGE);
    		return false;
    	}
    	return true;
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
            setInputAndPreprocessing(modelExecution.getModel().getModel().getBioimageioSpecs()); // Sets model input on execution environment
            setOutputsAndPostprocessing(modelExecution.getModel().getModel().getBioimageioSpecs()); // Sets the outputs that the file is going to expect and the post-processing
            modelExecutionResult = new DeepLearningExecutionResult();
        	modelExecutionResult = modelExecution.call();
        	retrieveResults();
    	} catch (Exception ex) {
    		if (modelExecution != null && modelExecution.getModel() != null)
    			modelExecution.getModel().close();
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
        System.out.println("Loading model...");
        
        DeepLearningModel dlModel = ModelExecutionPanelController.loadDeepLearningModel(basePath, model);
        if (!dlModel.getModel().isBioengine()) {
	        GPUInfo gpuInfo = GPUInfo.build();
	        gpuInfo.manageGPU(model.getWeights().getSelectedWeights().getFramework(), 
	        		model.getWeights().getSelectedWeights().getTrainingVersion());
	    	String gpuOrCpu = dlModel.isGPU() && gpuInfo.isUsingGPU() ? "GPU" : "CPU";
	    	System.out.println("Model loaded on the **" + gpuOrCpu + "**");
        } else {
	    	System.out.println("Model loaded on the **BioEngine server: " + BioEngineAvailableModels.PUBLIC_BIOENGINE_SERVER + "**");
        }
        // TODO improve this logic
        dlModel.getModel().getBioimageioSpecs().getInputTensors().get(0).setTileSize(model.getInputTensors().get(0).getTileSize());
    	modelExecution = new DeepLearningExecutionEnvironment(dlModel);
    }
    
    /**
     * TODO adapt for several inputs and several pre-processings
     * Method that prepares the model input images and their pre-processing
     * @param model
     * 	the specs of the model
     * @throws IOException 
     * @throws FileNotFoundException 
     */
    private void setInputAndPreprocessing(ModelDescriptor model) throws FileNotFoundException, IOException {
        String inputName = model.getInputTensors().get(0).getName();
        modelExecution.addInput(inputName, selectImage.getValue());
        setProcessing(model.getInputTensors().get(0), true, model);
    }
    
    /**
     * TODO update for several outputs and several post-processings
     * @param model
     * @throws IOException 
     * @throws FileNotFoundException 
     */
    private void setOutputsAndPostprocessing(ModelDescriptor model) throws FileNotFoundException, IOException {
        setProcessing(model.getOutputTensors().get(0), false, model);
    }
    
    /**
     * Set the processing to perform to execute the model
     * @param tensor
     * 	tensor to which the processing will be applied
     * @param isInput
     * 	whether the tensor is an input or not (output)
     * @param model
     * 	the specs of the model to find if there is any deepImageJ processing
     * @throws IOException 
     * @throws FileNotFoundException 
     */
    public void setProcessing(TensorSpec tensor, boolean isInput, ModelDescriptor model) throws FileNotFoundException, IOException {
    	// Create copy of the list to avoid modifying original list
    	List<TransformSpec> transformations = 
    			new ArrayList<TransformSpec>(isInput ? tensor.getPreprocessing() : tensor.getPostprocessing());
    	DeepImageJProcessing dij = 
    			ModelParameterSelectionPanelController.getDIJProcessingAsTransformSpec(isInput, model);
    	if (transformations.size() == 0 && dij != null && dij.getMacros().size() > 0)
    		transformations.add(TransformSpec.createTransformForDIJ(dij));
    	if (model.getConfig().getSpecMap().get("stardist") != null && !isInput && transformations.size() > 0) {
        	Map<String, Object> prepMap = transformations.get(0).getKwargs();
            String mambapath = new File("appose_" + PlatformDetection.getArch()).toString();
            String envFile = (String) prepMap.get(PythonTransformation.ENV_YAML_KEY);
            String envName = (String) YAMLUtils.load(envFile).get("name");
            prepMap.put(PythonTransformation.ENV_PATH_KEY, mambapath + File.separator + "envs" + File.separator + envName);
    	}
    	if (isInput)
    		modelExecution.addPreprocessing(tensor.getName(), transformations);
    	else
    		modelExecution.addPostprocessing(tensor.getName(), transformations);
    }

    /**
     * TODO modify when the plugin is adapted for more than one output
     * Method that sets the output of the model as the output of the protocol block
     */
    private void retrieveResults()
    {
    	ModelDescriptor model = availableLocalModels.stream()
				.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
				.collect(Collectors.toList()).get(0).getValue();
    	String inputName = model.getInputTensors().get(0).getName();
        if (!modelExecutionResult.getAvailableObjectOutputs().isEmpty())
        {
            for (String outName : modelExecutionResult.getAvailableObjectOutputs())
            {
            	Object object = modelExecutionResult.getResultObject(outName);
                if (object instanceof Sequence) {
                	((Sequence) object).setName(model.getName() + "_" + outName + "_of_" + inputName);
                    ((Sequence) object).updateChannelsBounds();
                    Icy.getMainInterface().addSequence((Sequence) object);
                    outputImage.setValue(((Sequence) object));
                    return;
                }
            }
        }
    }
}
