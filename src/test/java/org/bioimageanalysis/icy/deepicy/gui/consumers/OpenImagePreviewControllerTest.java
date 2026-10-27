/*-
 * Copyright (C) 2026 Carlos Garcia.
 * Licensed under the GNU Lesser General Public License, version 3.
 * https://www.gnu.org/licenses/lgpl-3.0.html
 */
package org.bioimageanalysis.icy.deepicy.gui.consumers;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.icy.model.image.IcyBufferedImage;
import fr.icy.model.sequence.Sequence;
import fr.icy.system.UserUtil;
import fr.icy.system.preferences.GeneralPreferences;
import fr.icy.system.preferences.IcyPreferences;
import io.bioimage.modelrunner.gui.custom.PreviewReader;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageDisplayPanel;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageSelectionEntry;
import io.bioimage.modelrunner.gui.custom.yolo.YoloOpenImageComboBoxModel;

class OpenImagePreviewControllerTest {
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

    @Test void initialFocusManualSelectionAndClosingThePreviewedImageHavePredictableBehavior() throws Exception {
        try (Sequence first = sequence("first"); Sequence active = sequence("active"); Sequence last = sequence("last")) {
            List<Sequence> live = new ArrayList<>(Arrays.asList(first, active, last));
            AtomicReference<Sequence> focus = new AtomicReference<>(active);
            SwingUtilities.invokeAndWait(() -> {
                JComboBox<YoloImageSelectionEntry> images = new JComboBox<>(new YoloOpenImageComboBoxModel());
                TrackingPreview preview = new TrackingPreview();
                OpenImagePreviewController controller = new OpenImagePreviewController(
                        images, preview, () -> live, focus::get, sequence -> { });
                controller.restore();
                assertSame(active, selected(images));
                assertEquals("active", preview.title);
                preview.position = 17;
                focus.set(last);
                controller.refresh();
                assertSame(active, selected(images));
                assertEquals(1, preview.loads);
                assertEquals(17, preview.position);
                images.setSelectedIndex(0);
                assertSame(first, selected(images));
                live.remove(first);
                controller.refresh();
                assertSame(last, selected(images));
                assertEquals("last", preview.title);
                int loads = preview.loads;
                live.remove(active);
                controller.refresh();
                assertEquals(loads, preview.loads);
                live.clear();
                focus.set(null);
                controller.refresh();
                assertNull(images.getSelectedItem());
                assertEquals(1, preview.clears);
                assertEquals("Preview will appear here", preview.message);
                int completedLoads = preview.loads;
                controller.close();
                live.add(active);
                focus.set(active);
                controller.refresh();
                controller.restore();
                assertEquals(completedLoads, preview.loads);
                assertEquals(1, preview.clears);
            });
        }
    }

    @Test void openingTheFirstImageUpdatesEmptyPreviewButHostEventsNeverAlterSystemPreview() throws Exception {
        try (Sequence first = sequence("first"); Sequence second = sequence("second")) {
            List<Sequence> live = new ArrayList<>();
            AtomicReference<Sequence> focus = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                JComboBox<YoloImageSelectionEntry> images = new JComboBox<>(new YoloOpenImageComboBoxModel());
                TrackingPreview preview = new TrackingPreview();
                OpenImagePreviewController controller = new OpenImagePreviewController(
                        images, preview, () -> live, focus::get, sequence -> { });
                controller.restore();
                assertEquals(1, preview.clears);
                live.add(first);
                focus.set(first);
                controller.refresh();
                assertEquals("first", preview.title);
                images.setEnabled(false);
                preview.title = "system folder, file 8";
                preview.position = 23;
                int loads = preview.loads, clears = preview.clears;
                live.add(second);
                focus.set(second);
                controller.refresh();
                live.remove(first);
                controller.refresh();
                assertSame(second, selected(images));
                live.clear();
                focus.set(null);
                controller.refresh();
                assertEquals(loads, preview.loads);
                assertEquals(clears, preview.clears);
                assertEquals("system folder, file 8", preview.title);
                assertEquals(23, preview.position);
                live.add(second);
                focus.set(second);
                controller.refresh();
                images.setEnabled(true);
                controller.restore();
                assertEquals("second", preview.title);
                assertSame(second, selected(images));
            });
        }
    }

    private static Sequence selected(JComboBox<YoloImageSelectionEntry> images) {
        YoloImageSelectionEntry entry = (YoloImageSelectionEntry) images.getSelectedItem();
        return entry == null ? null : (Sequence) entry.getImage();
    }

    private static Sequence sequence(String name) {
        Sequence sequence = new Sequence(new IcyBufferedImage(2, 2, new short[] {100, 200, 300, 400}, false));
        sequence.setName(name);
        return sequence;
    }

    private static final class TrackingPreview extends YoloImageDisplayPanel {
        private static final long serialVersionUID = 1L;
        int loads, clears, position;
        String title, message;
        @Override public void setImageReader(PreviewReader reader, String title) {
            assertTrue(SwingUtilities.isEventDispatchThread());
            loads++;
            position = 0;
            this.title = title;
        }
        @Override public void setTitle(String title) { this.title = title; }
        @Override public void setEmptyMessage(String message) { this.message = message; }
        @Override public void clearImage() { clears++; }
    }
}
