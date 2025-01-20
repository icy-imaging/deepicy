/*
 * DeepImageJ
 * 
 * https://deepimagej.github.io/deepimagej/
 * 
 * Reference: DeepImageJ: A user-friendly environment to run deep learning models in ImageJ
 * E. Gomez-de-Mariscal, C. Garcia-Lopez-de-Haro, W. Ouyang, L. Donati, M. Unser, E. Lundberg, A. Munoz-Barrutia, D. Sage. 
 * Submitted 2021.
 * Bioengineering and Aerospace Engineering Department, Universidad Carlos III de Madrid, Spain
 * Biomedical Imaging Group, Ecole polytechnique federale de Lausanne (EPFL), Switzerland
 * Science for Life Laboratory, School of Engineering Sciences in Chemistry, Biotechnology and Health, KTH - Royal Institute of Technology, Sweden
 * 
 * Authors: Carlos Garcia-Lopez-de-Haro and Estibaliz Gomez-de-Mariscal
 *
 */

/*
 * BSD 2-Clause License
 *
 * Copyright (c) 2019-2021, DeepImageJ
 * All rights reserved.
 *	
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *	  this list of conditions and the following disclaimer in the documentation
 *	  and/or other materials provided with the distribution.
 *	
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package org.bioimageanalysis.icy.deepicy.engines;

import java.io.Closeable;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import icy.file.Loader;
import icy.main.Icy;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.apposed.appose.Types;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.bioimageio.description.exceptions.ModelSpecsException;
import io.bioimage.modelrunner.exceptions.LoadEngineException;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.model.Model;
import io.bioimage.modelrunner.model.stardist.Stardist2D;
import io.bioimage.modelrunner.model.stardist.Stardist3D;
import io.bioimage.modelrunner.model.stardist.StardistAbstract;
import io.bioimage.modelrunner.numpy.DecodeNumpy;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;

public class Runner implements Closeable {
	
	private final ModelDescriptor descriptor;
	
	private final Model model;
	
	private StardistAbstract stardistModel;
	
	private boolean closed = false;
	
	private boolean loaded = false;

	private Runner(ModelDescriptor descriptor) {
		this.descriptor = descriptor;
		try {
			if (descriptor.getName().toLowerCase().contains("stardist") 
					&& descriptor.getConfig().getSpecMap().keySet().contains("stardist")
					&& descriptor.getInputTensors().get(0).getAxesOrder().contains("z")) {
				stardistModel = Stardist3D.fromBioimageioModel(descriptor.getModelPath());
				model = null;
				return;
			} else if (descriptor.getName().toLowerCase().contains("stardist") 
					&& descriptor.getConfig().getSpecMap().keySet().contains("stardist")) {
				stardistModel = Stardist2D.fromBioimageioModel(descriptor.getModelPath());
				model = null;
				return;
			}
			this.model = Model.createBioimageioModel(new File(descriptor.getModelPath()).getAbsolutePath(), getClass().getClassLoader());
		} catch (ModelSpecsException | LoadEngineException | IOException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Something has happened, the model wanted does not "
					+ "seem to exist anymore or it has been moved." + System.lineSeparator()
					+ Types.stackTrace(e));
		}
	}

	private Runner(ModelDescriptor descriptor, String enginesPath) {
		this.descriptor = descriptor;
		try {
			if (descriptor.getName().toLowerCase().contains("stardist") 
					&& descriptor.getConfig().getSpecMap().keySet().contains("stardist")
					&& descriptor.getInputTensors().get(0).getAxesOrder().contains("z")) {
				stardistModel = Stardist3D.fromBioimageioModel(descriptor.getModelPath());
				model = null;
				return;
			} else if (descriptor.getName().toLowerCase().contains("stardist") 
					&& descriptor.getConfig().getSpecMap().keySet().contains("stardist")) {
				stardistModel = Stardist2D.fromBioimageioModel(descriptor.getModelPath());
				model = null;
				return;
			}
			this.model = Model.createBioimageioModel(new File(descriptor.getModelPath()).getAbsolutePath(), enginesPath, getClass().getClassLoader());
		} catch (ModelSpecsException | LoadEngineException | IOException e) {
			e.printStackTrace();
			throw new IllegalArgumentException("Something has happened, the model wanted does not "
					+ "seem to exist anymore or it has been moved." + System.lineSeparator()
					+ Types.stackTrace(e));
		}
	}
	
	/**
	 * 
	 * @return the model descriptor
	 */
	public ModelDescriptor getDescriptor() {
		return this.descriptor;
	}
	
	public static Runner create(ModelDescriptor descriptor) {
		return new Runner(descriptor);
	}
	
	public static Runner create(ModelDescriptor descriptor, String enginesPath) {
		return new Runner(descriptor, enginesPath);
	}
	
	public void load() throws LoadModelException {
		if (closed)
			throw new RuntimeException("The model has already been closed");
		if (this.stardistModel == null)
			this.model.loadModel();
		this.loaded = true;
	}
	
	public <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>> 
	List<Tensor<R>> run(List<Tensor<T>> inputTensors) throws FileNotFoundException, ModelSpecsException, 
	RunModelException, IOException, InterruptedException {
		if (closed)
			throw new RuntimeException("The model has already been closed");
		if (model != null && !this.model.isLoaded())
			throw new RuntimeException("Please first load the model");
		else if (this.stardistModel != null && !this.stardistModel.isLoaded())
			throw new RuntimeException("Please first load the model");
		if (model != null)
			return model.runBMZ(inputTensors);
		else {
			List<Tensor<R>> outs = new ArrayList<Tensor<R>>();
			RandomAccessibleInterval<?> rai = stardistModel.predict(inputTensors.get(0).getData()).get("mask");
			Tensor<R> tensor = Tensor.build("mask", rai.numDimensions() == 2 ? "xy" : "xyz", (RandomAccessibleInterval<R>) rai);
			outs.add(tensor);
			return outs;
		}
	}
	
	public <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>> 
	List<Tensor<R>> runOnTestImages() throws FileNotFoundException, ModelSpecsException, RunModelException, IOException {
		LinkedHashMap<TensorSpec, String> testInputs = getTestInputs();
		LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> inputRais = displayTestInputs(testInputs);
		List<Tensor<T>> inputTensors = createTestTensorList(inputRais);
		return model.runBMZ(inputTensors);
	}
	
	private  <T extends RealType<T> & NativeType<T>> 
	List<Tensor<T>> createTestTensorList(LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> inputRais){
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
			} else if (model != null){
				Sequence imp = Loader.loadSequence(input.getValue(), 0, true);
				rai = SequenceRaiManager.convert(imp, input.getKey().getAxesOrder());
				SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(imp));
			} else if (model == null && this.stardistModel instanceof Stardist3D) {
				Sequence imp = Loader.loadSequence(input.getValue(), 0, true);
				rai = SequenceRaiManager.convert(imp, "xy");
				SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(imp));
			} else {
				Sequence imp = Loader.loadSequence(input.getValue(), 0, true);
				rai = SequenceRaiManager.convert(imp, "xyz");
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
				ff = new File(model.getModelFolder() + File.separator + sampleFile);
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
		if (model != null)
			model.close();
		else if (this.stardistModel != null)
			stardistModel.close();
		closed = true;
		loaded = false;		
	}
}
