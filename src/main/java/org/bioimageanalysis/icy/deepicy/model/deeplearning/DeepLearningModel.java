/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.deeplearning;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.weights.ModelWeight;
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
	private static String ENGINES_PATH = new File(".", "engines").getAbsolutePath();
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
    	setModelDescriptor(descriptor);
    	setModelBasePath(basePath);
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
        this.engine = weights.getSelectedWeightsFormat();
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
    	this.trainingVersion = weights.getSelectedVersion();
    }
    
    /**
     * Sets the version that isgoing to be used to load the 
     * @throws IOException
     */
    private void setExecutionVersion() throws IOException {
    	setTrainingVersion();
    	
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
     * Returns all the available Deep LEarning versions from different frameworks.
     * 
     * @return List of available versions
     */
    public static List<String> getAvailableDeepLearningVersions() {
    	File enginesDir = new File(ENGINES_PATH);
    	List<String> downloadedVersions = new ArrayList<String>();
    	if (!enginesDir.isDirectory())
    		return downloadedVersions;
    	// GEt all the supported versions by the Deep Learning Manager
        AvailableDeepLearningVersions availableVersions = AvailableDeepLearningVersions.loadCompatibleOnly();
        for (String dir : enginesDir.list()) {
    		//if (availableVersions.checkVersionIsComplete(dir))
    			downloadedVersions.add(dir);
    	}
    	return downloadedVersions;
    }
    
	/**
	 * Sets the Deep Learning engine selected to run the model. With
	 * that information, it looks at the available versions of that
	 * Deep Learning engine and selects the most convenient one,
	 * in order of preference, from more preference to less preference:
	 * the one that is already loaded if it another model of the same
	 * engine has been loaded; the version that the rdf.yaml specifies for
	 * the model; the immediately higher version downloaded to the specified
	 * in the yaml or finally, if only one has been downloaded, that one.
	 * After finding the Deep Learning engine version, the {@link #engineInfo} 
	 * is created
	 * @param deepLearningEngine
	 * 	deep Learning engine selected
	 * @throws IOException if no weights are found for the wanted model
	 */
	public void setDeepLearningEngine(String deepLearningEngine) throws IOException {
		setDeepLearningEngineVersion();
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
	private void setDeepLearningEngineVersion() throws IOException {
		String trainingVersion = descriptor.getWeights().getSelectedVersion();
		String deepLearningEngine = descriptor.getWeights().getSelectedWeightsFormat();
		String preLoadedEngineVersion = EngineInfo.getLoadedVersions(deepLearningEngine, trainingVersion);
		if (preLoadedEngineVersion != null) {
			String deepLearningEngineVersion = preLoadedEngineVersion;
			return;
		}
		// Get the available downloaded engine version that fits the best with the training one
		String deepLearningEngineVersion = getMostConvenientEngineVersion(trainingVersion);
	}
	
	/**
	 * Return the most convenient engine version to load the model trained with
	 * the version specified in the yaml file. The most convenient is either the 
	 * actual training version, the closest higher version existing or in the case 
	 * only one version is downloaded, the only one downloaded.
	 * @param trainingVersion
	 * 	the version used to train the model
	 * @return the most convenient version
	 */
	private String getMostConvenientEngineVersion(String trainingVersion) {
		AvailableDeepLearningVersions downloadedVersions = AvailableDeepLearningVersions.loadCompatibleEngineOnly("");
		return trainingVersion;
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
