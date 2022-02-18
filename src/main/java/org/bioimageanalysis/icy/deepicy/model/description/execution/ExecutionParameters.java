package org.bioimageanalysis.icy.deepicy.model.description.execution;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.HashMap;

import org.bioimageanalysis.icy.deepicy.model.description.ShapeSpec;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.model.description.weights.ModelWeight;
import org.bioimageanalysis.icy.deeplearning.utils.EngineInfo;
import org.bioimageanalysis.icy.deeplearning.versionmanager.version.AvailableDeepLearningVersions;

/**
 * Class that stores all the parameters that can be tuned by the user in
 * the DeepIcy GUI. The parameters are:
 *  -Deep Learning engine used
 *  -Tile size selected
 *  -Post-processing selected (pre-processing is compulsory)
 *  
 * @author Carlos Javier Garcia Lopez de Haro
 *
 */
public class ExecutionParameters {
	/**
	 * Directory where the folders corresponding to the Java Deep Learning engines
	 * are stored
	 */
	private static String MODELS_DIRECTORY = Paths.get(".", "models").toAbsolutePath().toString();
	/**
	 * Object containing the needed to load a Deep Learning framework in Java
	 */
	private EngineInfo engineInfo;
	/**
	 * HashMap containing info about each tensor associated by name
	 */
	private HashMap<String, TensorSpec> tensorSpecDic;
	/**
	 * Deep Learning framework (engine) selected to run the model. It can be
	 * TEnsorflow, Pytorch, Onnx, ... or a server
	 */
	private String deepLearningEngine;
	/**
	 * Version of the Deep Learning engine used to run the model
	 */
	private String deepLearningEngineVersion;
	/**
	 * Information about the weight supported by the model selected
	 */
	private ModelWeight weights;
	
	/**
	 * Constructor containing the info about the weights needed to 
	 * find which engine version is going to be needed
	 * @param weights
	 * 	information about the weight supported and with which 
	 * 	version were they trained
	 */
	private ExecutionParameters(ModelWeight weights) {
		this.weights = weights;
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
		this.deepLearningEngine = deepLearningEngine;
		setDeepLearningEngineVersion();
		createEngineInfo();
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
		String trainingVersion = weights.getSelectedVersion();
		String preLoadedEngineVersion = EngineInfo.getLoadedVersions(deepLearningEngine, trainingVersion);
		if (preLoadedEngineVersion != null) {
			this.deepLearningEngineVersion = preLoadedEngineVersion;
			return;
		}
		// Get the available downloaded engine version that fits the best with the training one
		this.deepLearningEngineVersion = getMostConvenientEngineVersion(trainingVersion);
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
		AvailableDeepLearningVersions downloadedVersions = AvailableDeepLearningVersions.loadCompatibleEngineOnly(this.deepLearningEngine);
		return trainingVersion;
	}
	
	/**
	 * Creates the {@link EngineInfo} object that contains the needed 
	 * info to load a model
	 */
	private void createEngineInfo() {
		this.engineInfo = EngineInfo.defineDLEngine(this.deepLearningEngine, this.deepLearningEngineVersion, this.MODELS_DIRECTORY);
	}
	
	/**
	 * Set all the information to be used by the tensor associated to its name
	 * @param tensor
	 * 	tensor of interest
	 */
	public void setAxesSize(TensorSpec tensor) {
		tensorSpecDic.put(tensor.getName(), tensor);		
	}
}
