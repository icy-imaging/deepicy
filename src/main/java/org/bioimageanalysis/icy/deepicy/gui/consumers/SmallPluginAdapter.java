package org.bioimageanalysis.icy.deepicy.gui.consumers;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.extension.kernel.roi.roi2d.ROI2DRectangle;
import fr.icy.gui.listener.ActiveSequenceListener;
import fr.icy.gui.listener.GlobalSequenceListener;
import fr.icy.io.Loader;
import fr.icy.model.sequence.MetaDataUtil;
import fr.icy.model.sequence.Sequence;
import fr.icy.model.sequence.SequenceEvent;
import fr.icy.model.sequence.SequenceListener;
import io.bioimage.modelrunner.gui.custom.ConsumerInterface;
import io.bioimage.modelrunner.gui.custom.segmentation.SegmentationRegions;
import io.bioimage.modelrunner.tensor.Tensor;
import io.bioimage.modelrunner.gui.custom.PreviewReader;
import io.bioimage.modelrunner.model.detection.Detection;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import ome.xml.meta.OMEXMLMetadata;
import ome.xml.model.primitives.PositiveInteger;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * @author Carlos Garcia
 */
public abstract class SmallPluginAdapter extends ConsumerInterface
        implements ActiveSequenceListener, GlobalSequenceListener, SequenceListener, AutoCloseable {

    protected Sequence selectedImage;

    protected boolean timeIsBatch;
    private volatile boolean closed;

    public abstract void setComponents(List<JComponent> components);

    public abstract void setVarNames(List<String> componentNames);

    protected abstract void changeOnFocusGained(Sequence imp);

    public SmallPluginAdapter() {
        io.bioimage.modelrunner.gui.custom.training.TrainingAnnotations.register(
                new IcyTrainingAnnotations());
        Icy.getMainInterface().addActiveSequenceListener(this);
        Icy.getMainInterface().addGlobalSequenceListener(this);
    }

    @Override
    public void close() {
        closed = true;
        Icy.getMainInterface().removeActiveSequenceListener(this);
        Icy.getMainInterface().removeGlobalSequenceListener(this);
    }

    @Override
    public String getModelsDir() {
        return new File("models").getAbsolutePath();
    }

    @Override
    public String getImageFormatDocumentationUrl() {
        return "https://gitlab.pasteur.fr/bia/icy/extensions/deep-icy/-/blob/main/docs/image-formats.md";
    }

    @Override
    public <T extends RealType<T> & NativeType<T>> void displayImage(RandomAccessibleInterval<T> rai, String axes,
                                                                     String name) {
        Sequence imp = SequenceRaiManager.convert(rai, axes);
        imp.setName(name);
        Icy.getMainInterface().addSequence(imp);
    }

    @Override
    public boolean supportsSegmentationRois() { return true; }

    @Override
    public <T extends RealType<T> & NativeType<T>> void displaySegmentation(Object source,
            SegmentationRegions regions, Tensor<T> labels, String name, BooleanSupplier cancelled)
            throws IOException, InterruptedException {
        IcySegmentationRois.display((Sequence) source, regions, labels, name, cancelled);
    }

    @Override
    public void saveSegmentationRois(File source, File destination, SegmentationRegions regions,
            BooleanSupplier cancelled) throws IOException {
        IcySegmentationRois.write(destination, regions, cancelled);
    }

    @Override
    public void displayDetections(List<Detection> detections) {
        for (Detection detect : detections) {
            int b = detect.getBatchIndex();
            if (detect.getZIndex() < 0 && !timeIsBatch && b != selectedImage.getPositionZ() && b != selectedImage.getPositionT()) {
                selectedImage.setPositionZ(b);
                selectedImage.setPositionT(0);
            }
            else if (detect.getTimeIndex() < 0 && timeIsBatch && b != selectedImage.getPositionT()) {
                selectedImage.setPositionT(b);
                selectedImage.setPositionZ(0);
            }
            ROI2DRectangle roi = new ROI2DRectangle(detect.getX1(), detect.getY1(), detect.getX2(), detect.getY2());
            if (detect.getZIndex() >= 0) roi.setZ(detect.getZIndex());
            if (detect.getTimeIndex() >= 0) roi.setT(detect.getTimeIndex());
            roi.setName(detect.getClassName() + " " +  String.format("%.2f", detect.getConfidence()));
            roi.setProperty("deepicy.detection_class_id", Integer.toString(detect.getClassId()));
            roi.setColor(detect.getColor());
            roi.setShowName(true);
            selectedImage.addROI(roi);
        }
    }

    @Override
    public int getImageFileChannels(File imageFile) throws IOException {
        return getImageFileChannelInfo(imageFile).count;
    }

    @Override
    public ImageChannels getImageFileChannelInfo(File imageFile) throws IOException {
        if (imageFile == null || !imageFile.isFile()) {
            throw new IOException("Image file does not exist: " + imageFile);
        }
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        try {
            OMEXMLMetadata metadata = Loader.getOMEXMLMetaData(imageFile.getAbsolutePath());
            return channelInfo(MetaDataUtil.getSizeC(metadata, 0), metadata);
        } catch (Exception error) {
            throw new IOException("Could not inspect image channels: " + imageFile, error);
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }
    }

    static ImageChannels channelInfo(int count, OMEXMLMetadata metadata) {
        boolean rgb = false;
        if (count == 3 && metadata != null && metadata.getImageCount() > 0 && metadata.getChannelCount(0) > 0) {
            PositiveInteger samples = metadata.getChannelSamplesPerPixel(0, 0);
            rgb = samples != null && samples.getValue() == 3;
            if (!rgb && metadata.getChannelCount(0) == 3) {
                rgb = "red".equalsIgnoreCase(metadata.getChannelName(0, 0))
                        && "green".equalsIgnoreCase(metadata.getChannelName(0, 1))
                        && "blue".equalsIgnoreCase(metadata.getChannelName(0, 2));
            }
        }
        return new ImageChannels(count, rgb);
    }

    @Override
    public io.bioimage.modelrunner.gui.custom.ImageCalibration getImageCalibration(Object image) {
        return image instanceof Sequence ? IcyPreviewReader.calibration(((Sequence) image).getOMEXMLMetadata()) : null;
    }

    @Override
    public PreviewReader openPreviewReader(File imageFile) throws IOException {
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        try { return new IcyPreviewReader(imageFile); }
        finally { Thread.currentThread().setContextClassLoader(previous); }
    }

    @Override
    public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> openImagePreviewAsRai(File imageFile)
            throws IOException {
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        try {
            fr.icy.model.image.IcyBufferedImage plane = Loader.loadImage(imageFile.getAbsolutePath(), 0, 0, 0);
            if (plane == null) throw new IOException("Icy could not open preview: " + imageFile);
            return net.imglib2.util.Cast.unchecked(plugins.tinevez.imglib2icy.ImgLib2IcyFunctions.wrap(plane));
        } catch (IOException error) {
            throw error;
        } catch (Exception error) {
            throw new IOException("Could not load image preview: " + imageFile, error);
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }
    }

    @Override
    public <T extends RealType<T> & NativeType<T>> RandomAccessibleInterval<T> openImageAsRai(File imageFile)
            throws IOException {
        if (imageFile == null || !imageFile.isFile()) {
            throw new IOException("Image file does not exist: " + imageFile);
        }
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        try (Sequence sequence = Loader.loadSequence(imageFile.getAbsolutePath(), 0, false)) {
            if (sequence == null) throw new IOException("Icy could not open image: " + imageFile);
            // The Icy adapter materializes and retains the native plane arrays,
            // so closing the sequence's file provider does not invalidate the RAI.
            return SequenceRaiManager.convert(sequence, "xyczb");
        } catch (IOException error) {
            throw error;
        } catch (Exception error) {
            throw new IOException("Could not load image: " + imageFile, error);
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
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
        refreshSelection(sequence);
    }

    @Override
    public void sequenceChanged(SequenceEvent event) {
        refreshSelection(event.getSequence());
    }

    @Override
    public void sequenceDeactivated(Sequence sequence) {

    }

    @Override
    public void activeSequenceChanged(SequenceEvent event) {
        refreshSelection(event.getSequence());
    }

    @Override
    public void sequenceOpened(Sequence sequence) {
        SwingUtilities.invokeLater(() -> refreshSelection(sequence));
    }

    @Override
    public void sequenceClosed(Sequence sequence) {
        // Let Icy finish choosing the next active viewer before replacing a closed selection.
        SwingUtilities.invokeLater(() -> refreshSelection(null));
    }

    private void refreshSelection(Sequence sequence) {
        if (!closed) changeOnFocusGained(sequence);
    }
}
