package org.bioimageanalysis.icy.deepicy.gui.consumers;

import fr.icy.extension.ExtensionLoader;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.CellposePluginUI;

import javax.swing.*;
import java.util.LinkedHashMap;
import java.util.List;


/**
 * @author Carlos Garcia
 */
public class CellposeAdapter extends SmallPluginAdapter {

    private JComboBox<String> cytoCbox;
    private JComboBox<String> nucleiCbox;

    public CellposeAdapter() {
        super();
    }

    @SuppressWarnings("unchecked")
    @Override
    public void setComponents(List<JComponent> components) {
        this.componentsGui = components;
        if (varNames != null && varNames.indexOf("Cytoplasm Color:") != -1) {
            this.cytoCbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Cytoplasm Color:"));
        }
        if (varNames != null && varNames.indexOf("Nuclei Color:") != -1) {
            this.nucleiCbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Nuclei Color:"));
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public void setVarNames(List<String> componentNames) {
        this.varNames = componentNames;
        if (componentsGui != null && varNames.indexOf("Cytoplasm Color:") != -1) {
            this.cytoCbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Cytoplasm Color:"));
        }
        if (componentsGui != null && varNames.indexOf("Nuclei Color:") != -1) {
            this.nucleiCbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Nuclei Color:"));
        }
    }

    @Override
    protected void changeOnFocusGained(Sequence imp) {
        updateComboBox(imp, cytoCbox);
        updateComboBox(imp, nucleiCbox);
    }

    private void updateComboBox(Sequence imp, JComboBox<String> cbox) {
        if (cbox == null) return;
        if (imp != null && imp.getDimension5D().sizeC == 3 && cbox.getItemCount() != 2) {
            cbox.setModel(new DefaultComboBoxModel<>(CellposePluginUI.RGB_LIST));
        }
        else if (imp != null && imp.getDimension5D().sizeC == 1 && cbox.getItemCount() != 1) {
            cbox.setModel(new DefaultComboBoxModel<>(CellposePluginUI.GRAYSCALE_LIST));
        }
        else if (imp == null
                || (imp.getDimension5D().sizeC != 1 && imp.getDimension5D().sizeC == 3)) {
            cbox.setModel(new DefaultComboBoxModel<>(CellposePluginUI.RGB_LIST));
        }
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
