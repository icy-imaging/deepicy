package org.bioimageanalysis.icy.deepicy.ui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.SampleImage;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.ImgLib2ToSequence;
import org.bioimageanalysis.icy.deepicy.tools.GPUInfo;
import org.bioimageanalysis.icy.deepicy.ui.common.logger.Log;
import org.bioimageanalysis.icy.deepicy.ui.model_execution.ModelExecutionPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_execution.ModelExecutionPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_parameters.ModelParameterSelectionPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_parameters.ModelParameterSelectionPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_results.ModelResultsPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_results.ModelResultsPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_selection.ModelSelectionPanel;
import org.bioimageanalysis.icy.deepicy.ui.model_selection.ModelSelectionPanelController;

import icy.file.Loader;
import icy.gui.dialog.MessageDialog;
import icy.main.Icy;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.TestArtifact;
import io.bioimage.modelrunner.numpy.DecodeNumpy;
import japa.parser.ast.expr.ThisExpr;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;

/**
 * Controller associated to {@link DeepIcyPanel}s.
 * It controls the steps involved on the DeepIcy workflow (Select model, select parameters, execute and results).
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
            Objects.requireNonNull(panel, "DeepIcy panel is null");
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

    private static GPUInfo GPU_INFO;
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
            modelSelectionPanelController.addTestButtonListener(this::onTestModel);
            // Read available models
            modelSelectionPanel.setEnabled(false);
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
    	if (modelSelectionPanel.getSelectedModelIndex() == 0) {
        	MessageDialog.showDialog("Please select a model first.", MessageDialog.ERROR_MESSAGE);
        	return;
    	}
        Entry<Path, ModelDescriptor> selectedModel = modelSelectionPanelController.getSelectedModel();
        modelBasePath = selectedModel.getKey();
        modelDescriptor = selectedModel.getValue();
        try {
            String selectedWeights = modelSelectionPanelController.getSelectedEngine();
			modelDescriptor.getWeights().setSelectedWeightsFormat(selectedWeights);
		} catch (IOException e) {
        	MessageDialog.showDialog("Select a valid engine", e.getMessage(), MessageDialog.ERROR_MESSAGE);
        	return;
		} catch (IllegalArgumentException e) {
        	MessageDialog.showDialog("Select a valid engine", e.getMessage(), MessageDialog.ERROR_MESSAGE);
        	return;
		}
        modelParameterSelectionPanelController.setModel(modelBasePath, modelDescriptor);
        setModelParameterSelectionPanel();
    }

    /** TODO optimize method
     * Listener method to set test the selected model on a sample image
     * 
     * @param event
     *        Not used.
     * @throws  
     */
    private < T extends RealType< T > & NativeType< T > >
    		void onTestModel(ActionEvent event)
    {
    	if (modelSelectionPanel.getSelectedModelIndex() == 0) {
        	MessageDialog.showDialog("Please select a model first.", MessageDialog.ERROR_MESSAGE);
        	return;
    	}
        Entry<Path, ModelDescriptor> selectedModel = modelSelectionPanelController.getSelectedModel();
        modelBasePath = selectedModel.getKey();
        modelDescriptor = selectedModel.getValue();
        if (!modelDescriptor.isModelInLocalRepo()) {
        	MessageDialog.showDialog("Please download the model first.", MessageDialog.ERROR_MESSAGE);
        	return;
        }
        try {
            String selectedWeights = modelSelectionPanelController.getSelectedEngine();
			modelDescriptor.getWeights().setSelectedWeightsFormat(selectedWeights);
		} catch (IOException e) {
        	MessageDialog.showDialog("Select a valid engine", e.getMessage(), MessageDialog.ERROR_MESSAGE);
        	return;
		} catch (IllegalArgumentException e) {
        	MessageDialog.showDialog("Select a valid engine", e.getMessage(), MessageDialog.ERROR_MESSAGE);
        	return;
		}
        modelParameterSelectionPanelController.setModel(modelBasePath, modelDescriptor);
        List<Path> samplesList = getTestSamplePaths();
        List<Path> npyList = getTestNpyPaths();
        List<Sequence> seq = new ArrayList<Sequence>();
        if (samplesList.size() == 0 && npyList.size() == 0) {
        	MessageDialog.showDialog("The model folder does not contain the sample or test inputs needed to"
        			+ " test the model" + System.lineSeparator()
        			+ "Either those files do not come with the model or are not defined\n"
        			+ "in the rdf.yaml model specs file or have been deleted or are not in any of the" + System.lineSeparator()
        			+ "supported formats (" + SampleImage.getAllowedExtensions().toString() + " or "
        			+  TestArtifact.getAllowedExtensions() + ")." + System.lineSeparator()
        			+ "-" + modelBasePath.toString(), MessageDialog.ERROR_MESSAGE);
        	return;
        }
    	for (int i = 0; i < samplesList.size(); i ++) {
        	seq.add(Loader.loadSequence(samplesList.get(i).toString(), 0, false));
        	Icy.getMainInterface().addSequence(seq.get(i));
    	}
    	if (samplesList.size() == 0) {
    		List<TensorSpec> specs = modelDescriptor.getInputTensors();
	    	for (int i = 0; i < npyList.size(); i ++) {
	    		try {
					seq.add(ImgLib2ToSequence.build(
							(RandomAccessibleInterval<T>) DecodeNumpy.retrieveImgLib2FromNpy(npyList.get(i).toString()), 
							specs.get(i).getAxesOrder()));
		        	seq.get(i).setName(npyList.get(i).getFileName().toString());
		        	Icy.getMainInterface().addSequence(seq.get(i));
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	    	}
    	}
        	
        if (seq.size() == 0 || !createTestingModelParameterSelectionPanel(seq))
        	return;
        	
        getParamsAndRunModel();
    }
    
    /**
     * Prepare the model selection parameter panel for the image provided as an input.
     * Used for to test the sample input of the model
     * @param seq
     * 	sequence for which panel will be prepared
     * @return true if the panel was correctly prepared or false otherwise
     */
    public boolean createTestingModelParameterSelectionPanel(List<Sequence> seq) {
    	try {
            prepareModelParameterSelectionPanel();
            modelParameterSelectionPanel.clearInputParameterSelectors();
            modelParameterSelectionPanel.clearOutputParameterSelectors();
	    	List<TensorSpec> specs = modelDescriptor.getInputTensors();
	    	for (int i = 0; i < specs.size(); i ++) {
	    		modelParameterSelectionPanel.addInputSequenceSelector(specs.get(i));
	            modelParameterSelectionPanel.addSequenceToSelector(seq.get(i), specs.get(i).getName());
	        	modelParameterSelectionPanelController.setOptimalPatch(seq.get(i), specs.get(i).getName());
	        	modelParameterSelectionPanelController.setProcessing(specs.get(i), true);
	    	}
	    	List<TensorSpec> outSpecs = modelDescriptor.getOutputTensors();
	    	for (int i = 0; i < outSpecs.size(); i ++) {
	    		modelParameterSelectionPanel.addOutputSelector(outSpecs.get(i));
	        	modelParameterSelectionPanelController.setProcessing(outSpecs.get(i), false);
	    	}
    	} catch (Exception ex) {
    		return false;
    	}
    	return true;
    }
    
    /**
     * return a list with the paths to the sample inputs
     * @return a list of paths to the input test samples images
     */
    private List<Path> getTestSamplePaths(){
    	return modelDescriptor.getSampleInputs().stream()
    			.filter(i -> i.getLocalPath() != null && i.getLocalPath().toFile().isFile())
    			.map(i -> i.getLocalPath()).collect(Collectors.toList());
    }
    
    /**
     * return a list with the paths to the npy inputs
     * @return a list of paths to the input test artifacts
     */
    private List<Path> getTestNpyPaths() {
    	return modelDescriptor.getTestInputs().stream()
    			.filter(i -> i.getLocalPath() != null && i.getLocalPath().toFile().isFile())
    			.map(i -> i.getLocalPath()).collect(Collectors.toList());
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
        modelExecutionPanelController.cleanReferences();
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
    {/*
    	if (modelParameterSelectionPanelController.install)
    		modelParameterSelectionPanelController.installMicromamba();
    	else
    	*/
		getParamsAndRunModel();
    }
    
    /**
     * Retrieve the parameters from the model selection panel controller and call the execution panel
     */
    private void getParamsAndRunModel() {
    	ExecutorService executorService = Executors.newSingleThreadExecutor();
    	executorService.submit(() -> {
    		SwingUtilities.invokeLater(() -> {this.deepIcyPanel.getCurrentPanel().setEnabled(false);});
            if (modelParameterSelectionPanelController.validateParameters())
            {
                System.out.println(Log.getCurrentTime() + " :Valid parameters");
                // Get the image and patch size associated to every tensor 
                Map<String, Map<String, Object>> inpParameters =
                        modelParameterSelectionPanelController.getInputTensorsParameters();
                Map<String, Map<String, Object>> outParameters =
                        modelParameterSelectionPanelController.getOutputTensorsParameters();
                // Set the image and patch size associated to every tensor 
                modelExecutionPanelController.setModelExecutionParameters(inpParameters, outParameters);
                SwingUtilities.invokeLater(() -> {
                    // Set the model and its corresponding path
                	deepIcyPanel.getCurrentPanel().setEnabled(true);
                    modelExecutionPanelController.setModel(modelBasePath, modelDescriptor);
                    modelExecutionPanelController.resetLog();
                    modelExecutionPanelController.resetProgress();
                    setModelExecutionPanel();
                    modelExecutionPanelController.startExecution();
                });
            }
            else
            {
        		SwingUtilities.invokeLater(() -> {this.deepIcyPanel.getCurrentPanel().setEnabled(true);});
                System.out.println(Log.getCurrentTime() + ": Invalid parameters");
            }
    	});
    	executorService.shutdown();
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
            modelExecutionPanelController.setGPUInfo(GPU_INFO);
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
    	modelExecutionPanelController.emptyInputsMap();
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
    	// Recalculate panel
    	prepareModelResultsPanel();
        // Set results into panel
        setModelResultsPanel();
        String logText = modelExecutionPanelController.getExecutionLog();
        List<Map.Entry<String, Long>> chronometers = modelExecutionPanelController.getChronometers();
        modelResultsPanelController.setLog(logText);
        modelResultsPanelController.setChronometers(chronometers);
        modelResultsPanelController.printResults();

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
    	modelExecutionPanelController.emptyInputsMap();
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
     * Sets the currently active panel in the DeepIcy panel.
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
    
    /**
     * MEthod that returns the GPU information of the system
     * @return
     */
    public static GPUInfo getGPUInfo() {
    	if (GPU_INFO == null)
            GPU_INFO = GPUInfo.build();
    	return GPU_INFO;
    }
}
