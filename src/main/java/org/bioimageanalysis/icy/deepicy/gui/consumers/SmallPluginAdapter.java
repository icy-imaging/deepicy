/*
 * Copyright (c) 2010-2026. Institut Pasteur.
 *
 * This file is part of Icy.
 * Icy is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Icy is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Icy. If not, see <https://www.gnu.org/licenses/>.
 */

package org.bioimageanalysis.icy.deepicy.gui.consumers;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.extension.kernel.roi.roi2d.ROI2DRectangle;
import fr.icy.gui.listener.ActiveSequenceListener;
import fr.icy.model.sequence.Sequence;
import fr.icy.model.sequence.SequenceEvent;
import fr.icy.model.sequence.SequenceListener;
import fr.icy.shared.logging.CustomLevel;
import io.bioimage.modelrunner.gui.custom.ConsumerInterface;
import io.bioimage.modelrunner.model.detection.Detection;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import javax.swing.*;
import java.io.File;
import java.util.List;
import java.util.logging.Logger;

/**
 * @author Carlos Garcia
 */
public abstract class SmallPluginAdapter extends ConsumerInterface implements ActiveSequenceListener, SequenceListener {
    private static final Logger LOGGER = Logger.getLogger(SmallPluginAdapter.class.getName());

    protected Sequence selectedImage;

    protected boolean timeIsBatch;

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
    public <T extends RealType<T> & NativeType<T>> void displayImage(RandomAccessibleInterval<T> rai, String axes,
                                                                     String name) {
        Sequence imp = SequenceRaiManager.convert(rai, axes);
        imp.setName(name);
        Icy.getMainInterface().addSequence(imp);
    }

    @Override
    public void displayDetections(List<Detection> detections) {
        for (Detection detect : detections) {
            int b = detect.getBatchIndex();
            if (!timeIsBatch && b != selectedImage.getPositionZ() && b != selectedImage.getPositionT()) {
                selectedImage.setPositionZ(b);
                selectedImage.setPositionT(0);
            }
            else if (timeIsBatch && b != selectedImage.getPositionT()) {
                selectedImage.setPositionT(b);
                selectedImage.setPositionZ(0);
            }
            ROI2DRectangle roi = new ROI2DRectangle(detect.getX1(), detect.getY1(), detect.getX2(), detect.getY2());
            roi.setName(detect.getClassName() + " " +  String.format("%.2f", detect.getConfidence()));
            roi.setColor(detect.getColor());
            roi.setShowName(true);
            selectedImage.addROI(roi);
        }
    }

	@Override
	protected <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> convertIntoRai(Object objIm) {
    	Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        Sequence imp = (Sequence) objIm;
        if (imp == null)
            return null;
        RandomAccessibleInterval<T> rai =
                SequenceRaiManager.convert(imp, "xyczb");
        this.selectedImage = imp;
        return rai;
	}

    @Override
    public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> getFocusedImageAsRai() {
    	Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        RandomAccessibleInterval<T> rai =
                SequenceRaiManager.convert(imp, "xyczb");
        this.selectedImage = imp;
        return rai;
    }

    @Override
    public Object getFocusedImage() {
        return Icy.getMainInterface().getActiveSequence();
    }

    @Override
    public String getFocusedImageName() {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        return imp.getName();
    }

    @Override
    public Integer getFocusedImageChannels() {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        return imp.getDimension5D().sizeC;
    }

    @Override
    public Integer getFocusedImageSlices() {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        return imp.getDimension5D().sizeZ;
    }

    @Override
    public Integer getFocusedImageFrames() {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        return imp.getDimension5D().sizeT;
    }

    @Override
    public Integer getFocusedImageWidth() {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        return imp.getWidth();
    }

    @Override
    public Integer getFocusedImageHeight() {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        if (imp == null)
            return null;
        return imp.getDimension5D().sizeY;
    }

    @Override
    public void sequenceActivated(Sequence sequence) {
        if (LOGGER.isLoggable(CustomLevel.DEBUG))
            LOGGER.log(CustomLevel.DEBUG, "seq activated");
        if (sequence == null) {
            changeOnFocusGained(null);
            return;
        }
        changeOnFocusGained(sequence);
        sequence.addListener(this);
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
        if (LOGGER.isLoggable(CustomLevel.DEBUG))
            LOGGER.log(CustomLevel.DEBUG, "closed");
        sequence.removeListener(this);
        changeOnFocusGained(null);
    }
}
