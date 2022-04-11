/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.deeplearning;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.weights.ModelWeight;
import org.bioimageanalysis.icy.deepicy.ui.common.logger.Log;
import org.bioimageanalysis.icy.deeplearning.Model;
import org.bioimageanalysis.icy.deeplearning.exceptions.LoadModelException;
import org.bioimageanalysis.icy.deeplearning.utils.EngineInfo;
import org.bioimageanalysis.icy.deeplearning.versionmanager.version.AvailableDeepLearningVersions;

import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;

/**
 * Represents a deep learning model, that is created and loaded in memory using {@link #load(String, ModelDescriptor)}. From here, you can recover the loaded
 * {@link Model} instance to launch inferences.
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class DeepLearningModel implements AutoCloseable
{
	/**
	 * Name of the folder containing the Deep Learning frameworks
	 * available
	 */
	private static String ENGINES_PATH = new File("engines").getAbsolutePath();
	/**
	 * Model selected to make inference
	 */
    private Model model;
    /**
     * Data retrieved from the rdf.yaml defining the model
     */
    private ModelDescriptor descriptor;
    /**
     * String path to the folder where the rdf.yaml is located
     */
    private String basePath;
    /**
     * NAme of the model as defined in the rdf.yaml
     */
    private String name;
    /**
     * Deep Learning framework used for this model
     */
    private String engine;
    /**
     * VErsion of the framework used to train the model
     */
    private String trainingVersion;
    /**
     * VErsion of the framework that is going to be used to execute the model.
     * It depends on which version was previously loaded in the same session, on the 
     * available versions and on the training version
     */
    private String executionVersion;
    /**
     * Source of the model weights as defined in the rdf.yaml
     */
    private String modelSource;
    /**
     * Information needed to load a Deep LEarningn model with the Deep Learning framework
     */
    private EngineInfo engineInfo;
    
    /**
     * Create Icy Deep Learning model
     * 
     * @param descriptor
     * 	information retrieved from the yaml
     * @param basePath
     * 	String path to the folder where the rdf.yaml with all the metadata of the
     * 	model is stored
     * @throws Exception if there is an error loading the corresponding Deep Learning 
     * 	engine from the JAR files or if there is an error loading the model or if the engine
     * 	of the selected model is not among the supported ones
     */
    private DeepLearningModel(ModelDescriptor descriptor, String basePath) throws Exception {
    	setModelBasePath(basePath);
    	setModelDescriptor(descriptor);
    	setModel();
    }
    
    /**
     * Set the model descriptor and extract from it all the relevant information
     * contained in it regarding the weights
     * @param descriptor
     * 	infomration contained in the rdf.yaml
     * @throws IOException  if the weights selected are not found in the rdf.yaml info
     */
    private void setModelDescriptor(ModelDescriptor descriptor) throws IOException {
    	this.descriptor = descriptor;
    	setModelName();
    	setDlEngine();
    	setExecutionVersion();
    	setModelSource();
    }

	/**
     * Load a model stored at the given path, using the model files and tags described in the model descriptor.
     * 
     * @param modelBasePath
     *        Model base path (where the YAML file is located)
     * @param descriptor
     *        Descriptor of the model (Read from the YAML file)
     * @return The loaded model ready to be used.
	 * @throws Exception if there is an error loading the Deep Learning framework
	 * 	from the JARs or if there is an error loading the model or if the engine
     * 	of the selected model is not among the supported ones
     */
    public static DeepLearningModel define(String modelBasePath, ModelDescriptor descriptor) throws Exception
    {
        // Create the Icy model
        DeepLearningModel model = new DeepLearningModel(descriptor, modelBasePath);
        return model;
    }
    
    /**
     * Returns all the available Deep LEarning versions from different frameworks.
     * 
     * @return List of available versions
     */
    public static List<String> getAvailableDeepLearningVersions() {
    	File enginesDir = new File(ENGINES_PATH);
    	List<String> downloadedVersions = new ArrayList<String>();
    	if (!enginesDir.isDirectory()) {
    		// Create the directory for engines
    		enginesDir.mkdir();
    		System.out.println(Log.getCurrentTime() + ": '" + enginesDir.getName()
    												+ "' directory for Deep Learning engines created");
    		return downloadedVersions;
    	}
    	// GEt all the supported versions by the Deep Learning Manager
        List<String> availableVersions = AvailableDeepLearningVersions.getAvailableCompatiblePythonVersions();
        return availableVersions;
    }
	/**
	 * Sets the Deep Learning engine version knowing the Deep Learning
	 * engine selected. Version selection is done automatically and it
	 * depends on several criteria.
	 * The order of preference for a criteria from more to less is:
	 * the one that is already loaded if it another model of the same
	 * engine has been loaded; the version that the rdf.yaml specifies for
	 * the model; the immediately higher version downloaded to the specified
	 * in the yaml or finally, if only one has been downloaded, that one.
	 * @throws IOException if no weights are found for the wanted model
	 * 
	 */
	private void findExecutionVersion() throws IOException {
		String preLoadedEngineVersion = EngineInfo.getLoadedVersions(engine, trainingVersion);
		if (preLoadedEngineVersion != null) {
			this.trainingVersion = preLoadedEngineVersion;
			return;
		}
		// Get the available downloaded engine version that fits the best with the training one
		getMostCompatibleEngineVersion();
	}
	
	/**
	 * Return the most convenient engine version to load the model trained with
	 * the version specified in the yaml file. The most convenient is either the 
	 * actual training version, the closest higher version existing or in the case 
	 * only one version is downloaded, the only one downloaded.
	 * @param trainingVersion
	 * 	the version used to train the model
	 */
	private void getMostCompatibleEngineVersion() {
		List<String> downloadedVersions = AvailableDeepLearningVersions.getDownloadedCompatiblePythonVersionsForEngine(engine);
		this.executionVersion = getMostCompatibleEngineVersion(this.trainingVersion, downloadedVersions, this.engine);
	}

	/** TODO clean a little bit the code
	 * Return the most convenient engine version to load the model trained with
	 * the version specified in the yaml file. The most convenient is either the 
	 * actual training version, the closest higher version existing or in the case 
	 * only one version is downloaded, the only one downloaded.
	 * @param trainingVersion
	 * 	the version used to train the model
	 * @return the most convenient version
	 */
	public static String getMostCompatibleEngineVersion(String version, List<String> versionList, String engine) {
		int nPoints = getNumberOfPoints(Arrays.asList(new String[]{version}));
		nPoints = nPoints > getNumberOfPoints(versionList) ? nPoints : getNumberOfPoints(versionList);
		versionList = uniformVersionList(versionList, nPoints);
		version = uniformVersionList(Arrays.asList(new String[]{version}), nPoints).get(0);
		List<Integer> intVersionList = versionList.stream()
												.map(DeepLearningModel::convertVersionIntoInteger)
												.collect(Collectors.toList());
		// If there are no downloaded versions return null
		if (intVersionList.size() == 0)
			return null;
		int intVersion = convertVersionIntoIntegerOrGetFromList(version, intVersionList);
		// Substract the version of interest to the version list to find the closest higher version
		List<Integer> versionDists = intVersionList.stream()
												.map(v -> v = v - intVersion)
												.collect(Collectors.toList());
		// Find the closest version if the wanted version is not available
		int closestBiggerInd = indexOfBiggerClosestVersion(versionDists);
		if (closestBiggerInd != -1 ) {
			int possibleVersion = intVersionList.get(closestBiggerInd);
			// Make sure that for Tensorflow, there is no interference between Tf1 and Tf2
			if (engine.toLowerCase().contains(EngineInfo.getTfKey().toLowerCase()) && Math.floor(possibleVersion / 100) == Math.floor(intVersion / 100))
				return versionList.get(closestBiggerInd);
			else if (!engine.equals(EngineInfo.getTfKey()))
				return versionList.get(closestBiggerInd);
		}
		int closestSmallerInd = indexOfSmallerClosestVersion(versionDists);
		if (closestSmallerInd != -1 ) {
			int possibleVersion = intVersionList.get(closestSmallerInd);
			// Make sure that for Tensorflow, there is no interference between Tf1 and Tf2
			if (engine.toLowerCase().contains(EngineInfo.getTfKey().toLowerCase()) && Math.floor(possibleVersion / 100) == Math.floor(intVersion / 100))
				return versionList.get(closestSmallerInd);
			else if (!engine.equals(EngineInfo.getTfKey()))
				return versionList.get(closestSmallerInd);
		}
		return null;
	}
	
	/**
	 * This method checks if two different Strings represent the same version
	 * @param v1
	 * 	one version
	 * @param v2
	 * 	another version
	 * @return true if the versions are the same and false otherwise
	 */
	public static boolean areTheyTheSameVersion(String v1, String v2) {
		int nPoints = getNumberOfPoints(Arrays.asList(new String[]{v1, v2}));
		List<String> versionList = uniformVersionList(Arrays.asList(new String[]{v1, v2}), nPoints);
		return versionList.get(0).equals(versionList.get(1));
	}
	
	/**
	 * MEthod that makes uniform the number of points accross a version list by adding ".0"
	 * the needed times to the end of each version
	 * @param versionList
	 * 	the list with versions
	 * @param nPoints
	 * 	the target number of points per version
	 * @return a list of versions where each version has at least the wanted amount of points
	 */
	public static List<String> uniformVersionList(List<String> versionList, int nPoints){
		for (int i = 0; i < versionList.size(); i ++) {
			// Add a 0 if the version ends in ".", for example 1.5. -> 1.5.0
			if (versionList.get(i).endsWith("."))
				versionList.set(i, versionList.get(i) + "0");
			// Add ".0" to the version number until it has the required number of points
			while (countNumberOfOccurences(versionList.get(i), ".") < nPoints) {
				versionList.set(i, versionList.get(i) + ".0");
			}
		}
		return versionList;
	}
	
	/**
	 * 
	 * REturn the maximum number of points that any version in a list of versions has 
	 * @param versionList
	 * 	the list of versions
	 * @return the maximum number of points that any single version of the list has
	 */
	private static int getNumberOfPoints(List<String> versionList) {
		int points = 0;
		for (String vv : versionList) {
			int pp = countNumberOfOccurences(vv, ".");
			if (pp > points)
				points = pp;
		}
		return points;
	}
	
	/**
	 * Count number of occurences of a String in another String
	 * @param str
	 * 	the String where the occurences are counted
	 * @param occurence
	 * 	the String that we need to look for in the other String
	 * @return number of times that one String appears in the other
	 */
	public static int countNumberOfOccurences(String str, String occurence) {
		return str.length() - str.replace(occurence, "").length();
	}
	
	/**
	 * Retrieves the version integer from a String and in the case that the String does not
	 * contain an integer, get the highest version from the list
	 * @param version
	 * 	version of interest
	 * @param intVersionList
	 * 	list of available versions
	 * @return version of interest in int format
	 */
	private static int convertVersionIntoIntegerOrGetFromList(String version, List<Integer> intVersionList){
		int versionInt = convertVersionIntoInteger(version);
		if (versionInt == -1)
			versionInt = getHighestAvailable(intVersionList);
		return versionInt;
	}
	
	/**
	 * Returns the highest number of a list of versions
	 * @param versions
	 * 	the list of versions
	 * @return the highest version
	 */
	private static int getHighestAvailable(List<Integer> versions) {
		ArrayList<Integer> versionsAux = new ArrayList<Integer>(versions);
		Collections.sort(versionsAux);
		int highestVersion = versionsAux.get(versionsAux.size() - 1);
		return highestVersion;
	}
	
	/**
	 * Get the position of the absolute smallest number in the list that
	 * is bigger than 0
	 * @param list
	 * 	list of integers
	 * @return the position of the wanted number, -1 if it does not exist
	 */
	private static int indexOfBiggerClosestVersion(List<Integer> list){
		int ind = -1;
		int biggerClosestDist = 999;
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i) < 0)
				continue;
			if (list.get(i) < biggerClosestDist) {
				ind = i;
				biggerClosestDist = list.get(i);
			}
		}
		return ind;		
	}
	
	/**
	 * Get the position of the absolute smallest number in the list that
	 * is smaller than 0
	 * @param list
	 * 	list of integers
	 * @return the position of the wanted number, -1 if it does not exist
	 */
	private static int indexOfSmallerClosestVersion(List<Integer> list){
		int ind = -1;
		int smallerClosestDist = -999;
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i) > 0)
				continue;
			if (list.get(i) > smallerClosestDist) {
				ind = i;
				smallerClosestDist = list.get(i);
			}
		}
		return ind;		
	}
	
	/**
	 * Convert an String version identifier into an integer version identifier.
	 * The integer obtained always has 3 figures. For example 1, 1.0 and 1.0.0 are
	 * all converted to 100, 2.2 to 220 and 2.2.3 to 223
	 * @param version
	 * 	the version string
	 * @return the version written in integer format. If the version is not a number,
	 * 	-1 is returned
	 */
	public static int convertVersionIntoInteger(String version) {
		if (version == null || version.toLowerCase().contains("unknown"))
			return -1;
		String noPoints = version.replace(".", "");
		int intV;
		try {
			intV = Integer.parseInt(noPoints);
		} catch (NumberFormatException ex) {
			return -1;
		}
		if (intV < 10)
			intV *=10;
		if (intV < 100)
			intV *= 10;
		return intV;
	}

    
    /**
     * Sets the path to the model folder
     * @param basePath
     * 	path to the folder of the model
     */
    private void setModelBasePath(String basePath) {
    	this.basePath = basePath;
    }
    
    /**
     * Set the name of the model using the name defined in the rdf.yaml
     */
    private void setModelName() {
    	this.name = descriptor.getName();
    }
    
    /**
     * Sets the Deep Learning used by the selected weights
     */
    private void setDlEngine() {
        ModelWeight weights = descriptor.getWeights();
        this.engine = weights.getSelectedWeightsIdentifier();
    }
    
    /**
     * Sets the source of the model where the file is going to be found
     * as per the rdf.yaml
     */
    private void setModelSource() {
        ModelWeight weights = descriptor.getWeights();
        String modelSource = weights.getSelectedWeights().getSource();
        this.modelSource = new File(basePath, modelSource).getAbsolutePath();
    }
    
    /**
     * Creates and sets the EngineInfo object that is needed to load a Deep Learing model
     */
    private void setEngineInfo() {
    	EngineInfo.setStaticJarsDirectory(ENGINES_PATH);
    	this.engineInfo = EngineInfo.defineDLEngine(this.engine, this.executionVersion);
    }
    
    /**
     * Creates a Deep Learning model readable by the Deep Learning Framework
     * @throws Exception if there was any problem loading the Deep Learning framework to load the model
     */
    private void setModel() throws Exception {
    	setEngineInfo();
	    this.model = Model.createDeepLearningModel(basePath, modelSource, engineInfo);
    }

    
    /**
     * Sets the version of the Deep Learning engine used to train the model,
     * which is specified in the rdf.yaml
     * 
     * @throws IOException if the engine of the model is not found among
     *  the supported engines
     */
    private void setTrainingVersion() throws IOException {
    	ModelWeight weights = descriptor.getWeights();
    	this.trainingVersion = weights.getWeightsSelectedVersion();
    }
    
    /**
     * Sets the version that is going to be used to load the 
     * @throws IOException
     */
    private void setExecutionVersion() throws IOException {
    	setTrainingVersion();
    	findExecutionVersion();
    	
    }
    public String getModelSource() throws IOException
    {
        return this.modelSource;
    }
    
    public String getName() {
    	return name;
    }

    /**
     * @return The base path where the model descriptor is located .
     */
    public String getBasePath()
    {
        return basePath;
    }

    /**
     * @return The mode descriptor.
     */
    public ModelDescriptor getDescriptor()
    {
        return descriptor;
    }


    /**
     * @return The model created.
     */
    public Model  getModel()
    {
        return model;
    }
    
    /**
     * Load on memory the actual model from the corresponding framework.
     * 
     * @throws LoadModelException if there is an error with the native
     * 	libraries of the framework while loading the model
     */
    public void load() throws LoadModelException {
    	this.model.loadModel();
    }
    
    /**
     * Retrieve the Deep Learning framework (engine) of the model
     * @return the Deep Learning framework of the model
     */
    public String getModelEngine() {
        return this.engine;
    }
    
    /**
     * Return the version of the Deep Learning engine used to train the model,
     * which is specified in the rdf.yaml
     * 
     * @return the training version of the model
     */
    public String getModelTrainingVersion() {
        return this.trainingVersion;
    }

    /**
     * Get the model input names. NOTE that for Pytorch, these names are given by the 
     * creator of the model and cannot be retrieved from the model itself
     * @return The list of readable output names in the model descriptor.
     */
    public List<String> geIntputNameList()
    {
        return descriptor.getInputTensors().stream().map(ts -> ts.getName()).collect(Collectors.toList());
    }

    /**
     * Get the model output names. NOTE that for Pytorch, these names are given by the 
     * creator of the model and cannot be retrieved from the model itself
     * @return The list of readable output names in the model descriptor.
     */
    public List<String> getOutputNameList()
    {
        return descriptor.getOutputTensors().stream().map(ts -> ts.getName()).collect(Collectors.toList());
    }

    /**
     * Retrieves the input tensor shape of the tensor associated to the given readable output name.
     * NOTE that the shapes in Pytorch cannot be retrieved directly from the model itself
     * @param inputName
     *        Readable output name.
     * @return The tensor axis order description.
     */
    public String getInputTensorShape(String inputName)
    {
        TensorSpec tensorSpec =
                descriptor.getInputTensors().stream().filter(d -> d.getName().equals(inputName)).findFirst().get();
        return tensorSpec.getAxesOrder();
    }

    /**
     * Retrieves the output tensor shape of the tensor associated to the given readable output name.
     * NOTE that the shapes in Pytorch cannot be retrieved directly from the model itself
     * 
     * @param outputName
     *        Readable output name.
     * @return The tensor axis order description.
     */
    public String getOutputTensorShape(String outputName)
    {
        TensorSpec tensorSpec =
                descriptor.getOutputTensors().stream().filter(d -> d.getName().equals(outputName)).findFirst().get();
        return tensorSpec.getAxesOrder();
    }

    /**
     * Closes this model. This means closing the loaded {@link SavedModelBundle}.
     */
    @Override
    public void close()
    {
    	model.closeModel();
    	model = null;
    }
    
    // TODO fill method
    /**
     * Unload the Deep Learning engine loaded from the JAR files.
     */
    public void unloadEngine() {
    	
    }
}
