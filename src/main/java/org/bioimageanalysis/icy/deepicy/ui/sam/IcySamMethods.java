package org.bioimageanalysis.icy.deepicy.ui.sam;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import ai.nets.samj.gui.components.ComboBoxItem;
import ai.nets.samj.ui.ExternalMethodsInterface;
import icy.main.Icy;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;

public class IcySamMethods implements ExternalMethodsInterface {

	@Override
	public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> getImageMask(File file) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<ComboBoxItem> getListOfOpenImages() {
		return Icy.getMainInterface().getSequences().stream()
				.map(im -> new IcyComboBoxItem(im.getId(), (Object) im))
				.collect(Collectors.toList());
	}

}
