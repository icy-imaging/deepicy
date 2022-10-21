package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.awt.Frame;
import java.awt.Window;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.ImgLib2ToSequence;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.deepimagej.ImgLib2ToResultsTable;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.deepimagej.ResultsTableToImgLib2;
import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;

import icy.imagej.ImageJUtil;
import icy.sequence.Sequence;
import ij.IJ;
import ij.ImagePlus;
import ij.WindowManager;
import ij.measure.ResultsTable;
import ij.text.TextWindow;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.real.FloatType;

/** TODO Using macros is quite unstable due to the Macro characteristics, they are
 * difficult to encapsulate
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
	private Map<String, Object> inputMap;
	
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
	public static DIJProcessing buildPreprocessing(ModelDescriptor descriptor) {
		return new DIJProcessing(descriptor, true);
	}
	
	/**
	 * Build a DIJ processing object for the post-processing
	 * @param descriptor
	 * 	the info of the rdf.yaml
	 * @return the DIJ processing object
	 */
	public static DIJProcessing buildPostprocessing(ModelDescriptor descriptor) {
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
	
	/**
	 * Execute the DIJ processing in the wanted map
	 * @param inputMap
	 * 	map contianing the inputs for processing
	 * @return output map with the results of processing
	 * @throws Exception if the model needs Java processing whihc is not supported at the moment
	 * 	or if there is any error applying the macros
	 */
	public Map<String, Object> execute(Map<String, Object> inputMap) throws Exception {
		if (this.isOtherProcessing || this.getMacrosList().size() == 0)
			return inputMap;
		if ((pre && this.descriptor.getConfig().getDeepImageJ().getPreprocesing().containsJava())
				|| (!pre && this.descriptor.getConfig().getDeepImageJ().getPostprocesing().containsJava()))
			throw new IllegalArgumentException("This model requires DeepImageJ processing that uses external Java code."
					+ " At the moment, the only processing compatible with DeepIcy from DeepImageJ are the "
					+ "ones using Macro language.");
		this.inputMap = inputMap;
		convertInputsToImageJ();
		return runMacroProcessing();
	}
	
	/**
	 * Run the macro processing on the inputs to the processing
	 * @return a map with the outputs of the processing
	 * @throws Exception if there is an error running the macros
	 */
	private Map<String, Object> runMacroProcessing() throws Exception {
		List<TensorSpec> tensors = getTensorsForProcessing();
		List<String> macroList = getMacrosList();
		Map<String, Object> map = new HashMap<String, Object>();
		ImagePlus im = null;
		for (TensorSpec tt : tensors) {
			if (inputMap.get(tt.getName()) == null || !(inputMap.get(tt.getName())  instanceof ImagePlus)
					|| !tt.getType().equals("image"))
				continue;
			im = (ImagePlus) inputMap.get(tt.getName());
			if (im != null)
				break;
		}
		for (String macro : macroList) {
			im = runProcessingMacro(im, descriptor.getModelPath() + File.separator + macro);
			map = manageOutputs(map, im);
		}
		map = fillMissingOutputs(map, im);
		finalizeImageJProcessing(map);
		return map;
	}
	
	/**
	 * Convert all the inputs of the processing into Ij compatible format
	 * @throws InterruptedException 
	 */
	private void convertInputsToImageJ() throws InterruptedException {
		for (Entry<String, Object> entry : inputMap.entrySet()) {
			if (entry.getValue() instanceof Sequence) {
				ImagePlus imPlus = ImageJUtil.convertToImageJImage((Sequence) entry.getValue(), false, null);
				imPlus.show();
				entry.setValue(imPlus);
			} else if (entry.getValue() instanceof Tensor && ((Tensor) entry.getValue()).isImage()) {
				ImagePlus imPlus = 
						ImageJUtil.convertToImageJImage(ImgLib2ToSequence.build((Tensor) entry.getValue()), false, null);
				imPlus.show();
				((Tensor) entry.getValue()).close();
				entry.setValue(imPlus);
			} else if (entry.getValue() instanceof Tensor && !((Tensor) entry.getValue()).isImage()) {
				ResultsTable table = ImgLib2ToResultsTable.build((Tensor) entry.getValue());
				table.show(((Tensor) entry.getValue()).getName());
				((Tensor) entry.getValue()).close();
				entry.setValue(table);
			} else if (entry.getValue() instanceof RandomAccessibleInterval
					 && descriptor.findOutputTensor((String) entry.getKey()) != null
					 && descriptor.findOutputTensor((String) entry.getKey()).getType().equals("image")) {
				Sequence seq =
						ImgLib2ToSequence.build((RandomAccessibleInterval) entry.getValue(), 
								descriptor.findInputTensor((String) entry.getKey()).getAxesOrder());
				ImagePlus imPlus = ImageJUtil.convertToImageJImage(seq, false, null);
				imPlus.show();
				entry.setValue(imPlus);
			} else if (entry.getValue() instanceof RandomAccessibleInterval
					 && descriptor.findOutputTensor((String) entry.getKey()) != null
					 && !descriptor.findOutputTensor((String) entry.getKey()).getType().equals("image")) {
				ResultsTable table =
						ImgLib2ToResultsTable.build((RandomAccessibleInterval) entry.getValue(), 
								descriptor.findInputTensor((String) entry.getKey()).getAxesOrder());
				table.show(descriptor.findInputTensor((String) entry.getKey()).getName());
				entry.setValue(table);
			}
		}
	}

	/**
	 * Run processing macro on the corresponding ImagePlus
	 * 
	 * @param img
	 * 	image where the macro will be executed on
	 * @param macroPath
	 * 	path to macro file
	 * @return result image of the macro execution
	 * @throws Exception if there is any error running the macro
	 */
	public static ImagePlus runProcessingMacro(ImagePlus img, String macroPath) throws Exception {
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
		/* TODO remove after checking headless
		 if (result.isVisible())
			result.getWindow().dispose();
			
		 */
		return result;
	}
	
	/**
	 * Updates the map containing the inputs. In principle, this is used only if there has not
	 * been Java processing before (Java processing should already output a map). 
	 * This method assumes that each model input has an ImageJ object associated. Except for
	 * the main image, where if it is not named correctly, assumes it is the originally referenced
	 * image (line 62).
	 * 
	 * @param map
	 * 	outputs map
	 * @param im
	 * 	output image of the last processing
	 * @return map with the outputs of processing
	 */
	private Map<String, Object> manageOutputs(Map<String, Object> map, ImagePlus im) {
		List<TensorSpec> tts = pre ? this.descriptor.getInputTensors() : this.descriptor.getOutputTensors();
		for (TensorSpec tt : tts) {
			if (tt.getType().contentEquals("image")) {
				ImagePlus inputImage = WindowManager.getImage(tt.getName());
				if (inputImage != null) {
					map.put(tt.getName(), inputImage);
		        } else if (map.get(tt.getName()) == null && im != null) {
					map.put(tt.getName(), im);
		        }
			} else if (!tt.getType().contentEquals("image")) {
				Frame f = WindowManager.getFrame(tt.getName());
		        if (f!=null && (f instanceof TextWindow)) {
		        	 ResultsTable inputTable = ((TextWindow)f).getResultsTable();
					map.put(tt.getName(), inputTable);
		        }
			}
		}
		return map;
	}
	
	/**
	 * Updates the map containing the processing outputs at the end of execution.
	 * In principle, this is used only if there has not
	 * been Java processing before (Java processing should already output a map). 
	 * This method assumes that each model input has an ImageJ object associated. Except for
	 * the main image, where if it is not named correctly, assumes it is the originally referenced
	 * image (line 62).
	 * 
	 * @param map
	 * 	outputs map
	 * @param im
	 * 	output image of the last processing
	 * @return map with the outputs of processing
	 */
	private Map<String, Object> fillMissingOutputs(Map<String, Object> map, ImagePlus im) {
		List<TensorSpec> tts = this.getTensorsForProcessing();
		for (TensorSpec tt : tts) {
			if (tt.getType().contentEquals("image")) {
				if (map.get(tt.getName()) == null && im == null && inputMap.get(tt.getName()) != null) {
		        	map.put(tt.getName(), inputMap.get(tt.getName()));
		        } else if (map.get(tt.getName()) == null && im == null) {
		        	im = WindowManager.getCurrentImage();
		        	if (im == null) {
			        	im = WindowManager.getTempCurrentImage();
		        	}
					map.put(tt.getName(), im);
		        }
			} else if (!tt.getType().contentEquals("image")) {
				if (map.get(tt.getName()) == null && inputMap.get(tt.getName()) != null) {
		        	map.put(tt.getName(), inputMap.get(tt.getName()));
		        } else if (map.get(tt.getName()) == null){
		        	IJ.error("There is no ResultsTable named: " + tt.getName() + ".\n" +
		        			"There should be as it is one of the inputs required\n"
		        			+ "by the model.");
		        	return null;
		        }
			}
		}
		copyMissingInputs(map);
		return map;
	}
	
	/**
	 * Convert all the ImageJ objects into Icy objects and close them.
	 * @throws InterruptedException 
	 */
	private void finalizeImageJProcessing(Map<String, Object> map) throws InterruptedException {
		List<TensorSpec> tts = this.getTensorsForProcessing();
		convertMapIntoIcyAndDeleteIJ(map, tts);
		deleteIJ();
	}
	
	/**
	 * Copy the missing inputs from the input map into the output map
	 * @param map
	 * 	map with outputs
	 */
	private void copyMissingInputs(Map<String, Object> map) {
		for (String kk : this.inputMap.keySet()) {
			if (!map.keySet().contains(kk))
				map.put(kk, inputMap.get(kk));
		}
	}
	
	/**
	 * method that converts all the ImagePlus objects of the map into Icy Sequence objects
	 * or Tensors if they are in the tensors list
	 * @param map
	 * 	map with objects to be converted
	 * @param tensors
	 * 	list of tensors of interest
	 * @throws InterruptedException 
	 */
	private static < T extends RealType< T > & NativeType< T > > void convertMapIntoIcyAndDeleteIJ(Map<String, Object> map, List<TensorSpec> tensors) throws InterruptedException {
		for (Entry<String, Object> entry : map.entrySet()) {
			if (entry.getValue() instanceof ImagePlus) {
				ImagePlus im = (ImagePlus) entry.getValue();
				Sequence seq = ImageJUtil.convertToIcySequence(im, null);
				if (ModelDescriptor.findTensorInList(entry.getKey(), tensors) != null) {
					RandomAccessibleInterval<T> arr = (RandomAccessibleInterval<T>) SequenceToImgLib2.build(seq, ModelDescriptor.findTensorInList(entry.getKey(), tensors).getAxesOrder());
					entry.setValue(Tensor.build(entry.getKey(), ModelDescriptor.findTensorInList(entry.getKey(), tensors).getAxesOrder(), arr));
				} else {
					entry.setValue(seq);
				}
				im.changes = false;
				im.close();
			} else if (entry.getValue() instanceof ResultsTable) {
				ResultsTable table = (ResultsTable) entry.getValue();
				if (ModelDescriptor.findTensorInList(entry.getKey(), tensors) != null) {
					RandomAccessibleInterval<FloatType> arr = ResultsTableToImgLib2.build(table, ModelDescriptor.findTensorInList(entry.getKey(), tensors).getAxesOrder());
					Tensor tt = Tensor.build(entry.getKey(), ModelDescriptor.findTensorInList(entry.getKey(), tensors).getAxesOrder(), arr);
					tt.setIsImage(false);
					entry.setValue(tt);
				} else {
					RandomAccessibleInterval<FloatType> arr = ResultsTableToImgLib2.build(table, "brc");
					Tensor tt = Tensor.build(entry.getKey(), "brc", arr);
					tt.setIsImage(false);
					entry.setValue(tt);
				}
			}
		}
	}
	
	/**
	 * method that converts all the ImagePlus objects of the map into Icy Sequence objects
	 * or Tensors if they are in the tensors list
	 * @param map
	 * 	map with objects to be converted
	 * @param tensors
	 * 	list of tensors of interest
	 */
	private void deleteIJ() {
		for (Entry<String, Object> entry : inputMap.entrySet()) {
			if (entry.getValue() instanceof ImagePlus) {
				ImagePlus im = (ImagePlus) entry.getValue();
				im.changes = false;
				im.close();
			} else {
				entry.setValue(null);
			}
		}
		ImagePlus currentIm = WindowManager.getCurrentImage();
		if (currentIm != null) {
			currentIm.changes = false;
			currentIm.close();
		}
		String[] titles = WindowManager.getImageTitles();
		for (String tit : titles) {
			ImagePlus im = WindowManager.getImage(tit);
			if (im != null) {
				im.changes = false;
				im.close();
			}
		}
		Window activeWin = WindowManager.getActiveWindow();
		if (activeWin != null)
			activeWin.dispose();
	}
	
	/**
	 * Get the list of input or output macros depending on whether it is pre or post-processing
	 * @return
	 */
	private List<String> getMacrosList() {
		return pre ? descriptor.getConfig().getDeepImageJ().getPreprocesing().getMacros() : 
					descriptor.getConfig().getDeepImageJ().getPostprocesing().getMacros();
	}
	
	/**
	 * Get the list of input or output tensors depending on whether it is pre or post-processing
	 * @return
	 */
	private List<TensorSpec> getTensorsForProcessing(){
		return pre ? this.descriptor.getInputTensors() : this.descriptor.getOutputTensors();
	}
	
}
