package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.util.HashMap;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement;

import icy.imagej.ImageJUtil;
import icy.main.Icy;

/**
 * Class that handles and executes DIJ pre and post processing on images using Macros.
 * This processing will only be executed if there is no other processing
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class DIJMacroProcessing {

	/**
	 * Info of the model contained in the rdf.yaml file
	 */
	private ModelDescriptor descriptor;
	/**
	 * Whether the object is built for pre- or post-processing
	 */
	private boolean pre;
	/**
	 * Whether there is another processing specified in the yaml file. IF there is,
	 * it has priority over the DIJ processing and it is not executed
	 */
	private boolean isOtherProcessing = true;
	
	/**
	 * Create processing object
	 * @param descriptor
	 * 	info of the model
	 * @param pre
	 * 	whether object represents pre or post-processing
	 */
	private DIJMacroProcessing(ModelDescriptor descriptor, boolean pre) {
		this.descriptor = descriptor;
		this.pre = pre;
		isThereOtherProcessing();
	}
	
	/**
	 * Build a DIJ processing object for the pre-processing
	 * @param descriptor
	 * 	the info of the rdf.yaml
	 * @return the DIJ processing object
	 */
	public DIJMacroProcessing buildPreprocessing(ModelDescriptor descriptor) {
		return new DIJMacroProcessing(descriptor, true);
	}
	
	/**
	 * Build a DIJ processing object for the post-processing
	 * @param descriptor
	 * 	the info of the rdf.yaml
	 * @return the DIJ processing object
	 */
	public DIJMacroProcessing buildPostprocessing(ModelDescriptor descriptor) {
		return new DIJMacroProcessing(descriptor, false);
	}
	
	/**
	 * Check whether there is another processing of higher priority 
	 * specified in the rdf.yaml
	 */
	private void isThereOtherProcessing() {
		if (pre)
			isThereOtherPreprocessing();
		else
			isThereOtherPostprocessing();
	}
	
	/**
	 * Check whether there is another pre-processing of higher priority 
	 * specified in the rdf.yaml
	 */
	private void isThereOtherPreprocessing() {
		isOtherProcessing = descriptor.getInputTensors().stream()
			.filter(tt -> tt.getPreprocessing() != null && tt.getPreprocessing().size() > 0)
			.collect(Collectors.toList()).size() > 0;
	}
	
	/**
	 * Check whether there is another pre-processing of higher priority 
	 * specified in the rdf.yaml
	 */
	private void isThereOtherPostprocessing() {
		isOtherProcessing = descriptor.getOutputTensors().stream()
				.filter(tt -> tt.getPostprocessing() != null && tt.getPostprocessing().size() > 0)
				.collect(Collectors.toList()).size() > 0;
	}
	
	public HashMap<String, Object> execute(HashMap<String, Object> inputMap) {
		if (this.isOtherProcessing)
			throw new IllegalArgumentException("This model requires DeepImageJ processing that uses external Java code."
					+ " At the moment, the only processing compatible with DeepIcy from DeepImageJ are the "
					+ "ones using Macro language.");
		ImageJUtil.convertToImageJImage(null, false, null);
		return null;
	}
}
