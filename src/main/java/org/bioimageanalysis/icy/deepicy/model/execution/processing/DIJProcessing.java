package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.Nd4jToSequence;
import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.nd4j.linalg.api.ndarray.INDArray;

import icy.imagej.ImageJUtil;
import icy.sequence.Sequence;
import ij.ImagePlus;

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
	 * Whether there is another processing specified in the yaml file. IF there is,
	 * it has priority over the DIJ processing and it is not executed
	 */
	private boolean isOtherProcessing = true;
	/**
	 * Map with the inputs to the processing ordered by its corresponding tensor name
	 */
	private HashMap<String, Object> inputMap;
	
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
		isThereOtherProcessing();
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
		this.inputMap = inputMap;
		convertInputsToImageJ();
		return runMacroProcessing();
	}
	
	private HashMap<String, Object> runMacroProcessing() {
		List<TensorSpec> tensors = pre ? descriptor.getInputTensors() : descriptor.getOutputTensors();
		List<String> macroList = pre ? 
				descriptor.getConfig().getDeepImageJ().getPreprocesing().getMacros() : 
					descriptor.getConfig().getDeepImageJ().getPostprocesing().getMacros();
		String modelPath = descriptor.getModelPath();
		for (TensorSpec tt : tensors) {
			if (!(inputMap.get(tt.getName())  instanceof ImagePlus))
				continue;
			ImagePlus im = (ImagePlus) inputMap.get(tt.getName());
			for (String macro : macroList)
			im = runProcessingMacro(im, params.firstPreprocessing, params.developer);
			map = manageInputs(map, false, params, im);
		}
	}
	
	/**
	 * Convert all the inputs of the processing into Ij compatible format
	 */
	private void convertInputsToImageJ() {
		for (Entry<String, Object> entry : inputMap.entrySet()) {
			if (entry.getValue() instanceof Sequence) {
				ImagePlus imPlus = ImageJUtil.convertToImageJImage((Sequence) entry.getValue(), false, null);
				imPlus.show();
				entry.setValue(imPlus);
			} else if (entry.getValue() instanceof Tensor && ((Tensor) entry.getValue()).isImage()) {
				ImagePlus imPlus = 
						ImageJUtil.convertToImageJImage(Nd4jToSequence.build((Tensor) entry.getValue()), false, null);
				imPlus.show();
				entry.setValue(imPlus);
			} else if (entry.getValue() instanceof INDArray && descriptor.findInputTensor((String) entry.getValue()) != null) {
				Sequence seq =
						Nd4jToSequence.build((INDArray) entry.getValue(), 
								descriptor.findInputTensor((String) entry.getValue()).getAxesOrder());
				ImagePlus imPlus = ImageJUtil.convertToImageJImage(seq, false, null);
				imPlus.show();
				entry.setValue(imPlus);
			}
				
		}
	}
}
