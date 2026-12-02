/*-
 * Copyright (C) 2026 Carlos Garcia.
 * Licensed under the GNU Lesser General Public License, version 3.
 * https://www.gnu.org/licenses/lgpl-3.0.html
 */
package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import fr.icy.extension.ExtensionLoader;
import fr.icy.io.Loader;
import fr.icy.io.SequenceFileImporter;
import fr.icy.model.colormodel.IcyColorModel;
import fr.icy.model.image.IcyBufferedImage;
import fr.icy.model.image.IcyBufferedImageUtil;
import fr.icy.model.lut.LUT;
import fr.icy.model.sequence.MetaDataUtil;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.PreviewReader;
import io.bioimage.modelrunner.gui.custom.ImageCalibration;
import ome.units.UNITS;
import ome.units.quantity.Length;
import ome.xml.meta.OMEXMLMetadata;

/** One metadata/region reader, used only by background preview workers. */
final class IcyPreviewReader implements PreviewReader {
    private final SequenceFileImporter importer;
    private final Sequence sequence;
    private final Info info;
    private final ImageCalibration calibration;
    private LUT displayLut;
    private boolean closed;

    IcyPreviewReader(File file) throws IOException {
        sequence = null;
        SequenceFileImporter opened = null;
        try {
            opened = Loader.getSequenceFileImporter(file.getAbsolutePath(), true);
            if (opened == null || !opened.open(file.getAbsolutePath(), 0))
                throw new IOException("Icy cannot open preview: " + file);
            OMEXMLMetadata metadata = opened.getOMEXMLMetaData();
            calibration = calibration(metadata);
            int width = MetaDataUtil.getSizeX(metadata, 0), height = MetaDataUtil.getSizeY(metadata, 0);
            List<Integer> levels = new ArrayList<>();
            for (int level = 0; level <= 30 && (1L << level) <= Math.max(width, height); level++)
                if (opened.isResolutionAvailable(0, level)) levels.add(level);
            info = new Info(width, height, MetaDataUtil.getSizeC(metadata, 0),
                    MetaDataUtil.getSizeZ(metadata, 0), MetaDataUtil.getSizeT(metadata, 0),
                    levels.stream().mapToInt(Integer::intValue).toArray());
            importer = opened;
        } catch (Exception error) {
            if (opened != null) try { opened.close(); } catch (Exception cleanup) { error.addSuppressed(cleanup); }
            throw new IOException("Could not inspect preview: " + file, error);
        }
    }

    IcyPreviewReader(Sequence sequence) {
        this.sequence = sequence;
        importer = null;
        calibration = calibration(sequence.getOMEXMLMetadata());
        info = new Info(sequence.getSizeX(), sequence.getSizeY(), sequence.getSizeC(),
                sequence.getSizeZ(), sequence.getSizeT(), 0);
        displayLut = sequence.hasUserLUT() ? sequence.getUserLUT() : sequence.createCompatibleLUT();
    }

    @Override public Info info() { return info; }

    static ImageCalibration calibration(OMEXMLMetadata metadata) {
        if (metadata == null || metadata.getImageCount() == 0) return null;
        return ImageCalibration.measured(microns(metadata.getPixelsPhysicalSizeX(0)),
                microns(metadata.getPixelsPhysicalSizeY(0)), microns(metadata.getPixelsPhysicalSizeZ(0)));
    }

    private static double microns(Length length) {
        Number value = length == null ? null : length.value(UNITS.MICROMETER);
        return value == null ? Double.NaN : value.doubleValue();
    }

    @Override public ImageCalibration calibration() { return calibration; }

    @Override public BufferedImage read(int z, int t, int level, Rectangle region) throws IOException {
        return read(z, t, level, region, () -> false);
    }

    @Override public synchronized BufferedImage read(int z, int t, int level, Rectangle region,
            BooleanSupplier cancelled) throws IOException {
        if (closed) throw new IOException("Preview reader is closed.");
        if (cancelled.getAsBoolean()) return null;
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        try {
            IcyBufferedImage plane = sequence == null ? null : sequence.getImage(t, z);
            if (sequence != null && plane == null) throw new IOException("The selected Z/T plane is missing.");
            long scale = 1L << level;
            int nativeLevel = 0;
            for (int available : info.nativeLevels) if (available <= level) nativeLevel = Math.max(nativeLevel, available);
            int width = (int) ((region.width + scale - 1) / scale);
            int height = (int) ((region.height + scale - 1) / scale);
            BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = result.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                graphics.scale(width / (double) region.width, height / (double) region.height);
                // Bound raw decoding to approximately 16 MiB even without a native pyramid.
                int side = Math.max(1, Math.min(1024, (int) Math.sqrt(16L * 1024 * 1024 / (8.0 * info.channels))));
                int span = (int) Math.min(Integer.MAX_VALUE, side * (1L << nativeLevel));
                for (int y = region.y; y < region.y + region.height;) {
                    int h = Math.min(span, region.y + region.height - y);
                    for (int x = region.x; x < region.x + region.width;) {
                        if (cancelled.getAsBoolean()) return null;
                        if (Thread.currentThread().isInterrupted()) throw new InterruptedException("Preview cancelled");
                        int w = Math.min(span, region.x + region.width - x);
                        Rectangle chunk = new Rectangle(x, y, w, h);
                        try (IcyBufferedImage pixels = plane == null
                                ? importer.getImage(0, nativeLevel, chunk, z, t)
                                : IcyBufferedImageUtil.getSubImage(plane, chunk)) {
                            if (pixels == null) throw new IOException("Icy returned no preview pixels.");
                            if (displayLut == null) displayLut = createDisplayLut(pixels);
                            BufferedImage rgb = IcyBufferedImageUtil.toBufferedImage(pixels, BufferedImage.TYPE_INT_RGB, displayLut);
                            graphics.drawImage(rgb, x - region.x, y - region.y, w, h, null);
                        }
                        x += w;
                    }
                    y += h;
                }
            } finally { graphics.dispose(); }
            return result;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IOException("Preview cancelled", error);
        } catch (Exception error) {
            throw new IOException("Could not read preview region", error);
        } finally { Thread.currentThread().setContextClassLoader(previous); }
    }

    static LUT createDisplayLut(IcyBufferedImage pixels) {
        pixels.updateChannelsBounds();
        // createCompatibleLUT(true) resets both colors and bounds to data-type defaults.
        return new LUT(IcyColorModel.createInstance(pixels.getIcyColorModel(), true, true));
    }

    @Override public synchronized void close() throws IOException {
        if (closed) return;
        closed = true;
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
        try { if (importer != null) importer.close(); }
        catch (Exception error) { throw new IOException("Could not close preview reader", error); }
        finally { Thread.currentThread().setContextClassLoader(previous); }
    }
}
