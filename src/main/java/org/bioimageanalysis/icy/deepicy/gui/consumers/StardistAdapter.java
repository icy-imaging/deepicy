package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.util.LinkedHashMap;
import java.util.List;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;

import icy.sequence.Sequence;

/**
 * @author Carlos Garcia
 */
public class StardistAdapter extends SmallPluginAdapter {
	
	private JComboBox<String> cbox;
	
	public StardistAdapter() {
        super();
	}

	@SuppressWarnings("unchecked")
	@Override
	public void setComponents(List<JComponent> components) {
		this.componentsGui = components;
		if (varNames != null && varNames.indexOf("Select a model:") != -1) {
			this.cbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Select a model:"));
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	public void setVarNames(List<String> componentNames) {
		this.varNames = componentNames;
		if (componentsGui != null && varNames.indexOf("Select a model:") != -1) {
			this.cbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Select a model:"));
		}
	}

	@Override
	protected void changeOnFocusGained(Sequence imp) {
		updateComboBox(imp);		
	}
	
	private void updateComboBox(Sequence imp) {
		if (cbox == null) return;
		String firstItem = cbox.getItemAt(0);
		String selected = (String) cbox.getSelectedItem();
		int nItems = cbox.getItemCount();
		if (imp != null && imp.getDimension5D().sizeC == 3
				&& (nItems != 2 || !firstItem.equals("StarDist H&E Nuclei Segmentation"))) {
	        cbox.setModel(new DefaultComboBoxModel<>(new String[] {"StarDist H&E Nuclei Segmentation", "your custom model"}));
	        if (selected.equals("your custom model"))
	        	cbox.setSelectedIndex(1);
		} else if (imp != null && imp.getDimension5D().sizeC == 1
				&& (nItems != 2 || !firstItem.equals("StarDist Fluorescence Nuclei Segmentation"))) {
	        cbox.setModel(new DefaultComboBoxModel<>(new String[] {"StarDist Fluorescence Nuclei Segmentation", "your custom model"}));
	        if (selected.equals("your custom model"))
	        	cbox.setSelectedIndex(1);
		} else if (imp == null 
				|| (imp.getDimension5D().sizeC != 1 && imp.getDimension5D().sizeC == 3 && nItems != 3)) {
	        cbox.setModel(new DefaultComboBoxModel<>(new String[] {"StarDist Fluorescence Nuclei Segmentation", "StarDist H&E Nuclei Segmentation", "your custom model"}));
	        if (selected.equals("your custom model"))
	        	cbox.setSelectedIndex(2);
		}
	}

	@Override
	public void notifyParams(LinkedHashMap<String, String> args) {
		// empty method
	}

	@Override
	public void updateGUI() {
		// TODO Auto-generated method stub
		
	}

}
