package org.bioimageanalysis.icy.deepicy.ui.common.selector;

import java.awt.GridBagConstraints;

import javax.swing.JComboBox;

/**
 * A combo box selector holding elements of the specified type in the inner combo box.
 * 
 * @author Daniel Felipe Gonzalez Obando
 * @param <T>
 *        The type of the elements in the combo box.
 */
public class ComboBoxSelector<T> extends Selector
{
    private static final long serialVersionUID = -5566656537886098228L;

    private JComboBox<T> comboSelector;

    /**
     * Creates the panel.
     */
    public ComboBoxSelector()
    {
        super();
        createComboBoxUI();
    }

    private void createComboBoxUI()
    {
        addComboBox();
    }

    private void addComboBox()
    {
        comboSelector = new JComboBox<>();
        GridBagConstraints gbc_comboSelector = new GridBagConstraints();
        gbc_comboSelector.fill = GridBagConstraints.HORIZONTAL;
        gbc_comboSelector.gridx = 1;
        gbc_comboSelector.gridy = 0;
        add(comboSelector, gbc_comboSelector);
    }

    /**
     * @return The combo box holding the elements for this selector.
     */
    public JComboBox<T> getComboBox()
    {
        return comboSelector;
    }

}
