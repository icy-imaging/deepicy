/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.deeplearning;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.model.Model;
import io.bioimage.modelrunner.utils.Constants;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.engine.EngineInfo;
import io.bioimage.modelrunner.versionmanagement.InstalledEngines;
import icy.util.ZipUtil;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;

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
     * EMpty constructor to create a Deep LEarning model usable by Icy
     */
    private DeepLearningModel() {
    }
    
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
     * Load a model defined at the given path remotely using a server where the 
     * Bioengine is hosted.
     * 
     * @param modelBasePath
     *        Model base path (where the YAML file is located)
     * @param server
     *        server where the Bioengine is hosted
     * @return The loaded model ready to be used.
	 * @throws Exception if there is an error loading the Deep Learning framework
	 * 	from the JARs or if there is an error loading the model or if the engine
     * 	of the selected model is not among the supported ones
     */
    public static DeepLearningModel defineBioengine(String modelBasePath, String server) throws Exception
    {
        // Create the Icy model
    	ModelDescriptor descriptor = 
    		ModelDescriptor.readFromLocalFile(modelBasePath + File.separator + Constants.RDF_FNAME);
        DeepLearningModel model = new DeepLearningModel();
        model.engine = ModelWeight.getBioengineID();
        model.basePath = modelBasePath;
        model.descriptor = descriptor;
        model.name = descriptor.getName();
        Model mm = Model.createBioimageioModelForBioengine(modelBasePath, server);
        model.model = mm;
        model.engineInfo = mm.getEngineInfo();
        return model;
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
        String modelSource = weights.getSelectedWeights().getSourceFileName();
        this.modelSource = new File(basePath, modelSource).getAbsolutePath();
    }
    
    /**
     * Creates and sets the EngineInfo object that is needed to load a Deep Learing model
     */
    private void setEngineInfo() {
    	EngineInfo.setStaticJarsDirectory(ENGINES_PATH);
    	boolean gpu = descriptor.getWeights().getSelectedWeights().isSupportGPU();
    	this.engineInfo = EngineInfo.defineDLEngine(this.engine, this.executionVersion, gpu);
    }
    
    /**
     * Creates a Deep Learning model readable by the Deep Learning Framework
     * @throws Exception if there was any problem loading the Deep Learning framework to load the model
     */
    private void setModel() throws Exception {
    	setEngineInfo();
	    this.model = Model.createDeepLearningModel(basePath, modelSource, engineInfo, getClass().getClassLoader());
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
	 * @throws IOException if engines directory is not found
	 */
	private void getMostCompatibleEngineVersion() throws IOException {
		executionVersion = InstalledEngines.buildEnginesFinder().getMostCompatibleVersionForFramework(engine, trainingVersion);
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
     * REturns the path to the directory where local engines are stored
     * @return the path to the directory where local engines are stored
     */
    public static String getEnginesPath() {
    	return ENGINES_PATH;
    }
    
    /**
     * Load on memory the actual model from the corresponding framework.
     * 
     * @throws LoadModelException if there is an error with the native
     * 	libraries of the framework while loading the model
     * @throws IOException if the weights cannot be unzipped for tf models
     */
    public void load() throws LoadModelException, IOException {
    	if (engine.toLowerCase().equals(EngineInfo.getBioimageioTfKey().toLowerCase()) 
    			&& !(new File(basePath, "saved_model.pb").exists()) 
    			&& !(new File(basePath, "saved_model.pbtx").exists())
    			&& new File(modelSource).exists()) {
            if (!ZipUtil.extract(modelSource, basePath))
                throw new IOException("Could not unzip weights zip file: " + modelSource);
            if (!(new File(basePath, "saved_model.pb").exists()) 
    			&& !(new File(basePath, "saved_model.pbtx").exists())
    			|| !(new File(basePath, "variables").exists())) {
                throw new IOException("The zipped Tensorflow weights :" + modelSource
                		+ " do not contain the needed files to run a Tensorflow model.");
    			}
    	}
    	this.model.loadModel();
    	//this.descriptor.getWeights().setWeightsAsLoaded();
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

    /**
     * 
     * @return true if the DL engine where the model is going to be loaded can run on
     * the GPU or not
     */
	public boolean isGPU() {
		return this.engineInfo.isGPU();
	}
}
