
package org.bioimageanalysis.icy.deepicy.tools;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bioimageanalysis.icy.deepicy.model.description.weights.ModelWeight;

/**
 * Class containing the tools needed to know if there is a GPU and CUDA available or not
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */

public class GPUInfo {
	
	private static Map<String, Map<String, List<String>>> compatibilities;
	static {
		compatibilities = new HashMap <String, Map<String, List<String>>>();
		Map<String, List<String>> ptCompatibilities = new HashMap <String, List<String>>();
		Map<String, List<String>> tfCompatibilities = new HashMap <String, List<String>>();
		ptCompatibilities.put("1.4.0", Arrays.asList(new String[]{"9.2", "10.1"}));
		ptCompatibilities.put("1.5.0", Arrays.asList(new String[]{"9.2", "10.1", "10.2"}));
		ptCompatibilities.put("1.6.0", Arrays.asList(new String[]{"10.1", "10.2"}));
		ptCompatibilities.put("1.7.0", Arrays.asList(new String[]{"10.1", "10.2", "11.0"}));
		ptCompatibilities.put("1.7.1", Arrays.asList(new String[]{"10.1", "10.2", "11.0"}));
		ptCompatibilities.put("1.8.1", Arrays.asList(new String[]{"10.2", "11.1"}));
		ptCompatibilities.put("1.9.0", Arrays.asList(new String[]{"10.2", "11.1"}));
		ptCompatibilities.put("1.9.1", Arrays.asList(new String[]{"10.2", "11.1"}));
		ptCompatibilities.put("1.10.0", Arrays.asList(new String[]{"10.2", "11.3"}));
		tfCompatibilities.put("1.12.0", Arrays.asList(new String[]{"9.0"}));
		tfCompatibilities.put("1.13.0", Arrays.asList(new String[]{"10.0"}));
		tfCompatibilities.put("1.13.1", Arrays.asList(new String[]{"10.0"}));
		tfCompatibilities.put("1.14.0", Arrays.asList(new String[]{"10.0"}));
		tfCompatibilities.put("1.15.0", Arrays.asList(new String[]{"10.0"}));
		tfCompatibilities.put("2.0.0", Arrays.asList(new String[]{"10.0"}));
		tfCompatibilities.put("2.1.0", Arrays.asList(new String[]{"10.1"}));
		tfCompatibilities.put("2.2.0", Arrays.asList(new String[]{"10.1"}));
		tfCompatibilities.put("2.3.0", Arrays.asList(new String[]{"10.1"}));
		tfCompatibilities.put("2.3.1", Arrays.asList(new String[]{"10.1"}));
		tfCompatibilities.put("2.4.0", Arrays.asList(new String[]{"11.0"}));
		tfCompatibilities.put("2.4.1", Arrays.asList(new String[]{"11.0"}));
		tfCompatibilities.put("2.5.0", Arrays.asList(new String[]{"11.2"}));
		tfCompatibilities.put("2.6.0", Arrays.asList(new String[]{"11.2"}));
		tfCompatibilities.put("2.7.0", Arrays.asList(new String[]{"11.2"}));
		tfCompatibilities.put("2.7.1", Arrays.asList(new String[]{"11.2"}));
		tfCompatibilities.put("2.8.0", Arrays.asList(new String[]{"11.2"}));
		compatibilities.put("tensorflow", tfCompatibilities);
		compatibilities.put("pytorch", ptCompatibilities);
	}
	
	/**
	 * REsult of executing nvidia-smi (the terminal command to get info from the GPU)
	 * before loading a model on the GPU
	 */
	private ArrayList<String> preLoadingSmi;
	/**
	 * Whether Tensorflow 1 has been already tried to load on the GPU
	 */
	private boolean triedTf1 = false;
	/**
	 * Whether Tensorflow 1 is using the GPU or not
	 */
	private boolean tf1GPU = false;
	/**
	 * Whether Tensorflow 2 has been already tried to load on the GPU
	 */
	private boolean triedTf2 = false;
	/**
	 * Whether Tensorflow 2 is using the GPU or not
	 */
	private boolean tf2GPU = false;
	/**
	 * All the installed CUDA versions in the computer
	 */
	private List<String> installedCUDAs;
	private String engine;
	private String version;
	
	/**
	 * Constructor to handle the CUDA/GPU usage
	 */
	private GPUInfo() {
	}
	
	/**
	 * Build the connection to the GPUInfo
	 * @return the GPUInfo object
	 */
	public static GPUInfo build() {
		return new GPUInfo();
	}
	
	/**
	 * Set the Deep LEarning framework and version that are going to be evaluated
	 * @param engine
	 * 	DL framework
	 * @param version
	 * 	version of the DL framework
	 */
	public void manageGPU(String dlEngine, String dlVersion) {
		engine = dlEngine;
		version = dlVersion;	
		preLoadingSmi= runNvidiaSmi();
	}
	
	/**
	 * Returns whether the model has been loaded on the GPU or not
	 * @return whether the model has been loaded on the GPU or not
	 */
	public boolean isUsingGPU() {
		if (ModelWeight.getTorchscriptID().toLowerCase().equals(engine.toLowerCase()))
			return isDJLUsingGPU();
		else if (ModelWeight.getTensorflowID().toLowerCase().equals(engine.toLowerCase()) && version.startsWith("1") && triedTf1)
			return tf1GPU;
		else if (ModelWeight.getTensorflowID().toLowerCase().equals(engine.toLowerCase()) && version.startsWith("1"))
			return isTfUsingGPU();
		else if (ModelWeight.getTensorflowID().toLowerCase().equals(engine.toLowerCase()) && version.startsWith("2") && triedTf2)
			return tf2GPU;
		else if (ModelWeight.getTensorflowID().toLowerCase().equals(engine.toLowerCase()) && version.startsWith("2"))
			return isTfUsingGPU();
		return false;
	}
	
	/**
	 * Whether the Deep JAva Library is using the GPU or not
	 * @return true if DJL is using GPU or not
	 */
	public static boolean isDJLUsingGPU() {
		try {
			Class<?> libUtilsClass = Thread.currentThread().getContextClassLoader().loadClass("ai.djl.pytorch.jni.LibUtils");
			Method method = libUtilsClass.getMethod("getLibName");
			String result = (String) method.invoke(null);
			if (result.contains("gpu"))
				return true;
		} catch (Exception ex) {
		}
		return false;
	}
	
	/**
	 * Whether Tensorflow is using the GPU or not
	 * @return true if Tensorflow is using GPU or not
	 */
	public boolean isTfUsingGPU() {
		if (!checkTfCUDACompatibility())
			return false;		
		return isUsingGPUSMI(preLoadingSmi, runNvidiaSmi());
	}
	
	/**
	 * Check if any of the installed CUDAs is compatible with the engine and version
	 * of the wanted Deep Learning framework to be able to run on GPU
	 * @return true if the combination of DL framework and CUDA version allows running on GPU
	 */
	public boolean checkTfCUDACompatibility() {
		List<String> compatibleCUDAs = getListOfCompatibleCUDA(engine, version);
		long matches = this.getInstalledCUDA().stream().filter(i -> compatibleCUDAs.contains(i)).count();
		return (matches > 0);
	}
	
	/*
	 * Compare nvidia-smi outputs before and after loading the model
	 * to check if the model has been loaded into the GPU
	 */
	public static boolean isUsingGPUSMI(ArrayList<String> firstSmi, ArrayList<String> secondSmi) {
		if (firstSmi == null || secondSmi == null)
			return false;
		Object[] firstSmiArr = firstSmi.toArray();
		// If they are not the same, look for information that is not on the first smi
		// and where the process name contains "java"
		for (String info : secondSmi) {
			if (!Arrays.toString(firstSmiArr).contains(info)) 
				return true;
		}
		return false;
	}
	
	/*
	 * Run commands in the terminal and retrieve the output in the terminal
	 * GPUs cannot run on ios operating systems
	 */
	public static ArrayList<String> runNvidiaSmi() {
		String os = System.getProperty("os.name").toLowerCase();
		if (os.contains("win"))
			return runNvidiaSmiWin();
		else if (os.contains("lin"))
			return runNvidiaSmiLinux();
		else if (os.contains("ios"))
			return null;
		else 
			return null;
	}
	
	/*
	 * Run commands in the terminal and retrieve the output in the terminal
	 */
	public static ArrayList<String> runNvidiaSmiWin() {
		return runNvidiaSmiWin("nvidia-smi", true);
	}
	
	/*
	 * Run commands in the terminal and retrieve the output in the terminal
	 */
	public static ArrayList<String> runNvidiaSmiLinux() {

        Process proc;
		try {
			proc = Runtime.getRuntime().exec("nvidia-smi");

	        // Read the output
	        BufferedReader reader =  
	              new BufferedReader(new InputStreamReader(proc.getInputStream()));
	        ArrayList<String> result = new ArrayList<String>();
	        // Relevant information comes after the following header
	        String infoHeader = "|  GPU       PID   Type   Process name                             Usage      |";
	        boolean startCapturing = false;
        	String aux = reader.readLine();
	        while(aux != null) {
	        	if (startCapturing && aux != null)
		            result.add(aux);
	        	if (aux != null && aux.equals(infoHeader))
	        		startCapturing = true;
	        	aux = reader.readLine();
	        }

	        proc.waitFor(); 
	        return result;
		} catch (IOException | InterruptedException e) {
			return null;
		}  
	}
	
	/*
	 * Run commands in the terminal and retrieve the output in the terminal
	 */
	public static ArrayList<String> runNvidiaSmiWin(String command, boolean firstCall) {

        Process proc;
		try {
			proc = Runtime.getRuntime().exec(command);

	        // Read the output
	        BufferedReader reader =  
	              new BufferedReader(new InputStreamReader(proc.getInputStream()));
	        ArrayList<String> result = new ArrayList<String>();
	        // Relevant information comes after the following header
	        String infoHeader = "|  GPU       PID   Type   Process name                             Usage      |";
	        boolean startCapturing = false;
        	String aux = reader.readLine();
	        while(aux != null) {
	        	if (startCapturing && aux != null)
		            result.add(aux);
	        	if (aux != null && aux.equals(infoHeader))
	        		startCapturing = true;
	        	aux = reader.readLine();
	        }

	        proc.waitFor(); 
	        return result;
		} catch (IOException | InterruptedException e) {
			// Not able to run terminal command. Look for the nvidia-smi.exe
			// in another location. If it is not found, we cannot know 
			// if we are using GPU or not
			if (firstCall) {
				String nvidiaSmi = findNvidiaSmiWin();
				if (nvidiaSmi != null)
					return runNvidiaSmiWin(nvidiaSmi, false);
			} else {
				return null;
			}
		}  
		return null;
	}
	
	/*
	 * Look for nvidia-smi in its default location:
	 *  - C:\Windows\System32\DriverStore\FileRepository\nv*\nvidia-smi.exe
	 * Older installs might have it at:
	 *  - C:\Program Files\NVIDIA Corporation\NVSMI
	 */
	private static String findNvidiaSmiWin() {
		// Look in the default directory
		File grandfatherDir = new File("C:\\Windows\\System32\\DriverStore\\FileRepository");
		if (!grandfatherDir.exists())
			return null;
		for (File f : grandfatherDir.listFiles()) {
			if (f.getName().indexOf("nv") == 0 && findNvidiaSmiExeWin(f))
				return f.getAbsolutePath() + File.separator + "nvidia-smi.exe";
		}
		// Look inside the default directory in old versions
		grandfatherDir = new File("C:\\Program Files\\NVIDIA Corporation\\NVSMI");
		if (!grandfatherDir.exists())
			return null;
		for (File f : grandfatherDir.listFiles()) {
			if (f.getName().equals("nvidia-smi.exe"))
				return f.getAbsolutePath();
		}
		return null;
	}
	
	/*
	 * Look for the nvidia-smi executable in a given folder
	 */
	private static boolean findNvidiaSmiExeWin(File f) {
		for (File ff : f.listFiles()) {
			if (ff.getName().equals("nvidia-smi.exe"))
				return true;
		}
		return false;
	}

	/*
	 * Find environment variables corresponding to CUDA files.
	 * If they are present and correspond to the needed CUDA vesion
	 * for the installed TF or Pytorch version, it is possible that
	 * we are using a GPU.
	 * The list is created when the object is first instantiated
	 */
	public List<String> getInstalledCUDA() {
		if (this.installedCUDAs != null)
			return installedCUDAs;
		String os = System.getProperty("os.name").toLowerCase();
		if (os.contains("win"))
			return getCUDAInstallationWin();
		else if (os.contains("linux") || os.contains("unix"))
			return getCUDAInstallationLinux();
		else if (os.contains("mac"))
			return new ArrayList<String>();
		else 
			return new ArrayList<String>();
	}

	/*
	 * Find environment variables corresponding to CUDA files.
	 * If they are present and correspond to the needed CUDA vesion
	 * for the installed TF or Pytorch version, it is possible that
	 * we are using a GPU.
	 * The List is calculated each time the method is created
	 */
	public static List<String> findInstalledCUDA() {
		String os = System.getProperty("os.name").toLowerCase();
		if (os.contains("win"))
			return getCUDAInstallationWin();
		else if (os.contains("linux") || os.contains("unix"))
			return getCUDAInstallationLinux();
		else if (os.contains("mac"))
			return new ArrayList<String>();
		else 
			return new ArrayList<String>();
	}

	/*
	 * Find environment variables corresponding to CUDA files.
	 * If they are present and correspond to the needed CUDA vesion
	 * for the installed TF or Pytorch version, it is possible that
	 * we are using a GPU
	 */
	public static List<String> getCUDAInstallationLinux() {
		ArrayList<String> nvccFiles = findNVCCFile();
		List<String> foundCudaVersions = new ArrayList<String>();
		for (String str : nvccFiles) {
			String version = findNVCCVersion(str);
			if (version != null && str.toLowerCase().contains("cuda"))
				foundCudaVersions.add(version);
		}
		String nvccFilesString = nvccFiles.toString();
		ArrayList<String> cudaVersionFiles = findCudaVersionFile();
		for (String str : cudaVersionFiles) {
			// First find if the parent directory does not correspond
			// to a directory already evaluated
			String parentDir = new File(str).getParent();
			if (!nvccFilesString.contains(parentDir + ",")) {
				String version = findVersionFromFile(str);
				// Add version if it was not found already
				if (version != null && str.toLowerCase().contains("cuda") && !foundCudaVersions.contains(version))
					foundCudaVersions.add(version);
			}
		}
		return foundCudaVersions;
	}
	
	/*
	 * In Linux, runs nvcc command to find CUDA .
	 * Gets the version with as BIGVERSION.MediumVersion. For example: 9.0, 11.5
	 */
	public static String findVersionFromFile(String command) {
		Process proc;
        String result = null;
		try {
			proc = Runtime.getRuntime().exec("cat " + command);
			/* 
			 * Output should look like this for CUDA 9.0
			  	CUDA Version 9.0.176

			 */

	        // Read the output
	        BufferedReader reader =  
	              new BufferedReader(new InputStreamReader(proc.getInputStream()));
	        // Version information comes after the following header
	        String aux = reader.readLine();
	        while(aux != null) {
	        	if (aux != null && aux.toLowerCase().contains("cuda")) {
	        		aux = aux.split(" ")[2];
	        		result = aux.substring(0, aux.lastIndexOf("."));
	        		break;
	        	}
	        	aux = reader.readLine();
	        }

	        proc.waitFor(); 
		} catch( Exception ex) {
			
		}
		return result;
	}
	
	/*
	 * In Linux, runs nvcc command to find CUDA version
	 */
	public static String findNVCCVersion(String command) {
		Process proc;
        String result = null;
		try {
			proc = Runtime.getRuntime().exec(command + " --version");
			/* 
			 * Output should look like this for CUDA 9.0
			 * 	nvcc: NVIDIA (R) Cuda compiler driver
				Copyright (c) 2005-2017 NVIDIA Corporation
				Built on Fri_Sep__1_21:08:03_CDT_2017
				Cuda compilation tools, release 9.0, V9.0.176

			 */

	        // Read the output
	        BufferedReader reader =  
	              new BufferedReader(new InputStreamReader(proc.getInputStream()));
	        // Version information comes after the following header
	        String infoHeader = "Cuda compilation tools, release ";
	        String aux = reader.readLine();
	        while(aux != null) {
	        	if (aux != null && aux.contains(infoHeader)) {
	        		result = aux.substring(aux.indexOf("V") + 1, aux.lastIndexOf("."));
	        	}
	        	aux = reader.readLine();
	        }

	        proc.waitFor(); 
		} catch( Exception ex) {
			
		}
		return result;
	}
	
	/*
	 * In Linux, find the file location of nvcc to check which CUDA versions
	 * are installed in the system
	 */
	public static ArrayList<String> findNVCCFile() {
		Process proc;
        ArrayList<String> installedVersions = new ArrayList<String>();
		try {
			proc = Runtime.getRuntime().exec("locate nvcc");

	        // Read the output
	        BufferedReader reader =  
	              new BufferedReader(new InputStreamReader(proc.getInputStream()));
	        // Version information comes after the following header
	        // TODO document header
	        String aux = reader.readLine();
	        while(aux != null) {
	        	if (aux != null && aux.endsWith(File.separator + "nvcc"))
	        		installedVersions.add(aux);
	        	aux = reader.readLine();
	        }

	        proc.waitFor(); 
		} catch( Exception ex) {
			
		}
		return installedVersions;
	}
	
	/*
	 * In Linux, find the file location of version.txt containing the CUDA version to check which CUDA versions
	 * are installed in the system
	 */
	public static ArrayList<String> findCudaVersionFile() {
		Process proc;
        ArrayList<String> installedVersions = new ArrayList<String>();
		try {
			proc = Runtime.getRuntime().exec("locate version.txt");

	        // Read the output
	        BufferedReader reader =  
	              new BufferedReader(new InputStreamReader(proc.getInputStream()));
	        // Version information comes after the following header
	        String aux = reader.readLine();
	        while(aux != null) {
	        	if (aux != null && aux.toLowerCase().contains("cuda"))
	        		installedVersions.add(aux);
	        	aux = reader.readLine();
	        }

	        proc.waitFor(); 
		} catch( Exception ex) {
			
		}
		// Now look in the default directory where CUDA is installed
		// The default directory is '/usr/local'
		try {
			String[] defaultDirs = new String[]{"/usr/local"};
			for (String command : defaultDirs) {
				proc = Runtime.getRuntime().exec("ls " + command);
				
				String previouslyFound = installedVersions.toString();
		        // Read the output
		        BufferedReader reader =  
		              new BufferedReader(new InputStreamReader(proc.getInputStream()));
		        // Version information comes after the following header
		        String aux = reader.readLine();
		        while(aux != null) {
		        	String wholeStr = command + File.separator + aux + File.separator + "version.txt";
		        	if (aux != null && aux.toLowerCase().contains("cuda") && !previouslyFound.contains(wholeStr) && new File(wholeStr).exists()) {
		        		installedVersions.add(wholeStr);
		        	}
		        	aux = reader.readLine();
		        }
	
		        proc.waitFor(); 
			}
		} catch( Exception ex) {
			
		}
		
		return installedVersions;
	}

	/*
	 * Find environment variables corresponding to CUDA files.
	 * If they are present and correspond to the needed CUDA version
	 * for the installed TF or Pytorch version, it is possible that
	 * we are using a GPU
	 */
	public static List<String> getCUDAInstallationWin() {
		List<String> cuda = new ArrayList<String>();
		// Look for environment variable containing the path to CUDA
		String cudaPath = System.getenv("CUDA_PATH");
		if (cudaPath == null || !(new File(cudaPath).exists()))
			return cuda;
		try {
			checkCuDNNInstalled(cudaPath);
			checkCuDNNEnvironment(cudaPath);
		} catch (IllegalArgumentException ex) {
			ex.printStackTrace();
			return cuda;
		}
		cuda.add(new File(cudaPath).getName());
		return cuda;
	}
	
	/**
	 * Method that checks that the environment variables of the cuDNN installtion
	 * are correctly set in the PATH environment variable.
	 * @param cudaPath
	 * 	path to the CUDA installation defined in the environment variables
	 */
	private static void checkCuDNNEnvironment(String cudaPath) {
		String vars = System.getenv("path");
		String[] arrVars = vars.split(";");
		// Look for the other needed environment variables in the path
		// - CUDA_PATH + /bin
		// - CUDA_PATH + /libnvvp
		boolean bin = false;
		boolean libnvvp = false;
		for (String i : arrVars) {
			if (i.trim().equals(cudaPath + File.separator + "bin"))
				bin = true;
			else if (i.trim().equals(cudaPath + File.separator + "libnvvp"))
				libnvvp = true;
		}
		if (!(bin && libnvvp)) {
			String msg = "The environment variables for the cuDNN installation are not set correctly."
					+ "The following paths are missing from the PATH  environment variable:\n";
					if (!bin)
						msg += " -" + cudaPath + File.separator + "bin\n";
					if (!libnvvp)
						msg += " -" + cudaPath + File.separator + "libnvvp\n";
					throw new IllegalArgumentException(msg);
		}
	}
	
	/**
	 * Method that checks that cuDNN is correctly installed. Only needed for Windows
	 * @param cudaPath
	 * 	path to the CUDA installation defined in the environment variable
	 */
	private static void checkCuDNNInstalled(String cudaPath) {
		boolean bin = false;
		boolean libnvvp = false;
		if (new File(cudaPath + File.separator + "bin").isDirectory())
			bin = true;
		if (new File(cudaPath + File.separator + "libnvvp").isDirectory())
			bin = true;
		
		if (!(bin && libnvvp)) {
			String msg = new File(cudaPath).getName() + " is missing the cuDNN "
					+ "library to be able to run Deep Neural Networks in Windows. Please install it. "
					+ "The following folders are missing:\n";
					if (!bin)
						msg += " -" + cudaPath + File.separator + "bin\n";
					if (!libnvvp)
						msg += " -" + cudaPath + File.separator + "libnvvp\n";
					throw new IllegalArgumentException(msg);
		}
	}
	
	/**
	 * REturn the list of compatible CUDA versions to execute a Deep Learning frmamework
	 * on a GPU knowing the DL engine and its version
	 * @param engine
	 * 	Deep Learning framework 
	 * @param pythonVersion
	 * 	version of the DL framework
	 * @return a list with all the compatible CUDA versions
	 */
	public static List<String> getListOfCompatibleCUDA(String engine, String pythonVersion) {
		List<String> emptyList = new ArrayList<String>();
		if (compatibilities.get(engine.toLowerCase()) == null 
				|| compatibilities.get(engine.toLowerCase()).get(pythonVersion) == null)
			return emptyList;
		return compatibilities.get(engine.toLowerCase()).get(pythonVersion);
	}
}
