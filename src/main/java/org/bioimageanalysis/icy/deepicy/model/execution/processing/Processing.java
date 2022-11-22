package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.model.description.TransformSpec;
import org.bioimageanalysis.icy.deeplearning.python.BioImageIoPython;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.bioimageanalysis.icy.jep.utils.JepUtils;
import org.bioimageanalysis.icy.jep.utils.PythonUtils;

import icy.sequence.Sequence;
import io.minio.errors.InvalidArgumentException;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;

/**
 * Class that executes the pre-processing associated to a given tensor
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class Processing {
	/**
	 * Specifications of the tensor of interest
	 */
	private TensorSpec tensorSpec;
	/**
	 * Map containing all the needed input objects to make the processing.
	 * It has to contain the tensor of interest.
	 */
	private Map<String, Object> inputsMap;
	/**
	 * List containing the names of the processings that need to be applied
	 * to the tensor image
	 */
	private List<TransformSpec> processing;
	/**
	 * Key used to identify when the processing transformation is defined in
	 * an Icy protocol file
	 */
	private static String protocolsKey = "icyProtocolTransformation";
	/**
	 * Key used to identify when the processing transformation is defined
	 * using Java
	 */
	private static String javaKey = "javaTransformation";
	/**
	 * Key word used in the rdf.yaml to identify that the processing
	 * is going to use Icy protocols
	 */
	private static String icyTransformationName = "runIcyProtocol";
	/**
	 * key used in the rdf.yaml to specify the name of the protocol file used.
	 * This key is specified in the kwargs of the processing transformation
	 * of a tensor under the method called by the key {@link #icyTransformationName}
	 * to comply with the rdf.yaml BioImage.io standards
	 */
	private static String protocolFileKey = "protocol_file";
	private static BioImageIoPython interp;
	private static String BIOIMAGEIO_PYTHON_TRANSFORMATIONS_WEB = 
						"https://github.com/bioimage-io/core-bioimage-io-python/blob/b0cea"
						+ "c8fa5b412b1ea811c442697de2150fa1b90/bioimageio/core/prediction_pipeline"
						+ "/_processing.py#L105";

	/**
	 * The object that is going to execute processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param seq
	 * 	the image corresponding to a tensor where processing is going to be executed
	 */
	private Processing(TensorSpec tensorSpec, Sequence seq) {
		this.tensorSpec = tensorSpec;
		this.inputsMap = new HashMap<String, Object>();
		inputsMap.put(tensorSpec.getName(), seq);
	}
	/**
	 * The object that is going to execute processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param map
	 * 	map containing all the objects that will be needed for processing
	 * 	NDArrays are the data structure used for JAva pre- and post-processing and the backend
	 * 	of Icy Tensors
	 */
	private Processing(TensorSpec tensorSpec, Map<String, Object> map) {
		this.tensorSpec = tensorSpec;
		this.inputsMap = map;
	}
	
	/**
	 * Create the object that is going to execute processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param seq
	 * 	the image corresponding to a tensor where processing is going to be executed
	 * @return the object for processing
	 */
	public static Processing build(TensorSpec tensorSpec, Sequence seq) {
		return new Processing(tensorSpec, seq);
	}
	
	/**
	 * Create the object that is going to execute processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param map
	 * 	map containing all the objects that will be needed for processing
	 * @return the object for processing
	 */
	public static Processing build(TensorSpec tensorSpec, Map<String, Object> map) {
		return new Processing(tensorSpec, map);
	}
	
	/**
	 * Execute the wanted processing on the corresponding tensor.
	 * The processing can be either Java or Icy protocol.
	 * @param transformation
	 * 	the processing routine specified in the yaml file
	 * @throws InvalidArgumentException if the arguments for the Protocol processing are invalid
	 * @throws ClassNotFoundException if the Java processing class is not found in the loaded classes
	 * @throws IOException if there is any error initializing the Python JEP interpreter
	 * @throws InterruptedException 
	 * @throws IllegalArgumentException 
	 */
	public Map<String, Object> executeProcessing(List<TransformSpec> transformations) throws InvalidArgumentException, ClassNotFoundException, IOException, IllegalArgumentException, InterruptedException {
		this.processing = transformations;
		int c = 0;
		for (TransformSpec pp : this.processing) {
			String transformation = pp.getName();
			Map<String, Object> kwargs = pp.getKwargs();
			//  Protocols pre-processing has always to be executed the first
			if (identifyProcessing(transformation).equals(protocolsKey) && c == 0) {
				executeProtocolPreprocessing(kwargs);
			} else if (identifyProcessing(transformation).equals(javaKey)) {
				executeJavaProcessing(transformation, kwargs);
			}
			c ++;
		}
		return inputsMap;
	}
	
	/**
	 * Execute the processing specified in a protocol file.
	 * @param kwargs
	 * 	arguments to the protocol processing
	 * @throws InvalidArgumentException if the arguments for the Protocol processing are invalid
	 */
	public void executeProtocolPreprocessing(Map<String, Object> kwargs) throws InvalidArgumentException {
		ProtocolsProcessing preproc = ProtocolsProcessing.defineProcessing((String)kwargs.get(protocolFileKey));
		Sequence seq = (Sequence) inputsMap.get(tensorSpec.getName());
		inputsMap = preproc.execute(tensorSpec.getName(), seq);
	}
	
	/**
	 * Execute processing defined with Java.
	 * @param transformation
	 * 	the name of the class that is going to be executed
	 * @param kwargs
	 * 	the args of the transformation to be executed
	 * @throws ClassNotFoundException if the Java processing class is not found in the loaded classes
	 * @throws IOException if there is any issue initializing the Python interpreter
	 * @throws InterruptedException 
	 * @throws IllegalArgumentException 
	 */
	public < T extends RealType< T > & NativeType< T > > void executeJavaProcessing(String transformation, Map<String, Object> kwargs) throws ClassNotFoundException, IOException, IllegalArgumentException, InterruptedException {
		try {
			JavaProcessing preproc = JavaProcessing.definePreprocessing(transformation, kwargs);
			inputsMap = preproc.execute(tensorSpec, inputsMap);
			return;
			//throw new ClassNotFoundException();
		} catch (ClassNotFoundException ex) {
			System.out.println("Executing processing transformation '" + transformation + "' with Python.");
		}
		// If class not found, execute in Python
		executePythonProcessing(transformation, kwargs);
	}
	
	public < T extends RealType< T > & NativeType< T > > void executePythonProcessing(String transformation, Map<String, Object> kwargs) throws IOException, IllegalArgumentException, InterruptedException {
		Objects.requireNonNull(transformation, "The Python transformation needs to be a 'bioimageio.core' transformatio at " + BIOIMAGEIO_PYTHON_TRANSFORMATIONS_WEB);
		Objects.requireNonNull(kwargs);
		long t0 = System.nanoTime();
		PythonUtils pUtils = getPythonConfiguration(transformation);
		System.out.println(System.nanoTime() - t0);
		if (interp != null)
			interp.close();
		t0 = System.nanoTime();
		try (BioImageIoPython python = BioImageIoPython.activate(JepUtils.createNewPythonInstance(pUtils))){
			System.out.println(System.nanoTime() - t0);
			Tensor<T> javaTensor;
			if (inputsMap.get(tensorSpec.getName()) instanceof Tensor) {
				javaTensor = (Tensor<T>) inputsMap.get(tensorSpec.getName());
			} else if (inputsMap.get(tensorSpec.getName()) instanceof Sequence) {
				Sequence seq = (Sequence) inputsMap.get(tensorSpec.getName());
				javaTensor = 
						Tensor.build(tensorSpec.getName(), tensorSpec.getAxesOrder(), 
								(RandomAccessibleInterval<T>) SequenceToImgLib2.build(seq, tensorSpec.getAxesOrder()));
			} else {
				throw new IllegalArgumentException("Every BioImage.io core transformation requires a Tensor, or at least a "
						+ "Sequence as input.");
			}
			HashMap<String, Object> pythonKwargs = new HashMap<String, Object>();
			pythonKwargs.put("tensor_name", tensorSpec.getName());
			pythonKwargs.putAll(kwargs);
			Map<String, Object> trans = new HashMap<String, Object>();
			trans.put(TransformSpec.getTransformationNameKey(), transformation); 
			trans.put(TransformSpec.getKwargsKey(), pythonKwargs);
			inputsMap.put(tensorSpec.getName(), 
					python.applyTransformationToTensorInPython(trans, javaTensor));		
		}
	}
	
	private static PythonUtils getPythonConfiguration(String transformation) throws IOException {
		PythonUtils pythonUtils = JepUtils.getPythonJepConfiguration();
		if (pythonUtils == null) {
			JepUtils.openPythonConfigurationIfPythonNotInstalled();
			throw new IOException("Transformation '" + transformation.toUpperCase() + "' seems to be only "
					+ "avaialble in Python. And Python is not configured in your Icy installation. In order "
					+ "to use it please configure Python using the Jep Plugin.");
		}
		return pythonUtils;
	}
	/**
	 * Identifies whether the processing transformation is developed
	 * in Java or in Icy protocols
	 * @param transformationName
	 * 	the name of the transformation
	 * @return the key corresponding to either Java or Icy protocols
	 */
	public String identifyProcessing(String transformationName) {
		if (transformationName.startsWith(icyTransformationName + "::"))
			return protocolsKey;
		return javaKey;
	}
}
