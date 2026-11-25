package org.bioimageanalysis.icy.deepicy.gui.consumers;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import fr.icy.common.type.DataType;
import fr.icy.io.Loader;
import fr.icy.model.sequence.MetaDataUtil;
import fr.icy.model.sequence.Sequence;
import fr.icy.system.UserUtil;
import fr.icy.system.preferences.IcyPreferences;
import icy.plugins.kernel.importer.LociImporterPlugin;
import ome.xml.meta.OMEXMLMetadata;

class CellposeChannelMetadataTest {
    @TempDir static Path home;
    private static String previousHome;

    @BeforeAll static void initializeIcy() throws java.io.IOException {
        previousHome = System.getProperty("user.home");
        System.setProperty("user.home", home.toString());
        UserUtil.init();
        IcyPreferences.init();
    }

    @AfterAll static void restoreHome() { System.setProperty("user.home", previousHome); }

    @Test void usesRgbSamplesFromFileMetadata(@TempDir Path temp) throws Exception {
        Path rgbFile = temp.resolve("rgb.png");
        ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "png", rgbFile.toFile());
        OMEXMLMetadata metadata = Loader.getOMEXMLMetaData(new LociImporterPlugin(), rgbFile.toString());
        assertNotNull(metadata);
        assertEquals(3, MetaDataUtil.getSizeC(metadata, 0));
        assertTrue(CellposeAdapter.channelInfo(3, metadata).rgb);
        try (LociImporterPlugin importer = new LociImporterPlugin();
             Sequence sequence = Loader.loadSequence(importer, rgbFile.toString(), 0, false, false)) {
            assertNotNull(sequence);
            assertTrue(CellposeAdapter.channelInfo(sequence.getSizeC(), sequence.getOMEXMLMetadata()).rgb);
        }
    }

    @Test void independentChannelsAreNumberedUnlessExplicitlyNamedRgb() {
        OMEXMLMetadata metadata = MetaDataUtil.generateMetaData(3, 2, 3, 1, 1, DataType.UBYTE, true);
        assertFalse(CellposeAdapter.channelInfo(3, metadata).rgb);
        metadata.setChannelName("red", 0, 0);
        metadata.setChannelName("green", 0, 1);
        metadata.setChannelName("blue", 0, 2);
        assertTrue(CellposeAdapter.channelInfo(3, metadata).rgb);
        assertFalse(CellposeAdapter.channelInfo(1, metadata).rgb);
    }
}
