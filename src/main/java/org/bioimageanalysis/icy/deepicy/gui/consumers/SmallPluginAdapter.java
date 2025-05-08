package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.io.File;
import java.util.List;

import javax.swing.JComponent;

import org.bioimageanalysis.icy.Icy;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import io.bioimage.modelrunner.gui.custom.ConsumerInterface;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.view.Views;
import org.bioimageanalysis.icy.gui.listener.ActiveSequenceListener;
import org.bioimageanalysis.icy.model.sequence.Sequence;
import org.bioimageanalysis.icy.model.sequence.SequenceEvent;
import org.bioimageanalysis.icy.model.sequence.SequenceListener;

/**
 * @author Carlos Garcia
 */
public abstract class SmallPluginAdapter extends ConsumerInterface implements ActiveSequenceListener, SequenceListener {
	
	private Sequence focusedSequence;

	public abstract void setComponents(List<JComponent> components);

	public abstract void setVarNames(List<String> componentNames);
	
	protected abstract void changeOnFocusGained(Sequence imp);
	
	public SmallPluginAdapter() {
		Icy.getMainInterface().addActiveSequenceListener(this);
	}

	@Override
	public String getModelsDir() {
		return new File("models").getAbsolutePath();
	}

	@Override
	public <T extends RealType<T> & NativeType<T>> void display(RandomAccessibleInterval<T> rai, String axes,
			String name) {
		Sequence imp = SequenceRaiManager.convert(rai, axes);
		imp.setName(name);
		Icy.getMainInterface().addSequence(imp);
	}

	@Override
	public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> getFocusedImageAsRai() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if (imp == null)
			return null;
		RandomAccessibleInterval<T> rai = 
				SequenceRaiManager.convert(imp, "xyczb");
		// We only allow multichannel, single slice images. If there are several frames, 
		// they will be processed sequentially
		if (imp.getDimension5D().sizeT == 1) {
			return Views.hyperSlice(Views.hyperSlice(rai, 4, 0), 3, 0);
		}
		return Views.hyperSlice(rai, 3, 0);
	}

	@Override
	public Object getFocusedImage() {
		return Icy.getMainInterface().getActiveSequence();
	}

	@Override
	public String getFocusedImageName() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if(imp == null)
			return null;
		return imp.getName();
	}

	@Override
	public Integer getFocusedImageChannels() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if(imp == null)
			return null;
		return imp.getDimension5D().sizeC;
	}

	@Override
	public Integer getFocusedImageSlices() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if(imp == null)
			return null;
		return imp.getDimension5D().sizeZ;
	}

	@Override
	public Integer getFocusedImageFrames() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if(imp == null)
			return null;
		return imp.getDimension5D().sizeT;
	}

	@Override
	public Integer getFocusedImageWidth() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if(imp == null)
			return null;
		return imp.getWidth();
	}

	@Override
	public Integer getFocusedImageHeight() {
		Sequence imp = Icy.getMainInterface().getActiveSequence();
		if(imp == null)
			return null;
		return imp.getDimension5D().sizeY;
	}

	@Override
	public void sequenceActivated(Sequence sequence) {
		if (focusedSequence != null)
			focusedSequence.removeListener(this);
		changeOnFocusGained(sequence);
		sequence.addListener(this);
		focusedSequence = sequence;
	}

	@Override
	public void sequenceChanged(SequenceEvent event) {
		changeOnFocusGained(event.getSequence());
	}

	@Override
	public void sequenceDeactivated(Sequence sequence) {
		
	}

	@Override
	public void activeSequenceChanged(SequenceEvent event) {
	}

	@Override
	public void sequenceClosed(Sequence sequence) {		
	}
}
