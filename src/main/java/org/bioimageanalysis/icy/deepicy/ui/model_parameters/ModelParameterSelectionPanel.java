package org.bioimageanalysis.icy.deepicy.ui.model_parameters;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.ItemListener;
import java.util.List;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.bioimageanalysis.icy.deepicy.ui.common.container.SelectorList;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.ComboBoxSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.FileSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.Selector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.SequenceSelector;

import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;

/**
 * The model parameter selection panel.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelParameterSelectionPanel extends JPanel
{
    private static final long serialVersionUID = 6457239760207119381L;
    private JLabel lblTitle;
    private SelectorList inpSelectorList;
    private SelectorList outSelectorList;
    private JPanel panelProcessButtons;
    private JButton btnBack;
    private JButton btnNext;

    /**
     * Creates the panel.
     */
    public ModelParameterSelectionPanel()
    {
        createUI();
    }

    /**
     * Setup the UI elements.
     */
    private void createUI()
    {
        setGridBagLayout();
        addTitle();
        addModelParameterSelectors();
        addPostprocessingSelector();
        addProcessButtons();
    }

    /**
     * Sets a grid bag layout.
     */
    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {0, 0, 0, 0, 0, 0};
        gridBagLayout.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {0.0, 1.0, 0.2, 0.0, 0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    /**
     * Adds the title of the panel.
     */
    private void addTitle()
    {
        lblTitle = new JLabel("Model Parameters");
        lblTitle.setHorizontalAlignment(SwingConstants.CENTER);
        lblTitle.setFont(
                new Font("Arial", lblTitle.getFont().getStyle() | Font.BOLD, lblTitle.getFont().getSize() + 5));
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);
    }

    /**
     * Adds the parameter selector list.
     */
    private void addModelParameterSelectors()
    {
        inpSelectorList = new SelectorList();
        inpSelectorList.setTitle("Input parameters");
        GridBagConstraints gbc_selectorList = new GridBagConstraints();
        gbc_selectorList.insets = new Insets(0, 0, 5, 0);
        gbc_selectorList.fill = GridBagConstraints.BOTH;
        gbc_selectorList.gridx = 0;
        gbc_selectorList.gridy = 1;
        add(inpSelectorList, gbc_selectorList);
    }

    /**
     * Adds the post processing file selector.
     */
    private void addPostprocessingSelector()
    {
        outSelectorList = new SelectorList();
        outSelectorList.setTitle("Output post-processing");
        GridBagConstraints gbcOutSelectorList = new GridBagConstraints();
        gbcOutSelectorList.insets = new Insets(0, 0, 5, 0);
        gbcOutSelectorList.fill = GridBagConstraints.BOTH;
        gbcOutSelectorList.gridx = 0;
        gbcOutSelectorList.gridy = 2;
        add(outSelectorList, gbcOutSelectorList);

    }

    /**
     * Adds the action buttons panel.
     */
    private void addProcessButtons()
    {
        panelProcessButtons = new JPanel();
        GridBagConstraints gbc_panelProcessButtons = new GridBagConstraints();
        gbc_panelProcessButtons.anchor = GridBagConstraints.SOUTH;
        gbc_panelProcessButtons.insets = new Insets(0, 0, 5, 0);
        gbc_panelProcessButtons.fill = GridBagConstraints.HORIZONTAL;
        gbc_panelProcessButtons.gridx = 0;
        gbc_panelProcessButtons.gridy = 4;
        add(panelProcessButtons, gbc_panelProcessButtons);
        GridBagLayout gbl_panelProcessButtons = new GridBagLayout();
        gbl_panelProcessButtons.columnWidths = new int[] {0, 30, 30, 0};
        gbl_panelProcessButtons.rowHeights = new int[] {23, 0};
        gbl_panelProcessButtons.columnWeights = new double[] {1.0, 0.0, 0.0, Double.MIN_VALUE};
        gbl_panelProcessButtons.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        panelProcessButtons.setLayout(gbl_panelProcessButtons);

        addProcessBackButton();
        addProcessNextButton();
    }

    /**
     * Adds the back button.
     */
    private void addProcessBackButton()
    {
        btnBack = new JButton("Back");
        GridBagConstraints gbc_btnBack = new GridBagConstraints();
        gbc_btnBack.insets = new Insets(0, 0, 0, 5);
        gbc_btnBack.anchor = GridBagConstraints.NORTHWEST;
        gbc_btnBack.gridx = 1;
        gbc_btnBack.gridy = 0;
        panelProcessButtons.add(btnBack, gbc_btnBack);
    }

    /**
     * Adds the next button.
     */
    private void addProcessNextButton()
    {
        btnNext = new JButton("Next");
        GridBagConstraints gbc_btnNext = new GridBagConstraints();
        gbc_btnNext.gridx = 2;
        gbc_btnNext.gridy = 0;
        panelProcessButtons.add(btnNext, gbc_btnNext);

    }

    /**
     * Removes all the input parameter selectors.
     */
    public void clearInputParameterSelectors()
    {
        this.inpSelectorList.removeAllSelectors();
    }

    /**
     * Removes all the output parameter selectors.
     */
    public void clearOutputParameterSelectors()
    {
        this.outSelectorList.removeAllSelectors();
    }

    /**
     * Adds a sequence selector to the panel.
     * 
     * @param tensor
     *        the tensor of interest.
     */
    public void addInputSequenceSelector(TensorSpec tensor)
    {
        SequenceSelector selector = new SequenceSelector();
        // Set the title
        selector.setTitle(tensor.getName());
        // Set the axes order
        selector.getAxesOrderTextBox().setText(tensor.getDisplayableAxesOrder());
        // Set the axes constraints
        selector.getConstraintsLabel().setText(tensor.getDisplayableStepMinConstraints());
        this.inpSelectorList.addSelector(selector);
        selector.getSequenceChooser().setActiveSequenceSelected();
    }
    
    /**
     * Add sequences manually to sequence selector
     * @param seq
     * 	the sequence to add
     * @param name
     * 	name of the selector
     * @throws Exception 
     */
    public void addSequenceToSelector(Sequence seq, String name) throws Exception {
    	SequenceSelector selector = (SequenceSelector) this.inpSelectorList.getSelectorByName(name);
    	selector.getSequenceChooser().addItem(seq);
    	selector.getSequenceChooser().setSelectedSequence(seq);
    }

    /**
     * Adds an output selector to the panel.
     * 
     * @param tensor
     *        the tensor of interest.
     */
    public void addOutputSelector(TensorSpec tensor)
    {
    	ComboBoxSelector<String> selector = new ComboBoxSelector<String>();
        // Set the title
        selector.setTitle(tensor.getName());
        this.outSelectorList.addSelector(selector);
    }

    /**
     * Adds a file selector to the panel.
     * 
     * @param name
     *        Selector name.
     */
    private void addInputFileSelector(String name)
    {
        FileSelector selector = new FileSelector();
        selector.setTitle(name);
        selector.allowDirectorySelection(false);
        this.inpSelectorList.addSelector(selector);
    }

    /**
     * Adds a folder selector to the panel.
     * 
     * @param name
     *        Selector name.
     */
    private void addInputFolderSelector(String name)
    {
        FileSelector selector = new FileSelector();
        selector.setTitle(name);
        selector.allowDirectorySelection(true);
        this.inpSelectorList.addSelector(selector);
    }

    /**
     * Retrieves the list of selectors in the panel.
     * 
     * @return List of active selectors in the panel.
     */
    public List<Selector> getInputParameterSelectors()
    {
        return this.inpSelectorList.getSelectors();
    }
    
    /**
     * Set the pre-processing options for each tensor. In the case any pre-processing 
     * exits, the 
     * @param txt
     * 	list of possible post-processings to be applied for each tensor. 
     * @param tensorName
     * 	the name of the tensor to which the post-processing size corresponds
     * @throws Exception if the tensorName does not correspond with any existing output tensor of the model
     */
    public void setAvailablePostprocessing(List<String> txt, String tensorName) throws Exception {
    	ComboBoxSelector<String> seqSelector = (ComboBoxSelector<String>) outSelectorList.getSelectorByName(tensorName);
    	seqSelector.getComboBox()
    		.setModel(new DefaultComboBoxModel<>(txt.toArray(new String[txt.size()])));
    }
    
    /**
     * Gets the name of the post-processing routine selected associated to a tensor
     * @param tensorName
     * 	the name of the tensor to which the post-processing corresponds
     * @throws Exception if the tensorName does not correspond with any existing output tensor of the model
     */
    public String getSelectedPostprocessing(String tensorName) throws Exception {
    	ComboBoxSelector<String> seqSelector = (ComboBoxSelector<String>) outSelectorList.getSelectorByName(tensorName);
    	return  (String) seqSelector.getComboBox().getSelectedItem();
    }
    
    /**
     * Set the pre-processing options for each tensor. In the case any pre-processing 
     * exits, the 
     * @param txt
     * 	list of possible pre-processings to be applied for each tensor. 
     * @param tensorName
     * 	the name of the tensor to which the pre-processing corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public void setAvailablePreprocessing(List<String> txt, String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	seqSelector.getPreprocessingComboBox()
    		.getComboBox().setModel(new DefaultComboBoxModel<>(txt.toArray(new String[txt.size()])));
    }
    
    /**
     * Gets the name of the pre-processing routine selected associated to a tensor
     * @param tensorName
     * 	the name of the tensor to which the pre-processing corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public String getSelectedPreprocessing(String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	return (String) seqSelector.getPreprocessingComboBox().getComboBox().getSelectedItem();
    }
    
    /**
     * Set the axes size in the axes size textbox
     * @param txt
     * 	the axes size. It needs to be separated by commas and following the axes order
     * 	specified in the axes order info. Example: 256,256,3
     * @param tensorName
     * 	the name of the tensor to which the dimension size corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public void setAxesSize(String txt, String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	seqSelector.getAxesSizeTextBox().setText(txt);
    }
    
    /**
     * Gets the tile size for each axes specified by the user
     * @param tensorName
     * 	the name of the tensor to which the dimension size corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public String getAxesSize(String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	return seqSelector.getAxesSizeTextBox().getText();
    }
    
    /**
     * Set the axes order info in the axes order info textbox
     * @param txt
     * 	the axes order info. Usually in the following format: dim_letter,dim_letter,....,dim_letter
     * 	where dim_letter can be either X, Y, Z, or C
     * @param tensorName
     * 	the name of the tensor to which the dimension order corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public void setAxesOrderInfo(String txt, String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	seqSelector.getAxesOrderTextBox().setText(txt);
    }
    
    /**
     * Set the constraints for each of the axes regarding step and minimum size
     * @param txt
     * 	the axes constraints. Usually in the following format: 
     * 	Minimum size: X=8, Y=8, C=0, Z=4   Step: X=8, Y=8, C=1, Z=4
     * @param tensorName
     * 	the name of the tensor to which the dimension order corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public void setAxesConstrainsts(String txt, String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	seqSelector.getConstraintsLabel().setText(txt);
    }
    
    /**
     * Return the input selectorList
     * @return the selectorList
     */
    public SelectorList getInpSelectorList() {
    	return inpSelectorList;
    }
    
    /**
     * Return the output selectorList
     * @return the selectorList
     */
    public SelectorList getOutSelectorList() {
    	return outSelectorList;
    }

    /**
     * Adds a listener called when a sequence is selected.
     * 
     * @param listener
     *        The listener.
     * @throws Exception if the name chosen is repeated or missing
     */
    public void addSequenceChangeListener(ItemListener listener, String tensorName) throws Exception
    {
    	SequenceSelector seqSelector = (SequenceSelector) inpSelectorList.getSelectorByName(tensorName);
    	// Set the tensor name to the chooser so it can be identified later
    	seqSelector.getSequenceChooser().setName(tensorName);
    	seqSelector.getSequenceChooser().addItemListener(listener);
    }

    /**
     * Adds a listener called when the back button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addBackButtonListener(ActionListener listener)
    {
        btnBack.addActionListener(listener);
    }

    /**
     * Removes a listener called when the back button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeBackButtonListener(ActionListener listener)
    {
        btnBack.removeActionListener(listener);
    }

    /**
     * Adds a listener called when the next button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addNextButtonListener(ActionListener listener)
    {
        btnNext.addActionListener(listener);
    }

    /**
     * Removes a listener called when the next button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeNextButtonListener(ActionListener listener)
    {
        btnNext.removeActionListener(listener);
    }

    @Override
    public void setEnabled(boolean enabled)
    {
        super.setEnabled(enabled);
        
        this.inpSelectorList.getSelectors().stream()
        		.forEach(s -> {
        			((SequenceSelector) s).getPreprocessingComboBox().getComboBox().setEnabled(enabled);
        			((SequenceSelector) s).getSequenceChooser().setEnabled(enabled);
        			((SequenceSelector) s).getAxesSizeTextBox().getTextField().setEnabled(enabled);
        		});
        
        this.outSelectorList.getSelectors().stream()
        		.forEach(s -> {
        			((ComboBoxSelector<String>) s).getComboBox().setEnabled(enabled);
        		});
        this.btnBack.setEnabled(enabled);
        this.btnNext.setEnabled(enabled);
    }

}
