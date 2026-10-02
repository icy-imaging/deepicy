/*
 * Copyright (c) 2010-2026. Institut Pasteur.
 *
 * This file is part of Icy.
 * Icy is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Icy is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Icy. If not, see <https://www.gnu.org/licenses/>.
 */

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
                    int channels = sequence == null ? 1 : sequence.getSizeC();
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
