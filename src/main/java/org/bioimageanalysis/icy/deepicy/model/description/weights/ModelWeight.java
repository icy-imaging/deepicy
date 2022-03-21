package org.bioimageanalysis.icy.deepicy.model.description.weights;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.DeepLearningModel;
import org.bioimageanalysis.icy.deeplearning.versionmanager.version.AvailableDeepLearningVersions;

/**
 * The model weights information for the current model.
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
 */
public class ModelWeight
{
	/**
	 * String representing the selected weight by the user in the DeepIcy GUI
	 */
    private String selectedEngine;
	/**
	 * String representing the selected weight version by the user in the DeepIcy GUI
	 */
    private String selectedVersion;
	/**
	 * Object containing the information about the weights selected
	 */
    private WeightFormatInterface selectedWeights;
	/**
	 * Map with all the engines defined in the rdf.yaml
	 */
    private HashMap<String, WeightFormatInterface> weightsDic; 
    private static String kerasIdentifier = "keras_hdf5";
    private static String onnxIdentifier = "onnx";
    private static String torchIdentifier = "pytorch_state_dict";
    private static String tfIdentifier = "tensorflow_saved_model_bundle";
    private static String tfJsIdentifier = "tensorflow_js";
    private static String torchscriptIdentifier = "torchscript";
    /**
     * Sufffix added to the engine version when another version is available
     */
    private static String otherVersionAvailable = " (another version avaible)";
    private static String missingVersion= " (missing engine)";
    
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
        model.weightsDic = new HashMap<String, WeightFormatInterface>();
        for (String ww : weightsFormats) {
        	Map<String, Object> weights = (Map<String, Object>) yamlFieldElements.get(ww);
	        if (ww.contentEquals(kerasIdentifier)) {
	        	KerasWeights weightsObject = new KerasWeights(weights);
	        	model.weightsDic.put(model.kerasEngineName(weightsObject), weightsObject);
	    	} else if (ww.contentEquals(onnxIdentifier)) {
	    		OnnxWeights weightsObject = new OnnxWeights(weights);
	    		model.weightsDic.put(model.onnxEngineName(weightsObject), weightsObject);
	    	} else if (ww.contentEquals(torchIdentifier)) {
	    		PytorchWeights weightsObject = new PytorchWeights(weights);
	    		model.weightsDic.put(model.torchEngineName(weightsObject), weightsObject);
	    	} else if (ww.contentEquals(tfIdentifier)) {
	    		TfWeights weightsObject = new TfWeights(weights);
	    		model.weightsDic.put(model.tfEngineName(weightsObject), weightsObject);
	    	} else if (ww.contentEquals(tfJsIdentifier)) {
	    		TfJsWeights weightsObject = new TfJsWeights(weights);
	    		model.weightsDic.put(model.tfJsEngineName(weightsObject), weightsObject);
	    	} else if (ww.contentEquals(torchscriptIdentifier)) {
	    		TorchscriptWeights weightsObject = new TorchscriptWeights(weights);
	    		model.weightsDic.put(model.torchscriptEngineName(weightsObject), weightsObject);
	    	}
        }
        return model;
    }

	/**
     * Return the corresponding weight format
     * @return the corresponding weight format.
     * @throws Exception if the set of wanted weights is not present
     */
    public WeightFormatInterface getWeightsByIdentifier(String weightsFormat) throws IOException
    {
    	WeightFormatInterface ww = weightsDic.get(weightsFormat);
    	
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
    	return this.weightsDic.keySet().stream().collect(Collectors.toList());
    }
    
    /**
     * Return a map where the keys are engine version names plus a tag that indicates
     * whether that engine is found in the local repo and the value is the actual
     * engine version name
     * @return the map with the engines and infomration about whether it is downloaded or not
     */
    public Map<String, String> getDownloadedEnginesMap(){
    	Map<String, String> trainingVersions = weightsDic.keySet().stream()
    			.collect(Collectors.toMap(i -> weightsDic.get(i).getWeightsFormat(), 
    									i -> { String vv = weightsDic.get(i).getTrainingVersion();
    										   if (vv == null)
    											   vv = "";
    										   return vv;
    									}));
		// Find the suffixes for each of the needed engines
    	Map<String, String> suffixes = trainingVersions.keySet().stream()
	    	.collect(Collectors.toMap(i -> i + findLocalEngine(i, trainingVersions), i -> i));
    	return suffixes;
    }
    
    /**
     * REturn a String depending on if the engine is found in the local repo or not.
     * Returns an empy String "" if the engine is found, " (another version available)"
     * if the engine is found but using another version and " (missing)" if no version of
     * the engine is found
     * @param version
     * 	the name of the version of the DL enigne
     * @param trainingVersions
     * 	a map with all the engines of a model as key and training version as value
     * @return the corresponding String depending on the presence of the engine or not
     */
    private static String findLocalEngine(String version, Map<String, String> trainingVersions) {
    	List<String> downloadedVersions = AvailableDeepLearningVersions.getDownloadedCompatiblePythonVersionsForEngine(version);
		String executionVersion = DeepLearningModel.getMostCompatibleEngineVersion(trainingVersions.get(version), downloadedVersions, version);
		if (executionVersion == null)
			return missingVersion;
		else if (!executionVersion.equals(version)) 
			return otherVersionAvailable;
		else
			return "";
    }

	/**
	 * Get the weights format selected to make inference.
	 * For models that contain several sets of weights
	 * from different frameworks in the
	 * same model folder
	 * 
	 * @return the selected weights engine
	 */
	public String getSelectedWeightsIdentifier() {
		return selectedEngine;
	}
	
	/**
	 * GEt the training version of the selected weights
	 * @return the training version of the selected weights
	 * @throws IOException if the weights do not exist
	 */
	public String getWeightsSelectedVersion() throws IOException {
		return selectedVersion;
	}
	
	/**
	 * Return the object containing the information about the selected weights
	 * @return the yaml information about the selected weights
	 */
	public WeightFormatInterface getSelectedWeights() {
		return this.selectedWeights;
	}

	/**
	 * Sets the Deep Learning framework of the weights of the
	 * model selected. 
	 * For models that contain several sets of weights
	 * from different frameworks in the
	 * 
	 * @param selectedWeights the format (framework) of the weights 
	 * @throws IOException if the weights are not found in the avaiable ones
	 */
	public void setSelectedWeightsFormat(String selectedWeights) throws IOException {
		if (selectedWeights.startsWith(kerasIdentifier)) {
			this.selectedEngine = kerasIdentifier;
		} else if (selectedWeights.startsWith(onnxIdentifier)) {
			this.selectedEngine = onnxIdentifier;
		} else if (selectedWeights.startsWith(torchIdentifier)) {
			this.selectedEngine = torchIdentifier;
		} else if (selectedWeights.startsWith(tfIdentifier)) {
			this.selectedEngine = tfIdentifier;
		} else if (selectedWeights.startsWith(tfJsIdentifier)) {
			this.selectedEngine = tfJsIdentifier;
		} else if (selectedWeights.startsWith(torchscriptIdentifier)) {
			this.selectedEngine = torchscriptIdentifier;
		} else {
			throw new IllegalArgumentException("Unsupported Deep Learning framework in DeepIcy.");
		}
		setSelectedVersion(selectedWeights);
		setSelectedWeights(selectedWeights);
	}
	
	/**
	 * Sets the Deep Learning engine version selected by the user
	 * @param selectedWeights
	 * 	the selected weights format and version by the user in the GUI
	 */
	private void setSelectedVersion(String selectedWeights) {
		String preffix = this.selectedEngine + "_v";
		this.selectedVersion = selectedWeights.substring(preffix.length());
		
	}
	
	/**
	 * Set the pair of weights selected by the user by saving the object that contains the info
	 * about them
	 * @param selectedWeights
	 * 	the string selected by the user as weights
	 * @throws IOException if the weights are not found in the avaiable ones
	 */
	private void setSelectedWeights(String selectedWeights) throws IOException {
		this.selectedWeights = getWeightsByIdentifier(selectedWeights);
	}

    /**
     * Create the name of a pair of torchscript names. The name contains the name of the weights and
     * version number. If no version is provided, "Unknown" is used as version identifier
     * @param ww
     * 	weights object
     * @return the complete weights name
     */
    private String torchscriptEngineName(TorchscriptWeights ww) {
    	String name = torchscriptIdentifier + "_v";
    	String suffix = ww.getTrainingVersion();
    	if (suffix == null) {
    		boolean exist = true;
    		suffix = "Unknown";
    		int c = 0;
    		while (exist) {
    			if (!this.weightsDic.keySet().contains(name + suffix + c)) {
    				suffix = suffix + c;
    				exist = false;
    			}
    			c ++;
    		}
    	}
		return name + suffix;
	}

    /**
     * Create the name of a pair of torchscript names. The name contains the name of the weights and
     * version number. If no version is provided, "Unknown" is used as version identifier
     * @param ww
     * 	weights object
     * @return the complete weights name
     */
	private String tfJsEngineName(TfJsWeights ww) {
    	String name = tfJsIdentifier + "_v";
    	String suffix = ww.getTrainingVersion();
    	if (suffix == null) {
    		boolean exist = true;
    		suffix = "Unknown";
    		int c = 0;
    		while (exist) {
    			if (!this.weightsDic.keySet().contains(name + suffix + c)) {
    				suffix = suffix + c;
    				exist = false;
    			}
    			c ++;
    		}
    	}
		return name + suffix;
	}

    /**
     * Create the name of a pair of torchscript names. The name contains the name of the weights and
     * version number. If no version is provided, "Unknown" is used as version identifier
     * @param ww
     * 	weights object
     * @return the complete weights name
     */
	private String onnxEngineName(OnnxWeights ww) {
    	String name = onnxIdentifier + "_v";
    	String suffix = ww.getTrainingVersion();
    	if (suffix == null) {
    		boolean exist = true;
    		suffix = "Unknown";
    		int c = 0;
    		while (exist) {
    			if (!this.weightsDic.keySet().contains(name + suffix + c)) {
    				suffix = suffix + c;
    				exist = false;
    			}
    			c ++;
    		}
    	}
		return name + suffix;
	}

    /**
     * Create the name of a pair of torchscript names. The name contains the name of the weights and
     * version number. If no version is provided, "Unknown" is used as version identifier
     * @param ww
     * 	weights object
     * @return the complete weights name
     */
	private String tfEngineName(TfWeights ww) {
    	String name = tfIdentifier + "_v";
    	String suffix = ww.getTrainingVersion();
    	if (suffix == null) {
    		boolean exist = true;
    		suffix = "Unknown";
    		int c = 0;
    		while (exist) {
    			if (!weightsDic.keySet().contains(name + suffix + c)) {
    				suffix = suffix + c;
    				exist = false;
    			}
    			c ++;
    		}
    	}
		return name + suffix;
	}

    /**
     * Create the name of a pair of torchscript names. The name contains the name of the weights and
     * version number. If no version is provided, "Unknown" is used as version identifier
     * @param ww
     * 	weights object
     * @return the complete weights name
     */
	private String torchEngineName(PytorchWeights ww) {
    	String name = torchIdentifier + "_v";
    	String suffix = ww.getTrainingVersion();
    	if (suffix == null) {
    		boolean exist = true;
    		suffix = "Unknown";
    		int c = 0;
    		while (exist) {
    			if (!weightsDic.keySet().contains(name + suffix + c)) {
    				suffix = suffix + c;
    				exist = false;
    			}
    			c ++;
    		}
    	}
		return name + suffix;
	}

    /**
     * Create the name of a pair of torchscript names. The name contains the name of the weights and
     * version number. If no version is provided, "Unknown" is used as version identifier
     * @param ww
     * 	weights object
     * @return the complete weights name
     */
	private String kerasEngineName(KerasWeights ww) {
    	String name = kerasIdentifier + "_v";
    	String suffix = ww.getTrainingVersion();
    	if (suffix == null) {
    		boolean exist = true;
    		suffix = "Unknown";
    		int c = 0;
    		while (exist) {
    			if (!weightsDic.keySet().contains(name + suffix + c)) {
    				suffix = suffix + c;
    				exist = false;
    			}
    			c ++;
    		}
    	}
		return name + suffix;
	}
	
	/**
	 * REturn the tag used to identify Deep Learning engines that are not present
	 * in the local engines repo
	 * @return 
	 */
	public static String getMissingEngineTag() {
		return missingVersion;
	}
}
