package org.bioimageanalysis.icy.deepicy.ui.model_selection;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.ItemListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.ui.common.container.SelectorList;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.ComboBoxSelector;
import org.bioimageanalysis.icy.deepicy.ui.common.text.DescriptionTextArea;

import icy.resource.ResourceUtil;
import icy.resource.icon.IcyIcon;

/**
 * Panel allowing users to select an available trained deep learning model.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelSelectionPanel extends JPanel
{
    private static final long serialVersionUID = -5792846218384099794L;

    private JLabel lblTitle;

    private ComboBoxSelector<String> comboModel;
    private ComboBoxSelector<String> comboEngine;

    private JPanel panelModelButtons;
    private JButton btnImport;
    private JButton btnBioimageio;
    // TODO remove engine installation
    private JButton btnDwnldEngines;

    private DescriptionTextArea descriptionTextArea;

    private JPanel panelProcessButtons;
    private JButton btnNext;
    private JButton btnCancel;
    private JButton btnDownloadModel;
    private JButton btnStopDownloadModel;
    private JButton btnTestModel;
    private JProgressBar progressBar;

	private SelectorList inpSelectorList;

    /**
     * Creates the panel.
     */
    public ModelSelectionPanel()
    {
        createUI();
    }

    private void createUI()
    {
        setGridBagLayout();
        addTitle();
        addModelSelector();
        addEngineSelector();
        addModelButtons();
        addImageSelectors();
        addModelDescription();
        addProgressBar();
        addProcessButtons();
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {0, 0, 0, 0, 0, 0, 0, 0};
        gridBagLayout.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {0.0, 0.0, 0.0, 0.0, 0.5, 1.0, 0.0, 0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    /**
     * Adds the panel title.
     */
    private void addTitle()
    {
        lblTitle = new JLabel("Model Selection");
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
     * Adds the model selection combo box.
     */
    private void addModelSelector()
    {
        comboModel = new ComboBoxSelector<String>();
        GridBagLayout gbl_comboModel = (GridBagLayout) comboModel.getLayout();
        gbl_comboModel.rowHeights = new int[] {30, 0};
        GridBagConstraints gbc_comboModel = new GridBagConstraints();
        gbc_comboModel.insets = new Insets(0, 0, 5, 0);
        gbc_comboModel.fill = GridBagConstraints.BOTH;
        gbc_comboModel.gridx = 0;
        gbc_comboModel.gridy = 2;
        comboModel.setTitle("Model");
        add(comboModel, gbc_comboModel);
    }

    /**
     * Adds the engine (Deep Learning Framework) selection combo box.
     */
    private void addEngineSelector()
    {
    	comboEngine = new ComboBoxSelector<String>();
        comboEngine.setTitle("Engine");
    	btnDwnldEngines = new JButton("Install");
    	
    	GridBagLayout gblEngineSelect = new GridBagLayout();
        gblEngineSelect.columnWeights = new double[] {0.8, 0.2};
    	JPanel enginePn = new JPanel(gblEngineSelect);
        
        GridBagConstraints gbcCombo = new GridBagConstraints();
        gbcCombo.gridx = 0;
        gbcCombo.gridy = 0;
        gbcCombo.insets = new Insets(0, 0, 0, 0);
        gbcCombo.fill = GridBagConstraints.BOTH;
        enginePn.add(comboEngine, gbcCombo);
        GridBagConstraints gbcButton = new GridBagConstraints();
        gbcButton.gridx = 1;
        gbcButton.gridy = 0;
        gbcButton.insets = new Insets(0, 5, 5, 0);
        gbcButton.fill = GridBagConstraints.BOTH;
        /**
         * TODO remove engine installation button
         * enginePn.add(btnDwnldEngines, gbcButton);
         */
        GridBagConstraints gbcEngineSelector = new GridBagConstraints();
        gbcEngineSelector.insets = new Insets(0, 0, 5, 0);
        gbcEngineSelector.fill = GridBagConstraints.BOTH;
        gbcEngineSelector.gridx = 0;
        gbcEngineSelector.gridy = 3;
        add(enginePn, gbcEngineSelector);
    }

    /**
     * Adds the engine (Deep Learning Framework) selection combo box.
     */
    private void addImageSelectors()
    {
    	inpSelectorList = new SelectorList();
    	inpSelectorList.setTitle("Input images");
        GridBagConstraints gbcEngineSelector = new GridBagConstraints();
        gbcEngineSelector.insets = new Insets(0, 0, 5, 0);
        gbcEngineSelector.fill = GridBagConstraints.BOTH;
        gbcEngineSelector.gridx = 0;
        gbcEngineSelector.gridy = 4;
        add(inpSelectorList, gbcEngineSelector);

    }

    /**
     * Adds the Bioimage.io and import buttons.
     */
    private void addModelButtons()
    {
        panelModelButtons = new JPanel();
        GridBagConstraints gbc_panelModelButtons = new GridBagConstraints();
        gbc_panelModelButtons.insets = new Insets(0, 0, 5, 0);
        gbc_panelModelButtons.fill = GridBagConstraints.BOTH;
        gbc_panelModelButtons.gridx = 0;
        gbc_panelModelButtons.gridy = 1;
        add(panelModelButtons, gbc_panelModelButtons);

        GridBagLayout gbl_panelModelButtons = new GridBagLayout();
        gbl_panelModelButtons.columnWidths = new int[] {0, 100, 100, 0, 0};
        gbl_panelModelButtons.rowHeights = new int[] {30, 0};
        gbl_panelModelButtons.columnWeights = new double[] {1.0, 0.0, 0.0, 1.0, Double.MIN_VALUE};
        gbl_panelModelButtons.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        panelModelButtons.setLayout(gbl_panelModelButtons);

        addModelImportButton();
        addModelBioimageioButton();
        // Set the buttons disabled until the models are found
        // either in the local or Bioimage.io repo
        setBioimageioButtonEnabled(false);
        setImportButtonEnabled(false);

    }

    /**
     * Adds the import button.
     */
    private void addModelImportButton()
    {
        btnImport = new JButton("Local", new IcyIcon(ResourceUtil.ICON_OPEN));
        GridBagConstraints gbc_btnImport = new GridBagConstraints();
        gbc_btnImport.insets = new Insets(0, 0, 0, 5);
        gbc_btnImport.gridx = 1;
        gbc_btnImport.gridy = 0;
        panelModelButtons.add(btnImport, gbc_btnImport);
    }

    /**
     * Adds the bioimage.io button.
     */
    private void addModelBioimageioButton()
    {
        btnBioimageio = new JButton("Bioimage.io", new IcyIcon(ResourceUtil.ICON_BROWSER));
        GridBagConstraints gbc_btnDownload = new GridBagConstraints();
        gbc_btnDownload.insets = new Insets(0, 0, 0, 5);
        gbc_btnDownload.gridx = 2;
        gbc_btnDownload.gridy = 0;
        panelModelButtons.add(btnBioimageio, gbc_btnDownload);
    }

    /**
     * Adds the text area containing the model description.
     */
    private void addModelDescription()
    {
        descriptionTextArea = new DescriptionTextArea();
        GridBagConstraints gbc_descriptionTextArea = new GridBagConstraints();
        gbc_descriptionTextArea.insets = new Insets(0, 0, 5, 0);
        gbc_descriptionTextArea.fill = GridBagConstraints.BOTH;
        gbc_descriptionTextArea.gridx = 0;
        gbc_descriptionTextArea.gridy = 5;
        add(descriptionTextArea, gbc_descriptionTextArea);
    }

    /**
     * Add a progress bar for model download
     */
    private void addProgressBar()
    {
        JPanel panelDownload = new JPanel();
        GridBagConstraints gbc_panelModelButtons = new GridBagConstraints();
        gbc_panelModelButtons.insets = new Insets(0, 0, 5, 0);
        gbc_panelModelButtons.fill = GridBagConstraints.BOTH;
        gbc_panelModelButtons.gridx = 0;
        gbc_panelModelButtons.gridy = 6;
        add(panelDownload, gbc_panelModelButtons);

        GridBagLayout gbl_panelModelButtons = new GridBagLayout();
        gbl_panelModelButtons.columnWidths = new int[] {100, 10};
        gbl_panelModelButtons.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        panelDownload.setLayout(gbl_panelModelButtons);

        progressBar = new JProgressBar(0, 100);
        progressBar.setEnabled(false);
        progressBar.setIndeterminate(false);
        GridBagConstraints gbc_progressBar = new GridBagConstraints();
        gbc_progressBar.insets = new Insets(0, 0, 5, 0);
        gbc_progressBar.fill = GridBagConstraints.HORIZONTAL;
        gbc_progressBar.gridx = 0;
        panelDownload.add(progressBar, gbc_progressBar);
        
        btnStopDownloadModel = new JButton("Stop");
        btnStopDownloadModel.setEnabled(false);
        GridBagConstraints gbc_stopDwnld = new GridBagConstraints();
        gbc_stopDwnld.insets = new Insets(0, 5, 5, 5);
        gbc_stopDwnld.fill = GridBagConstraints.HORIZONTAL;
        gbc_progressBar.gridx = 1;
        panelDownload.add(btnStopDownloadModel, gbc_stopDwnld);
    }

    /**
     * Adds the action buttons area at the bottom.
     */
    private void addProcessButtons()
    {
        panelProcessButtons = new JPanel();
        GridBagConstraints gbc_panelProcessButtons = new GridBagConstraints();
        gbc_panelProcessButtons.fill = GridBagConstraints.BOTH;
        gbc_panelProcessButtons.gridx = 0;
        gbc_panelProcessButtons.gridy = 7;
        add(panelProcessButtons, gbc_panelProcessButtons);

        GridBagLayout gbl_panelProcessButtons = new GridBagLayout();
        gbl_panelProcessButtons.columnWidths = new int[] {0, 0, 0};
        gbl_panelProcessButtons.rowHeights = new int[] {23, 0};
        gbl_panelProcessButtons.columnWeights = new double[] {1.0, 0.0, 0.0};
        gbl_panelProcessButtons.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        panelProcessButtons.setLayout(gbl_panelProcessButtons);

        addProcessDownloadModelButton();
        addProcessTestModelButton();
        addProcessCancelButton();
        addProcessNextButton();
    }

    /**
     * Adds the cancel button on the button area.
     */
    private void addProcessDownloadModelButton()
    {
        btnDownloadModel = new JButton("Download model");
        btnDownloadModel.setEnabled(false);
        GridBagConstraints gbc_btnDownload = new GridBagConstraints();
        gbc_btnDownload.insets = new Insets(0, 0, 0, 5);
        gbc_btnDownload.gridx = 1;
        gbc_btnDownload.gridy = 0;
        panelProcessButtons.add(btnDownloadModel, gbc_btnDownload);
    }

    /**
     * Adds the test button on the button area.
     */
    private void addProcessTestModelButton()
    {
        btnTestModel = new JButton("Test on sample");
        btnTestModel.setEnabled(false);
        GridBagConstraints gbc_btnTest = new GridBagConstraints();
        gbc_btnTest.insets = new Insets(0, 0, 0, 5);
        gbc_btnTest.gridx = 2;
        gbc_btnTest.gridy = 0;
        panelProcessButtons.add(btnTestModel, gbc_btnTest);
    }

    /**
     * Adds the cancel button on the button area.
     */
    private void addProcessCancelButton()
    {
        btnCancel = new JButton("Cancel");
        GridBagConstraints gbc_btnCancel = new GridBagConstraints();
        gbc_btnCancel.insets = new Insets(0, 0, 0, 5);
        gbc_btnCancel.gridx = 3;
        gbc_btnCancel.gridy = 0;
        panelProcessButtons.add(btnCancel, gbc_btnCancel);
    }

    /**
     * Adds the next button on the button area.
     */
    private void addProcessNextButton()
    {
        btnNext = new JButton("Next");
        GridBagConstraints gbc_btnNext = new GridBagConstraints();
        gbc_btnNext.gridx = 4;
        gbc_btnNext.gridy = 0;
        panelProcessButtons.add(btnNext, gbc_btnNext);
    }
    
    /**
     * Get the progress bar
     * @return the progress bar
     */
    public JProgressBar getProgressBar() {
    	return this.progressBar;
    }
    
    /**
     * Get the button used to download models from the BioImage.io
     * @return the button to download models
     */
    public JButton getDownloadModelButton() {
    	return this.btnDownloadModel;
    }
    
    /**
     * Get the button to test the model on a sample image
     * @return the button to test models
     */
    public JButton getTestModelButton() {
    	return this.btnTestModel;
    }
    
    /**
     * Get the button used to download models from the BioImage.io
     * @return the button to download models
     */
    public JButton getStopDownloadModelButton() {
    	return this.btnStopDownloadModel;
    }

    /**
     * Sets the models shown on this component, that users can choose from.
     * 
     * @param modelList
     *        List of model names or identifiers, shown as options to the users.
     */
    public void setAvailableModels(List<String> modelList)
    {
        comboModel.getComboBox().setModel(new DefaultComboBoxModel<>(modelList.toArray(new String[modelList.size()])));
    }

    /**
     * Sets the availale Deep Learning frameworks to run the model
     * 
     * @param enginesList
     *        List of Deep LEarning frameworks available
     */
    public void setAvailableEngines(List<String> enginesList)
    {
        comboEngine.getComboBox().setModel(new DefaultComboBoxModel<>(enginesList.toArray(new String[enginesList.size()])));
    }

    /**
     * @return The list of available models in this component.
     */
    public List<String> getAvailableModels()
    {
        ComboBoxModel<String> model = comboModel.getComboBox().getModel();
        List<String> modelList = new ArrayList<>(model.getSize());
        for (int i = 0; i < model.getSize(); i++)
            modelList.add(model.getElementAt(i));

        return modelList;
    }

    /**
     * Sets the selected model using its name.
     * 
     * @param modelName
     *        Model item to be selected.
     */
    public void setSelectedModel(String modelName)
    {
        comboModel.getComboBox().setSelectedItem(modelName);
    }

    /**
     * Sets the selected engine (Deep Learning framework)
     * 
     * @param engine
     *        engine item to be selected.
     */
    public void setSelectedEngine(String engine)
    {
        comboEngine.getComboBox().setSelectedItem(engine);
    }

    /**
     * @return The index of the currently selected model zero-based. If no selection, -1 is returned.
     */
    public int getSelectedModelIndex()
    {
        return comboModel.getComboBox().getSelectedIndex();
    }

    /**
     * @return The index of the currently engine model zero-based. If no selection, -1 is returned.
     */
    public int getSelectedEngineIndex()
    {
        return comboEngine.getComboBox().getSelectedIndex();
    }

    /**
     * @return The name of the currently selected model.
     */
    public String getSelectedModelName()
    {
        return (String) comboModel.getComboBox().getSelectedItem();
    }

    /**
     * @return The name of the currently selected engine.
     */
    public String getSelectedEngineName()
    {
        return (String) comboEngine.getComboBox().getSelectedItem();
    }

    /**
     * Adds a listener called when a model is selected.
     * 
     * @param listener
     *        The listener.
     */
    public void addModelChangeListener(ItemListener listener)
    {
        comboModel.getComboBox().addItemListener(listener);
    }

    /**
     * Removes a listener called when a model is selected.
     * 
     * @param listener
     *        The listener.
     */
    public void removeModelChangeListener(ItemListener listener)
    {
        comboModel.getComboBox().removeItemListener(listener);
    }

    /**
     * Adds a listener called when the model import button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addImportButtonListener(ActionListener listener)
    {
        btnImport.addActionListener(listener);
    }

    /**
     * Removes a listener called when the model import button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeImportButtonListener(ActionListener listener)
    {
        btnImport.removeActionListener(listener);
    }

    /**
     * Adds a listener called when the model download button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addBioimageioButtonListener(ActionListener listener)
    {
        btnBioimageio.addActionListener(listener);
    }
    
    /**
     * Add ActionListener to the button that downloads Deep Learning engines
     * @param listener
     * 	the ActionListener that defines the action that is going to be performed
     */
    public void addDownloadEngineButtonActionListener(ActionListener listener) {
    	btnDwnldEngines.addActionListener(listener);
    }

    /**
     * Removes a listener called when the model download button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeBioimageioButtonListener(ActionListener listener)
    {
        btnBioimageio.removeActionListener(listener);
    }
    
    /**
     * Enables or not the button that imports local models
     * @param enabled
     */
    public void setImportButtonEnabled(boolean enabled) {
    	btnImport.setEnabled(enabled);
    }
    
    /**
     * Enables or not the button that downloads models from the Bioimage.io
     * @param enabled
     */
    public void setBioimageioButtonEnabled(boolean enabled) {
    	btnBioimageio.setEnabled(enabled);
    }
    
    /**
     * Maintains the button that imports local models selected
     * @param enabled
     */
    public void setImportButtonSelected(boolean selected) {
    	btnImport.setSelected(selected);
    }
    
    /**
     * Maintains the button that downloads models from the Bioimage.io selected
     * @param enabled
     */
    public void setBioimageioButtonSelected(boolean selected) {
    	btnBioimageio.setSelected(selected);
    }

    /**
     * REturns whether the Local button is selected or not
     * @return if the Local button
     */
    public boolean isImportButtonSelected() {
    	return btnImport.isSelected();
    }

    /**
     * REturns whether the Download button is selected or not
     * @return if the Download button
     */
    public boolean isBioimageioButtonSelected() {
    	return btnBioimageio.isSelected();
    }
    
    /**
     * Returns the label naming the button that imports local models
     * @return the name of the button
     */
    public String getImportButtonLabel() {
    	return btnImport.getText();
    }
    
    /**
     * Returns the label naming the button that downloads models from the Bioimage.io
     * @return the name of the button
     */
    public String getBioimageioButtonLabel() {
    	return btnBioimageio.getText();
    }

    /**
     * Gets the text on the model description text area.
     * 
     * @return The text on the model description text area.
     */
    public String getModelDescription()
    {
        return descriptionTextArea.getHtml();
    }

    /**
     * Sets the model description on the description text area.
     * 
     * @param htmlDescription
     *        The description in HTML format.
     * @param setCaretBegining
     *        whether the caret is put at the begining
     */
    public void setModelDescription(String htmlDescription, boolean setCaretBegining)
    {
    	SwingUtilities.invokeLater(() -> {
    	if (setCaretBegining)
    		descriptionTextArea.setHtml(htmlDescription);
    	else
    		descriptionTextArea.setHtmlAndDontMoveCaret(htmlDescription);
    	});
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

    /**
     * Adds a listener called when the cancel button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addCancelButtonListener(ActionListener listener)
    {
        btnCancel.addActionListener(listener);
    }

    /**
     * Removes a listener called when the cancel button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeCancelButtonListener(ActionListener listener)
    {
        btnCancel.removeActionListener(listener);
    }

    public void notifyProgress(double progress)
    {
    	if (Double.isNaN(progress))
        {
            progressBar.setIndeterminate(true);
        }
        else if (progress >= 0d)
        {
            progressBar.setIndeterminate(false);
            progressBar.setValue((int) Math.floor(progress));
        }
    }
    
    /**
     * REturn the models combo box
     * @return the models combobox
     */
    public ComboBoxSelector<String> getModelsComboBox() {
    	return comboModel;
    }
    
    /**
     * REturn the models combo box
     * @return the models combobox
     */
    public ComboBoxSelector<String> getEnginesComboBox() {
    	return this.comboEngine;
    }
    
    /**
     * Block the GUI while the model is downloading
     */
    public void prepareDownloadModelStart() {
    	this.btnStopDownloadModel.setEnabled(true);
    	btnNext.setEnabled(false);
    	this.btnTestModel.setEnabled(false);
    	this.btnImport.setEnabled(false);
    	this.btnBioimageio.setEnabled(false);
    	this.comboEngine.getComboBox().setEnabled(false);
    	this.comboModel.getComboBox().setEnabled(false);
    	this.btnDownloadModel.setEnabled(false);
    }
    
    /**
     * Enabled and disable the next button
     * @param enabled
     * 	whether the ext button should be enabled or not
     */
    public void setNextEnabled(boolean enabled) {
    	this.btnNext.setEnabled(enabled);
    }
    
    /**
     * Block the GUI while the model is downloading
     */
    public void prepareDownloadModelEnd() {
    	this.btnStopDownloadModel.setEnabled(false);
    	btnNext.setEnabled(true);
    	this.btnImport.setEnabled(true);
    	this.btnBioimageio.setEnabled(true);
    	this.comboEngine.getComboBox().setEnabled(true);
    	this.comboModel.getComboBox().setEnabled(true);
    }

    @Override
    public void setEnabled(boolean enabled)
    {
        super.setEnabled(enabled);

        //this.btnDwnldEngines.setEnabled(enabled);
        //this.comboEngine.setEnabled(enabled);
        this.comboModel.getComboBox().setEnabled(enabled);
        this.btnImport.setEnabled(enabled);
        this.btnBioimageio.setEnabled(enabled);
        this.descriptionTextArea.setEnabled(enabled);
        this.btnCancel.setEnabled(enabled);
        this.btnNext.setEnabled(enabled);
        this.btnTestModel.setEnabled(enabled);
    }

    public void setEnabledWithoutBioimageImport(boolean enabled)
    {
        super.setEnabled(enabled);
        this.comboModel.getComboBox().setEnabled(enabled);
        this.btnImport.setEnabled(enabled);
        this.descriptionTextArea.setEnabled(enabled);
        this.btnCancel.setEnabled(enabled);
        this.btnNext.setEnabled(enabled);
        this.btnTestModel.setEnabled(enabled);
    }
    
    public SelectorList getSelectorList() {
    	return this.inpSelectorList;
    }

}
