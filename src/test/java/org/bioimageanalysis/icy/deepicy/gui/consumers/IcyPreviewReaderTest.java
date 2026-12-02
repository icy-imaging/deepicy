/*-
 * Copyright (C) 2026 Carlos Garcia.
 * Licensed under the GNU Lesser General Public License, version 3.
 * https://www.gnu.org/licenses/lgpl-3.0.html
 */
package org.bioimageanalysis.icy.deepicy.gui.consumers;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.icy.model.colormap.LinearColorMap;
import fr.icy.model.image.IcyBufferedImage;
import fr.icy.model.image.IcyBufferedImageUtil;
import fr.icy.model.lut.LUT;
import fr.icy.system.UserUtil;
import fr.icy.system.preferences.GeneralPreferences;
import fr.icy.system.preferences.IcyPreferences;
import fr.icy.common.type.DataType;
import fr.icy.model.sequence.MetaDataUtil;
import io.bioimage.modelrunner.gui.custom.ImageCalibration;
import ome.units.UNITS;
import ome.units.quantity.Length;
import ome.xml.meta.OMEXMLMetadata;

class IcyPreviewReaderTest {
    @TempDir static Path home;
    private static String previousHome;

    @BeforeAll static void initializeHost() throws Exception {
        previousHome = System.getProperty("user.home");
        System.setProperty("user.home", home.toString());
        UserUtil.init();
        IcyPreferences.init();
        GeneralPreferences.setVirtualMode(false);
    }

    @AfterAll static void restoreHome() {
        System.setProperty("user.home", previousHome);
    }

    @Test void inferenceCalibrationRequiresMeasuredXYAndConvertsTheUnits() throws Exception {
        OMEXMLMetadata metadata = MetaDataUtil.generateMetaData(4,4,1,3,1,DataType.UBYTE,true);
        metadata.setPixelsPhysicalSizeX(new Length(500,UNITS.NANOMETER),0);
        metadata.setPixelsPhysicalSizeY(null,0);
        assertNull(IcyPreviewReader.calibration(metadata));
        metadata.setPixelsPhysicalSizeY(new Length(.5,UNITS.MICROMETER),0);
        metadata.setPixelsPhysicalSizeZ(new Length(.002,UNITS.MILLIMETER),0);
        ImageCalibration calibration = IcyPreviewReader.calibration(metadata);
        assertEquals(.5,calibration.x,1e-10);
        assertEquals(2.,calibration.z,1e-10);
        assertTrue(calibration.label(true).contains("µm/slice"));
        assertFalse(calibration.label(false).contains("Z"));
    }

    @Test void lowIntensitySixteenBitPixelsUseTheirDataRangeForDisplay() throws Exception {
        short[] values = {105, 263, 585, 719};
        try (IcyBufferedImage pixels = new IcyBufferedImage(2, 2, values, false)) {
            pixels.setColorMap(0, LinearColorMap.gray_);
            LUT lut = IcyPreviewReader.createDisplayLut(pixels);
            assertEquals(105, lut.getLutChannel(0).getMin());
            assertEquals(719, lut.getLutChannel(0).getMax());
            BufferedImage rgb = IcyBufferedImageUtil.toBufferedImage(pixels, BufferedImage.TYPE_INT_RGB, lut);
            assertEquals(0, rgb.getRGB(0, 0) & 0xffffff);
            assertEquals(0xffffff, rgb.getRGB(1, 1) & 0xffffff);
            assertTrue((rgb.getRGB(0, 1) & 255) > 150);
            assertArrayEquals(new short[] {105, 263, 585, 719}, pixels.getDataXYAsShort(0));
        }
    }

    @Test void displayLutCopiesChannelColorsAndSurvivesReleasingTheDecodedTile() throws Exception {
        LUT lut;
        try (IcyBufferedImage pixels = new IcyBufferedImage(2, 1,
                new short[][] {{100, 700}, {200, 900}}, false)) {
            pixels.setColorMap(0, LinearColorMap.green_);
            pixels.setColorMap(1, LinearColorMap.blue_);
            lut = IcyPreviewReader.createDisplayLut(pixels);
            assertEquals(100, lut.getLutChannel(0).getMin());
            assertEquals(900, lut.getLutChannel(1).getMax());
            // A new tile must use the same independent display scale and colors.
            pixels.setColorMap(0, LinearColorMap.red_);
            pixels.setChannelBounds(0, 0, 65535);
        }
        try (IcyBufferedImage next = new IcyBufferedImage(2, 1,
                new short[][] {{100, 700}, {200, 900}}, false)) {
            BufferedImage rgb = IcyBufferedImageUtil.toBufferedImage(next, BufferedImage.TYPE_INT_RGB, lut);
            assertEquals(0, rgb.getRGB(0, 0) & 0xffffff);
            assertEquals(0x00ffff, rgb.getRGB(1, 0) & 0xffffff);
        }
    }
}
