package org.bioimageanalysis.icy.deepicy.ui.common.selector;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JLabel;
import javax.swing.JPanel;

import org.bioimageanalysis.icy.deepicy.ui.common.text.TextBox;

import icy.gui.component.sequence.SequenceChooser;

/**
 * A sequence selector. Contains a sequence chooser to select an open sequence.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class SequenceSelector extends Selector
{
    private static final long serialVersionUID = -3933093344970264073L;

    private SequenceChooser sequenceSelector;
    private TextBox axesOrderInfo;
    private TextBox axesSize;
    private JPanel panelLocation;
    private JLabel lblLocation;
    private ComboBoxSelector<String> selectPreproc;

    /**
     * Creates the panel.
     */
    public SequenceSelector()
    {
        super();
        createUI();
    }

    private void createUI()
    {
        addSequenceChooser();
        //addAxesOrderInfo();
        //addAxesSize();
        //addSizeConstraintsInfo();
        //addPreprocessingSelection();
        setTitle("Select sequence:");
    }

    private void addSequenceChooser()
    {
        sequenceSelector = new SequenceChooser(true, "No Sequence", 64);
        GridBagConstraints gbc_sequenceSelector = new GridBagConstraints();
        gbc_sequenceSelector.fill = GridBagConstraints.HORIZONTAL;
        gbc_sequenceSelector.gridx = 1;
        gbc_sequenceSelector.gridy = 0;
        gbc_sequenceSelector.insets = new Insets(0, 0, 5, 5);
        add(sequenceSelector, gbc_sequenceSelector);
    }

    private void addAxesOrderInfo()
    {
    	axesOrderInfo = new TextBox("Axes order", false);
        GridBagConstraints gbc_sequenceSelector = new GridBagConstraints();
        gbc_sequenceSelector.fill = GridBagConstraints.HORIZONTAL;
        gbc_sequenceSelector.gridx = 1;
        gbc_sequenceSelector.gridy = 1;
        gbc_sequenceSelector.insets = new Insets(0, 0, 5, 5);
        add(axesOrderInfo, gbc_sequenceSelector);
    }

    private void addAxesSize()
    {
    	axesSize = new TextBox("Axes size", true);
        GridBagConstraints gbc_sequenceSelector = new GridBagConstraints();
        gbc_sequenceSelector.fill = GridBagConstraints.HORIZONTAL;
        gbc_sequenceSelector.gridx = 1;
        gbc_sequenceSelector.gridy = 2;
        gbc_sequenceSelector.insets = new Insets(0, 0, 5, 5);
        add(axesSize, gbc_sequenceSelector);
    }

    /**
     * Adds the the step and minimum size specifications
     */
    private void addSizeConstraintsInfo()
    {
        panelLocation = new JPanel();
        GridBagLayout gbl_panelLocation = new GridBagLayout();
        gbl_panelLocation.columnWidths = new int[] {459, 0};
        gbl_panelLocation.rowHeights = new int[] {14, 0};
        gbl_panelLocation.columnWeights = new double[] {0.0, Double.MIN_VALUE};
        gbl_panelLocation.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        panelLocation.setLayout(gbl_panelLocation);
        GridBagConstraints gbc_panelLocation = new GridBagConstraints();
        gbc_panelLocation.insets = new Insets(0, 0, 5, 0);
        gbc_panelLocation.fill = GridBagConstraints.BOTH;
        gbc_panelLocation.gridx = 1;
        gbc_panelLocation.gridy = 3;
        add(panelLocation, gbc_panelLocation);
        {
            lblLocation = new JLabel("Step: X=8, Y=8, C=1, Z=4   Minimum size: X=8, Y=8, C=0, Z=4");
            lblLocation.setAlignmentX(Component.CENTER_ALIGNMENT);
            GridBagConstraints gbc_lblLocation = new GridBagConstraints();
            gbc_lblLocation.fill = GridBagConstraints.BOTH;
            gbc_lblLocation.gridx = 0;
            gbc_lblLocation.gridy = 0;
            panelLocation.add(lblLocation, gbc_lblLocation);
        }

    }

    /**
     * Select pre-processing for each tensor using the available pro-processings
     */
    private void addPreprocessingSelection ()
    {        
        selectPreproc = new ComboBoxSelector<String>();
        GridBagLayout gbl_comboPrepr = (GridBagLayout) selectPreproc.getLayout();
        gbl_comboPrepr.rowHeights = new int[] {30, 0};
        GridBagConstraints gbc_comboModel = new GridBagConstraints();
        gbc_comboModel.fill = GridBagConstraints.HORIZONTAL;
        gbc_comboModel.gridx = 1;
        gbc_comboModel.gridy = 4;
        gbc_comboModel.insets = new Insets(0, 0, 5, 5);;
        selectPreproc.setTitle("Pre-processing");
        add(selectPreproc, gbc_comboModel);
    }
    
    /**
     * Return the ComboCox where the pre-processing is specified
     * @return the ComboCox containing the info about the pre-processing
     */
    public ComboBoxSelector<String> getPreprocessingComboBox() {
    	return selectPreproc;
    }
    
    /**
     * Return the TextBox containing the info about the axes order
     * @return the TextBox containing the info about the axes order
     */
    public TextBox getAxesOrderTextBox() {
    	return axesOrderInfo;
    }
    
    /**
     * Return the TextBox containing the info about the axes size
     * @return the TextBox containing the info about the axes size
     */
    public TextBox getAxesSizeTextBox() {
    	return axesSize;
    }
    
    /**
     * REturn the constraints label to modify it
     * @return the constraints label
     */
    public JLabel getConstraintsLabel() {
    	return lblLocation;
    }

    /**
     * @return The current selected sequence.
     */
    public SequenceChooser getSequenceChooser()
    {
        return sequenceSelector;
    }
}
