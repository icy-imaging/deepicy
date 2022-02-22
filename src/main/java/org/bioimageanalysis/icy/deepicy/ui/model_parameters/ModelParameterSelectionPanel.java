package org.bioimageanalysis.icy.deepicy.ui.model_parameters;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.ItemListener;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileFilter;

import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.ui.common.container.SelectorList;
import org.bioimageanalysis.icy.deepicy.ui.common.file.VerticalFileSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.FileSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.Selector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.SequenceSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.text.TextBox;

/**
 * The model parameter selection panel.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelParameterSelectionPanel extends JPanel
{
    private static final long serialVersionUID = 6457239760207119381L;
    private JLabel lblTitle;
    private SelectorList selectorList;
    private VerticalFileSelector fileSelectorPreprocessing;
    private VerticalFileSelector fileSelectorPostprocessing;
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
        addPreprocessingFileSelector();
        addPostprocessingFileSelector();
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
        gridBagLayout.rowWeights = new double[] {0.0, 1.0, 0.0, 0.0, 0.0, Double.MIN_VALUE};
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
        selectorList = new SelectorList();
        selectorList.setTitle("Input parameters");
        GridBagConstraints gbc_selectorList = new GridBagConstraints();
        gbc_selectorList.insets = new Insets(0, 0, 5, 0);
        gbc_selectorList.fill = GridBagConstraints.BOTH;
        gbc_selectorList.gridx = 0;
        gbc_selectorList.gridy = 1;
        add(selectorList, gbc_selectorList);
    }

    /**
     * Adds the pre processing file selector.
     */
    private void addPreprocessingFileSelector()
    {
        fileSelectorPreprocessing = new VerticalFileSelector();
        fileSelectorPreprocessing.setTitle("Pre-processing:");
        fileSelectorPreprocessing.setDefaultSelectorText("Select a protocol file...");
        fileSelectorPreprocessing.addChoosableFileFilter(new FileFilter()
        {
            @Override
            public String getDescription()
            {
                return "Protocol files";
            }

            @Override
            public boolean accept(File f)
            {
                String fileName = f.toPath().getFileName().toString().toLowerCase();
                return fileName.endsWith(".protocol") || fileName.endsWith(".xml");
            }
        });

        GridBagConstraints gbc_fileSelectorPreprocessing = new GridBagConstraints();
        gbc_fileSelectorPreprocessing.fill = GridBagConstraints.BOTH;
        gbc_fileSelectorPreprocessing.gridx = 0;
        gbc_fileSelectorPreprocessing.gridy = 2;

        add(fileSelectorPreprocessing, gbc_fileSelectorPreprocessing);
    }

    /**
     * Adds the post processing file selector.
     */
    private void addPostprocessingFileSelector()
    {
        fileSelectorPostprocessing = new VerticalFileSelector();
        fileSelectorPostprocessing.setTitle("Post-processing:");
        fileSelectorPostprocessing.setDefaultSelectorText("Select a protocol file...");
        fileSelectorPostprocessing.addChoosableFileFilter(new FileFilter()
        {
            @Override
            public String getDescription()
            {
                return "Protocol files";
            }

            @Override
            public boolean accept(File f)
            {
                String fileName = f.toPath().getFileName().toString().toLowerCase();
                return fileName.endsWith(".protocol") || fileName.endsWith(".xml");
            }
        });

        GridBagConstraints gbc_fileSelectorPostprocessing = new GridBagConstraints();
        gbc_fileSelectorPostprocessing.fill = GridBagConstraints.BOTH;
        gbc_fileSelectorPostprocessing.gridx = 0;
        gbc_fileSelectorPostprocessing.gridy = 3;

        add(fileSelectorPostprocessing, gbc_fileSelectorPostprocessing);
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
     * Removes all the parameter selectors.
     */
    public void clearInputParameterSelectors()
    {
        this.selectorList.removeAllSelectors();
    }

    /**
     * TODO do we need folders or files as inputs
     * Adds a given parameter selector to the selector list.
     * 
     * @param tensor
     *        tensor of interest.
     * @param icyType
     *        Type of element in the parameter.
     */
    public void addInputParameterSelector(TensorSpec tensor, String icyType)
    {
        switch (icyType)
        {
            case "sequence":
                addInputSequenceSelector(tensor);
                break;
            case "file":
                addInputFileSelector(tensor.getName());
                break;
            case "folder":
                addInputFolderSelector(tensor.getName());
                break;
            default:
                System.out.println("Unknown icy type \"" + icyType + "\" for input tensor " + tensor.getName());
                break;
        }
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
        this.selectorList.addSelector(selector);
        selector.getSequenceChooser().setActiveSequenceSelected();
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
        this.selectorList.addSelector(selector);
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
        this.selectorList.addSelector(selector);
    }

    /**
     * Retrieves the list of selectors in the panel.
     * 
     * @return List of active selectors in the panel.
     */
    public List<Selector> getInputParameterSelectors()
    {
        return this.selectorList.getSelectors();
    }

    /**
     * Sets the pre-processing protocol file path.
     * 
     * @param protocolPath
     *        Path of the protocol.
     */
    public void setPreprocessingProtocolPath(Path protocolPath)
    {
        this.fileSelectorPreprocessing.setSelectedFile(protocolPath);
    }

    /**
     * Retrieves the path of the pre-processing protocol file.
     * 
     * @return Path of the protocol.
     */
    public Path getPreprocessingProtocolPath()
    {
        return this.fileSelectorPreprocessing.getSelectedFile();
    }

    /**
     * Sets the post-processing protocol file path.
     * 
     * @param protocolPath
     *        Path of the protocol.
     */
    public void setPostprocessingProtocolPath(Path protocolPath)
    {
        this.fileSelectorPostprocessing.setSelectedFile(protocolPath);
    }

    /**
     * Retrieves the path of the post-processing protocol file.
     * 
     * @return Path of the protocol.
     */
    public Path getPostprocessingProtocolPath()
    {
        return this.fileSelectorPostprocessing.getSelectedFile();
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
    	SequenceSelector seqSelector = (SequenceSelector) selectorList.getSelectorByName(tensorName);
    	seqSelector.getAxesSizeTextBox().setText(txt);
    }
    
    /**
     * Gets the tile size for each axes specified by the user
     * @param tensorName
     * 	the name of the tensor to which the dimension size corresponds
     * @throws Exception if the tensorName does not correspond with any existing input tensor of the model
     */
    public String getAxesSize(String tensorName) throws Exception {
    	SequenceSelector seqSelector = (SequenceSelector) selectorList.getSelectorByName(tensorName);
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
    	SequenceSelector seqSelector = (SequenceSelector) selectorList.getSelectorByName(tensorName);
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
    	SequenceSelector seqSelector = (SequenceSelector) selectorList.getSelectorByName(tensorName);
    	seqSelector.getConstraintsLabel().setText(txt);
    }
    
    /**
     * Return the selectorList
     * @return the selectorList
     */
    public SelectorList getSelectorList() {
    	return selectorList;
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
    	SequenceSelector seqSelector = (SequenceSelector) selectorList.getSelectorByName(tensorName);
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

}
