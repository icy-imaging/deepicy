package org.bioimageanalysis.icy.deepicy.model.execution.processing;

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
	 * The name of the pre-processing routine that is going to be used
	 */
	private String preProcessing;
	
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

}
