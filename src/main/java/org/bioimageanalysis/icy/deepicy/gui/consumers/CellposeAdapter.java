package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.util.LinkedHashMap;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.cellpose.CellposeChannels;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageDisplayPanel;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageSelectionEntry;
import org.bioimageanalysis.icy.deepicy.utils.Constants;

/**
 * Connects the standard Cellpose image selector and preview to Icy.
 */
public class CellposeAdapter extends SmallPluginAdapter {
    private JComboBox<YoloImageSelectionEntry> openImages;
    private JComboBox<String> cytoplasm;
    private JComboBox<String> nuclei;
    private YoloImageDisplayPanel preview;
    private OpenImagePreviewController imageController;

    public CellposeAdapter() {
        super();
        System.setProperty("jdll.deepicy.version", Constants.DEEPICY_VERSION);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setComponents(List<JComponent> components) {
        openImages = (JComboBox<YoloImageSelectionEntry>) components.get(1);
        preview = (YoloImageDisplayPanel) components.get(3);
        cytoplasm = (JComboBox<String>) components.get(4);
        nuclei = (JComboBox<String>) components.get(5);
        imageController = new OpenImagePreviewController(openImages, preview,
                () -> Icy.getMainInterface().getSequences(), () -> Icy.getMainInterface().getActiveSequence(),
                sequence -> {
                    ImageChannels channels = sequence == null || sequence.getSizeC() == 0 ? new ImageChannels(1, false)
                            : channelInfo(sequence.getSizeC(), sequence.getOMEXMLMetadata());
                    CellposeChannels.configure(cytoplasm, nuclei, channels);
                });
        ((JButton) components.get(2)).addActionListener(e -> imageController.focusSelected());
    }

    @Override
    protected void changeOnFocusGained(Sequence sequence) {
        if (imageController != null) imageController.refresh();
    }

    @Override
    public void updateGUI() {
        if (imageController != null) imageController.restore();
    }

    @Override
    public void close() {
        if (imageController != null) imageController.close();
        super.close();
    }

    @Override
    public void setVarNames(List<String> names) { }

    @Override
    public void notifyParams(LinkedHashMap<String, String> args) {
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
    }

}
