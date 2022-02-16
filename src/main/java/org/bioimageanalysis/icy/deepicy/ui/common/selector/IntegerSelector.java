/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.ui.common.selector;

import java.awt.GridBagConstraints;

import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * Integer selector. Allows users to choose an integer value by handling a spinner component.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class IntegerSelector extends Selector
{
    private static final long serialVersionUID = -5713420395036464472L;

    private JSpinner valueSpinner;

    /**
     * Creates the int selector
     */
    public IntegerSelector()
    {
        super();
        createUI();
    }

    private void createUI()
    {
        valueSpinner = new JSpinner(new SpinnerNumberModel(0, Integer.MIN_VALUE, Integer.MAX_VALUE, 1));
        GridBagConstraints gbc_valueSpinner = new GridBagConstraints();
        gbc_valueSpinner.fill = GridBagConstraints.HORIZONTAL;
        gbc_valueSpinner.gridx = 1;
        gbc_valueSpinner.gridy = 0;
        add(valueSpinner, gbc_valueSpinner);
    }

}
