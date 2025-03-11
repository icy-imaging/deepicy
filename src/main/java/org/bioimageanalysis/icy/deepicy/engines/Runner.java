
package org.bioimageanalysis.icy.deepicy.engines;

import java.io.Closeable;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import icy.file.Loader;
import icy.main.Icy;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.bioimageio.description.exceptions.ModelSpecsException;
import io.bioimage.modelrunner.exceptions.LoadEngineException;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.model.BaseModel;
import io.bioimage.modelrunner.model.java.BioimageIoModelJava;
import io.bioimage.modelrunner.model.special.stardist.Stardist2D;
import io.bioimage.modelrunner.model.special.stardist.StardistAbstract;
import io.bioimage.modelrunner.numpy.DecodeNumpy;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;

public class Runner implements Closeable {
	
	private final ModelDescriptor descriptor;
	
	private final BaseModel model;
		
	private boolean closed = false;
	
	private boolean loaded = false;

	private Runner(ModelDescriptor descriptor) throws IOException, ModelSpecsException, LoadEngineException {
		this.descriptor = descriptor;
		if (descriptor.getModelFamily().equals(ModelDescriptor.STARDIST)) {
			model = StardistAbstract.fromBioimageioModel(descriptor);
		} else if (descriptor.getModelFamily().equals(ModelDescriptor.BIOIMAGEIO)) {
			model = BioimageIoModelJava.createBioimageioModel(descriptor.getModelPath());
		} else {
			throw new IllegalArgumentException("Model not supported");
		}
	}

	private Runner(ModelDescriptor descriptor, String enginesPath) 
			throws IOException, ModelSpecsException, LoadEngineException {
		this.descriptor = descriptor;
		if (descriptor.getModelFamily().equals(ModelDescriptor.STARDIST)) {
			model = Stardist2D.fromBioimageioModel(descriptor);
		} else if (descriptor.getModelFamily().equals(ModelDescriptor.BIOIMAGEIO)) {
			model = BioimageIoModelJava.createBioimageioModel(descriptor.getModelPath(), enginesPath);
		} else {
			throw new IllegalArgumentException("Model not supported");
		}
	}
	
	/**
	 * 
	 * @return the model descriptor
	 */
	public ModelDescriptor getDescriptor() {
		return this.descriptor;
	}
	
	public static Runner create(ModelDescriptor descriptor) throws IOException, ModelSpecsException, LoadEngineException {
		return new Runner(descriptor);
	}
	
	public static Runner create(ModelDescriptor descriptor, String enginesPath) throws IOException, ModelSpecsException, LoadEngineException {
		return new Runner(descriptor, enginesPath);
	}
	
	public void load() throws LoadModelException {
		if (closed)
			throw new RuntimeException("The model has already been closed");
		this.model.loadModel();
		this.loaded = true;
	}
	
	public <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>> 
	List<Tensor<R>> run(List<Tensor<T>> inputTensors) throws FileNotFoundException, ModelSpecsException, 
	RunModelException, IOException, InterruptedException {
		if (closed)
			throw new RuntimeException("The model has already been closed");
		if (!this.model.isLoaded())
			throw new RuntimeException("Please first load the model");
		return model.run(inputTensors);
	}
	
	public <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>> 
	List<Tensor<R>> runOnTestImages() throws FileNotFoundException, ModelSpecsException, RunModelException, 
	IOException, InterruptedException {
		LinkedHashMap<TensorSpec, String> testInputs = getTestInputs();
		LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> inputRais = displayTestInputs(testInputs);
		List<Tensor<T>> inputTensors = createTestTensorList(inputRais);
		return run(inputTensors);
	}
	
	private  <T extends RealType<T> & NativeType<T>> 
	List<Tensor<T>> createTestTensorList(LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> inputRais) {
		return inputRais.entrySet().stream()
				.map(ee -> Tensor.build(ee.getKey().getName(), ee.getKey().getAxesOrder(), ee.getValue()))
				.collect(Collectors.toList());
	}
	
	private <T extends RealType<T> & NativeType<T>>
	LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> displayTestInputs(LinkedHashMap<TensorSpec, String> testInputs) {
		LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> inputRais = new LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>>();
		for (Entry<TensorSpec, String> input : testInputs.entrySet()) {
			RandomAccessibleInterval<T> rai;
			if (input.getValue().endsWith(".npy")) {
				try {
					rai = DecodeNumpy.loadNpy(input.getValue());
					Sequence image = SequenceRaiManager.convert(rai, input.getKey().getAxesOrder());
					SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(image));
				} catch (IOException e) {
					throw new RuntimeException("Unexpected error reading .npy file.");
				}
			} else {
				Sequence imp = Loader.loadSequence(input.getValue(), 0, true);
				rai = SequenceRaiManager.convert(imp, input.getKey().getAxesOrder());
				SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(imp));
			}
			inputRais.put(input.getKey(), rai);
		}
		return inputRais;
	}
	
	private LinkedHashMap<TensorSpec, String> getTestInputs() {
		LinkedHashMap<TensorSpec, String> testInputs = new LinkedHashMap<TensorSpec, String>();
		for (TensorSpec tt : this.descriptor.getInputTensors()) {
			String sampleFile = tt.getTestTensorName();
			if (sampleFile == null || model == null)
				sampleFile = tt.getSampleTensorName();
			if (sampleFile == null)
				throw new RuntimeException("Sample/Test files for input tensor '" + tt.getName() + "' are missing, please download them.");
			File ff = new File(sampleFile);
			if (!ff.isFile())
				ff = new File(descriptor.getModelPath() + File.separator + sampleFile);
			if (!ff.isFile())
				throw new RuntimeException("Sample/Test files for input tensor '" + tt.getName() + "' are missing, please download them.");
			testInputs.put(tt, ff.getAbsolutePath());
		}
		return testInputs;
	}
	
	public boolean isClosed() {
		return this.closed;
	}
	
	public boolean isLoaded() {
		if (this.isClosed())
			return false;
		return this.loaded;
	}

	@Override
	public void close() throws IOException {
		model.close();
		closed = true;
		loaded = false;		
	}
}
