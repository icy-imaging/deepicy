package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.awt.Frame;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.Nd4jToSequence;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToNd4j;
import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.nd4j.linalg.api.ndarray.INDArray;

import icy.imagej.ImageJUtil;
import icy.sequence.Sequence;
import ij.IJ;
import ij.ImagePlus;
import ij.WindowManager;
import ij.measure.ResultsTable;
import ij.text.TextWindow;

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
	
	public HashMap<String, Object> execute(HashMap<String, Object> inputMap) throws Exception {
		if (this.isOtherProcessing)
			throw new IllegalArgumentException("This model requires DeepImageJ processing that uses external Java code."
					+ " At the moment, the only processing compatible with DeepIcy from DeepImageJ are the "
					+ "ones using Macro language.");
		this.inputMap = inputMap;
		convertInputsToImageJ();
		return runMacroProcessing();
	}
	
	private HashMap<String, Object> runMacroProcessing() throws Exception {
		List<TensorSpec> tensors = pre ? descriptor.getInputTensors() : descriptor.getOutputTensors();
		List<String> macroList = pre ? 
				descriptor.getConfig().getDeepImageJ().getPreprocesing().getMacros() : 
					descriptor.getConfig().getDeepImageJ().getPostprocesing().getMacros();
		String modelPath = descriptor.getModelPath();
		HashMap<String, Object> map = new HashMap<String, Object>();
		for (TensorSpec tt : tensors) {
			if (inputMap.get(tt.getName()) == null || !(inputMap.get(tt.getName())  instanceof ImagePlus)
					|| tt.getType().equals("image"))
				continue;
			ImagePlus im = (ImagePlus) inputMap.get(tt.getName());
			for (String macro : macroList) {
				im = runProcessingMacro(im, modelPath + File.separator + macro);
				map = manageInputs(map, false, im);
			}
		}
		return map;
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

	private static ImagePlus runProcessingMacro(ImagePlus img, String macroPath) throws Exception {
		WindowManager.setTempCurrentImage(img);
		String aborted = "";
		try {
			aborted = IJ.runMacroFile(macroPath);
		} catch (Exception ex) {
			aborted = "[aborted]";
		}
		
		if (aborted == "[aborted]") {
			throw new Exception("Error executing ImageJ Macro from file: " + macroPath);
		}
		
		ImagePlus result = WindowManager.getCurrentImage();
		// If the macro opens the image, close it
		/* TODO remove
		 if (result.isVisible())
			result.getWindow().dispose();
			
		 */
		return result;
	}
	
	/**
	 * Updates the map containing the inputs. In principle, this is used only if there has not
	 * beeen Java processing before (Java processing should already output a map). 
	 * This method assumes that each model input has an ImageJ object associated. Except for
	 * the main image, where if it is not named correctly, assumes it is the originally referenced
	 * image (line 62).
	 */
	private HashMap<String, Object> manageInputs(HashMap<String, Object> map, boolean lastStep, ImagePlus im) {
		/*for (DijTensor tensor : params.inputList) {
			if (tensor.tensorType == "image") {
				ImagePlus inputImage = WindowManager.getImage(tensor.name);
				if (inputImage != null) {
					map.put(tensor.name, inputImage);
		        } else if (map.get(tensor.name) == null && im != null) {
					map.put(tensor.name, im);
		        } else if (map.get(tensor.name) == null && im == null && lastStep) {
		        	im = WindowManager.getCurrentImage();
		        	if (im == null) {
			        	im = WindowManager.getTempCurrentImage();
		        	}
					map.put(tensor.name, im);
		        }
			} else if (tensor.tensorType == "parameter") {
				Frame f = WindowManager.getFrame(tensor.name);
		        if (f!=null && (f instanceof TextWindow)) {
		        	 ResultsTable inputTable = ((TextWindow)f).getResultsTable();
					map.put(tensor.name, inputTable);
		        } else if (map.get(tensor.name) == null && lastStep){
		        	IJ.error("There is no ResultsTable named: " + tensor.name + ".\n" +
		        			"There should be as it is one of the inputs required\n"
		        			+ "by the model.");
		        	return null;
		        }
			}
		}
		return map;*/
		return null;
	}
	
	/**
	 * Convert all the ImageJ objects into Icy objects and close them.
	 */
	private void finalizeImageJProcessing() {
		 List<TensorSpec> tts = pre ? this.descriptor.getInputTensors() : this.descriptor.getOutputTensors();
		for (Entry<String, Object> entry : inputMap.entrySet()) {
			if (entry.getValue() instanceof ImagePlus) {
				Sequence seq = ImageJUtil.convertToIcySequence((ImagePlus) entry.getValue(), null);
				if (pre && this.descriptor.findInputTensor(entry.getKey()) != null){
					entry.setValue(SequenceToNd4j.build(seq, descriptor.findInputTensor(entry.getKey()).getAxesOrder()));
				} else if (!pre && this.descriptor.findOutputTensor(entry.getKey()) != null){
					entry.setValue(SequenceToNd4j.build(seq, descriptor.findOutputTensor(entry.getKey()).getAxesOrder()));
				} else {
					entry.setValue(seq);
				}
			}
			
		}
	}
	
}
