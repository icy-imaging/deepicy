package org.bioimageanalysis.icy.deepicy.tensor;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.icy.model.image.IcyBufferedImage;
import fr.icy.model.sequence.Sequence;
import fr.icy.system.UserUtil;
import fr.icy.system.preferences.GeneralPreferences;
import fr.icy.system.preferences.IcyPreferences;
import net.imglib2.RandomAccess;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.numeric.integer.UnsignedShortType;
import net.imglib2.type.numeric.real.DoubleType;

class SequenceRaiManagerTest {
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

    @Test void nativePixelsAndCztOrderSurviveClosingTheTemporarySequence() throws Exception {
        RandomAccessibleInterval<UnsignedShortType> image;
        try (Sequence sequence = new Sequence()) {
            for (int t = 0; t < 3; t++) {
                for (int z = 0; z < 2; z++) {
                    short[][] channels = new short[4][6];
                    for (int c = 0; c < 4; c++) {
                        for (int p = 0; p < 6; p++) channels[c][p] = (short) (10000 * t + 1000 * z + 100 * c + p);
                    }
                    sequence.setImage(t, z, new IcyBufferedImage(3, 2, channels, false));
                }
            }
            image = SequenceRaiManager.convert(sequence, "xyczb");
        }
        assertArrayEquals(new long[] {3, 2, 4, 2, 3}, image.dimensionsAsLongArray());
        RandomAccess<UnsignedShortType> access = image.randomAccess();
        for (int t = 0; t < 3; t++) {
            for (int z = 0; z < 2; z++) {
                for (int c = 0; c < 4; c++) {
                    for (int p = 0; p < 6; p++) {
                        access.setPosition(new long[] {p % 3, p / 3, c, z, t});
                        assertEquals(10000 * t + 1000 * z + 100 * c + p, access.get().get());
                    }
                }
            }
        }
    }

    @Test void singlePlaneKeepsNativeDoublePrecisionAndSingletonAxes() throws Exception {
        double[] values = {-2.5, 1.0000000001, 70000.25, 0};
        RandomAccessibleInterval<DoubleType> image;
        try (Sequence sequence = new Sequence(new IcyBufferedImage(2, 2, new double[][] {values}))) {
            image = SequenceRaiManager.convert(sequence, "xyczb");
        }
        assertArrayEquals(new long[] {2, 2, 1, 1, 1}, image.dimensionsAsLongArray());
        RandomAccess<DoubleType> access = image.randomAccess();
        for (int p = 0; p < values.length; p++) {
            access.setPosition(new long[] {p % 2, p / 2, 0, 0, 0});
            assertEquals(values[p], access.get().get(), 0);
        }
    }

    @Test void singletonModelBatchAndSourceTimeDisplayAsOneIcyTimeAxis() throws Exception {
        int[] values = {16777217,2,3,4, 10,20,30,40};
        try (Sequence labels = SequenceRaiManager.convert(
                net.imglib2.img.array.ArrayImgs.ints(values,1,2,2,1,2), "bxyzt")) {
            assertEquals(2,labels.getSizeT());
            assertEquals(1,labels.getSizeZ());
            assertArrayEquals(new int[]{16777217,2,3,4},(int[])labels.getImage(0,0).getDataXY(0));
            assertArrayEquals(new int[]{10,20,30,40},(int[])labels.getImage(1,0).getDataXY(0));
        }
    }
}
