/*-
 * Copyright (C) 2026 Carlos Garcia.
 * Licensed under the GNU Lesser General Public License, version 3.
 * https://www.gnu.org/licenses/lgpl-3.0.html
 */
package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.PreviewReader;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageDisplayPanel;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageSelectionEntry;
import io.bioimage.modelrunner.gui.custom.yolo.YoloOpenImageComboBoxModel;

/** Keeps host-image selection independent of focus changes and the system-file preview. */
final class OpenImagePreviewController {
    private final JComboBox<YoloImageSelectionEntry> images;
    private final YoloImageDisplayPanel preview;
    private final Supplier<List<Sequence>> opened;
    private final Supplier<Sequence> focused;
    private final Consumer<Sequence> selectionChanged;
    private Sequence shown;
    private PreviewReader.Info geometry;
    private boolean refreshing;
    private volatile boolean closed;

    OpenImagePreviewController(JComboBox<YoloImageSelectionEntry> images, YoloImageDisplayPanel preview,
            Supplier<List<Sequence>> opened, Supplier<Sequence> focused, Consumer<Sequence> selectionChanged) {
        this.images = images;
        this.preview = preview;
        this.opened = opened;
        this.focused = focused;
        this.selectionChanged = selectionChanged;
        images.addActionListener(e -> { if (!refreshing) showSelected(false); });
    }

    void refresh() { onEventThread(() -> synchronize(false)); }
    void restore() { onEventThread(() -> synchronize(true)); }
    void close() { closed = true; }

    void focusSelected() {
        Sequence sequence = selected();
        if (sequence != null && sequence.getFirstViewer() != null) sequence.getFirstViewer().requestFocus();
    }

    private void synchronize(boolean restore) {
        List<Sequence> live = opened.get();
        Sequence previous = selected(), active = focused.get();
        Sequence next = live.contains(previous) ? previous : live.contains(active) ? active
                : live.isEmpty() ? null : live.get(0);
        YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) images.getModel();
        refreshing = true;
        try {
            Set<String> ids = new HashSet<>();
            for (Sequence sequence : live) {
                String id = Integer.toString(sequence.getId());
                ids.add(id);
                if (model.getIndexById(id) < 0)
                    model.addElement(new YoloImageSelectionEntry(id, sequence.getName(), sequence));
            }
            model.retainIds(ids);
            int index = next == null ? -1 : model.getIndexById(Integer.toString(next.getId()));
            model.setSelectedItem(index < 0 ? null : model.getElementAt(index));
        } finally { refreshing = false; }
        showSelected(restore);
    }

    private Sequence selected() {
        Object entry = images.getSelectedItem();
        return entry instanceof YoloImageSelectionEntry ? (Sequence) ((YoloImageSelectionEntry) entry).getImage() : null;
    }

    private void showSelected(boolean restore) {
        if (closed || !images.isEnabled()) return;
        Sequence selected = selected();
        if (!restore && selected == shown && sameGeometry(selected)) {
            if (selected != null) preview.setTitle(selected.getName());
            return;
        }
        shown = selected;
        if (selected == null) {
            geometry = null;
            preview.setEmptyMessage("Preview will appear here");
            preview.clearImage();
        } else {
            IcyPreviewReader reader = new IcyPreviewReader(selected);
            geometry = reader.info();
            preview.setImageReader(reader, selected.getName());
        }
        selectionChanged.accept(selected);
    }

    private boolean sameGeometry(Sequence sequence) {
        return sequence == null || geometry != null && geometry.width == sequence.getSizeX()
                && geometry.height == sequence.getSizeY() && geometry.channels == sequence.getSizeC()
                && geometry.depth == sequence.getSizeZ() && geometry.frames == sequence.getSizeT();
    }

    private void onEventThread(Runnable action) {
        Runnable guarded = () -> { if (!closed) action.run(); };
        if (SwingUtilities.isEventDispatchThread()) guarded.run();
        else SwingUtilities.invokeLater(guarded);
    }
}
