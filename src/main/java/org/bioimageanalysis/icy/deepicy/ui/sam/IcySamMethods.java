package org.bioimageanalysis.icy.deepicy.ui.sam;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import sc.fiji.samj.ui.ExternalMethodsInterface;

public class IcySamMethods implements ExternalMethodsInterface {

	@Override
	public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> getImageMask(File file) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<String> getListOfOpenImages() {
		return Arrays.asList(new String[] {"select image"});
	}

}
