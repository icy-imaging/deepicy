package org.bioimageanalysis.icy.deepicy.gui.consumers;

import fr.icy.Icy;
import fr.icy.extension.kernel.roi.roi2d.ROI2DArea;
import fr.icy.extension.kernel.roi.roi3d.ROI3DArea;
import fr.icy.io.xml.XMLUtil;
import fr.icy.model.roi.ROI;
import fr.icy.model.roi.mask.BooleanMask2D;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.segmentation.SegmentationRegions;
import io.bioimage.modelrunner.gui.custom.segmentation.SegmentationRegions.Region;
import io.bioimage.modelrunner.gui.custom.segmentation.SegmentationRegions.Slice;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.swing.SwingUtilities;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

final class IcySegmentationRois {
    private IcySegmentationRois() {}

    static ROI area(Region region, SegmentationRegions.Kind kind, BooleanSupplier cancelled) throws IOException {
        ROI roi;
        if (kind.volume) {
            ROI3DArea volume = new ROI3DArea();
            volume.beginUpdate();
            try {
                for (Slice slice : region.slices()) {
                    SegmentationRegions.check(cancelled);
                    volume.setSlice(slice.z, mask(slice));
                }
                volume.setT(region.time);
            } finally { volume.endUpdate(); }
            roi = volume;
        } else {
            Slice slice = region.slices().get(0);
            ROI2DArea plane = new ROI2DArea(mask(slice));
            plane.setZ(slice.z);
            plane.setT(region.time);
            roi = plane;
        }
        roi.setName(region.name);
        roi.setColor(Color.getHSBColor((float)((region.label * .61803398875) % 1), .78f, 1f));
        roi.setProperty("deepicy.object_id", region.id);
        roi.setProperty("deepicy.label", Long.toString(region.label));
        if (kind.semantic) roi.setProperty("deepicy.class_id", Long.toString(region.label));
        return roi;
    }

    private static BooleanMask2D mask(Slice slice) {
        return new BooleanMask2D(slice.bounds(), slice.croppedMask());
    }

    static <T extends RealType<T> & NativeType<T>> void display(Sequence source, SegmentationRegions regions,
            Tensor<T> labels, String name, BooleanSupplier cancelled)
            throws IOException, InterruptedException {
        List<ROI> rois = new ArrayList<>();
        if (regions != null) {
            for (Region region : regions.objects()) {
                SegmentationRegions.check(cancelled);
                rois.add(area(region, regions.kind, cancelled));
            }
        }
        SegmentationRegions.check(cancelled);
        Sequence labelImage = labels == null ? null : SequenceRaiManager.convert(labels.getData(), labels.getAxesOrderString());
        if (labelImage != null) labelImage.setName(name);
        Runnable attach = () -> {
            boolean displayed = false;
            try {
                if (cancelled.getAsBoolean()) return;
                if (regions != null) {
                    if (!Icy.getMainInterface().isOpened(source))
                        throw new IllegalStateException("The source image was closed before ROIs could be added.");
                    if (source.getSizeX() != regions.width || source.getSizeY() != regions.height
                            || source.getSizeZ() != regions.depth || source.getSizeT() != regions.frames)
                        throw new IllegalStateException("The source image dimensions differ from the segmentation.");
                    source.addROIs(rois, true);
                }
                if (labelImage != null) {
                    Icy.getMainInterface().addSequence(labelImage);
                    displayed = true;
                }
            } finally {
                if (!displayed && labelImage != null) {
                    try { labelImage.close(); }
                    catch (Exception e) { throw new IllegalStateException("Could not release the unused label image.", e); }
                }
            }
        };
        try {
            if (SwingUtilities.isEventDispatchThread()) attach.run(); else SwingUtilities.invokeAndWait(attach);
        } catch (InvocationTargetException e) { throw new IOException(e.getCause().getMessage(), e.getCause()); }
        SegmentationRegions.check(cancelled);
    }

    static void write(File target, SegmentationRegions regions, BooleanSupplier cancelled) throws IOException {
        Document document = XMLUtil.createDocument(true);
        Element rois = XMLUtil.addElement(XMLUtil.getRootElement(document), "rois");
        for (Region region : regions.objects()) {
            SegmentationRegions.check(cancelled);
            ROI roi = area(region, regions.kind, cancelled);
            if (!roi.saveToXML(XMLUtil.addElement(rois, "roi"))) throw new IOException("Could not serialize " + region.name);
        }
        SegmentationRegions.check(cancelled);
        if (!XMLUtil.saveDocument(document, target)) throw new IOException("Could not write Icy ROIs to " + target);
    }
}
