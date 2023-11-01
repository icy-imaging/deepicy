/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.ui.model_execution;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.DeepLearningModel;
import org.bioimageanalysis.icy.deepicy.model.execution.deeplearning.DeepLearningExecutionEnvironment;
import org.bioimageanalysis.icy.deepicy.model.execution.deeplearning.DeepLearningExecutionResult;
import org.bioimageanalysis.icy.deepicy.tools.CollectionUtils;
import org.bioimageanalysis.icy.deepicy.tools.GPUInfo;
import org.bioimageanalysis.icy.deepicy.tools.listener.MessageProgressListener;

import io.bioimage.modelrunner.bioimageio.BioimageioRepo;
import io.bioimage.modelrunner.bioimageio.bioengine.BioEngineAvailableModels;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.bioimageio.description.TransformSpec;
import io.bioimage.modelrunner.bioimageio.description.weights.ModelWeight;
import io.bioimage.modelrunner.bioimageio.description.weights.WeightFormat;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker;
import io.bioimage.modelrunner.bioimageio.download.DownloadTracker.TwoParameterConsumer;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.tensor.Tensor;

import icy.gui.dialog.MessageDialog;
import icy.main.Icy;
import icy.sequence.Sequence;
import icy.system.profile.Chronometer;
import net.imglib2.RandomAccessibleInterval;
import plugins.adufour.workbooks.Workbooks;
/**
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
 */
public class ModelExecutionPanelController
{

    /**
     * Panel controller builder for {@link ModelExecutionPanel} instances.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    public static class Builder
    {
        private ModelExecutionPanel panel;

        /**
         * Creates a panel controller builder for a given {@link ModelExecutionPanel} instance.
         * 
         * @param panel
         *        the {@link ModelExecutionPanel} instance to be controlled.
         */
        public Builder(ModelExecutionPanel panel)
        {
            this.panel = panel;
        }

        public ModelExecutionPanelController build()
        {
            ModelExecutionPanelController controller = new ModelExecutionPanelController();
            controller.panel = panel;
            return controller;
        }

    }

    /**
     * Panel containing the GUI of the execution
     */
    private ModelExecutionPanel panel;

    /**
     * Icy object that handles all the operations that a Deep Learning
     * model can do
     */
    private DeepLearningModel dlModel;
    /**
     * Path to the model folder
     */
    private Path modelBasePath;
    /**
     * Object containing the model information defined in the rdf.yaml
     */
    private ModelDescriptor modelDescriptor;
    /**
     * Input parameters defined by the user to execute the model
     */
    private Map<String, Map<String, Object>> inputParameters;
    /**
     * Output parameters defined by the user to execute the model
     */
    private Map<String, Map<String, Object>> outputParameters;
    /**
     * Pool of threads where the model is goinf to be executed
     */
    private ForkJoinPool threadPool;
    /**
     * Timer to measure the execution time
     */
    private List<Map.Entry<String, Long>> chronometers;
    /**
     * Environment used to execute the model
     */
    private DeepLearningExecutionEnvironment modelExecution;
    /**
     * Class that retrieves the results of the execution
     */
    private DeepLearningExecutionResult modelExecutionResult;
    /**
     * Class that contains the information relative to the GPU usage
     */
    private GPUInfo gpuInfo;
    /**
     * Action listener that changes the panel after execution
     */
    private ActionListener modelExecutionFinishListener;

    /**
     * Start the controller of the execution panel, which is basically
     * all the listeners needed run or stop the model
     */
    private ModelExecutionPanelController()
    {
    }
    
    public void setGPUInfo(GPUInfo gpuInfo) {
    	this.gpuInfo = gpuInfo;
    }
    
    /**
     * Set the path to the model and the model information
     * @param modelBasePath
     * 	path to teh model
     * @param modelDescriptor
     * 	model informations
     */
    public void setModel(Path modelBasePath, ModelDescriptor modelDescriptor)
    {
        this.modelBasePath = modelBasePath;
        this.modelDescriptor = modelDescriptor;
        WeightFormat selectedWeights = modelDescriptor.getWeights().getSelectedWeights();
        if (selectedWeights != null)
        	gpuInfo.manageGPU(selectedWeights.getFramework(), selectedWeights.getTrainingVersion());
    }

    /**
     * Set the input and output parameters
     * @param inputParameters
     * 	map containing the information for each input tensor. This information
     * 	is the image corresponding to the tensor and the pre-processing
     * @param outputParameters
     * 	map containing the information for each output tensor. This information
     * 	is the post-processing
     */
    public void setModelExecutionParameters(Map<String, Map<String, Object>> inputParameters,
    							Map<String, Map<String, Object>> outputParameters)
    {
        this.inputParameters = inputParameters;
        this.outputParameters = outputParameters;
    }

    /**
     * Call the needed methods that prepare and perform all the steps 
     * to run a model
     */
    public void startExecution()
    {
        panel.getBtnStop().addActionListener(this::onStopExecutionRequested);
        panel.getBtnStop().setEnabled(true);
        panel.getBtnEditParameters().setEnabled(false);
        panel.getBtnClose().setEnabled(false);
        panel.notifyProgress(0, null);
        chronometers = new ArrayList<>();
        ExecutorService executorModel = Executors.newSingleThreadExecutor();
    	Future<?> future = executorModel.submit(new Runnable() {
			@Override
			public void run() {
	            Chronometer generalChrono = new Chronometer("Complete Execution");
				try {
					downloadModel();// TODO remove
				} catch (Exception e) {
					e.printStackTrace();
					notifyError(e.toString());
	                chronometers.add(CollectionUtils.createEntry("Complete execution", generalChrono.getNanos()));
					return;
				}
				try {
					initModel();
				} catch (Exception e) {
					e.printStackTrace();
					notifyError(e.toString());
	                chronometers.add(CollectionUtils.createEntry("Complete execution", generalChrono.getNanos()));
					return;
				}
				prepareModelExecution(); // Creates model execution environment
                setInputAndPreprocessing(); // Sets model input on execution environment
                setOutputsAndPostprocessing(); // Sets the outputs that the file is going to expect and the post-processing
                try {
					runModel(); // Pre-process inputs, executes model and executes post-processing
				} catch (Exception e) {
					e.printStackTrace();
					notifyError(e.toString());
		            modelExecution.removeAllProgressListeners();
	                chronometers.add(CollectionUtils.createEntry("Complete execution", generalChrono.getNanos()));
					return;
				}
                notifyExecutionFinished();
                showResults();
                modelExecution.removeAllProgressListeners();
                chronometers.add(CollectionUtils.createEntry("Complete execution", generalChrono.getNanos()));
        		stopExecution();
			}
    	});
    }

    /**
     * Call the needed methods that prepare and perform all the steps 
     * to run a model
     */
    public void startExecution2()
    {
        panel.getBtnStop().addActionListener(this::onStopExecutionRequested);
        panel.getBtnStop().setEnabled(true);
        panel.getBtnEditParameters().setEnabled(false);
        panel.getBtnClose().setEnabled(false);

        chronometers = new ArrayList<>();
        threadPool = new ForkJoinPool(Runtime.getRuntime().availableProcessors());
        threadPool.submit(() -> {
            Chronometer generalChrono = new Chronometer("Complete Execution");
            try
            {
                notifyProgress(0, "Running inference with: " + modelDescriptor.getName() + "\n");
            	downloadModel();
            	if (Thread.interrupted())
                    throw new InterruptedException("Interrupted before model loading");
                initModel();
                prepareModelExecution(); // Creates model execution environment
                setInputAndPreprocessing(); // Sets model input on execution environment
                setOutputsAndPostprocessing(); // Sets the outputs that the file is going to expect and the post-processing
                runModel(); // Uses pre-processed inputs to run the TF model in exec env.
                showResults();
                notifyExecutionFinished();
            }
            catch (Exception e)
            {
                e.printStackTrace();
                notifyError(e.getMessage() == null ? e.getCause().toString() : e.getMessage());
            }
            finally
            {
                notifyProgress(1, "Stopped execution: " + modelDescriptor.getName() + System.lineSeparator());
                chronometers.add(CollectionUtils.createEntry("Complete execution", generalChrono.getNanos()));
                SwingUtilities.invokeAndWait(() -> {
                	panel.resetProgress();
                    panel.getBtnEditParameters().setEnabled(true);
                    panel.getBtnClose().setEnabled(true);
                    panel.getBtnStop().setEnabled(false);
                    panel.getBtnStop().removeActionListener(this::onStopExecutionRequested);
                    modelExecution.removeAllProgressListeners();
                });
            }
            return null;
        });
    }
    
    private void stopExecution() {
        notifyProgress(1, "Stopped execution: " + modelDescriptor.getName() + System.lineSeparator());
        SwingUtilities.invokeLater(() -> {
        	panel.resetProgress();
            panel.getBtnEditParameters().setEnabled(true);
            panel.getBtnClose().setEnabled(true);
            panel.getBtnStop().setEnabled(false);
            panel.getBtnStop().removeActionListener(this::onStopExecutionRequested);
        });
    }

    /** 
     * MEthod that calls the needed actions to load a model if necessary or to revocer it
     * from memory if it is already loaded
     * @throws Exception if any error happens when loading or unloading the model
     */
    private void initModel() throws Exception
    {
        notifyProgress(0.05, "Loading model..." + System.lineSeparator());
        Chronometer initChronometer = new Chronometer("Model loading");
        boolean success = false;
        boolean loadModel = true;
        if (isModelAlreadyLoaded() && !isModelEqualToLoadedModule(modelBasePath, modelDescriptor))
        {
                unloadDeepLearningModel();
        } else if (isModelAlreadyLoaded()) {
            	String gpuOrCpu = dlModel.isGPU() && gpuInfo.isUsingGPU() ? "GPU" : "CPU";
                notifyProgress(0.1, "Model already loaded on the **" + gpuOrCpu + "**" + System.lineSeparator());
                loadModel = false;
        }

        if (loadModel)
        {
            loadDeepLearningModel();
            String gpuOrCpu;
            if (!dlModel.getModel().isBioengine())
            	gpuOrCpu = dlModel.isGPU() && gpuInfo.isUsingGPU() ? "GPU" : "CPU";
            else 
            	gpuOrCpu = ModelWeight.getBioengineID() + " (" + dlModel.getModel().getEngineInfo().getServer() + ")";
            notifyProgress(0.1, "Model loaded on the **" + gpuOrCpu + "**" + System.lineSeparator());
        }
    	success = true;
        if (!success) {
        	String msg = "Unable to load model: " + dlModel.getName();
        	dlModel = null;
        	throw new LoadModelException(msg);
        }
        chronometers.add(CollectionUtils.createEntry("Model loading", initChronometer.getNanos()));
    }

    /** 
     * Method that downloads the model if the model is not already installed
     * @throws Exception if any error happens when downloading the model
     */
    private void downloadModel() throws Exception
    {
    	if (modelDescriptor.isModelInLocalRepo() || modelDescriptor.getWeights().getSelectedWeights() == null)
    		return;
        notifyProgress(0, "Downloading model..." + System.lineSeparator());
        Chronometer initChronometer = new Chronometer("Model downloading");
        MessageProgressListener progressListener = (p, m) -> {
            notifyProgress(p, m);
        };
        try
        {
            TwoParameterConsumer<String, Double> progressTracker = 
            		DownloadTracker.createConsumerProgress();
        	String strPath = BioimageioRepo.downloadModel(modelDescriptor, 
        			new File(".", "models").toString(), progressTracker);
        	modelBasePath = new File(strPath).toPath();
        	modelDescriptor.setDownloaded(true);
        	modelDescriptor.addModelPath(modelBasePath);
        } finally {
            chronometers.add(CollectionUtils.createEntry("Model downloading", initChronometer.getNanos()));
            notifyProgress(0.05, "Model downloaded..." + System.lineSeparator());
        }
    }

    /**
     * Load the selected Deep Learning model
     * @throws Exception if there is any error loading the model
     */
    private void loadDeepLearningModel() throws Exception
    {
        dlModel = loadDeepLearningModel(modelBasePath, modelDescriptor);
    }
    
    /**
     * Method to create and load in memory a Deep Learning model located in the 
     * provided path defined in the provided {@link ModelDescriptor_trash}
     * 
     * @param modelPath
     * 	path to the model folder
     * @param descriptor
     * 	decriptor containing the specs of the model
     * @return loaded {@link DeepLearningModel}
     * @throws Exception if there is any error in the path, the specs or the actual model that does
     * not allow loading the model
     */
    public static DeepLearningModel loadDeepLearningModel(Path modelPath, 
    		ModelDescriptor descriptor) throws Exception {
    	DeepLearningModel model;
    	if (descriptor.getWeights().getSelectedWeights() != null)
    		model = DeepLearningModel.define(modelPath.toString(), descriptor);
    	else
    		model = DeepLearningModel.defineBioengine(modelPath.toString(), BioEngineAvailableModels.PUBLIC_BIOENGINE_SERVER);
        model.load();
        return model;
    }

    /**
     * Unload Deep Learning model
     */
    private void unloadDeepLearningModel()
    {
    	unloadDeepLearningModel(dlModel);
    	dlModel = null;
    }

    /**
     * Unload Deep Learning model
     * @param model
     * 	model to unload
     */
    public static void unloadDeepLearningModel(DeepLearningModel model)
    {
    	if (model != null) {
	        model.close();
	        model = null;
    	}
    }

    /**
     * Checks if there is any model existing in the memory
     * @return true if there is any model in memory or false otherwise
     */
    private boolean isModelAlreadyLoaded()
    {
    	if (dlModel != null && dlModel.getModel().isBioengine())
    		dlModel = null;
        return dlModel != null;
    }

    /**
     * Checks if the wanted model is theone that has just previously been loaded
     * @param basePath
     * 	the path to the folder of the new model
     * @param descriptor
     * 	the descriptor of the new model
     * @return true if it is the same model or false otherwise
     * @throws IOException if the weights do not exist in the new model
     */
    private boolean isModelEqualToLoadedModule(Path basePath, ModelDescriptor descriptor) throws IOException
    {
    	ModelWeight weights = descriptor.getWeights();
    	String modelSource = weights.getSelectedWeights().getSource();
    	boolean check1 = dlModel.getName().equals(descriptor.getName());
    	boolean check2 = dlModel.getBasePath().equals(basePath.toString());
    	boolean check3 = new File(dlModel.getModelSource()).getName().equals(new File(modelSource).getName());
    	boolean check4 = dlModel.getModel().getBioimageioSpecs().toString().contentEquals(descriptor.toString());
        return check1 & check2 && check3 && check4;
    }

    /**
     * Prepare DeepIcy to execute a model
     */
    private void prepareModelExecution()
    {
        // TODO very ugly, improve, separate tensor spec and patch requirements
        for (int i = 0; i < dlModel.getModel().getBioimageioSpecs().getInputTensors().size(); i ++) {
        	int[] patch = (int[]) this.inputParameters.get(dlModel.getModel().getBioimageioSpecs().getInputTensors().get(i).getName()).get("tile");
        	try {
        		dlModel.getModel().getBioimageioSpecs().getInputTensors().get(i).setTileSizeForTensorAndImageSize(patch, patch);
			} catch (Exception e) {
			}
        }
        modelExecution = new DeepLearningExecutionEnvironment(dlModel);
    }

    /**
     * Prepare the inputs for the model execution
     */
    private void setInputAndPreprocessing()
    {
    	inputParameters.keySet().stream().forEach(t -> {
            Map<String, Object> inputEntry =
                    inputParameters.getOrDefault(t, new LinkedHashMap<String, Object>());
            modelExecution.addInput(t, inputEntry.get("sequence"));
        	modelExecution.addPreprocessing(t, (List<TransformSpec>) inputEntry.get("preprocessing"));
        });
    }

    /**
     * Prepare the outputs for the model execution
     */
    private void setOutputsAndPostprocessing()
    {
    	outputParameters.keySet().stream().forEach(t -> {
            Map<String, Object> outputEntry =
            		outputParameters.getOrDefault(t, new HashMap<String, Object>());
        	modelExecution.addPostprocessing(t, (List<TransformSpec>) outputEntry.get("postprocessing"));
        });
    }

    /**
     * Run a Deep Learning model on the inputs selected
     * @throws Exception if there is any error running the model
     */
    private void runModel() throws Exception
    {
        notifyProgress(0.1, "Execution started." + System.lineSeparator());
        Chronometer executionChrono = new Chronometer("Model execution");
        MessageProgressListener progressListener = (p, m) -> {
            notifyProgress(p, m);
        };
        modelExecution.addProgressListener(progressListener);
    	modelExecutionResult = new DeepLearningExecutionResult();
    	modelExecutionResult = modelExecution.call();
        chronometers.addAll(modelExecutionResult.getChronometers());
        chronometers
        	.add(CollectionUtils.createEntry("Model execution (pre+predict+post)", executionChrono.getNanos()));
    }

    /**
     * Show the results of the model inference
     */
    private void showResults()
    {
    	SwingUtilities.invokeLater(() -> {
	        if (!modelExecutionResult.getAvailableObjectOutputs().isEmpty() && !Icy.getMainInterface().isHeadLess())
	        {
	            notifyProgress(0.99, "Displaying outputs");
	            Set<String> outputs = modelExecutionResult.getAvailableObjectOutputs();
	            String inputNamesString = this.inputParameters.entrySet().stream()
	            	.map(i -> ((Sequence) i.getValue().get("sequence")).getName())
	            	.map(i -> i.contains(".") ? i.substring(0, i.lastIndexOf(".")) : i)
	            	.collect(Collectors.toList()).toString();
	            inputNamesString = inputNamesString.substring(1, inputNamesString.length() - 1).replace(", ", "_");
	            for (String outputName : outputs)
	            {
	                Object object = modelExecutionResult.getResultObject(outputName);
	                if (object instanceof Sequence) {
	                	((Sequence) object).setName(modelDescriptor.getName() + "_" + outputName + "_of_" + inputNamesString);
	                    ((Sequence) object).updateChannelsBounds();
	                    Icy.getMainInterface().addSequence((Sequence) object);
	                } else if(object instanceof Workbook) {
	                	Workbooks.show(((Workbook) object), modelDescriptor.getName() + "_" + outputName + "_of_" + inputNamesString, false);
	                }
	            }
	        }
    	});
    }
    
    /**
     * Method to empty inputs map
     */
    public void emptyInputsMap() {
    	this.inputParameters = null;
    	this.outputParameters = null;
    	if (modelExecution != null) {
    		modelExecution.getInputMap().entrySet().forEach(i -> {
	    		if (i.getValue() instanceof Tensor) {
	    			((Tensor) i.getValue()).close();
	    			i = null;
	    		} else if (i.getValue() instanceof RandomAccessibleInterval) {
	    			i = null;
	    		} else if (i.getValue() instanceof Sequence) {
	    			i = null;
	    		}
	    	});
    	}
    	System.gc();
    }

    private void onStopExecutionRequested(ActionEvent e)
    {
    	if (!panel.getBtnStop().isEnabled())
    			return;
        panel.getBtnStop().setEnabled(false);
        panel.getBtnClose().setEnabled(false);
        notifyProgress(1, "Stopping the execution." + System.lineSeparator()
        					+ "If the model is being loaded or run, "
        					+ "you will have to wait until the end of the process.");
        this.threadPool.shutdownNow();
    }

    private void notifyProgress(double progress, String message)
    {
        SwingUtilities.invokeLater(() -> panel.notifyProgress(progress, message));
    }

    private void notifyError(String message)
    {
        SwingUtilities.invokeLater(() -> panel.notifyError(message + System.lineSeparator()));
    }

    /**
     * Remove the references for the previous model
     */
    public void cleanReferences()
    {
        if (threadPool != null)
        {
            threadPool.shutdownNow();
            try
            {
                threadPool.awaitTermination(3, TimeUnit.SECONDS);
            }
            catch (InterruptedException e)
            {
                MessageDialog.showDialog("Error interrupting execution", e.getMessage(), MessageDialog.ERROR_MESSAGE);
            }
            finally
            {
                threadPool = null;
            }
        }
        if (dlModel != null)
        {
            unloadDeepLearningModel();
        }

    }

    /**
     * Notify the panel that the model has been executed and the next interface can 
     * be shown
     */
    private void notifyExecutionFinished()
    {
    	if (modelExecutionFinishListener != null)
    		modelExecutionFinishListener.actionPerformed(null);
    }

    public void addExecutionFinishedListener(ActionListener listener)
    {
        modelExecutionFinishListener = listener;
    }

    public void removeExecutionFinishedListener()
    {
        modelExecutionFinishListener = null;
    }


    /**
     * Reset the information displayed in the execution GUI
     */
    public void resetLog()
    {
        panel.resetLog();
    }

    /**
     * Reset the progress information contained in the execution GUI
     */
    public void resetProgress()
    {
        panel.resetProgress();
    }

    public String getExecutionLog()
    {
        return panel.getTextAreaLog().getText();
    }

    public List<Map.Entry<String, Long>> getChronometers()
    {
        return chronometers;
    }
}
