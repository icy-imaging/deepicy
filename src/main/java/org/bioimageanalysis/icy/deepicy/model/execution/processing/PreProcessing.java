package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.util.List;

import icy.sequence.Sequence;

/**
 * Class that executes the pre-processing associated to a given tensor
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class PreProcessing {
	/**
	 * Name of the tensor of interest
	 */
	private String tensorName;
	/**
	 * Image corresponding to the tensor of interest
	 */
	private Sequence tensorImage;
	/**
	 * List containing the names of the pre-processings that need to be applied
	 * to the tensor image
	 */
	private List<String> preProcessing;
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
	 * The object that is going to execute pre-processing on the given image
	 * @param seq
	 * 	the image corresponding to a tensor where pre-processing is going to be executed
	 */
	private PreProcessing(Sequence seq) {
		this.tensorImage = seq;
	}
	
	/**
	 * Create the object that is going to execute pre-processing on the given image
	 * @param seq
	 * 	the image corresponding to a tensor where pre-processing is going to be executed
	 * @return the object for preprocessing
	 */
	public static PreProcessing build(Sequence seq) {
		return new PreProcessing(seq);
	}
	
	/**
	 * Execute the wanted pre-processing on the corresponding tensor.
	 * The pre-processing can be either Java or Icy protocol.
	 * @param transformation
	 * 	the pre-processing routine specified in the yaml file
	 */
	public void executePreProcessing(List<String> transformation) {
		this.preProcessing = transformation;
		for (String pp : this.preProcessing) {
			if (identifyPreprocessing(pp).equals(protocolsKey)) {
				
			} else if (identifyPreprocessing(pp).equals(javaKey)) {
				
			}
		}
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
