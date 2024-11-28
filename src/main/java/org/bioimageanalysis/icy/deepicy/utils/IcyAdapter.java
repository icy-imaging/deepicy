package org.bioimageanalysis.icy.deepicy.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.bioimageanalysis.icy.deepicy.gui.adapter.ImageAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import icy.main.Icy;
import icy.sequence.Sequence;

import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import plugins.tinevez.imglib2icy.ImgLib2IcyFunctions;

public class IcyAdapter implements ImageAdapter {

	@Override
	public <T extends RealType<T> & NativeType<T>> List<Tensor<T>> getInputTensors(ModelDescriptor descriptor) {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		List<Tensor<T>> list = Arrays.asList(buildTensor(imp, descriptor.getInputTensors().get(0)));
		return list;
	}
	
	@Override
	public <T extends RealType<T> & NativeType<T>> List<Tensor<T>> 
	convertToInputTensors(Map<String, Object> inputs, ModelDescriptor descriptor) {
		List<Tensor<T>> inputTensors = new ArrayList<Tensor<T>>();
		for (TensorSpec tt : descriptor.getInputTensors()) {
			Object im = inputs.get(tt.getName());
			if (im == null)
				throw new IllegalArgumentException("Missing input tensor: " + tt.getName());
			else if (!(im instanceof Sequence))
				throw new IllegalArgumentException("Input object should be a Sequence: " + tt.getName());
			Sequence imp = (Sequence) im;
			inputTensors.add(buildTensor(imp, tt));
		}
		return inputTensors;
	}
	
	private static <T extends RealType<T> & NativeType<T>> Tensor<T> buildTensor(Sequence imp, TensorSpec tensorSpec) {
		RandomAccessibleInterval<T> rai = ImgLib2IcyFunctions.wrap(imp);
		String axesOrder = "xy";
		if (imp.getDimension5D().getSizeC() != 1)
			axesOrder += "c";
		if (imp.getDimension5D().sizeZ != 1)
			axesOrder += "z";
		if (imp.getDimension5D().sizeT != 1)
			axesOrder += "b";
		RandomAccessibleInterval<T> nRai = SequenceRaiManager.permute(rai, axesOrder, tensorSpec.getAxesOrder());
		return Tensor.build(tensorSpec.getName(), tensorSpec.getAxesOrder(), nRai);
	}

}
