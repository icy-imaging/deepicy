package org.bioimageanalysis.icy.deepicy.gui.consumers;

import fr.icy.model.roi.ROI;
import fr.icy.extension.kernel.roi.roi2d.*;
import fr.icy.extension.kernel.roi.roi3d.*;
import io.bioimage.modelrunner.gui.custom.training.*;
import java.awt.Rectangle;
import java.awt.geom.PathIterator;
import java.io.*;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** Reads the Icy sequence sidecar using the same native ROI shapes used by the viewer. */
final class IcyTrainingAnnotations implements TrainingAnnotationReader {
    public List<File> candidates(File image, File labels) {
        return TrainingAnnotations.sameStem(image, labels, ".xml");
    }

    public void read(File file, RoiAnnotations output) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            Element root = factory.newDocumentBuilder().parse(file).getDocumentElement();
            if (!"root".equals(root.getTagName())) {
                output.ignoredEntry();
                return;
            }
            Element rois = child(root, "rois");
            if (rois == null) return;
            for (Node node = rois.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (!(node instanceof Element) || !"roi".equals(node.getNodeName())) continue;
                Element e = (Element) node, type = child(e, "classname");
                if (type == null) throw new IOException("Missing ROI classname in " + file);
                String cls = type.getTextContent().trim();
                ROI roi = shape(cls.substring(cls.lastIndexOf('.') + 1));
                if (roi == null) {
                    output.ignoredEntry();
                    continue;
                }
                if (!roi.loadFromXML(e))
                    throw new IOException("Cannot decode " + cls + " in " + file);
                if (roi instanceof ROI2DPath && !closed((ROI2DPath) roi)) {
                    output.ignoredEntry();
                    continue;
                }
                if (roi.getBounds5D().getT() > 0)
                    throw new IOException(
                            "ROI "
                                    + roi.getName()
                                    + " refers to a frame outside this training image");
                String classId = roi.getProperty("deepicy.class_id");
                if (output.detection && roi.getProperty("deepicy.detection_class_id") != null)
                    classId = roi.getProperty("deepicy.detection_class_id");
                RoiAnnotations.Region region =
                        output.region(
                                roi.getName(),
                                classId == null ? null : Integer.valueOf(classId),
                                roi instanceof ROI2DRectangle || roi instanceof ROI3DBox);
                Rectangle bounds =
                        roi.getBounds5D()
                                .toRectangle2D()
                                .getBounds()
                                .intersection(new Rectangle(output.width, output.height));
                if (bounds.isEmpty()) throw new IOException("ROI outside image: " + roi.getName());
                if (output.detection) {
                    region.setDetectionBounds(roi.getBounds5D().toRectangle2D());
                    if (region.rectangle) continue;
                }
                int firstZ = Math.max(0, (int) roi.getBounds5D().getZ());
                int stopZ = Math.min(output.depth, (int) Math.ceil(roi.getBounds5D().getMaxZ()));
                if (firstZ >= stopZ) throw new IOException("ROI outside image depth: " + roi.getName());
                for (int z = firstZ; z < stopZ; z++) {
                    appendPlane(roi, region, bounds, z);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while reading " + file, e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Invalid Icy annotation file " + file, e);
        }
    }

    private static void appendPlane(ROI roi, RoiAnnotations.Region region, Rectangle bounds, int z)
            throws IOException, InterruptedException {
        // Limit the temporary native mask even for a single tissue ROI covering a very large slide.
        int rowsPerStrip = Math.max(1, 262144 / bounds.width);
        for (int top = bounds.y; top < bounds.y + bounds.height; top += rowsPerStrip) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            int rows = Math.min(rowsPerStrip, bounds.y + bounds.height - top);
            boolean[] pixels = roi.getBooleanMask2D(bounds.x, top, bounds.width, rows, z, 0, -1, true);
            for (int y = 0; y < rows; y++) {
                int offset = y * bounds.width;
                int x = 0;
                while (x < bounds.width) {
                    while (x < bounds.width && !pixels[offset + x]) x++;
                    int start = x;
                    while (x < bounds.width && pixels[offset + x]) x++;
                    if (x > start) region.add(z, top + y, bounds.x + start, bounds.x + x);
                }
            }
        }
    }

    private static Element child(Element parent, String key) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element && key.equals(n.getNodeName())) return (Element) n;
        return null;
    }

    private static boolean closed(ROI2DPath roi) {
        PathIterator path = roi.getShape().getPathIterator(null);
        boolean open = false;
        double[] coords = new double[6];
        while (!path.isDone()) {
            int segment = path.currentSegment(coords);
            if (segment == PathIterator.SEG_MOVETO) {
                if (open) return false;
                open = true;
            }
            if (segment == PathIterator.SEG_CLOSE) open = false;
            path.next();
        }
        return !open;
    }

    private static ROI shape(String name) {
        switch (name) {
            case "ROI2DArea":
                return new ROI2DArea();
            case "ROI2DPolygon":
                return new ROI2DPolygon();
            case "ROI2DEllipse":
                return new ROI2DEllipse();
            case "ROI2DRectangle":
                return new ROI2DRectangle();
            case "ROI2DPath":
                return new ROI2DPath();
            case "ROI3DArea":
                return new ROI3DArea();
            case "ROI3DFlatPolygon":
                return new ROI3DFlatPolygon();
            case "ROI3DCylinder":
                return new ROI3DCylinder();
            case "ROI3DBox":
                return new ROI3DBox();
            default:
                return null;
        }
    }
}
