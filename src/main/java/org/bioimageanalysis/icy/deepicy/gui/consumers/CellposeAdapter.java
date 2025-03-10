package org.bioimageanalysis.icy.deepicy.gui.consumers;

import java.util.List;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;

import icy.sequence.Sequence;


/**
 * @author Carlos Garcia
 */
public class CellposeAdapter extends SmallPluginAdapter {
	
	private JComboBox<String> cbox;
	
	public CellposeAdapter() {
        super();
	}

	@SuppressWarnings("unchecked")
	@Override
	public void setComponents(List<JComponent> components) {
		this.componentsGui = components;
		if (varNames != null && varNames.indexOf("Channel:") != -1) {
			this.cbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Channel:"));
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	public void setVarNames(List<String> componentNames) {
		this.varNames = componentNames;
		if (componentsGui != null && varNames.indexOf("Channel:") != -1) {
			this.cbox = (JComboBox<String>) componentsGui.get(varNames.indexOf("Channel:"));
		}
	}

	@Override
	protected void changeOnFocusGained(Sequence imp) {
		updateComboBox(imp);		
	}
	
	private void updateComboBox(Sequence imp) {
		if (cbox == null) return;
		if (imp != null && imp.getDimension5D().sizeC == 3 && cbox.getItemCount() != 2) {
	        cbox.setModel(new DefaultComboBoxModel<>(new String[] {"[2,3]", "[2,1]"}));
		} else if (imp != null && imp.getDimension5D().sizeC == 1 && cbox.getItemCount() != 1) {
	        cbox.setModel(new DefaultComboBoxModel<>(new String[] {"[0,0]"}));
		} else if (imp == null 
				|| (imp.getDimension5D().sizeC != 1 && imp.getDimension5D().sizeC == 3)) {
	        cbox.setModel(new DefaultComboBoxModel<>(new String[] {"[0,0]", "[2,3]", "[2,1]"}));
		}
	}

}
