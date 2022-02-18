package org.bioimageanalysis.icy.deepicy.model.description.weights;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The model weights information for the current model.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelWeight
{
	/**
	 * Lis containing all the frameworks where the weights for the model are available
	 */
	private List<String> enginesList;

    /**
     * Builds a weight information element from the element map.
     * 
     * @param yamlFieldElements
     *        The element map.
     * @return The model weight information instance.
     */
    public static ModelWeight build(Map<String, Object> yamlFieldElements)
    {
        ModelWeight model = new ModelWeight();
        Set<String> weightsFormats = yamlFieldElements.keySet();
        // Reset the list with the inlcuded frameworks
        model.enginesList = new ArrayList<String>();
        for (String ww : weightsFormats) {
        	Map<String, Object> weights = (Map<String, Object>) yamlFieldElements.get(ww);
	        if (ww.contentEquals(kerasIdentifier)) {
	        	model.kerasWeights = new KerasWeights(weights);
	        	model.enginesList.add(kerasIdentifier);
	    	} else if (ww.contentEquals(onnxIdentifier)) {
	    		model.onnxWeights = new OnnxWeights(weights);
	        	model.enginesList.add(onnxIdentifier);
	    	} else if (ww.contentEquals(torchIdentifier)) {
	    		model.ptWeights = new PytorchWeights(weights);
	        	model.enginesList.add(torchIdentifier);
	    	} else if (ww.contentEquals(tfIdentifier)) {
	    		model.tfWeights = new TfWeights(weights);
	        	model.enginesList.add(tfIdentifier);
	    	} else if (ww.contentEquals(tfJsIdentifier)) {
	    		model.tfJsWeights = new TfJsWeights(weights);
	        	model.enginesList.add(tfJsIdentifier);
	    	} else if (ww.contentEquals(torchscriptIdentifier)) {
	    		model.torchscriptWeights = new TorchscriptWeights(weights);
	        	model.enginesList.add(torchscriptIdentifier);
	    	}
        }
        return model;
    }

    private String selectedWeights;
    private KerasWeights kerasWeights; 
    private TfWeights tfWeights;
    private PytorchWeights ptWeights;
    private TorchscriptWeights torchscriptWeights;
    private OnnxWeights onnxWeights;
    private TfJsWeights tfJsWeights;
    private static String kerasIdentifier = "keras_hdf5";
    private static String onnxIdentifier = "onnx";
    private static String torchIdentifier = "pytorch_state_dict";
    private static String tfIdentifier = "tensorflow_saved_model_bundle";
    private static String tfJsIdentifier = "tensorflow_js";
    private static String torchscriptIdentifier = "pytorch_script";

    /**
     * Return the corresponding weight format
     * @return the corresponding weight format.
     * @throws Exception if the set of wanted weights is not present
     */
    public WeightFormatInterface getWeights(String weightsFormat) throws IOException
    {
    	WeightFormatInterface ww = null;
    	if (weightsFormat.contentEquals(kerasIdentifier)) {
    		ww = kerasWeights;
    	} else if (weightsFormat.contentEquals(onnxIdentifier)) {
    		ww = onnxWeights;
    	} else if (weightsFormat.contentEquals(torchIdentifier)) {
    		ww = ptWeights;
    	} else if (weightsFormat.contentEquals(tfIdentifier)) {
    		ww = tfWeights;
    	} else if (weightsFormat.contentEquals(tfJsIdentifier)) {
    		ww = tfJsWeights;
    	} else if (weightsFormat.contentEquals(torchscriptIdentifier)) {
    		ww = torchscriptWeights;
    	}
    	if (ww == null) {
    		throw new IOException("The selected model does not contain "
    				+ "a set of " + weightsFormat + " weights.");
    	}
    	return ww;
    }
    
    /**
     * Return a list containing all the frameworks (engines) where the model has weights
     * @return list of supported Deep Learning frameworks
     */
    public List<String> getEnginesList(){
    	return this.enginesList;
    }

	/**
	 * Get the weights format selected to make inference.
	 * For models that contain several sets of weights
	 * from different frameworks in the
	 * same model folder
	 * 
	 * @return the selected weights engine
	 */
	public String getSelectedWeightsFormat() {
		selectedWeights = "pytorch_script";
		return selectedWeights;
	}
	
	/**
	 * GEt the training version of the selected weights
	 * @return the training version of the selected weights
	 * @throws IOException if the weights do not exist
	 */
	public String getSelectedVersion() throws IOException {
		//return getWeights(getSelectedWeightsFormat()).getTrainingVersion();
		return "1.7.1";
	}

	/**
	 * Sets the Deep Learning framework of the weights of the
	 * model selected. 
	 * For models that contain several sets of weights
	 * from different frameworks in the
	 * 
	 * @param selectedWeights the format (framework) of the weights 
	 */
	public void setSelectedWeightsFormat(String selectedWeights) {
		this.selectedWeights = selectedWeights;
	}
}
