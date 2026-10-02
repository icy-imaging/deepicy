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
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.bioimageanalysis.icy.deepicy.utils.Constants;
import plugins.tinevez.imglib2icy.ImgLib2IcyFunctions;

import javax.swing.*;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;


/**
 * @author Carlos Garcia
 */
public class YOLOAdapter extends SmallPluginAdapter {

    private JButton focusBtn;

    private JComboBox<YoloImageSelectionEntry> openImages;

    private YoloImageDisplayPanel imagePreview;

    public YOLOAdapter() {
        super();
        System.setProperty("jdll.deepicy.version", Constants.DEEPICY_VERSION);
    }

    @Override
    public void setComponents(List<JComponent> components) {
        for (Object comp : components) {
            if (comp instanceof YoloImageDisplayPanel)
                imagePreview = (YoloImageDisplayPanel) comp;
            else if (comp instanceof JComboBox && ((JComboBox) comp).getModel() instanceof YoloOpenImageComboBoxModel)
                openImages = (JComboBox<YoloImageSelectionEntry>) comp;
            else if (comp instanceof JButton && ((JButton) comp).getText().equals("Focus")) {
                focusBtn = (JButton) comp;
                focusBtn.addActionListener(e -> focusSelected());
            }
        }
        if (imagePreview != null && openImages != null) {
            openImages.addActionListener(e -> updateSequencePreview());
        }
        if (openImages != null) {
        	for (Sequence imp : Icy.getMainInterface().getSequences()) {
                YoloImageSelectionEntry entry = new YoloImageSelectionEntry(imp.getId() + "", imp.getName(), imp);
                YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
                model.addElement(entry);
            }
        }
    }

    @Override
    public void setVarNames(List<String> componentNames) {
        // TODO
    }

    @Override
    protected void changeOnFocusGained(Sequence imp) {
        updateSequenceSelectComboBox(imp);
    }

    private void updateSequenceSelectComboBox(Sequence imp) {
        if (openImages == null) return;
        if (imp == null) {
            YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
            Set<String> liveIds = new HashSet<>();
            for (Sequence seq : Icy.getMainInterface().getSequences()) {
                liveIds.add(seq.getId() + "");
            }
            model.retainIds(liveIds);
            if (model.getSize() > 0)
                updateSequencePreview();
        }
        else if (((YoloOpenImageComboBoxModel) openImages.getModel()).getIndexById(imp.getId() + "") == -1) {
            YoloImageSelectionEntry entry = new YoloImageSelectionEntry(imp.getId() + "", imp.getName(), imp);
            YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
            model.addElement(entry);
            if (model.getSize() == 1) {
                model.setSelectedItem(entry);
                updateSequencePreview((Sequence) entry.getImage(), entry.getTitle());
            }
        }

    }

    private <T extends RealType<T> & NativeType<T>>
    void updateSequencePreview() {
        if (imagePreview == null) return;
        YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
        if (model.getSize() == 0 || (YoloImageSelectionEntry) model.getSelectedItem() == null) {
            updateSequencePreview(null, null);
        }
        else {
            YoloImageSelectionEntry item = (YoloImageSelectionEntry) model.getSelectedItem();
            updateSequencePreview((Sequence) item.getImage(), item.getTitle());
        }
    }

    private <T extends RealType<T> & NativeType<T>>
    void updateSequencePreview(Sequence imp, String title) {
        if (imagePreview == null) return;
        if (imp == null && (openImages.getModel().getSize() == 0 || openImages.getModel().getSelectedItem() == null)) {
            imagePreview.clearImage();
            ;
        }
        else if (imp == null) {
            YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
            Sequence seq = (Sequence) ((YoloImageSelectionEntry) model.getSelectedItem()).getImage();
            imagePreview.setImage((RandomAccessibleInterval<T>) ImgLib2IcyFunctions.wrap(seq), title);
        }
        else {
            imagePreview.setImage((RandomAccessibleInterval<T>) ImgLib2IcyFunctions.wrap(imp), title);
        }
    }

    private void focusSelected() {
        YoloOpenImageComboBoxModel model = (YoloOpenImageComboBoxModel) openImages.getModel();
        Sequence seq = (Sequence) ((YoloImageSelectionEntry) model.getSelectedItem()).getImage();
        seq.getFirstViewer().requestFocus();
    }

    @Override
    public void notifyParams(LinkedHashMap<String, String> args) {
    	Thread.currentThread().setContextClassLoader(ExtensionLoader.getLoader());
    }

    @Override
    public void updateGUI() {
        // TODO Auto-generated method stub

    }

}
