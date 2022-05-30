package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;

/**
 * Class that handles and executes DIJ pre and post processing on images.
 * This processing will only be executed if there is no other processing
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class DIJProcessing {

	/**
	 * Info of the model contained in the rdf.yaml file
	 */
	private ModelDescriptor descriptor;
	/**
	 * Whether the object is built for pre- or post-processing
	 */
	private boolean pre;
	
	/**
	 * Create processing object
	 * @param descriptor
	 * 	info of the model
	 * @param pre
	 * 	whether object represents pre or post-processing
	 */
	private DIJProcessing(ModelDescriptor descriptor, boolean pre) {
		this.descriptor = descriptor;
		this.pre = pre;
	}
	
	/**
	 * Build a DIJ processing object for the pre-processing
	 * @param descriptor
	 * 	the info of the rdf.yaml
	 * @return the DIJ processing object
	 */
	public DIJProcessing buildPreprocessing(ModelDescriptor descriptor) {
		return new DIJProcessing(descriptor, true);
	}
	
	/**
	 * Build a DIJ processing object for the post-processing
	 * @param descriptor
	 * 	the info of the rdf.yaml
	 * @return the DIJ processing object
	 */
	public DIJProcessing buildPostprocessing(ModelDescriptor descriptor) {
		return new DIJProcessing(descriptor, false);
	}
}
