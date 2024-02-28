package org.bioimageanalysis.icy.deepicy.ui.model_selection;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.engines.EngineInstaller;
import org.bioimageanalysis.icy.deepicy.engines.EnginesManager;
import org.bioimageanalysis.icy.deepicy.tools.CollectionUtils;
import org.bioimageanalysis.icy.deepicy.tools.GPUInfo;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;
import org.bioimageanalysis.icy.deepicy.ui.common.logger.Log;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.SequenceSelector;

import io.bioimage.modelrunner.bioimageio.BioimageioRepo;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.bioimageio.description.exceptions.ModelSpecsException;
import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker.TwoParameterConsumer;
import io.bioimage.modelrunner.engine.installation.EngineInstall;
import io.bioimage.modelrunner.utils.Constants;
import io.bioimage.modelrunner.versionmanagement.AvailableEngines;
import io.bioimage.modelrunner.versionmanagement.DeepLearningVersion;
import io.bioimage.modelrunner.versionmanagement.InstalledEngines;

import icy.gui.dialog.MessageDialog;
import icy.plugin.PluginDescriptor;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.sequence.Sequence;
import plugins.danyfel80.deeplearningdownloader.DeepLearningVersionSelector;

/**
 * Controller class for {@link ModelSelectionPanel} instances.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelSelectionPanelController
{

    /**
     * Builder class for {@link ModelSelectionPanelController} instances.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    public static class Builder
    {
        private ModelSelectionPanel panel;

        /**
         * Creates a builder with the target panel.
         * 
         * @param panel
         *        The controlled panel.
         */
        public Builder(ModelSelectionPanel panel)
        {
            Objects.requireNonNull(panel, "Model selection panel is null");
            this.panel = panel;
        }

        /**
         * Builds the controller for the target panel.
         * 
         * @return The controller instance.
         */
        public ModelSelectionPanelController build()
        {
            ModelSelectionPanelController controller = new ModelSelectionPanelController();
            controller.panel = this.panel;
            panel.addModelChangeListener(controller::onModelSelectionChange);
            panel.addImportButtonListener(controller::onImportBioimageioButton);
            panel.addBioimageioButtonListener(controller::onImportBioimageioButton);
            panel.addDownloadEngineButtonActionListener(controller::onDownloadEngineButton);
            panel.getDownloadModelButton().addActionListener(controller::onDownloadModelButton);
            panel.getStopDownloadModelButton().addActionListener(controller::onStopDownloadButton);
            panel.addCancelButtonListener(controller::onCancelButton);
            return controller;
        }
    }

    private ModelSelectionPanel panel;
    /**
     * List of Bioimage.io models downloaded in the local machine
     */
    private List<Map.Entry<Path, ModelDescriptor>> availableLocalModels;
    /**
     * List of all Bioimage.io models available in the Bioimage.io
     * and compatible with DeepIcy
     */
    private List<Entry<Path, ModelDescriptor>> availableBioimageioModels;
    /**
     * Auxiliary String in the combo box that encourages users to select a local model
     */
    private static final String PLEASE_SELECT_LOCAL_MODEL = "Please select a local model from the list";
    /**
     * Auxiliary String in the combo box that encourages users to select a Bioimage.io
     */
    private static final String PLEASE_SELECT_BMZ_MODEL = "Please select a Bioimage.io model from the list";
    /**
     * Description that appears by default when the local button is selected, but no model is selected
     */
    private String defaultLocalModelDescription;
    /**
     * Description that appears by default when the Bioimage.io button is selected, but no model is selected
     */
    private String defaultBioimageioModelDescription;
    /**
     * Default message used to ask the user to select a Deep Learning framework
     */
    private static final String SELECT_ENGINE_DEFAULT = "Please select a Deep Learning framework";
    /**
     * Default message used to ask the user to select a Deep Learning framework
     */
    private static final String NO_ENGINES_FOR_THIS_MODEL = "DeepIcy cannot run this model";
    /**
     * Object containing all the info about the models in the Bioimage.io
     */
    private BioimageioRepo modelRepo;
    /**
     * Thread that handles retrieving models from the bioimage.io repo
     */
    private Thread threadBioimageio;
    /**
     * Thread that checks if the minimum requried engines are installed and installs them otherwise
     */
    private Thread threadInstall;
    /**
     * Thread that handles retrieving models from the local repo
     */
    private Thread threadLocal;
    private ExecutorService executorModel;
    private ExecutorService executorProgress;
    
    private AtomicBoolean enginesInstalled = new AtomicBoolean(false);
    private AtomicBoolean retrievedLocalModels = new AtomicBoolean(false);
    private AtomicBoolean retrievedBioimageModels = new AtomicBoolean(false);

    /**
     * Used by the builder.
     */
    private ModelSelectionPanelController()
    {
    	createHomeMessages();
    }

    public static final String MODELS_PATH = "models";

    /**
     * Searches on the model directory {@link #MODELS_PATH} for existing model folders containing a model.yaml file. Then, the model selection combo box is
     * refreshed to show available models.
     */
    public void refreshAvailableModels() {
    	// Get the date to be able to log with the time
		System.out.println(Log.getCurrentTime() + " -- LOADING MODELS\n");
		modelRepo = BioimageioRepo.connect();
    	// Look for models in the local directory
    	threadLocal = new Thread(){
    		public void run(){
    	    	refreshAvailableLocalModels();
    	    }
    	};
    	threadLocal.start();
    	// Look for models in the Bioimage.io directory
    	threadBioimageio = new Thread(){
    		public void run(){
    			refreshAvailableBioimageioModels();
    	    }
    	};
    	threadBioimageio.start();
    	// Look for models in the Bioimage.io directory
    	threadInstall = new Thread(){
    		public void run(){
    			installMinimumRequiredEngines();
    	    }
    	};
    	threadInstall.start();
    	
    }

    /**
     * Searches on the model directory {@link #MODELS_PATH} for existing model folders containing a model.yaml file. Then, the model selection combo box is
     * refreshed to show available models.
     */
    public void refreshAvailableLocalModels()
    {
    	// Update the list of local models
    	getLocalModels();
    	// UPdate the GUI
        List<String> modelNames = getLocalModelsList();
		// Add a selection String at the beginning of the array, please note that 
		// all elements are now shifted
		modelNames.add(0, PLEASE_SELECT_LOCAL_MODEL);
        panel.setAvailableModels(modelNames);
        panel.setSelectedModel(modelNames.get(0));
        // Set the available engines empty
        panel.setAvailableEngines(getEmptyEnginesArray());
        // By default always select Local button at first
        panel.setImportButtonSelected(true);
        
        this.retrievedLocalModels.set(true);
        if (enginesInstalled.get()) {
        	panel.setEnabledWithoutBioimageImport(true);
            panel.setModelDescription(defaultLocalModelDescription, true);
            panel.setBioimageioButtonEnabled(this.retrievedBioimageModels.get());
        }
    }

    /**
     * Refresh the list of models exiting in the Bioimage.io repo
     */
    public void refreshAvailableBioimageioModels()
    {
    	System.out.println(Log.getCurrentTime() + " -- Bioimage.io: Looking for models in the Bioimage.io model Zoo");
    	availableBioimageioModels = modelRepo.listAllModels(true).entrySet().stream().collect(Collectors.toList());;
        // Activate the download button once the models are loaded
    	retrievedBioimageModels.set(true);
    	if (this.enginesInstalled.get() && this.retrievedBioimageModels.get())
    		panel.setBioimageioButtonEnabled(true);
        
    }
    
    /**
     * Gets a list of the models existing on Icy's local models ({@link #MODELS_PATH})
     * repository with the corresponding description that contains the
     * info from the yaml file
     */
    public void getLocalModels() {
    	// Get the date to be able to log with the time
    	Path modelsDirectory = getLocalModelsPath();
        System.out.println(Log.getCurrentTime() + " -- LOCAL: Looking for models at " + modelsDirectory.toString());
        availableLocalModels = retrieveLocalModelsAndInfo(modelsDirectory);
        System.out.println(Log.getCurrentTime() + " -- LOCAL: Found " + availableLocalModels.size() + " model folders");
        availableLocalModels.addAll(ModelDescriptor.addSampleBioEngineModels());
    }
    
    /**
     * Static method that returns a list of the local available models with their corresponding
     * info
     * @return
     */
    public static List<Entry<Path, ModelDescriptor>> retrieveLocalModelsAndInfo(Path modelsDirectory) {
    	List<Path> modelDirectories = Collections.emptyList();
        try {
            modelDirectories = Files.list(modelsDirectory).filter(Files::isDirectory)
                    .filter(dir -> (Files.exists(dir.resolve("rdf.yaml")) || Files.exists(dir.resolve("model.yaml"))))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            MessageDialog.showDialog("Error updating available models",
                    "Could not retrieve models directory at " + modelsDirectory, MessageDialog.ERROR_MESSAGE);
            e.printStackTrace();
        }
        
        List<Entry<Path, ModelDescriptor>> modelsList = modelDirectories.stream()
                .map(dir -> {
                    try {
                    	if (Files.exists(dir.resolve("rdf.yaml"))) {
                    		return CollectionUtils.createEntry(dir, 
                    				ModelDescriptor.readFromLocalFile(dir.resolve("rdf.yaml").toString()));
                    	} else if (Files.exists(dir.resolve("model.yaml"))) {
                    		return CollectionUtils.createEntry(dir, 
                    				ModelDescriptor.readFromLocalFile(dir.resolve("model.yaml").toString()));
                    	}
                    	return null;
                    } catch (Exception e) {
                        System.err.println("Could not load descriptor for " + dir + ": " + e.getMessage());
                        e.printStackTrace();
                        return null;
                    }
                })
                .filter(Objects::nonNull).collect(Collectors.toList());
        return modelsList;
    }

    /**
     * Retrieves the current model selection.
     * 
     * @return The entry with the base path and the descriptor for the selected model. If no selection has been made, null is returned.
     */
    public Map.Entry<Path, ModelDescriptor> getSelectedModel()
    {
    	// Subtract one because the first index is an informative String
		if (panel.isBioimageioButtonSelected()) {
    		Map.Entry<Path, ModelDescriptor> model = availableBioimageioModels.get(panel.getSelectedModelIndex() - 1);
    		return model;
		} else {
    		return availableLocalModels.get(panel.getSelectedModelIndex() - 1);
		}
    }
    
    /**
     * Find out which engine has been selected. If no engine is selected an
     * error message should appear. If the engine selected is tagged as miisisng,
     * another error message appears
     * @return the name of the engine selected without the tag saying whether the
     * engine is pre-downloaded or not
     * @throws IllegalArgumentException if the selected engine is not valid or no engine was selected
     */
    public void getSelectedEngine() throws IllegalArgumentException{
    	String selection = panel.getSelectedEngineName();
    	if (selection.equals(SELECT_ENGINE_DEFAULT)) 
    		throw new IllegalArgumentException("No Deep Learning engine was selected. Please, select a valid one.");
    	else if (selection.equals(NO_ENGINES_FOR_THIS_MODEL))
    		throw new IllegalArgumentException("Sorry, DeepIcy cannot run this model, try with another one.");
    	int modelIndex = panel.getSelectedModelIndex() - 1;
    	ModelDescriptor selectedModel;
    	if (panel.isImportButtonSelected()) 
            selectedModel = availableLocalModels.get(modelIndex).getValue();
    	else
            selectedModel = availableBioimageioModels.get(modelIndex).getValue();
    	if (selection.equals(ModelWeight.getBioengineID())) {
        	selectedModel.getWeights().setSelectedWeightsFormat(selection, null);
    		return;
    	}
    	String weightsNameDeepIcy = selection.substring(0, selection.indexOf(" ")).trim();
    	String version = selection.substring(weightsNameDeepIcy.length()).trim();
    	if (version.endsWith(EnginesManager.getGPUSuffix()))
    		version = version.substring(0, version.length() - EnginesManager.getGPUSuffix().length()).trim();
    	/**
    	 * TODO remove
    	 */
    	if (selection.endsWith(EnginesManager.getNotSupportedEngineTag()))
    		throw new IllegalArgumentException("The selected engine is not supported by DeepIcy yet."
    				+ " Please select another engine.");
    	else if (selection.endsWith(EnginesManager.getAlreadyLoadedEngineTag()))
    		throw new IllegalArgumentException("Cannot load the selected engine because another version "
    				+ "of the same Deep Learning framework has already been loaded in this session. "
    				+ "In order to be able to load the wanted engine, please restart Icy.");
    	selectedModel.getWeights().setSelectedWeightsFormat(AvailableEngines.modelRunnerToBioimageioKeysMap().get(weightsNameDeepIcy), version);
    }
    
    /**
     * Get the images selected for each of the model inputs
     * @return a {@link LinkedHashMap} containing the images selected for each input
     */
    public LinkedHashMap<String, Sequence> getSelectedImages() {
    	LinkedHashMap<String, Sequence> inputsMap = new LinkedHashMap<String, Sequence>();
    	int modelIndex = panel.getSelectedModelIndex() - 1;
    	ModelDescriptor selectedModel;
    	if (panel.isImportButtonSelected()) 
            selectedModel = availableLocalModels.get(modelIndex).getValue();
    	else
            selectedModel = availableBioimageioModels.get(modelIndex).getValue();
    	for (TensorSpec tt : selectedModel.getInputTensors()) {
    		SequenceSelector seqSel;
			try {
				seqSel = (SequenceSelector) panel.getSelectorList().getSelectorByName(tt.getName());
			} catch (Exception e) {
				throw new IllegalArgumentException("Error in the model specifications file (rdf.yaml). Please contact the model authors "
						+ "at bioimage.io.");
			}
			if (seqSel.getSequenceChooser().getSelectedSequence() == null)
				throw new IllegalArgumentException("No image has been selected for the input combobox with name '" + tt.getName() + "'");
    		inputsMap.put(tt.getName(), seqSel.getSequenceChooser().getSelectedSequence());
    	}
    	return inputsMap;
    }

    /**
     * Listener method called when either import or download (Bioimage.io) buttons are pressed
     * 
     * @param e
     *        The action event.
     */
    private void onImportBioimageioButton(ActionEvent e)
    {
    	JButton btn = (JButton) e.getSource();
        panel.setImportButtonSelected(btn.getText().contentEquals(panel.getImportButtonLabel()));
        panel.setBioimageioButtonSelected(btn.getText().contentEquals(panel.getBioimageioButtonLabel()));
    	
    	if (btn.getText().contentEquals(panel.getImportButtonLabel())) {
        	panel.setEnabled(true);
        	panel.getDownloadModelButton().setEnabled(false);
        	panel.getProgressBar().setEnabled(false);
    		List<String> modelNames = getLocalModelsList();
    		// Add a selection String at the beginning of the array, please note that 
    		// all elements are now shifted
    		modelNames.add(0, PLEASE_SELECT_LOCAL_MODEL);
            panel.setAvailableModels(modelNames);
            panel.setSelectedModel(modelNames.get(0));
            panel.setAvailableEngines(getEmptyEnginesArray());
            panel.setModelDescription(defaultLocalModelDescription, true);
    	} else if (btn.getText().contentEquals(panel.getBioimageioButtonLabel())) {
        	panel.setNextEnabled(false);
    		List<String> modelNames = getBioimageioModelsList();
    		// Add a selection String at the beginning of the array, please note that 
    		// all elements are now shifted
    		modelNames.add(0, PLEASE_SELECT_BMZ_MODEL);
            panel.setAvailableModels(modelNames);
            panel.setSelectedModel(modelNames.get(0));
            panel.setAvailableEngines(getEmptyEnginesArray());
            panel.setModelDescription(defaultBioimageioModelDescription, true);
    	}

    	int selectedIndex = panel.getModelsComboBox().getComboBox().getSelectedIndex();
    	String selectedString = (String) panel.getModelsComboBox().getComboBox().getSelectedItem();
        updateGUIDependingOnModel(selectedIndex, selectedString);
    }

    /**
     * Listener method called when the download model button is clicked
     * 
     * @param e
     *        The action event.
     */
    private void onDownloadModelButton(ActionEvent e)
    {
    	panel.prepareDownloadModelStart();
    	TwoParameterConsumer<String, Double> dwnldProgress = DownloadTracker.createConsumerProgress();
    	executorModel = Executors.newSingleThreadExecutor();
    	executorProgress = Executors.newSingleThreadExecutor();
    	Future<?> future = executorModel.submit(new Runnable() {
			@Override
			public void run() {
				ModelDescriptor modelDescriptor = getSelectedModel().getValue();
				String modelFile;
				try {
					modelFile = BioimageioRepo.downloadModel(modelDescriptor, 
							new File(MODELS_PATH).getAbsolutePath(), dwnldProgress);
	            	modifyEntryAfterDownload(Paths.get(modelFile));
	            	markAsDownloaded(getSelectedModel().getValue());
	            	if (getSelectedModel().getValue().isModelInLocalRepo())
	            		getLocalModels();
				} catch (IOException | ModelSpecsException e) {
					e.printStackTrace();
				} catch (InterruptedException e) {
				}
		    	SwingUtilities.invokeLater(() -> panel.prepareDownloadModelEnd());
			}
    	});
    	executorProgress.submit(new Runnable() {
			@Override
			public void run() {
				while (!future.isDone()) {
					try { Thread.sleep(30); } catch (InterruptedException e) {}
					update();
				}
				update();
			}
			
			public void update() {
				double progress;
				if (dwnldProgress.get().get("total") != null) progress = dwnldProgress.get().get("total") * 100;
				else progress = 1;
				SwingUtilities.invokeLater(() -> panel.notifyProgress(progress >= 1 ? progress : 1));
			}
    	});
    	executorModel.shutdown();
    	executorProgress.shutdown();
    }
    
    /**
     * Modify the entry of a model after the model is downloaded, pointing to the path where it
     * was downloaded
     * @param nPath
     * 	Path to where the model has been downloaded
     * @throws ModelSpecsException 
     */
    private void modifyEntryAfterDownload(Path nPath) throws ModelSpecsException {
    	Map.Entry<Path, ModelDescriptor> model = availableBioimageioModels.get(panel.getSelectedModelIndex() - 1);
    	ModelDescriptor descriptor = ModelDescriptor.readFromLocalFile(nPath + File.separator + Constants.RDF_FNAME);
    	model.setValue(descriptor);
    	Map.Entry<Path, ModelDescriptor> entry =
    		    new AbstractMap.SimpleEntry<Path, ModelDescriptor>(nPath, descriptor);
    	availableBioimageioModels.remove(panel.getSelectedModelIndex() - 1);
    	availableBioimageioModels.add(panel.getSelectedModelIndex() - 1, entry);
    }
    
    /**
     * MEthod that defines what to do when the engine selector 'Download' button is
     * clicked. The plugin opens the Deep LEarning Downloader plugin and sets the selected
     * engine to none.
     * @param e
     * 	the action event
     */
    private void onDownloadEngineButton(ActionEvent e) {
    	
    	// Launch download Deep Learning engine plugin when the button is clicked
    	PluginDescriptor engineDownloadPlugin = PluginLoader.getPlugin(DeepLearningVersionSelector.class.getName());
    	PluginLauncher.start(engineDownloadPlugin);
    	// Update the list of engines available
    	int modelIndex = panel.getSelectedModelIndex() - 1;
    	if (modelIndex < 0)
    		return;
    	Entry<Path, ModelDescriptor> selectedModel;
    	if (panel.isImportButtonSelected()) 
            selectedModel = availableLocalModels.get(modelIndex);
        else
        	selectedModel = availableBioimageioModels.get(modelIndex);
        setEnginesList(selectedModel);
    }
    
    /**
     * Stop the download of a model when stop is clicked
     * @param e
     */
    private void onStopDownloadButton(ActionEvent e) {
    	if (executorModel != null && !executorModel.isTerminated())
    		executorModel.shutdownNow();
    }
    
    /**
     * Close the plugin. Stop the download and threads that retrieve local
     * and bioimage.io models if the button is clicked
     * @param e
     */
    private void onCancelButton(ActionEvent e) {
    	onStopDownloadButton(e);
    	if (threadBioimageio != null && threadBioimageio.isAlive())
    		threadBioimageio.interrupt();
    	if (threadLocal != null && threadLocal.isAlive())
    		threadLocal.interrupt();
    }

    /**
     * Listener method called when a model is selected on the combo box.
     * 
     * @param e
     *        The item event.
     */
    private void onModelSelectionChange(ItemEvent e)
    {
        if (e.getStateChange() == ItemEvent.SELECTED)
        {
            @SuppressWarnings("rawtypes")
            JComboBox comboBox = (JComboBox) e.getSource();
            // The first index is an auxiliary string to encourage selecting a model. See {@link #onImportBioimageioButton()}
            int selectedIndex = (int) comboBox.getSelectedIndex();
            String selectedString = (String) comboBox.getSelectedItem();
            updateGUIDependingOnModel(selectedIndex, selectedString);
        }
    }
    
    private void updateGUIDependingOnModel(int selectedIndex, String selectedString) {
        int modelIndex = selectedIndex - 1;
        if (selectedIndex != 0 && panel.isImportButtonSelected()) 
        {
        	prepareGuiLocalModelSelected(modelIndex);
        }
        else if (selectedIndex != 0 && panel.isBioimageioButtonSelected()) 
        {
        	prepareGuiBioImageIoModelSelected(modelIndex);
        }
        else if (selectedString.contentEquals(PLEASE_SELECT_LOCAL_MODEL))
        {
        	noModelSelected(defaultLocalModelDescription);
        }
        else if (selectedString.contentEquals(PLEASE_SELECT_BMZ_MODEL))
        {
        	noModelSelected(defaultBioimageioModelDescription);
        }
    }
    
    /**
     * Perform the needed changes on the GUI when a local model is selected
     * @param modelIndex
     * 	the index of the model selected
     */
    private void prepareGuiLocalModelSelected(int modelIndex) {
    	SwingUtilities.invokeLater(() -> {
        	panel.getTestModelButton().setEnabled(true);
        	panel.setNextEnabled(true);
            Entry<Path, ModelDescriptor> selectedModel = availableLocalModels.get(modelIndex);
            setEnginesList(selectedModel);
            panel.setModelDescription(selectedModel.getValue().buildInfo(), true);
            panel.getSelectorList().removeAllSelectors();
            for (TensorSpec tt : selectedModel.getValue().getInputTensors()) {
                SequenceSelector seqSel = new SequenceSelector();
                seqSel.setTitle(tt.getName());
                panel.getSelectorList().addSelector(seqSel);
            }
    	});
    }
    
    /**
     * Perform the needed changes on the GUI when a BioImage.io model is selected
     * @param modelIndex
     * 	the index of the model selected
     */
    private void prepareGuiBioImageIoModelSelected(int modelIndex) {
    	SwingUtilities.invokeLater(() -> {
        	panel.getTestModelButton().setEnabled(true);
        	panel.getDownloadModelButton().setEnabled(true);
        	panel.getProgressBar().setEnabled(true);
        	panel.getProgressBar().setValue(0);
        	panel.getStopDownloadModelButton().setEnabled(false);
            Entry<Path, ModelDescriptor> selectedModel = availableBioimageioModels.get(modelIndex);
            setEnginesList(selectedModel);
            markAsDownloaded(selectedModel.getValue());
            panel.setModelDescription(selectedModel.getValue().buildInfo(), true);
            panel.getSelectorList().removeAllSelectors();
            for (TensorSpec tt : selectedModel.getValue().getInputTensors()) {
                SequenceSelector seqSel = new SequenceSelector();
                seqSel.setTitle(tt.getName());
                panel.getSelectorList().addSelector(seqSel);
            }
    	});
    }
    
    /**
     * Perform the needed changes on the GUI when no model is selected
     * @param defaultText
     * 	the text to write in the default description
     */
    private void noModelSelected(String defaultText) {
    	SwingUtilities.invokeLater(() -> {
    	    	panel.getProgressBar().setValue(0);
		    	panel.getTestModelButton().setEnabled(false);
		    	panel.getDownloadModelButton().setEnabled(false);
		    	panel.getProgressBar().setEnabled(false);
		    	panel.setAvailableEngines(Arrays.asList(new String[] {SELECT_ENGINE_DEFAULT}));
		        panel.setModelDescription(defaultText, true);
		    	panel.setNextEnabled(false);
		    	panel.getSelectorList().removeAllSelectors();
		    	panel.getSelectorList().repaint();
    	});
    }
    
    /**
     * If a model from the BioImage.io has already been downloaded, do not let download again
     * @param descriptor
     * 	info of the model
     */
    private void markAsDownloaded(ModelDescriptor descriptor) {
    	if (descriptor.isModelInLocalRepo()) {
        	SwingUtilities.invokeLater(() -> {
        		panel.getProgressBar().setValue(100);
    	    	panel.getDownloadModelButton().setEnabled(false);
    	    	panel.getTestModelButton().setEnabled(true);
    	    	panel.setNextEnabled(true);
        	});
    	} else {
        	SwingUtilities.invokeLater(() -> {
        		panel.getProgressBar().setValue(0);
    	    	panel.getDownloadModelButton().setEnabled(true);
    	    	panel.getTestModelButton().setEnabled(false);
        	});
    	}
    }
    
    /**
     * Array that only displays the default empty engines string
     * @return an array with only information asking to select an engine
     */
    private ArrayList<String> getEmptyEnginesArray() {
        ArrayList<String> emptyEngines = new ArrayList<String>();
        emptyEngines.add(SELECT_ENGINE_DEFAULT);
        return emptyEngines;
    }
    
    /**
     * REturn a list containing the list of all local repo model names
     * @return list of model names
     */
    public List<String> getLocalModelsList(){
    	return IntStream.range(0, availableLocalModels.size())
                .mapToObj(i -> "" + i + ". " + availableLocalModels.get(i).getValue().getName())
                .collect(Collectors.toList());
    }
    
    /**
     * REturn a list containing the list of all Bioimage.io repo model names
     * @return list of model names
     */
    public List<String> getBioimageioModelsList(){
    	return IntStream.range(0, availableBioimageioModels.size())
                .mapToObj(i -> "" + i + ". " + availableBioimageioModels.get(i).getValue().getName())
                .collect(Collectors.toList());
    }
    
    /**
     * Updates the list of engines available for a certain model
     * @param selectedModel
     * 	the selected model
     */
    public void setEnginesList(Entry<Path, ModelDescriptor> selectedModel) {
    	if (selectedModel == null)
    		return;
    	List<String> enginesList = EnginesManager.createDeepIcyEnginesList(selectedModel.getValue().getWeights());
        if (selectedModel.getValue().canRunOnBioengine())
        	enginesList.add(ModelWeight.getBioengineID());
        if (enginesList.size() == 0)
        	enginesList = Arrays.stream(new String[] {NO_ENGINES_FOR_THIS_MODEL}).collect(Collectors.toList());
        panel.setAvailableEngines(enginesList);
    }

    /**
     * Adds a listener called when the cancel button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addCancelActionListener(ActionListener listener)
    {
        panel.addCancelButtonListener(listener);
    }

    /**
     * Removes a listener called when the cancel button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeCancelActionListener(ActionListener listener)
    {
        panel.removeCancelButtonListener(listener);
    }

    /**
     * Adds a listener called when the next button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addNextActionListener(ActionListener listener)
    {
        panel.addNextButtonListener(listener);
    }

    /**
     * Adds a listener called when the next button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void addTestButtonListener(ActionListener listener)
    {
        panel.getTestModelButton().addActionListener(listener);
    }

    /**
     * Removes a listener called when the next button is pressed.
     * 
     * @param listener
     *        The listener.
     */
    public void removeNextActionListener(ActionListener listener)
    {
        panel.removeNextButtonListener(listener);
    }
    
    /**
     * Method that creates the messages that will be displayed in the model selection
     * panel when there is no model selected.
     */
    private void createHomeMessages() {
    	String welcome = "Welcome to DeepIcy!" + "<br>"
    			+ "This is the plugin to run Deep Learning models in Icy." + "<br>"
    			+ "Please select a Deep Learning model and start analysing your images." + "<br>" + "<br>";
    	String availableCUDA = installedCUDAs();
    	String availableEngines = installedEngines();
    	
    	this.defaultLocalModelDescription = welcome + 
    			"In this tab you will see the models installed in your local repository: " +  "<br>"
    			+ new File("models").getAbsolutePath() + "<br>" + "<br>" + availableCUDA + availableEngines;
    	this.defaultBioimageioModelDescription = welcome + 
    			"In this tab you will see the models ready to download and run directly from the Bioimage.io "
    			+ "repository." + "<br>" + "<br>" + availableCUDA + availableEngines;
    	
    	
    }
    
    /**
     * String that returns a String explaining which CUDAs are installed
     * @return an informative String about the installed CUDAs
     */
    private static String installedCUDAs() {
    	List<String> installedCudas = DeepIcyPanelController.getGPUInfo().getInstalledCUDA();
    	String availableCUDA = "No CUDA installation found, the models will only be run on the CPU." + "<br>";
    	if (installedCudas.size() > 0) {
    		availableCUDA = "Found the following CUDA installations:" + "<br>";
    		for (String vv : installedCudas)
    			availableCUDA += " -" + vv + "<br>";
    		availableCUDA = "With the correct Deep Learning engine you might be able to run your models"
    				+ " in a GPU connected to your computer." + "<br>";
    	}
    	return availableCUDA;
    }
    
    /**
     * String that returns a String explaining which Deep Learning engines are installed
     * @return an informative String about the installed engines
     */
    private static String installedEngines() {
    	List<DeepLearningVersion> versions = new ArrayList<DeepLearningVersion>();
		try {
			InstalledEngines installed = InstalledEngines.buildEnginesFinder();
	    	versions = installed.getDownloadedForOS();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    	String enginesInstalled = "Found the following Deep Learning engines installed in Icy:" + "<br>";
    	for (DeepLearningVersion vv : versions) {
    		enginesInstalled += " -" + vv.getFramework() + " " + vv.getPythonVersion()
    				+ " " + vv.getOsShort() + " CPU: " + (vv.getCPU() ? "YES" : "NO");
    		if (vv.getGPU()) {
    			List<String> cudas = GPUInfo.getListOfCompatibleCUDA(vv.getFramework(), vv.getPythonVersion());
    			if (cudas.size() == 0)
    				cudas.add("UNKNOWN");
    			enginesInstalled += " GPU: " + "YES (CUDA " + cudas.toString() + ")" + "<br>";
    		} else {
    			enginesInstalled += " GPU: " + "NO" + "<br>";
    		}
    	}
    	return enginesInstalled;
    }
    
    public static Path getLocalModelsPath() {
    	Path modelsDirectory = new File(MODELS_PATH).getAbsoluteFile().toPath();
    	if (!modelsDirectory.toFile().isDirectory())
    		modelsDirectory.toFile().mkdirs();
    	return modelsDirectory;
    }
    
    /**
     * TODO adapt the scroll pane so the user can move it and it is not required to always 
     * see the last thing that was done and he can see the history of downloads
     */
    private void installMinimumRequiredEngines() {
		// FOrmat for the date
		String str = " - " + new SimpleDateFormat("HH:mm:ss").format(new Date()) 
				+ " -- CHECKING THE REQUIRED ENGINES ARE INSTALLED" + System.lineSeparator();
		SwingUtilities.invokeLater(() -> panel.setModelDescription(str, true));
		
		EngineInstall engineManager = EngineInstall.createInstaller();
		Map<String, TwoParameterConsumer<String, Double>> consumers = 
				new LinkedHashMap<String, TwoParameterConsumer<String, Double>>();
		Thread checkAndInstallMissingEngines = new Thread(() -> {
			consumers.putAll(engineManager.getBasicEnginesProgress());
			engineManager.basicEngineInstallation();
        });
		System.out.println("[DEBUG] Checking and installing missing engines");
		checkAndInstallMissingEngines.start();
		
		EngineInstaller installerInfo = new EngineInstaller();
		while (!engineManager.isInstallationFinished()) {
				try {Thread.sleep(300);} catch (InterruptedException e) {}
			if (consumers.keySet().size() != 0) {
				String progress = installerInfo.basicEnginesInstallationProgress(consumers) + System.lineSeparator();
				SwingUtilities.invokeLater(() -> panel.setModelDescription(str + progress, false));
			}
		}
		this.enginesInstalled.set(true);
		if (this.retrievedLocalModels.get()) {
			panel.setEnabledWithoutBioimageImport(true);
            panel.setModelDescription(defaultLocalModelDescription, true);
            panel.setBioimageioButtonEnabled(this.retrievedBioimageModels.get());
		}
    }

}
