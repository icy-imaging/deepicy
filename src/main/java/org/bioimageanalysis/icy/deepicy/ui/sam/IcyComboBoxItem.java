package org.bioimageanalysis.icy.deepicy.ui.sam;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;

import ai.nets.samj.gui.components.ComboBoxItem;
import icy.sequence.Sequence;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.util.Cast;

public class IcyComboBoxItem extends ComboBoxItem {

	public IcyComboBoxItem(int uniqueID, Object seq) {
		super(uniqueID, seq);
	}
	
	public IcyComboBoxItem() {
		super();
	}

	@Override
	public String getImageName() {
		return ((Sequence) this.getValue()).getName();
	}

	@Override
	public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> getImageasImgLib2() {
		return Cast.unchecked(SequenceToImgLib2.build((Sequence) this.getValue(), "yxc"));
	}


}
