package org.bioimageanalysis.icy.deepicy.engines;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.bioimageio.description.weights.WeightFormat;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker.TwoParameterConsumer;
import io.bioimage.modelrunner.system.PlatformDetection;
import io.bioimage.modelrunner.utils.Log;
import io.bioimage.modelrunner.versionmanagement.AvailableEngines;
import io.bioimage.modelrunner.versionmanagement.DeepLearningVersion;
import io.bioimage.modelrunner.versionmanagement.InstalledEngines;
import io.bioimage.modelrunner.versionmanagement.VersionStringUtils;

/**
 * Class that manages the engines that need to be installed once DeepIcy is first installed
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class EnginesManager {
    /**
     * List of all the not supported Deep Learning frameworks by DeepIcy
     */
    private final static ArrayList<String> SUPPORTED = 
    		new ArrayList<String>(Arrays.asList(ModelWeight.getTorchscriptID(), ModelWeight.getTensorflowID(), 
    				ModelWeight.getOnnxID()));
    /**
     * Suffix added to indicate that the engine supports GPU
     */
    private static final String GPU_SUFFIX = " (supports gpu)";
    /**
     * Suffix added to the engine version when the engine version is not installed
     */
    private static final String MISSING_VERSION = " (please install)";
    /**
     * Suffix added to the engine version when the engine version is not installed
     */
    private static final String NOT_SUPPORTED = " (not supported)";
    /**
     * Suffix added to the engine version when another version of 
     * the same engine has already been loaded
     */
    private static final String ALREADY_LOADED = " (restart Icy)";
    
    
    /**
     * Return a map where the keys are engine version names plus a tag that indicates
     * whether that engine is found in the local repo and the value is the actual
     * engine version name
     * @return the map with the engines and information about whether it is downloaded or not
     */
    public static Map<String, String> createDeepIcyEnginesMap(ModelWeight weights) {
    	Map<String, Object> map = new HashMap<String, Object>();
    	for (WeightFormat ww : weights.gettAllSupportedWeightObjects()) {
    		if (!SUPPORTED.contains(ww.getFramework()))
    			continue;
    		String engineStr = AvailableEngines.bioimageioToModelRunnerKeysMap()
    				.get(ww.getFramework()) + " " +  ww.getJavaTrainingVersion();
    		if (supportsGPU(ww)) engineStr += GPU_SUFFIX;
    		
    	}
		// Find the suffixes for each of the needed engines
    	Map<String, String> suffixes = weightsDic.keySet().stream()
    			.collect(Collectors.toMap(i -> i + findLocalEngine(i, weightsDic.get(i).getTrainingVersion()), 
    					i -> i));
    	return suffixes;
    }
    
    /**
     * Whether the engine that is needed to run the model supports GPU or not
     * @param ww
     * 	one of the supported weight formats by the model
     * @return whether there is an engine installed for the current format that supports GPU or not
     */
    private static boolean supportsGPU(WeightFormat ww){
    	String compatibleV = InstalledEngines.getMostCompatibleVersionForFramework(
    			ww.getFramework(), ww.getTrainingVersion(), new File("engines").getAbsolutePath()
    			);
    	if (compatibleV == null) return false;
    	boolean isGPU = InstalledEngines.checkEngineWithArgsInstalled(ww.getFramework(), 
								    			compatibleV, 
								    			true, 
								    			true, 
								    			PlatformDetection.isUsingRosseta(), 
								    			PlatformDetection.getJavaVersion(), 
								    			new File("engines").getAbsolutePath()).size() != 0;
    	return isGPU;
    }
    
    /**
     * REturn a String depending on if the engine is found in the local repo or not.
     * Returns an empty String "" if the engine is found, " (another version available)"
     * if the engine is found but using another version and " (missing)" if no version of
     * the engine is found
     * @param version
     * 	the name of the version of the DL engine
     * @param trainingVersion
     * 	the training version number of the corresponding engine
     * @return the corresponding String depending on the presence of the engine or not
     */
    private String findLocalEngine(WeightFormat ww) {
    	String engine = weightsDic.get(version).getFramework();
    	if (engine.startsWith(ModelWeight.getBioengineID())) return "";
    	List<String> downloadedVersions = new ArrayList<String>();
    	ww.getClosestSupportedPythonVersion()
		try {
			InstalledEngines installed = InstalledEngines.buildEnginesFinder();
	    	downloadedVersions = installed.getDownloadedPythonVersionsForFramework(engine);
		} catch (IOException e) {
		}
		String executionVersion = VersionStringUtils.getMostCompatibleEngineVersion(trainingVersion, downloadedVersions, engine);
		if (executionVersion == null)
			return missingVersion;
		// TODO consider if the version needs to be exactly the same or is it enough to share version and subversion (1.15.1 ~= 1.15.3)
		// TODO else if (!VersionManagement.areTheyTheSameVersion(executionVersion, trainingVersion)) 
		else if (!VersionStringUtils.areTheyTheSameVersionUntilPoint(executionVersion, trainingVersion, 2)) 
			return missingVersion;
		else if (loadedWeights.get(engine) != null && 
			!VersionStringUtils.areTheyTheSameVersionUntilPoint(loadedWeights.get(engine).getTrainingVersion(), trainingVersion, 2))
			return alreadyLoaded;
		else
			return "";
    }
	
	/**
	 * REturn the tag used to identify Deep Learning engines that are not present
	 * in the local engines repo
	 * @return missing tag used to identify non installed engines
	 */
	public static String getMissingEngineTag() {
		return MISSING_VERSION;
	}
	
	/**
	 * REturn the tag used to identify Deep Learning engines that are not supported by DeepIcy
	 * @return tag used to identify which are the engines not supported by the library
	 */
	public static String getNotSupportedEngineTag() {
		return NOT_SUPPORTED;
	}
	
	/**
	 * REturn the tag used to identify Deep Learning engines where another
	 * version oof the engine has been loaded
	 * @return whether the DL framework has already been loaded or not
	 */
	public static String getAlreadyLoadedEngineTag() {
		return ALREADY_LOADED;
	}
	
	/**
	 * REturn the tag used to identify Deep Learning engines that support GPU
	 * @return te suffix used to identify if a engine uses GPU or not
	 */
	public static String getGPUSuffix() {
		return GPU_SUFFIX;
	}
}
