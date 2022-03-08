package org.bioimageanalysis.icy.deepicy.ui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;

import javax.swing.JPanel;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.ui.common.logger.Log;
import org.bioimageanalysis.icy.deepicy.ui.model_execution.ModelExecutionPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_execution.ModelExecutionPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_parameters.ModelParameterSelectionPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_parameters.ModelParameterSelectionPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_results.ModelResultsPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_results.ModelResultsPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_selection.ModelSelectionPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_selection.ModelSelectionPanelController;

import icy.gui.dialog.MessageDialog;

/**
 * Controller associated to {@link DeepIcyPanel}s.
 * It controls the steps involved on the deep icy workflow (Select model, select parameters, execute and results).
 * According to the current step and the actions the UI is set accordingly.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Javier Garcia Lopez de Haro
 */
public class DeepIcyPanelController
{

    /**
     * Builder class for {@link DeepIcyPanelController}s taking the target panel to associate the controller.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    public static class Builder
    {
        private DeepIcyPanel deepIcyPanel;

        /**
         * Creates a builder instance.
         * 
         * @param panel
         *        The target panel to associate the controller.
         */
        public Builder(DeepIcyPanel panel)
        {
            Objects.requireNonNull(panel, "Deep Icy panel is null");
            this.deepIcyPanel = panel;
        }

        /**
         * Creates the controller instance.
         * 
         * @return Controller instance for the panel.
         */
        public DeepIcyPanelController build()
        {
            DeepIcyPanelController controller = new DeepIcyPanelController();
            controller.deepIcyPanel = deepIcyPanel;
            controller.setModelSelectionPanel();
            return controller;
        }
    }

    private DeepIcyPanel deepIcyPanel;

    /**
     * Creates the panels associated for each step of the workflow. They are recycled when going back during the process.
     */
    private DeepIcyPanelController()
    {
        // Prepare step panels
        prepareModelSelectionPanel();
        prepareModelParameterSelectionPanel();
        prepareModelExecutionPanel();
        prepareModelResultsPanel();
    }

    private ModelSelectionPanel modelSelectionPanel;
    private ModelSelectionPanelController modelSelectionPanelController;

    /**
     * Creates the panel and sets the controller for the model selection step.
     */
    private void prepareModelSelectionPanel()
    {
        if (modelSelectionPanel == null)
        {
            modelSelectionPanel = new ModelSelectionPanel();
        }

        if (modelSelectionPanelController == null)
        {
            // Create model selection controller
            modelSelectionPanelController = new ModelSelectionPanelController.Builder(modelSelectionPanel).build();
            // Set next button action listener
            modelSelectionPanelController.addNextActionListener(this::onModelSelectionNext);
            // Read available models
            modelSelectionPanelController.refreshAvailableModels();
        }
    }

    private Path modelBasePath;
    private ModelDescriptor modelDescriptor;

    /**
     * Listener method to set the active panel as the parameters selection, once the model has been selected.
     * 
     * @param event
     *        Not used.
     */
    private void onModelSelectionNext(ActionEvent event)
    {
        Entry<Path, ModelDescriptor> selectedModel = modelSelectionPanelController.getSelectedModel();
        modelBasePath = selectedModel.getKey();
        modelDescriptor = selectedModel.getValue();
        String selectedWeights = modelSelectionPanelController.getSelectedEngine();
        if (selectedWeights == null) {
        	String errMsg = "Please select a valid Deep Learning framework (engine).";
        	MessageDialog.showDialog("Select a valid engine", errMsg, MessageDialog.ERROR_MESSAGE);
        	return;
        }
        try {
			modelDescriptor.getWeights().setSelectedWeightsFormat(selectedWeights);
		} catch (IOException e) {
			String errMsg = "The selected Deep Learning framework is not supported by DeepIcy.";
        	MessageDialog.showDialog("Select a valid engine", errMsg, MessageDialog.ERROR_MESSAGE);
        	return;
		}

        modelParameterSelectionPanelController.setModel(modelBasePath, modelDescriptor);
        setModelParameterSelectionPanel();
    }

    private ModelParameterSelectionPanel modelParameterSelectionPanel;
    private ModelParameterSelectionPanelController modelParameterSelectionPanelController;

    /**
     * Creates the panel and sets the controller for the model parameterization step.
     */
    private void prepareModelParameterSelectionPanel()
    {
        if (modelParameterSelectionPanel == null)
            modelParameterSelectionPanel = new ModelParameterSelectionPanel();

        if (modelParameterSelectionPanelController == null)
        {
            // Create paramater selection controller.
            modelParameterSelectionPanelController = new ModelParameterSelectionPanelController.Builder(
                    modelParameterSelectionPanel).build();
            // Add event listener for back button
            modelParameterSelectionPanelController.addBackActionListener(this::onModelParameterSelectionBack);
            // Add event listener for next button
            modelParameterSelectionPanelController.addNextActionListener(this::onModelParameterSelectionNext);
        }
    }

    /**
     * Listener method to set the active panel as the model selection. Used when going back from the parameter selection panel.
     * 
     * @param event
     *        Not used.
     */
    private void onModelParameterSelectionBack(ActionEvent event)
    {
        setModelSelectionPanel();
    }

    /**
     * Listener method to handle when the model parameters have been selected and the next button is pressed. Setting the model execution as active panel and
     * starting the execution.
     * 
     * @param e
     *        Not used.
     */
    private void onModelParameterSelectionNext(ActionEvent e)
    {
        if (modelParameterSelectionPanelController.validateParameters())
        {
            System.out.println(Log.getCurrentTime() + " :Valid parameters");
            // Get the image and patch size associated to every tensor 
            Map<String, Entry<String, Object>> modelExecutionParameters =
                    modelParameterSelectionPanelController.getInputTensorsDefinition();
            // Set the image and patch size associated to every tensor 
            modelExecutionPanelController.setModelExecutionParameters(modelExecutionParameters);
            // Set the model and its corresponding path
            modelExecutionPanelController.setModel(modelBasePath, modelDescriptor);
            // Set the pre-processing transformations per tensor
            modelExecutionPanelController.setPreprocessing(
            		modelParameterSelectionPanelController.getPreprocessingPerTensor());
            // Set the selected post-processing
            modelExecutionPanelController.setPostProcessingProtocolFile(
                    modelParameterSelectionPanelController.getPostProcessingProtocolPath());
            modelExecutionPanelController.resetLog();
            modelExecutionPanelController.resetProgress();
            setModelExecutionPanel();
            modelExecutionPanelController.startExecution();
        }
        else
        {
            System.out.println(Log.getCurrentTime() + ": Invalid parameters");
        }
    }

    private ModelExecutionPanel modelExecutionPanel;
    private ModelExecutionPanelController modelExecutionPanelController;

    /**
     * Creates the panel and sets the controller for the model execution step.
     */
    private void prepareModelExecutionPanel()
    {
        if (modelExecutionPanel == null)
            modelExecutionPanel = new ModelExecutionPanel();

        if (modelExecutionPanelController == null)
        {
            // Set controller
            modelExecutionPanelController = new ModelExecutionPanelController.Builder(modelExecutionPanel).build();

            modelExecutionPanel.getBtnEditParameters().addActionListener(this::onModelExecutionBack);
            modelExecutionPanelController.addExecutionFinishedListener(this::onModelExecutionFinished);
        }
    }

    /**
     * Listener method called when the review parameters is clicked in the execution panel.
     * 
     * @param e
     *        Not used
     */
    private void onModelExecutionBack(ActionEvent e)
    {
        setModelParameterSelectionPanel();
    }

    /**
     * Listener method called when the model execution has finished. This sets the active panel as the result panel.
     * 
     * @param e
     *        Not used.
     */
    private void onModelExecutionFinished(ActionEvent e)
    {
        // Set results into panel
        String logText = modelExecutionPanelController.getExecutionLog();
        List<Map.Entry<String, Long>> chronometers = modelExecutionPanelController.getChronometers();
        modelResultsPanelController.setLog(logText);
        modelResultsPanelController.setChronometers(chronometers);
        modelResultsPanelController.printResults();

        setModelResultsPanel();
    }

    private ModelResultsPanel modelResultsPanel;
    private ModelResultsPanelController modelResultsPanelController;

    /**
     * Creates the panel and sets the controller for the model execution results step.
     */
    private void prepareModelResultsPanel()
    {
        if (modelResultsPanel == null)
            modelResultsPanel = new ModelResultsPanel();

        if (modelResultsPanelController == null)
        {
            // Set controller
            modelResultsPanelController = new ModelResultsPanelController.Builder(modelResultsPanel).build();
            // Set listeners
            modelResultsPanelController.addOnModelRerunListener(this::onModelRerunRequested);
            modelResultsPanelController.addOnModelEditListener(this::onModelEditRequested);
        }
    }

    /**
     * Listener method called when the re-run button is pressed. It goes back to the execution panel and starts the model execution.
     * 
     * @param e
     *        Not used.
     */
    private void onModelRerunRequested(ActionEvent e)
    {
        modelExecutionPanelController.resetLog();
        modelExecutionPanelController.resetProgress();
        setModelExecutionPanel();
        modelExecutionPanelController.startExecution();
    }

    /**
     * Listener method called when the parameter edit button is pressed. It goes back to the parameter panel.
     * @param e
     */
    private void onModelEditRequested(ActionEvent e)
    {
        setModelParameterSelectionPanel();
    }

    /**
     * Sets the currently visible panel to the model selection panel.
     */
    public void setModelSelectionPanel()
    {
        setCurrentPanel(modelSelectionPanel);
    }

    /**
     * Sets the currently visible panel to the model parameter selection panel.
     */
    public void setModelParameterSelectionPanel()
    {
        setCurrentPanel(modelParameterSelectionPanel);
    }

    /**
     * Sets the currently visible panel to the model execution panel.
     */
    public void setModelExecutionPanel()
    {
        setCurrentPanel(modelExecutionPanel);
    }

    /**
     * Sets the currently visible panel to the model results panel.
     */
    public void setModelResultsPanel()
    {
        setCurrentPanel(modelResultsPanel);
    }

    /**
     * Sets the currently active panel in the deep icy panel.
     * 
     * @param panel
     *        Panel to be set as active.
     */
    private void setCurrentPanel(JPanel panel)
    {
        deepIcyPanel.setCurrentPanel(panel);
    }

    /**
     * Sets the listener called when the panel is no longer needed and needs to be disposed of. For example, when the close or cancel button is pressed.
     * 
     * @param listener
     *        Listener to add.
     */
    public void addCancelEventListener(ActionListener listener)
    {
        if (modelSelectionPanelController != null)
        {
            // Tasks must be cancelled in the controller before executing this listener
            ActionListener cancelListener = e -> {
                cleanReferences();
                listener.actionPerformed(e);
            };
            modelSelectionPanelController.addCancelActionListener(cancelListener);
            modelExecutionPanel.getBtnClose().addActionListener(cancelListener);
            modelResultsPanel.addButtonCloseActionListener(cancelListener);
        }
    }

    /**
     * Cleans the references used during the workflow, specially during the model execution.
     */
    private void cleanReferences()
    {
        modelExecutionPanelController.cleanReferences();
    }
}
