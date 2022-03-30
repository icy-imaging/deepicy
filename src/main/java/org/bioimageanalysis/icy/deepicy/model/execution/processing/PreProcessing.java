package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.model.description.TransformSpec;
import org.bioimageanalysis.icy.deeplearning.TensorManager;

import icy.sequence.Sequence;
import io.minio.errors.InvalidArgumentException;

/**
 * Class that executes the pre-processing associated to a given tensor
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class PreProcessing {
	/**
	 * Specifications of the tensor of interest
	 */
	private TensorSpec tensorSpec;
	/**
	 * Image corresponding to the tensor of interest
	 */
	private Sequence tensorImage;
	/**
	 * Manager needed to handle NDArrays that are the backend of Icy Tensors and 
	 * are used in the Java pre-processing
	 */
	private TensorManager manager;
	/**
	 * List containing the names of the pre-processings that need to be applied
	 * to the tensor image
	 */
	private List<TransformSpec> preProcessing;
	/**
	 * Key used to identify when the pre-processing transformation is defined in
	 * an Icy protocol file
	 */
	private static String protocolsKey = "icyProtocolTransformation";
	/**
	 * Key used to identify when the pre-processing transformation is defined
	 * using Java
	 */
	private static String javaKey = "javaTransformation";
	/**
	 * Key word used in the rdf.yaml to identify that the pre-processing
	 * is going to use Icy protocols
	 */
	private static String icyTransformationName = "runIcyProtocol";
	/**
	 * key used in the rdf.yaml to specify the name of the protocol file used.
	 * This key is specified in the kwargs of the pre-processing transformation
	 * of a tensor under the method called by the key {@link #icyTransformationName}
	 * to comply with the rdf.yaml BioImage.io standards
	 */
	private static String protocolFileKey = "protocol_file";
	
	/**
	 * The object that is going to execute pre-processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param seq
	 * 	the image corresponding to a tensor where pre-processing is going to be executed
	 * @param manager
	 * 	TensorManager that wraps the NDManager that is needed to handle the NDArrays. 
	 * 	NDArrays are the data structure used for JAva pre- and post-processing and the backend
	 * 	of Icy Tensors
	 */
	private PreProcessing(TensorSpec tensorSpec, Sequence seq, TensorManager manager) {
		this.tensorSpec = tensorSpec;
		this.tensorImage = seq;
		if (manager == null)
			manager = TensorManager.build(true);
		this.manager = manager;
	}
	
	/**
	 * Create the object that is going to execute pre-processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param seq
	 * 	the image corresponding to a tensor where pre-processing is going to be executed
	 * @param manager
	 * 	TensorManager that wraps the NDManager that is needed to handle the NDArrays. 
	 * 	NDArrays are the data structure used for JAva pre- and post-processing and the backend
	 * 	of Icy Tensors
	 * @return the object for preprocessing
	 */
	public static PreProcessing build(TensorSpec tensorSpec, Sequence seq, TensorManager manager) {
		return new PreProcessing(tensorSpec, seq, manager);
	}
	
	/**
	 * Create the object that is going to execute pre-processing on the given image
	 * @param tensorSpec
	 * 	the tensor specifications
	 * @param seq
	 * 	the image corresponding to a tensor where pre-processing is going to be executed
	 * @return the object for preprocessing
	 */
	public static PreProcessing build(TensorSpec tensorSpec, Sequence seq) {
		return new PreProcessing(tensorSpec, seq, null);
	}
	
	/**
	 * Execute the wanted pre-processing on the corresponding tensor.
	 * The pre-processing can be either Java or Icy protocol.
	 * @param transformation
	 * 	the pre-processing routine specified in the yaml file
	 * @throws InvalidArgumentException 
	 * @throws ClassNotFoundException 
	 */
	public Map<String, Object> executePreProcessing(List<TransformSpec> transformations) throws InvalidArgumentException, ClassNotFoundException {
		this.preProcessing = transformations;
		Map<String, Object> inputsMap = new HashMap<String, Object>();
		inputsMap.put(tensorSpec.getName(), tensorImage);
		int c = 0;
		for (TransformSpec pp : this.preProcessing) {
			String tranformation = pp.getName();
			Map<String, Object> kwargs = pp.getKwargs();
			//  Protocols pre-processing has always to be executed the first
			if (identifyPreprocessing(tranformation).equals(protocolsKey) && c == 0) {
				ProtocolsPreprocessing preproc = ProtocolsPreprocessing.definePreprocessing((String)kwargs.get(protocolFileKey));
				inputsMap = preproc.execute(tensorSpec.getName(), tensorImage);
			} else if (identifyPreprocessing(tranformation).equals(javaKey)) {
				JavaPreprocessing preproc = JavaPreprocessing.definePreprocessing(tranformation, kwargs, manager);
				inputsMap = preproc.execute(tensorSpec, inputsMap);
			}
			c ++;
		}
		return inputsMap;
	}
	
	/**
	 * Identifies whether the pre-processing transformation is developed
	 * in Java or in Icy protocols
	 * @param transformationName
	 * 	the name of the transformation
	 * @return the key corresponding to either Java or Icy protocols
	 */
	public String identifyPreprocessing(String transformationName) {
		if (transformationName.startsWith(icyTransformationName + "::"))
			return protocolsKey;
		return javaKey;
	}
}
