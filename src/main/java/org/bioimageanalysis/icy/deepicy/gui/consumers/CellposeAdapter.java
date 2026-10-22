package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.cellpose.CellposeChannels;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageDisplayPanel;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageSelectionEntry;
import io.bioimage.modelrunner.gui.custom.yolo.YoloOpenImageComboBoxModel;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.Constants;

/**
 * Connects the standard Cellpose image selector and preview to Icy.
 */
public class CellposeAdapter extends SmallPluginAdapter {
    private JComboBox<YoloImageSelectionEntry> openImages;
    private JComboBox<String> cytoplasm;
    private JComboBox<String> nuclei;
    private YoloImageDisplayPanel preview;
    private Sequence previewed;
    private int previewChannels;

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
        openImages.addActionListener(e -> updatePreview());
        ((JButton) components.get(2)).addActionListener(e -> {
            Sequence sequence = selectedSequence();
            if (sequence != null && sequence.getFirstViewer() != null) sequence.getFirstViewer().requestFocus();
        });
        refreshImages(null);
        changeOnFocusGained(Icy.getMainInterface().getActiveSequence());
    }

    @Override
    protected void changeOnFocusGained(Sequence sequence) {
        onEventThread(() -> refreshImages(sequence));
    }

    private void refreshImages(Sequence activated) {
        if (openImages == null) return;
        YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
        boolean newlyOpened = activated != null && model.getIndexById(activated.getId() + "") < 0;
        Set<String> live = new HashSet<>();
        for (Sequence sequence : Icy.getMainInterface().getSequences()) {
            String id = sequence.getId() + "";
            live.add(id);
            if (model.getIndexById(id) < 0) model.addElement(new YoloImageSelectionEntry(id, sequence.getName(), sequence));
        }
        model.retainIds(live);
        if (newlyOpened && openImages.isEnabled()) {
            int index = model.getIndexById(activated.getId() + "");
            if (index >= 0) model.setSelectedItem(model.getElementAt(index));
        }
        if (openImages.isEnabled()) updatePreview();
    }

    private Sequence selectedSequence() {
        Object entry = openImages.getSelectedItem();
        return entry instanceof YoloImageSelectionEntry ? (Sequence) ((YoloImageSelectionEntry) entry).getImage() : null;
    }

    private <T extends RealType<T> & NativeType<T>> void updatePreview() {
        if (preview == null || !openImages.isEnabled()) return;
        Sequence sequence = selectedSequence();
        int channels = sequence == null ? 1 : sequence.getDimension5D().sizeC;
        if (sequence != previewed) {
            preview.clearBoxes();
            if (sequence == null) preview.clearImage();
            else {
                RandomAccessibleInterval<T> image = SequenceRaiManager.convert(sequence, "xyczb");
                preview.setImage(image, sequence.getName());
            }
            CellposeChannels.configure(cytoplasm, nuclei, channels);
            previewed = sequence;
            previewChannels = channels;
        } else if (previewChannels != channels) {
            CellposeChannels.configure(cytoplasm, nuclei, channels);
            previewChannels = channels;
        }
    }

    @Override
    public void updateGUI() {
        onEventThread(() -> {
            // Switching back from file-system mode must restore the selected Icy preview.
            previewed = null;
            refreshImages(null);
        });
    }

    @Override
    public void setVarNames(List<String> names) { }

    @Override
    public void notifyParams(LinkedHashMap<String, String> args) {
        Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
    }

    private static void onEventThread(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) action.run();
        else SwingUtilities.invokeLater(action);
    }
}
