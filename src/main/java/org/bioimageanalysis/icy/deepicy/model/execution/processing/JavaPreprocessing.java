package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.Buffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.bioimageanalysis.icy.deepicy.model.bioimageio.SequenceBuilder;
import org.bioimageanalysis.icy.deepicy.model.bioimageio.TensorBuilder;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToTensor;
import org.bioimageanalysis.icy.deeplearning.Tensor;
import org.bioimageanalysis.icy.deeplearning.TensorManager;

import ai.djl.ndarray.NDArray;
import icy.sequence.Sequence;

/**
 * Class that handles the Java pre-processing transformations.
 * The transformations can be either custom designed by the developer or 
 * coming from the Bioimage.io Java library
 * and the tensors produced by them
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class JavaPreprocessing {
	/**
	 * Manager needed to handle NDArrays that are the backend of Icy Tensors and 
	 * are used in the Java pre-processing
	 */
	private TensorManager manager;
	/**
	 * Transformation as specified in the rdf.yaml
	 */
	private String rdfSpec;
	/**
	 * String containing the name of the method that runs JAva pre-processing
	 */
	private String javaMethodName;
	/**
	 * String referring to the BioImage.io class that contains the specified transformations
	 */
	private String javaClassName;
	/**
	 * Class that contains the pre-processing
	 */
	private Class<?> transformationClass;
	/**
	 * Arguments used for the Java method
	 */
	private Map<String, Object> args;
	/**
	 * Name of the tensor that is going to be pre-processed
	 */
	private String tensorName;
	/**
	 * NDArray containing all the information of the input tensor to which this
	 * pre-processing transformation corresponds
	 */
	private NDArray tensor;
	/**
	 * Package where the BioImage.io transformations are.
	 */
	private static String bioimageIoTransformationsPackage = "io.bioimage.specification.transformation.";
	/**
	 * Name of the standard method used by the BioImage.io transformations to call the 
	 * pre-processing routine
	 */
	private static String bioImageIoExecutionMethodName = "apply";
	
	/**
	 * Create pre-processing object that contains the path to a pre-processing protocol file
	 * @param javaMethod
	 * 	file that contains the Icy protocols to run pre-processing
	 * @param args
	 * 	args of the pre-processing specified in the rdf.yaml
	 * @param manager
	 * 	manager containing the NDMananger needed to handle NDArrays
	 * @throws ClassNotFoundException if the pre-processing transformation is not found in the classpath
	 */
	private JavaPreprocessing(String javaMethod, Map<String, Object> args, TensorManager manager) throws ClassNotFoundException {
		this.rdfSpec = javaMethod;
		this.args = args;
		if (manager == null)
			manager = TensorManager.build(true);
		this.manager = manager;
		checkMethodExists();
	}
	
	/**
	 * Create a Java pre-processing object
	 * @param methodName
	 * 	name of the Java method for pre-processing
	 * @param args
	 * 	arguments of the Java method
	 * @param manager
	 * 	manager containing the NDMananger needed to handle NDArrays
	 * @return result of runnning Java pre-processing on the tensor
	 * @throws ClassNotFoundException if the pre-processing transformation is not found
	 */
	public static JavaPreprocessing definePreprocessing(String methodName, Map<String, Object> args, TensorManager manager) throws ClassNotFoundException {
		return new JavaPreprocessing(methodName, args, manager);
	}
	
	/**
	 * Executes the Java pre-processing transformation specified
	 *  on the rdf.yaml on the Sequence with the corresponding tensor name
	 * @param tensorName
	 * 	name of the tensor where pre-processing is going to be executed
	 * @param seq
	 * 	sequence containing the information about the tensor
	 * @return a Map with the results of pre-processing the input tensor.
	 */
	public HashMap<String, Object> execute(String tensorName, Sequence seq) {
		this.tensorName = tensorName;
		addTensorToInputs(seq);
		return executeJavaTransformation();
	}
	
	/**
	 * Executes the Java pre-processing transformation specified
	 *  on the rdf.yaml on the input map with the corresponding tensor name
	 * @param tensorName
	 * 	name of the tensor where pre-processing is going to be executed
	 * @param inputMap
	 * 	map containing the inputs of the model
	 * @return a Map with the results of pre-processing the input tensor containing 
	 * 	the inputs provided in the input map too.
	 */
	public HashMap<String, Object> execute(String tensorName, HashMap<String, Object> inputMap){
		this.tensorName = tensorName;
		addTensorToInputs(inputMap);
		fillArgs(inputMap);
		HashMap<String, Object> resultsMap = executeJavaTransformation();
		for (String kk : inputMap.keySet()) {
			if (!resultsMap.keySet().contains(kk))
				resultsMap.put(kk, inputMap.get(kk));
		}
		return resultsMap;
	}
	
	/**
	 * Fill the args map with variables provided by the input map. 
	 * This is done to allow several pre- and post-processing that can be
	 * executed one after another
	 * @param inputsMap
	 * 	the provided map with different inputs
	 */
	private void fillArgs(HashMap<String, Object> inputsMap) {
		// TODO decide whether to use a key word when one of the inputs to pre
		// processing has to be given by the previous pre-processing or 
		// the arg should just be null
		for (String kk : this.args.keySet()) {
			if (this.args.get(kk) == null && inputsMap.get(kk) != null) {
				this.args.put(kk, inputsMap.get(kk));
			}
		}
	}
	
	/**
	 * Method that adds the tensor to the input dictionary as a NDArray.
	 * NDArrays are the objects used by Java pre-processings so they can
	 *  be shared among different Java softwares
	 * @param seq
	 * 	input tensor as an Icy Sequence
	 */
	private void addTensorToInputs(Sequence seq) {
		// Axes order of an Icy Sequence
		String tensorAxesOrder = "XYZBC";;
		int[] tensorAxesOrderInt = Tensor.convertToTensorDimOrder(tensorAxesOrder);
		this.tensor = SequenceToTensor.build(seq, tensorAxesOrderInt, manager);
	}
	
	/**
	 * Method that adds the tensor to the input dictionary as a NDArray.
	 * NDArrays are the objects used by Java pre-processings so they can
	 *  be shared among different Java softwares
	 * @param inputMap
	 * 	map of input tensors for the model
	 */
	private void addTensorToInputs(HashMap<String, Object> inputMap) {
		Object inputTensor = inputMap.get(this.tensorName);
		
		if (inputTensor instanceof NDArray) {
			this.tensor = (NDArray) inputTensor;
		} else if (inputTensor instanceof Sequence) {
			// Axes order of an Icy Sequence
			String tensorAxesOrder = "XYZBC";
			int[] tensorAxesOrderInt = Tensor.convertToTensorDimOrder(tensorAxesOrder);
			this.tensor = SequenceToTensor.build((Sequence) inputTensor, tensorAxesOrderInt, manager);
		} else if (inputTensor instanceof Tensor) {
			this.tensor = ((Tensor) inputTensor).getData();
		}
	}
	
	/**
	 * Method used to convert Strings in using snake case (snake_case) into camel
	 * case with the first letter as upper case (CamelCase)
	 * @param str
	 * 	the String to be converted
	 * @return String converted into camel case with first upper
	 */
	public static String snakeCaseToCamelCaseFirstCap(String str) {
		while(str.contains("_")) {
            str = str.replaceFirst("_[a-z]", String.valueOf(Character.toUpperCase(str.charAt(str.indexOf("_") + 1))));
        }
		str = str.substring(0, 1).toUpperCase() + str.substring(1);
		return str;
	}
	
	/**
	 * Method that checks if the pre-processing transformations specified in the 
	 * rdf,yaml exist in the classpath
	 * @throws ClassNotFoundException if the transformations are not found in the classpath
	 */
	private void checkMethodExists() throws ClassNotFoundException {
		if (rdfSpec.contains(".") && !rdfSpec.contains("::")) {
			javaClassName = rdfSpec;
			javaMethodName = bioImageIoExecutionMethodName;
			findClassInClassPath();
		} else if (rdfSpec.contains(".") && rdfSpec.contains("::")) {
			javaClassName = rdfSpec.substring(0, rdfSpec.indexOf("::"));
			javaMethodName = rdfSpec.substring(rdfSpec.indexOf("::") + 2);
			findClassInClassPath();
		} else {
			findMethodInBioImageIo();
		}
	}
	
	/**
	 * Tries to find a given class in the classpath
	 * @throws ClassNotFoundException if the class does not exist in the classpath
	 */
	private void findClassInClassPath() throws ClassNotFoundException {
		Class.forName(this.javaClassName, false, JavaPreprocessing.class.getClassLoader());
	}
	
	/**
	 * Find of the transformation exists in the BioImage.io Java Core
	 * @throws ClassNotFoundException if the BioImage.io transformation does not exist
	 */
	private void findMethodInBioImageIo() throws ClassNotFoundException {
		this.javaMethodName = snakeCaseToCamelCaseFirstCap(this.rdfSpec) + "Transformation";
		this.javaClassName = bioimageIoTransformationsPackage + this.javaMethodName;
		findClassInClassPath();
		this.javaMethodName = bioImageIoExecutionMethodName;
	}
	
	/**
	 * Execute the transformation form the BioImage.io defined in the rdf.yaml
	 * @throws IllegalArgumentException if the transformation is not correctly defined,
	 * 	does not exist or is missing any argument
	 */
	private HashMap<String, Object> executeJavaTransformation() throws IllegalArgumentException {
		try {
			 return runJavaTransformationWithArgs();
			
		} catch (ClassNotFoundException e) {
			throw new IllegalArgumentException("Pre-processing method '" + this.rdfSpec +"' not found"
					+ " in the BioImage.io Java Core Transformations or in the Java Classpath: "
					+ "https://github.com/bioimage-io/core-bioimage-io-java/tree/master/src/main/java/io/bioimage/specification/transformation");
		} catch (InstantiationException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Pre-processing method '" + this.rdfSpec +"' failed"
					+ " due to an error instantiating the class that defines the transformation ("
					+ this.javaClassName + "). Remember that the class should always be instantiaded"
					+ " with the input tensor. Go to the following link to see valid transformations:"
					+ "https://github.com/bioimage-io/core-bioimage-io-java/tree/master/src/main/java/io/bioimage/specification/transformation");
		} catch (IllegalAccessException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Pre-processing method '" + this.rdfSpec +"' failed"
					+ " throwing an IllegalAccessException."
					+ " Go to the following link to see valid transformations:"
					+ "https://github.com/bioimage-io/core-bioimage-io-java/tree/master/src/main/java/io/bioimage/specification/transformation");
		} catch (InvocationTargetException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Pre-processing method '" + this.rdfSpec +"' failed"
					+ " throwing an InvocationTargetException."
					+ " Go to the following link to see valid transformations:"
					+ "https://github.com/bioimage-io/core-bioimage-io-java/tree/master/src/main/java/io/bioimage/specification/transformation");
		} catch (NoSuchMethodException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Pre-processing method '" + this.rdfSpec +"' failed"
					+ " because the method needed to call the transformation (" + this.javaMethodName 
					+ ") was not found in the transformation class ("
					+ this.javaClassName + "). Go to the following link to see valid transformations:"
					+ "https://github.com/bioimage-io/core-bioimage-io-java/tree/master/src/main/java/io/bioimage/specification/transformation");
		} catch (SecurityException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Pre-processing method '" + this.rdfSpec +"' failed"
					+ " throwing an SecurityException."
					+ " Go to the following link to see valid transformations:"
					+ "https://github.com/bioimage-io/core-bioimage-io-java/tree/master/src/main/java/io/bioimage/specification/transformation");
		}
	}
	
	/**
	 * Run the transformation from the Java transformation class
	 * @throws IllegalAccessException if the method or class cannot be accessed with reflection
	 * @throws InstantiationException if there is an error instantiating the transformation class
	 * @throws InvocationTargetException if there is any error invoking the methods
	 * @throws IllegalArgumentException if any of the arguments provided with reflection is illegal
	 * @throws SecurityException if there is any security breach
	 * @throws NoSuchMethodException if the method tried to run does not exist
	 * @throws ClassNotFoundException if the class referenced for the transformation does not exist
	 */
	private HashMap<String, Object> runJavaTransformationWithArgs() throws InstantiationException, IllegalAccessException, IllegalArgumentException, InvocationTargetException, NoSuchMethodException, SecurityException, ClassNotFoundException {
		this.transformationClass = ClassLoader.getSystemClassLoader().loadClass(this.javaClassName);
		Method[] publicMethods = this.transformationClass.getMethods();
		Method transformationMethod = null;
		for (Method mm : publicMethods) {
			if (mm.getName().equals(this.javaMethodName)) {
					// TODO && checkJavaTransformationArgs(mm)) {
				transformationMethod = mm;
				break;
			}
		}
		if (transformationMethod == null)
			throw new IllegalArgumentException("The pre-processing transformation class does not contain"
					+ "the method '" + this.javaMethodName + "' needed to call the transformation.");
		// Check that the arguments specified in the rdf.yaml are of the corect type
		// TODO getters and setters checkArgsType(transformationMethod);
		return executeMethodWithArgs(transformationMethod);
	}
	
	/** TODO this needs to be substituted by getters and setters in the pre-processing class
	 * Check if a given method contains all the needed arguments defined 
	 * in the rdf.yaml
	 * @param mm
	 * 	the method to check
	 * @return true if the method contains the arguments or false otherwise
	 */
	private boolean checkJavaTransformationArgs(Method mm) {
		Parameter[] params = mm.getParameters();
		for (Parameter pp : params) {
			String name = pp.getName();
			if (!this.args.keySet().contains(name))
				return false;
		}
		return true;
	}
	
	/**
	 * 
	 * @param mm
	 * @return
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethodWithArgs(Method mm) throws InstantiationException, 
																	IllegalAccessException, 
																	IllegalArgumentException, 
																	InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> resultsMap = new HashMap<String, Object>();
		if (mm.getParameterCount() == 0) {
			resultsMap = executeMethod0Args(mm);
		} else if (mm.getParameterCount() == 1) {
			resultsMap = executeMethod1Args(mm);
		} else if (mm.getParameterCount() == 2) {
			resultsMap = executeMethod2Args(mm);
		} else if (mm.getParameterCount() == 3) {
			resultsMap = executeMethod3Args(mm);
		} else if (mm.getParameterCount() == 4) {
			resultsMap = executeMethod4Args(mm);
		} else if (mm.getParameterCount() == 5) {
			resultsMap = executeMethod5Args(mm);
		} else if (mm.getParameterCount() == 6) {
			resultsMap = executeMethod6Args(mm);
		} else if (mm.getParameterCount() == 7) {
			resultsMap = executeMethod7Args(mm);
		} else if (mm.getParameterCount() == 8) {
			resultsMap = executeMethod8Args(mm);
		} else if (mm.getParameterCount() == 9) {
			resultsMap = executeMethod9Args(mm);
		} else if (mm.getParameterCount() == 10) {
			resultsMap = executeMethod10Args(mm);
		} else {
			throw new IllegalArgumentException("The pre-processing transformation for the input tensor '"
					+ this.tensorName + "' has too many arguments (>10). This is not supported yet by DeepIcy.");
		}
		return resultsMap;
	}
	
	/**
	 * Method that checks that the type of the arguments provided in the rdf.yaml is correct.
	 * 
	 * @param mm
	 * 	the method that executes the pre-processing transformation
	 * @throws IllegalArgumentException if any of the arguments' type is not correct
	 */
	private void checkArgsType(Method mm) throws IllegalArgumentException {
		for (Parameter pp : mm.getParameters()) {
			String paramName = pp.getName();
			// If the required type is a number type (int, double, float...) and if
			/// correctType == false, check whether the arg can be casted from a String
			if (pp.getType().getClass().isAssignableFrom(Integer.class)
					&& (this.args.get(paramName) instanceof String)) {
				this.args.put(paramName, Integer.parseInt((String) this.args.get(paramName)));
			} else if (pp.getType().getClass().isAssignableFrom(Double.class)
					&& (this.args.get(paramName) instanceof String)) {
				this.args.put(paramName, Double.parseDouble((String) this.args.get(paramName)));
			} else if (pp.getType().getClass().isAssignableFrom(Float.class)
					&& (this.args.get(paramName) instanceof String)) {
				this.args.put(paramName, Float.parseFloat((String) this.args.get(paramName)));
			} else if (pp.getType().getClass().isAssignableFrom(Long.class)
					&& (this.args.get(paramName) instanceof String)) {
				this.args.put(paramName, Long.parseLong((String) this.args.get(paramName)));
			} else if (pp.getType().getClass().isAssignableFrom(Short.class)
					&& (this.args.get(paramName) instanceof String)) {
				this.args.put(paramName, Short.parseShort((String) this.args.get(paramName)));
			} else if (pp.getType().getClass().isAssignableFrom(Boolean.class)
					&& (this.args.get(paramName) instanceof String)) {
				this.args.put(paramName, Boolean.parseBoolean((String) this.args.get(paramName)));
			}

			boolean correctType = 
					pp.getType().getClass().isAssignableFrom(this.args.get(paramName).getClass());
			if (!correctType) {
				throw new IllegalArgumentException("The type of the arguments provided in the rdf.yaml for the pre-processing"
						+ " of input tensor '" + this.tensorName + "' is not correct. The tranformation "
								+ "'" + this.rdfSpec + "' requires " + Arrays.toString(mm.getParameterTypes()));
			}
		}
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 0 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod0Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject);
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject);
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 1 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod1Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 2 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod2Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			// TODO
			mm.invoke(transformationObject, this.args.get("axes"),
					this.args.get("model"));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		// TODO
		Object returnObject = mm.invoke(transformationObject, this.args.get("axes"),
				this.args.get("mode"));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		} else if (returnObject instanceof Buffer) {
			returnMap.put(this.tensorName, SequenceBuilder.build((Buffer) returnObject));
		}
		// TODO capture other types of outputs at least with an exception
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 3 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod3Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 4 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod4Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 5 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod5Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()), this.args.get(params[4].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()), this.args.get(params[4].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 6 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod6Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()), this.args.get(params[4].getName()),
					this.args.get(params[5].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()), this.args.get(params[4].getName()),
				this.args.get(params[5].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 7 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod7Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()), this.args.get(params[4].getName()),
					this.args.get(params[5].getName()), this.args.get(params[6].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()), this.args.get(params[4].getName()),
				this.args.get(params[5].getName()), this.args.get(params[6].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 8 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod8Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()), this.args.get(params[4].getName()),
					this.args.get(params[5].getName()), this.args.get(params[6].getName()),
					this.args.get(params[7].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()), this.args.get(params[4].getName()),
				this.args.get(params[5].getName()), this.args.get(params[6].getName()),
				this.args.get(params[7].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 9 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod9Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()), this.args.get(params[4].getName()),
					this.args.get(params[5].getName()), this.args.get(params[6].getName()),
					this.args.get(params[7].getName()), this.args.get(params[8].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()), this.args.get(params[4].getName()),
				this.args.get(params[5].getName()), this.args.get(params[6].getName()),
				this.args.get(params[7].getName()), this.args.get(params[8].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}
	
	/**
	 * Method that executes a pre-procesing transformation with 10 arguments.
	 * The method is always executed instantiating after the class is instantiated.
	 * @param mm
	 * 	the method that is going to be executed
	 * @return the map containing the arguments that result from executing the method
	 * @throws InstantiationException if there is any error instantiating the class
	 * @throws  if it is illegal to instantiate the class or to call the method
	 * @throws IllegalArgumentException if any of the arguments for the method is wrong
	 * @throws InvocationTargetException if the target of the method is incorrectly captured
	 * @throws SecurityException if there is any security violation
	 * @throws NoSuchMethodException if the constructor with the needed argument does not exist
	 */
	private HashMap<String, Object> executeMethod10Args(Method mm) throws InstantiationException, 
																			IllegalAccessException, 
																			IllegalArgumentException, 
																			InvocationTargetException, NoSuchMethodException, SecurityException {
		HashMap<String, Object> returnMap = new HashMap<String, Object>();
		Parameter[] params = mm.getParameters();
		// The instance of the pre-processing transformation should be initialized 
		// with the corresponding input tensor
		Object transformationObject = transformationClass.getDeclaredConstructor(Buffer.class).newInstance(tensor);
		if (mm.getReturnType().equals(Void.TYPE)) {
			mm.invoke(transformationObject, this.args.get(params[0].getName()),
					this.args.get(params[1].getName()), this.args.get(params[2].getName()),
					this.args.get(params[3].getName()), this.args.get(params[4].getName()),
					this.args.get(params[5].getName()), this.args.get(params[6].getName()),
					this.args.get(params[7].getName()), this.args.get(params[8].getName()),
					this.args.get(params[9].getName()));
			returnMap.put(this.tensorName, this.args.get(tensorName));
			return returnMap;
		}
		Object returnObject = mm.invoke(transformationObject, this.args.get(params[0].getName()),
				this.args.get(params[1].getName()), this.args.get(params[2].getName()),
				this.args.get(params[3].getName()), this.args.get(params[4].getName()),
				this.args.get(params[5].getName()), this.args.get(params[6].getName()),
				this.args.get(params[7].getName()), this.args.get(params[8].getName()),
				this.args.get(params[9].getName()));
		// Depending on what the output is, do one thing or another
		if (returnObject instanceof HashMap) {
			// If the output is a HashMap, assume the pre-processing already provides
			// the inputs map of the model
			returnMap = (HashMap<String, Object>) returnObject;
		} else if (returnObject instanceof Sequence) {
			returnMap.put(this.tensorName, returnObject);
		}
		return returnMap;
	}

}
