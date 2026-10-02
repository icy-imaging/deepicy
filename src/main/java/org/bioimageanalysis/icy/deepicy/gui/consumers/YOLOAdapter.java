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

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageDisplayPanel;
import io.bioimage.modelrunner.gui.custom.yolo.YoloImageSelectionEntry;
import io.bioimage.modelrunner.gui.custom.yolo.YoloOpenImageComboBoxModel;
import org.bioimageanalysis.icy.deepicy.utils.Constants;

import javax.swing.*;
import java.util.LinkedHashMap;
import java.util.List;


/**
 * @author Carlos Garcia
 */
public class YOLOAdapter extends SmallPluginAdapter {

    private JComboBox<YoloImageSelectionEntry> openImages;
    private YoloImageDisplayPanel imagePreview;
    private OpenImagePreviewController imageController;

    public YOLOAdapter() {
        super();
        System.setProperty("jdll.deepicy.version", Constants.DEEPICY_VERSION);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setComponents(List<JComponent> components) {
        JButton focus = null;
        for (Object comp : components) {
            if (comp instanceof YoloImageDisplayPanel)
                imagePreview = (YoloImageDisplayPanel) comp;
            else if (comp instanceof JComboBox && ((JComboBox) comp).getModel() instanceof YoloOpenImageComboBoxModel)
                openImages = (JComboBox<YoloImageSelectionEntry>) comp;
            else if (comp instanceof JButton && ((JButton) comp).getText().equals("Focus")) {
                focus = (JButton) comp;
            }
        }
        if (imagePreview != null && openImages != null) {
            imageController = new OpenImagePreviewController(openImages, imagePreview,
                    () -> Icy.getMainInterface().getSequences(), () -> Icy.getMainInterface().getActiveSequence(),
                    sequence -> { });
            if (focus != null) focus.addActionListener(e -> imageController.focusSelected());
        }
    }

    @Override
    public void setVarNames(List<String> componentNames) {
        // TODO
    }

    @Override
    protected void changeOnFocusGained(Sequence imp) {
        if (imageController != null) imageController.refresh();
    }

    @Override
    public void notifyParams(LinkedHashMap<String, String> args) {
    	Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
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

}
