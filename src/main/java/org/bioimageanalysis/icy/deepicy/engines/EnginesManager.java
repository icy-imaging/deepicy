package org.bioimageanalysis.icy.deepicy.engines;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.bioimageio.description.weights.WeightFormat;
import io.bioimage.modelrunner.engine.EngineInfo;
import io.bioimage.modelrunner.system.PlatformDetection;
import io.bioimage.modelrunner.versionmanagement.AvailableEngines;
import io.bioimage.modelrunner.versionmanagement.InstalledEngines;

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
    public static List<String> createDeepIcyEnginesList(ModelWeight weights) {
    	List<String> list = new ArrayList<String>();
    	for (WeightFormat ww : weights.gettAllSupportedWeightObjects()) {
    		if (!SUPPORTED.contains(ww.getFramework()))
    			continue;
    		String engineStr = AvailableEngines.bioimageioToModelRunnerKeysMap()
    				.get(ww.getFramework()) + " " +  ww.getTrainingVersion();
    		if (engineStr.equals(EngineInfo.getTensorflowKey()) 
    				&& PlatformDetection.isMacOS() 
    				&& PlatformDetection.isUsingRosseta()) {
    			engineStr += NOT_SUPPORTED;
    		} else if (engineStr.equals(EngineInfo.getTensorflowKey()) 
    				&& PlatformDetection.isMacOS() 
    				&& PlatformDetection.getArch().equals(PlatformDetection.ARCH_ARM64) 
    				&& !PlatformDetection.isUsingRosseta()
    				&& ww.getTrainingVersion().startsWith("1") ) {
    			engineStr += NOT_SUPPORTED;
    		} else if (supportsGPU(ww)) {
    			engineStr += GPU_SUFFIX;
    		}
    		list.add(engineStr);
    	}
    	return list;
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
    	ww.supportGPU(isGPU);
    	return isGPU;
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
