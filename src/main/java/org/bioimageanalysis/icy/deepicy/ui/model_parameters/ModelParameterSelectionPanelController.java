/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.ui.model_parameters;

import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.apposed.appose.Conda;
import org.bioimageanalysis.icy.deepicy.tools.YAMLUtils;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.ComboBoxSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.Selector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.SequenceSelector;
import org.bioimageanalysis.icy.deepicy.ui.install_env.InstallEnvPanel;

import icy.gui.component.sequence.SequenceChooser;
import icy.gui.dialog.ConfirmDialog;
import icy.gui.dialog.MessageDialog;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.ExecutionConfig;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.bioimageio.description.TransformSpec;
import io.bioimage.modelrunner.bioimageio.description.deepimagej.DeepImageJExecutionConfig;
import io.bioimage.modelrunner.bioimageio.description.deepimagej.DeepImageJProcessing;
import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.system.PlatformDetection;
import io.bioimage.modelrunner.transformations.PythonTransformation;
import io.bioimage.modelrunner.utils.Constants;

/**
 * Controller class for {@link ModelParameterSelectionPanel} instances.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelParameterSelectionPanelController
{

    /**
     * Builder class for {@link ModelParameterSelectionPanelController} instances.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    public static class Builder
    {
        private ModelParameterSelectionPanel panel;

        /**
         * Creates a builder instance with the target controlled panel.
         * 
         * @param panel
         *        Target panel.
         */
        public Builder(ModelParameterSelectionPanel panel)
        {
            Objects.requireNonNull(panel, "Model parameter selection panel is null");
            this.panel = panel;
        }

        /**
         * Builds the controller instance for the target panel.
         * 
         * @return The controller instance.
         */
        public ModelParameterSelectionPanelController build()
        {
            ModelParameterSelectionPanelController controller = new ModelParameterSelectionPanelController();
            controller.panel = this.panel;
            return controller;
        }
    }
    
    /**
     * Panel where the parameters are chosen
     */
    public ModelParameterSelectionPanel panel;
    /**
     * Information contained in the rdf.yaml
     */
    private ModelDescriptor modelDescriptor;
    /**
     * Map that stores the possible pre- and post-processings in the value with
     * the key being the String that appears in the GUI
     */
    private Map<String, List<TransformSpec>> transformationsMap;
    
    /**
     * String used when no pre-processing is found in the rd.yaml for a particular tensor
     */
    public static final String NO_PREPROCESSING_STR = "no pre-processing";
    /**
     * String used when there are more than one pre-processing available
     * for a tensor
     */
    private String selectPreprocessingString = "Select one of the available pre-processings";
    /**
     * String used when no pre-processing is found in the rd.yaml for a particular tensor
     */
    public static final String NO_POSTPROCESSING_STR = "no post-processing";
    /**
     * String used when there are more than one pre-processing available
     * for a tensor
     */
    private String selectPostprocessingString = "Select one of the available post-processings";
    /**
     * Whether DeepIcy needs to install something or not
     */
    private boolean installing = false;

    private ModelParameterSelectionPanelController()
    {
    }

    public void addBackActionListener(ActionListener listener)
    {
        panel.addBackButtonListener(listener);
    }

    public void removeBackActionListener(ActionListener listener)
    {
        panel.removeBackButtonListener(listener);
    }

    public void addNextActionListener(ActionListener listener)
    {
        panel.addNextButtonListener(listener);
    }

    public void removeNextActionListener(ActionListener listener)
    {
        panel.removeNextButtonListener(listener);
    }

    public void setModel(Path modelBasePath, ModelDescriptor modelDescriptor)
    {
        resetUI();
        this.modelDescriptor = modelDescriptor;
        transformationsMap = new HashMap<String, List<TransformSpec>>();
        setInputs();
        setOutputs();
    }

    private void resetUI()
    {
        panel.clearInputParameterSelectors();
        panel.clearOutputParameterSelectors();
    }
    
    /**
     * Create the parameter selectors for the inputs using info
     * from the rdf.yaml
     */
    private void setInputs()
    {
        modelDescriptor.getInputTensors().forEach(tensor -> {
            try {
				addInput(tensor);
			} catch (Exception e) {
				e.printStackTrace();
			}
        });
    }

    /**
     * Create a selector for each of the input tensors
     * @param tensor
     * 	the input tensor
     * @throws Exception if the input tensor name is not found or it is doubled
     */
    private void addInput(TensorSpec tensor) throws Exception
    {
        panel.addInputSequenceSelector(tensor);
        // If the active sequence is selected, fill automatically the optimal patch of the last 
        // selector (the selector we just added will be the last in the list)
        SequenceSelector selector = (SequenceSelector) panel.getInputParameterSelectors().get(panel.getInputParameterSelectors().size() - 1);
        setOptimalPatch(selector.getSequenceChooser().getSelectedSequence(), tensor.getName());
        setProcessing(tensor, true);
        panel.addSequenceChangeListener(this::onSequenceChange, tensor.getName());
    }

    /**
     * Create a selector for each of the output tensors and set the corresponding
     * post-processing transformations as options
     */
    private void setOutputs()
    {
        modelDescriptor.getOutputTensors().forEach(tensor -> {
            try {
                panel.addOutputSelector(tensor);
                setProcessing(tensor, false);
			} catch (Exception e) {
				e.printStackTrace();
			}
        });
    }
    
    /**
     * Sets the pre-processing or post-processing options per tensor
     * @param tensor
     * 	input tensor whose parameters need to be selected
     * @param isInput
     *  true if the tensor is an input tensor or false if it is an output
     * @throws Exception if the tensor does not exist neither in the input panel not in the output
     */
    public void setProcessing(TensorSpec tensor, boolean isInput) throws Exception {
    	// Create copy of the list to avoid modifying original list
    	List<TransformSpec> transformations = 
    			new ArrayList<TransformSpec>(isInput ? tensor.getPreprocessing() : tensor.getPostprocessing());
    	DeepImageJProcessing dij = getDIJProcessingAsTransformSpec(isInput);
    	List<String> processingTransformations = new ArrayList<String>();
    	if (transformations.size() == 0 && dij != null && dij.getMacros().size() > 0)
    		transformations.add(TransformSpec.createTransformForDIJ(dij));

    	if (transformations.size() == 1) {
    		processingTransformations.add(transformations.get(0).getName());
    		transformationsMap.put(transformations.get(0).getName(), transformations);
    	} else if (transformations.size() > 1){
    		String[] transformationsArr = new String[transformations.size()];
    		IntStream.range(0, transformations.size())
    			.forEach(i -> transformationsArr[i] = transformations.get(i).getName());
    		processingTransformations.add(Arrays.toString(transformationsArr));
    		transformationsMap.put(Arrays.toString(transformationsArr), transformations);
    	}
    	if (transformations.size() == 0 || !isInput) {
    		processingTransformations.add(isInput ? NO_PREPROCESSING_STR : NO_POSTPROCESSING_STR);
    		transformationsMap.put(isInput ? NO_PREPROCESSING_STR : NO_POSTPROCESSING_STR, new ArrayList<TransformSpec>());
    	}
    	if (isInput)
    		panel.setAvailablePreprocessing(processingTransformations, tensor.getName());
    	else
    		panel.setAvailablePostprocessing(processingTransformations, tensor.getName());
    }
    
    /**
     * Return robustly the dij pre or post processing
     * @param pre
     * 	true to return pre processing and false for post processing
     * @return the dij pre or post processing
     */
    private DeepImageJProcessing getDIJProcessingAsTransformSpec(boolean pre) {
    	return getDIJProcessingAsTransformSpec(pre, modelDescriptor);
    }
    
    /**
     * Return robustly the dij pre or post processing
     * @param pre
     * 	true to return pre processing and false for post processing
     * @return the dij pre or post processing
     */
    public static DeepImageJProcessing getDIJProcessingAsTransformSpec(boolean pre, ModelDescriptor descriptor) {
    	ExecutionConfig config = descriptor.getConfig();
    	if (config == null)
    		return null;
    	DeepImageJExecutionConfig dij = config.getDeepImageJ();
    	if (dij == null)
    		return null;
    	return pre ? dij.getPreprocesing() : dij.getPostprocesing();
    }

    /**
     * Checks for invalid parameters for the current selected model.
     * 
     * @return True if no invalid parameters are found.
     */
    public boolean validateParameters() {
        Optional<?> foundInvalidParameters = modelDescriptor.getInputTensors().stream().filter(tensor -> {
            boolean parameterInvalid = true;
            parameterInvalid = !validateInput(tensor);
            return parameterInvalid;
        }).findAny();
        if (foundInvalidParameters.isPresent())
            return false;
        
        Optional<?> foundInvalidOutParameters = modelDescriptor.getOutputTensors().stream().filter(tensor -> {
            boolean parameterInvalid = true;
            parameterInvalid = !validateOutput(tensor);
            return parameterInvalid;
        }).findAny();
        if (foundInvalidOutParameters.isPresent())
            return false;

        return true;
    }
    
    /**
     * Check that the parameters introduced for the given output tensor are valid
     * @param tensor
     * 	the tensor of interest
     * @return true if the parameters are valid or false otherwise
     */
    private boolean validateOutput(TensorSpec tensor){
        boolean valid = true;
        String errMsg = "";
		try {
			ComboBoxSelector<String> selector = (ComboBoxSelector<String>) panel.getOutSelectorList().getSelectorByName(tensor.getName());
			// Check that post-processing is not empty
			validatePostprocessing(selector);
		} catch (Exception e) {
			e.printStackTrace();
			valid = false;
			errMsg += e.toString();
            notifyInvalidParameter("Parameters corresponding to the output tensor '" + tensor.getName()
			+ "' are invalid.\n" + errMsg);
		}
        return valid;
    }
    
    /**
     * Check that the parameters introduced for the given input tensor are valid
     * @param tensor
     * 	the tensor of interest
     * @return true if the parameters are valid or false otherwise
     */
    private boolean validateInput(TensorSpec tensor)
    {
        boolean valid = true;
        String errMsg = "";
		try {
			SequenceSelector selector = (SequenceSelector) panel.getInpSelectorList().getSelectorByName(tensor.getName());
			validateSequenceExists(selector);
            // Check that the patch has been defined correctly
			validateIntroducedPatchWithTensor(selector, tensor);
			// Check that pre-processing is not empty
			validatePreprocessing(selector);
		} catch (Exception e) {
			valid = false;
			errMsg += e.getMessage();
		}

        if (!valid) {
            notifyInvalidParameter("Parameters corresponding to tensor '" + tensor.getName()
            					+ "' are invalid.\n" + errMsg);
        }
        return valid;
    }
    
    /**
     * Method that validates that the user has selected a pre-processing
     * @param selector
     * 	the SequenceSeletor where the pre-processing is selected
     * @throws Exception if a pre-processing is not selected
     */
    private void validatePreprocessing(SequenceSelector selector) throws Exception {
    	String selectedOption = 
    			(String) selector.getPreprocessingComboBox().getComboBox().getSelectedItem();
    	String name = selector.getName();
        if (selectedOption == null || selectedOption.equals(selectPreprocessingString))
            throw new Exception("Please select a valid pre-processing for input " + name + ".");
        if (!selectedOption.equals(Constants.PYTHON_PROCESSING_NAME))
			return;
        String mambapath = new File("appose_" + PlatformDetection.getArch()).toString();
		Conda conda = null;
        if (selectedOption.equals(Constants.PYTHON_PROCESSING_NAME) && !(new File(mambapath).isDirectory())) {
			boolean answer = ConfirmDialog.confirm("Install Python with Mamba", 
					name, ConfirmDialog.YES_NO_OPTION);
			if (!answer)
				throw new Exception("Pre-processing cannot be executed if Mamba Python is not installed");
			conda = new Conda(mambapath);
		} else if (selectedOption.equals(Constants.PYTHON_PROCESSING_NAME)) {
			conda = new Conda(mambapath);
		}
        String envFile = (String) modelDescriptor.getInputTensors().stream()
        		.filter(i -> i.getName().equals(name)).findFirst().get()
        		.getPreprocessing().get(0).getKwargs().get(PythonTransformation.ENV_YAML_KEY);
        String envName = (String) YAMLUtils.load(envFile).get("name");
        
        if (!(new File(mambapath + File.separator + "envs" + File.separator + envName).isDirectory())) {
        	boolean answer = ConfirmDialog.confirm("Install pre-processing dependencies", 
					name, ConfirmDialog.YES_NO_OPTION);
			if (!answer)
				throw new Exception("Pre-processing cannot be executed if the requried Python dependencies are not installed.");
			installEnvironment(conda, envName, envFile);
        }
        // Set the mamba, script and yaml paths
        Map<String, Object> prepMap = modelDescriptor.getInputTensors().stream()
    			.filter(i -> i.getName().equals(name)).findFirst().get()
    			.getPreprocessing().get(0).getKwargs();
        prepMap.put(PythonTransformation.SCRIPT_FILE_PATH_KEY, modelDescriptor.getModelPath());
        prepMap.put(PythonTransformation.ENV_PATH_KEY, mambapath + File.separator + "envs" + File.separator + envName);
    }
    
    /**
     * Method that validates that the user has selected a pre-processing
     * @param selector
     * 	the SequenceSeletor where the pre-processing is selected
     * @throws Exception if a pre-processing is not selected
     */
    private void validatePostprocessing(ComboBoxSelector<String> selector) throws Exception {
    	String selectedOption = 
    			(String) selector.getComboBox().getSelectedItem();
    	String name = selector.getTitle();
        if (selectedOption == null || selectedOption.equals(selectPostprocessingString))
            throw new Exception("Please select a valid post-processing for output " + name + ".");
        if (!selectedOption.equals(Constants.PYTHON_PROCESSING_NAME))
			return;
        String mambapath = new File("appose_" + PlatformDetection.getArch()).getAbsolutePath();
		Conda conda = null;
        if (selectedOption.equals(Constants.PYTHON_PROCESSING_NAME) && !(new File(mambapath).isDirectory())) {
			boolean answer = ConfirmDialog.confirm("Install Python with Mamba", 
					name, ConfirmDialog.YES_NO_OPTION);
			if (!answer)
				throw new Exception("Post-processing cannot be executed if Mamba Python is not installed");
			conda = new Conda(mambapath);
		} else if (selectedOption.equals(Constants.PYTHON_PROCESSING_NAME)) {
			conda = new Conda(mambapath);
		}
        
        String envFile = (String) modelDescriptor.getOutputTensors().stream()
        		.filter(i -> i.getName().equals(name)).findFirst().get()
        		.getPostprocessing().get(0).getKwargs().get(PythonTransformation.ENV_YAML_KEY);
        envFile = this.modelDescriptor.getModelPath() + File.separator + new File(envFile).getName();
        String envName = (String) YAMLUtils.load(envFile).get("name");
        
        if (!(new File(mambapath + File.separator + "envs" + File.separator + envName).isDirectory())) {
        	boolean answer = ConfirmDialog.confirm("Install post-processing dependencies", 
					name, ConfirmDialog.YES_NO_OPTION);
			if (!answer)
				throw new Exception("Post-processing cannot be executed if the requried Python dependencies are not installed.");
			installEnvironment(conda, envName, envFile);
        }
        // Set the envDir
        // Set the mamba, script and yaml paths
        Map<String, Object> postMap = modelDescriptor.getOutputTensors().stream()
    			.filter(i -> i.getName().equals(name)).findFirst().get()
    			.getPostprocessing().get(0).getKwargs();
        postMap.put(PythonTransformation.SCRIPT_FILE_PATH_KEY, modelDescriptor.getModelPath());
        postMap.put(PythonTransformation.ENV_PATH_KEY, mambapath + File.separator + "envs" + File.separator + envName);
    }
    
    /**
     * Method that validates that the sequence selected by the user using the GUI exists
     * @param selector
     * 	the SequenceSeletor where the image is selected
     * @throws Exception if an image is not selected
     */
    private void validateSequenceExists(SequenceSelector selector) throws Exception {
    	Sequence sequence = selector.getSequenceChooser().getSelectedSequence();
        if (sequence == null)
            throw new Exception("Please select a valid image.");
    }
    
    /**
     * Method that validates if patching information has been introduced and that it 
     * follows the tensor specifications
     * @param selector
     * 	the SequenceSelector where info about the tensor is indicated
     * @param tensor
     * 	the tensor specifications
     * @throws Exception if no patch is introduced or if it is incorrect
     */
    private void validateIntroducedPatchWithTensor(SequenceSelector selector, TensorSpec tensor) throws Exception {
    	String patch = selector.getAxesSizeTextBox().getText();
        if (patch == null || patch.trim().equals(""))
        	throw new Exception("Please introduce a valid numeric axes size.");
        int[] patchArr = tensor.getPatchArrFromStr(patch);
        if (patchArr.length != tensor.getAxesOrder().length())
        	throw new Exception("Please introduce one value per dimension specified.");
        // Check if the patch is fine, if it is the method sets it for the tensor
        // For the BioEngine, check if the dimensions fulfil the yaml constraints, for local
        // execution this check is done right before inference after pre-processing
        if (modelDescriptor.getWeights().getSelectedWeightsIdentifier().equals(ModelWeight.getBioengineID())) {
        	Sequence seq = selector.getSequenceChooser().getSelectedSequence();
        	int[] seqSize = new int[] {seq.getWidth(), seq.getHeight(),
        			seq.getDimension5D().sizeZ, seq.getDimension5D().sizeT, seq.getDimension5D().sizeC};
        	tensor.setTileSizeForTensorAndImageSize(patchArr, tensor.getAxesOrder(), seqSize, "xyzbc");
        }
        tensor.validate(patchArr);
    }

    /**
     * Print an error message if any of the parameters introduced was wrong
     * @param message
     * 	the 
     */
    private void notifyInvalidParameter(String message)
    {
        MessageDialog.showDialog("Invalid Parameter", message, MessageDialog.ERROR_MESSAGE);
    }

    /**
     * Create a map containing for each tensor name, the type of tensor that it is
     * and the object that is represents the tensor
     * @return a map containing the inputs and the values which represent them
     */
    public Map<String, Map<String, Object>> getInputTensorsParameters()
    {
    	Map<String, Map<String, Object>> inputs = new LinkedHashMap<String, Map<String, Object>>();
    	for (Selector ss : panel.getInpSelectorList().getSelectors()) {
    		SequenceSelector seqS = (SequenceSelector) ss;
    		Map<String, Object> map = getInputSelectorParams(seqS);
    		String patch = seqS.getAxesSizeTextBox().getText();
            int[] patchArr = modelDescriptor.findInputTensor(seqS.getTitle()).getPatchArrFromStr(patch);
    		map.put("tile", patchArr);
            inputs.put(seqS.getTitle(), map);
    	}
        return inputs;
    }

    public Map<String, Map<String, Object>> getOutputTensorsParameters()
    {
    	Map<String, Map<String, Object>> outputs = new LinkedHashMap<String, Map<String, Object>>();
    	for (Selector ss : panel.getOutSelectorList().getSelectors()) {
    		outputs.put(ss.getTitle(), getOutputSelectorParams((ComboBoxSelector<String>) ss));
    	}
        return outputs;
    }
    
    /**
     * Create a map for tensor inputs that contains the type of input that the tensor is 
     * with its corresponding object and the pre-processing selected
     * TODO at the moment only input sequences are supported
     * @param selector
     * 	the selector where the info of the object is retrieved
     * @return a map entry containing the type of object and actual object and the pre-procssing selected
     */
    private Map<String, Object> getInputSelectorParams(SequenceSelector selector)
    {
    	Map<String, Object> params = new HashMap<String, Object>();
    	if (selector == null) {
    		throw new IllegalArgumentException("An error has occurred retrieving the "
    				+ "input parameters.");
    	}
    	Object seqObject = selector.getSequenceChooser().getSelectedSequence();
    	if (seqObject == null)
    		throw new IllegalArgumentException("The sequence selected for input tensor '"
    				+ selector.getName() + "' needs to be open for the model execution.");
    	if (seqObject instanceof Sequence) {
    		params.put("sequence", seqObject);
    	} else {
    		throw new IllegalArgumentException("Error defining input tensor '"
    				+ selector.getName() + "'. At the moment DeepIcy only suppports Icy"
    						+ " sequences as inputs.");
    	}
    	String selectedPreproc = (String) selector.getPreprocessingComboBox().getComboBox().getSelectedItem();
    	params.put("preprocessing", transformationsMap.get(selectedPreproc));
        return params;
    }

    /**
     * Create a map for tensor outputs that contains the post-processing selected
     * @param selector
     * 	the selector where the info of the object is retrieved
     * @return a map entry containing the post-processing selected
     */
    private Map<String, Object> getOutputSelectorParams(ComboBoxSelector<String> selector)
    {
    	Map<String, Object> params = new HashMap<String, Object>();
    	if (selector == null) {
    		throw new IllegalArgumentException("An error has occurred retrieving the "
    				+ "output parameters.");
    	}
    	String selectedPostproc = (String) selector.getComboBox().getSelectedItem();
    	params.put("postprocessing", transformationsMap.get(selectedPostproc));
        return params;
    }
    
    /**
     * Sets the optimal patch in the corresponding SequenceSelector axes size
     * @param seq
     * 	the image for which the optimal patch is calculated
     * @param tensorName
     * 	the name of the tensor that the sequence represents
     */
    public void setOptimalPatch(Sequence seq, String tensorName) {
        if (seq == null)
        	return;
        TensorSpec tensorSpecs = modelDescriptor.findInputTensor(tensorName);
        try {
        	int[] seqSize = new int[] {seq.getWidth(), seq.getHeight(), seq.getDimension5D().sizeC,
        			seq.getDimension5D().sizeZ, seq.getDimension5D().sizeT};
        	// Set the SequenceSelector axes size to the optimal patch size
			((SequenceSelector) panel.getInpSelectorList().getSelectorByName(tensorName))
														.getAxesSizeTextBox()
														.setText(tensorSpecs.getDisplayableOptimalPatch(seqSize, "xyzbc"));
		} catch (Exception e1) {
			// If the tensor selected by name is not present do not update anything
		}
    }

    /**
     * Listener method called when a sequence is chosen in the sequence selector
     * 
     * @param e
     *        The item event.
     */
    private void onSequenceChange(ItemEvent e)
    {
    	if (e.getStateChange() == ItemEvent.SELECTED)
        {
            SequenceChooser seqChooser = (SequenceChooser) e.getSource();
            Sequence seq = seqChooser.getSelectedSequence();
        	String tensorName = seqChooser.getName();
            setOptimalPatch(seq, tensorName);
        }
        else if (e.getStateChange() == ItemEvent.DESELECTED)
        {
        }
    }
    
    private void installEnvironment(Conda conda, String envName, String envFile) throws IOException, InterruptedException {
    	InstallEnvPanel panel = InstallEnvPanel.build();
    	Consumer<String> consumer = panel.getInstallationProgressConsumer();
		conda.createWithYaml(envName, envFile, consumer);
		/*
    	ExecutorService executorService = Executors.newSingleThreadExecutor();
    	executorService.submit(() -> {
    		try {
				conda.createWithYaml(envName, envFile, consumer);
			} catch (IOException | InterruptedException e) {
				// TODO delete env folder if it exists
				e.printStackTrace();
			}
    	});
    	executorService.shutdown();;
    	*/
    }
}
