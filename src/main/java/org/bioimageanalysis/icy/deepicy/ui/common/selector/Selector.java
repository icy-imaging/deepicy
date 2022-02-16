package org.bioimageanalysis.icy.deepicy.ui.common.selector;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * An abstract selector of some sort. It contains a title on the left and a specific component on the right (defined in the subclasses).
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public abstract class Selector extends JPanel
{
    private static final long serialVersionUID = 135952618564854697L;

    private JLabel lblTitle;

    /**
     * Create the panel.
     */
    public Selector()
    {
        createUI();
    }

    private void createUI()
    {
        setGridBagLayout();
        addTitle();
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {46, 30, 0};
        gridBagLayout.rowHeights = new int[] {22, 0};
        gridBagLayout.columnWeights = new double[] {0.0, 1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    private void addTitle()
    {
        lblTitle = new JLabel("Select option:");
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.anchor = GridBagConstraints.EAST;
        gbc_lblTitle.insets = new Insets(0, 0, 0, 5);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);
    }

    /**
     * Sets the selector title.
     * 
     * @param title
     *        Title to set.
     */
    public void setTitle(String title)
    {
        if (title != null)
            lblTitle.setText(title);
        else
            lblTitle.setText("Select option:");
    }

    /**
     * @return The title of this selector.
     */
    public String getTitle()
    {
        return lblTitle.getText();
    }

    @Override
    public void setToolTipText(String text)
    {
        super.setToolTipText(text);
        lblTitle.setToolTipText(text);
    }

}
