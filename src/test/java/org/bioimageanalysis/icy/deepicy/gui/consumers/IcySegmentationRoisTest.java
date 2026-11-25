package org.bioimageanalysis.icy.deepicy.gui.consumers;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import fr.icy.Icy;
import fr.icy.io.xml.XMLUtil;
import fr.icy.model.image.IcyBufferedImage;
import fr.icy.model.roi.ROI;
import fr.icy.model.roi.mask.BooleanMask2D;
import fr.icy.model.sequence.Sequence;
import fr.icy.system.UserUtil;
import fr.icy.system.preferences.GeneralPreferences;
import fr.icy.system.preferences.IcyPreferences;
import io.bioimage.modelrunner.gui.custom.InferenceRunFiles;
import io.bioimage.modelrunner.gui.custom.CellposePluginUI;
import io.bioimage.modelrunner.gui.custom.CrossGoosePluginUI;
import io.bioimage.modelrunner.gui.custom.StarDistPluginUI;
import io.bioimage.modelrunner.gui.custom.UNetPluginUI;
import io.bioimage.modelrunner.gui.custom.yolo.YoloActionPanel;
import io.bioimage.modelrunner.gui.custom.yolo.YoloInferencePanel;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;
import io.bioimage.modelrunner.gui.custom.segmentation.SegmentationOutput;
import io.bioimage.modelrunner.gui.custom.segmentation.SegmentationRegions.Kind;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.type.numeric.integer.IntType;
import org.w3c.dom.Document;

class IcySegmentationRoisTest {
    @TempDir static Path home;
    private static String previousHome;

    @BeforeAll static void initializeHost() throws Exception {
        previousHome = System.getProperty("user.home");
        System.setProperty("user.home", home.toString());
        UserUtil.init();
        IcyPreferences.init();
        GeneralPreferences.setVirtualMode(false);
    }
    @AfterAll static void restoreHome() { System.setProperty("user.home", previousHome); }

    @Test void allFourPluginWindowsExposeBothCarouselArrowsOnStartup() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            IcyGui icy = new IcyGui();
            try (CellposeAdapter host = new CellposeAdapter()) {
                CellposePluginUI ui = new CellposePluginUI(host, icy);
                try { checkCarousel(ui, ui.getInferencePanel()); } finally { ui.close(); }
            }
            try (StardistAdapter host = new StardistAdapter()) {
                StarDistPluginUI ui = new StarDistPluginUI(host, icy);
                try { checkCarousel(ui, ui.getInferencePanel()); } finally { ui.close(); }
            }
            try (StardistAdapter host = new StardistAdapter()) {
                UNetPluginUI ui = new UNetPluginUI(host, icy);
                try { checkCarousel(ui, ui.getInferencePanel()); } finally { ui.close(); }
            }
            try (StardistAdapter host = new StardistAdapter()) {
                CrossGoosePluginUI ui = new CrossGoosePluginUI(host, icy);
                try { checkCarousel(ui, ui.getInferencePanel()); } finally { ui.close(); }
            }
        });
    }

    private static void checkCarousel(JPanel window, YoloInferencePanel inference) {
        window.setSize(550, 700);
        layoutTree(window);
        YoloActionPanel actions = inference.getActionPanel();
        JButton run = actions.getRunButton();
        Container carousel = run.getParent();
        assertSame(actions, carousel.getParent());
        Point runCenter = SwingUtilities.convertPoint(run, run.getWidth()/2, run.getHeight()/2, window);
        assertSame(run, SwingUtilities.getDeepestComponentAt(window, runCenter.x, runCenter.y));
        int arrows = 0;
        for (Component c : carousel.getComponents()) {
            if (!(c instanceof JButton)) continue;
            String name = c.getAccessibleContext().getAccessibleName();
            if (!"Previous output".equals(name) && !"Next output".equals(name)) continue;
            assertTrue(c.isVisible() && c.isEnabled() && c.getWidth() > 0 && c.getHeight() > 0);
            Point center = SwingUtilities.convertPoint(c, c.getWidth()/2, c.getHeight()/2, window);
            assertSame(c, SwingUtilities.getDeepestComponentAt(window, center.x, center.y));
            arrows++;
        }
        assertEquals(2, arrows, window.getClass().getSimpleName());
    }

    private static void layoutTree(Container c) {
        c.doLayout();
        for (Component child : c.getComponents())
            if (child.isVisible() && child instanceof Container) layoutTree((Container)child);
    }

    @Test void allThreeModesDeliverToTheCapturedSequence() throws Exception {
        Tensor<IntType> labels = Tensor.build("labels", "xy", ArrayImgs.ints(new int[]{1,0,1,2}, 2,2));
        try (CellposeAdapter adapter = new CellposeAdapter()) {
            for (SegmentationOutput mode : SegmentationOutput.values()) {
                try (Sequence source = new Sequence(new IcyBufferedImage(2,2,new int[][]{{0,0,0,0}},true))) {
                    Icy.getMainInterface().addSequence(source);
                    ROI manual = new fr.icy.extension.kernel.roi.roi2d.ROI2DRectangle(0,0,1,1);
                    source.addROI(manual);
                    mode.display(adapter,source,labels,"predictions",Kind.INSTANCE_PLANES,()->false,s->{});
                    assertTrue(source.getROIs().contains(manual));
                    assertEquals(mode == SegmentationOutput.LABELS ? 1 : 3, source.getROIs().size());
                    Sequence active = Icy.getMainInterface().getActiveSequence();
                    if (mode == SegmentationOutput.ROIS) assertSame(source, active);
                    else {
                        assertNotSame(source, active);
                        assertEquals("predictions",active.getName());
                        active.close();
                    }
                }
            }
        }
    }

    @Test void aClosedSourceCannotRedirectTheResultsToTheActiveImage() throws Exception {
        Tensor<IntType> labels = Tensor.build("labels","xy",ArrayImgs.ints(new int[]{0,1,1,0},2,2));
        try (Sequence source = new Sequence(new IcyBufferedImage(2,2,new int[][]{{0,0,0,0}},true));
             Sequence other = new Sequence(new IcyBufferedImage(2,2,new int[][]{{0,0,0,0}},true));
             CellposeAdapter adapter = new CellposeAdapter()) {
            Icy.getMainInterface().addSequence(other);
            assertThrows(java.io.IOException.class, () -> SegmentationOutput.BOTH.display(
                    adapter,source,labels,"labels",Kind.INSTANCE_PLANES,()->false,s->{}));
            assertSame(other,Icy.getMainInterface().getActiveSequence());
            assertTrue(other.getROIs().isEmpty());
        }
    }

    @Test void sidecarLoadedByIcyReconstructsEveryLabel() throws Exception {
        checkPlane(new int[]{5,5,5,0,5,0,5,0,5,5,5,8,0,0,8,5},4,4,"fixture");
        // Optional local acquisition for exercising the very same export, Icy reader and per-pixel check.
        String path = System.getProperty("deepicy.test.labels");
        if (path != null && !path.isEmpty()) {
            BufferedImage image = ImageIO.read(new File(path));
            int w = image.getWidth(), h = image.getHeight();
            checkPlane(image.getRaster().getSamples(0,0,w,h,0,(int[])null),w,h,"acquisition");
        }
    }

    private void checkPlane(int[] data, int w, int h, String name) throws Exception {
        Tensor<IntType> labels = Tensor.build("labels","xy",ArrayImgs.ints(data,w,h));
        File source = Files.createFile(Files.createDirectory(home.resolve(name)).resolve("input.tif")).toFile();
        try (CellposeAdapter adapter = new CellposeAdapter()) {
            InferenceRunFiles run = InferenceRunFiles.create(source,"test","model",Collections.singletonList(source),null);
            SegmentationOutput.BOTH.save(adapter,run,source,labels,Kind.INSTANCE_PLANES,()->false,s->{});
            assertArrayEquals(data, rasterizeGeoJson(run.outputFile(source,".geojson"),w,h));
            int[] tiff = ImageIO.read(run.outputFile(source,"_labels.tif")).getRaster().getSamples(0,0,w,h,0,(int[])null);
            assertArrayEquals(data,tiff);
            List<ROI> objects = read(run.outputFile(source,".xml"));
            assertEquals(java.util.Arrays.stream(data).filter(n->n>0).distinct().count(), objects.size());
            int[] actual = new int[data.length];
            for (ROI roi : objects) {
                int label = Integer.parseInt(roi.getProperty("deepicy.label"));
                BooleanMask2D mask = roi.getBooleanMask2D(0,0,0,true);
                for (int y=0; y<mask.bounds.height; y++) for (int x=0; x<mask.bounds.width; x++) {
                    if (mask.mask[y*mask.bounds.width+x]) {
                        int i = (y+mask.bounds.y)*w + x+mask.bounds.x;
                        assertEquals(0,actual[i]);
                        actual[i] = label;
                    }
                }
            }
            assertArrayEquals(data,actual);
            assertFalse(new File(source.getParentFile(),"input.xml").exists());
        }
    }

    private static int[] rasterizeGeoJson(File file, int w, int h) throws Exception {
        int[] result = new int[w*h];
        try (java.io.Reader reader = Files.newBufferedReader(file.toPath())) {
            com.google.gson.JsonArray features = new com.google.gson.JsonParser().parse(reader)
                    .getAsJsonObject().getAsJsonArray("features");
            for (com.google.gson.JsonElement feature : features) {
                com.google.gson.JsonObject f = feature.getAsJsonObject(), geometry = f.getAsJsonObject("geometry");
                int id = f.getAsJsonObject("properties").get("label").getAsInt();
                com.google.gson.JsonArray polygons = geometry.getAsJsonArray("coordinates");
                if ("Polygon".equals(geometry.get("type").getAsString())) {
                    com.google.gson.JsonArray single = new com.google.gson.JsonArray();
                    single.add(polygons);
                    polygons = single;
                }
                for (com.google.gson.JsonElement polygon : polygons) {
                    java.awt.geom.Path2D.Double shape = new java.awt.geom.Path2D.Double(java.awt.geom.Path2D.WIND_EVEN_ODD);
                    for (com.google.gson.JsonElement ring : polygon.getAsJsonArray()) {
                        boolean first = true;
                        for (com.google.gson.JsonElement point : ring.getAsJsonArray()) {
                            int x = point.getAsJsonArray().get(0).getAsInt(), y = point.getAsJsonArray().get(1).getAsInt();
                            if (first) shape.moveTo(x,y); else shape.lineTo(x,y);
                            first = false;
                        }
                        shape.closePath();
                    }
                    java.awt.Rectangle b = shape.getBounds();
                    for (int y=b.y; y<b.y+b.height; y++) for (int x=b.x; x<b.x+b.width; x++)
                        if (shape.contains(x+.5,y+.5)) result[y*w+x] = id;
                }
            }
        }
        return result;
    }

    @Test void nativeVolumesRoundTripSeparatelyAtEachTime() throws Exception {
        Tensor<IntType> labels = Tensor.build("labels","xyzt",
                ArrayImgs.ints(new int[]{0,9,0, 9,0,9, 0,9,0, 9,0,0},3,1,2,2));
        File target = home.resolve("volume.xml").toFile();
        IcySegmentationRois.write(target,
                io.bioimage.modelrunner.gui.custom.segmentation.SegmentationRegions.fromLabels(
                        labels,Kind.INSTANCE_VOLUME,()->false),()->false);
        List<ROI> rois = read(target);
        assertEquals(2,rois.size());
        for (ROI roi : rois) {
            fr.icy.model.roi.ROI3D volume = (fr.icy.model.roi.ROI3D)roi;
            int t = volume.getT();
            assertTrue(volume.getBooleanMask2D(0,t,0,true).contains(1,0));
            BooleanMask2D second = volume.getBooleanMask2D(1,t,0,true);
            assertTrue(second.contains(0,0));
            assertEquals(t == 0, second.contains(2,0));
        }
    }

    private static List<ROI> read(File target) {
        Document doc = XMLUtil.loadDocument(target);
        return ROI.loadROIsFromXML(XMLUtil.getElement(XMLUtil.getRootElement(doc),"rois"));
    }
}
