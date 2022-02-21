/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.ui.model_execution;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.weights.ModelWeight;
import org.bioimageanalysis.icy.deepicy.model.execution.ModelExecutionResult;
import org.bioimageanalysis.icy.deepicy.model.execution.deeplearning.DeepLearningExecutionEnvironment;
import org.bioimageanalysis.icy.deepicy.model.load.DeepLearningModel;
import org.bioimageanalysis.icy.deepicy.tools.CollectionUtils;
import org.bioimageanalysis.icy.deepicy.tools.listener.MessageProgressListener;
import org.bioimageanalysis.icy.deeplearning.Model;
import org.bioimageanalysis.icy.deeplearning.utils.EngineInfo;
import org.w3c.dom.Document;

import icy.gui.dialog.MessageDialog;
import icy.main.Icy;
import icy.sequence.Sequence;
import icy.system.profile.Chronometer;
import icy.util.XMLUtil;
import plugins.adufour.blocks.lang.WorkFlow;
import plugins.adufour.blocks.util.BlocksML;

/**
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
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

    private ModelExecutionPanel panel;
    private List<ActionListener> modelExecutionFinishListeners;

    private ModelExecutionPanelController()
    {
        modelExecutionFinishListeners = new ArrayList<>();
    }

    public void addExecutionFinishedListener(ActionListener listener)
    {
        modelExecutionFinishListeners.add(listener);
    }

    public void removeExecutionFinishedListener(ActionListener listener)
    {
        modelExecutionFinishListeners.remove(listener);
    }

    public void resetLog()
    {
        panel.resetLog();
    }

    public void resetProgress()
    {
        panel.resetProgress();
    }

    private Path modelBasePath;
    private ModelDescriptor modelDescriptor;

    public void setModel(Path modelBasePath, ModelDescriptor modelDescriptor)
    {
        this.modelBasePath = modelBasePath;
        this.modelDescriptor = modelDescriptor;
    }

    private Map<String, Entry<String, Object>> modelExecutionParameters;

    public void setModelExecutionParameters(Map<String, Entry<String, Object>> modelExecutionParameters)
    {
        this.modelExecutionParameters = modelExecutionParameters;
    }

    private Path preProcessingProtocolPath;

    public void setPreProcessingProtocolFile(Path protocolPath)
    {
        this.preProcessingProtocolPath = protocolPath;
    }

    private Path postProcessingProtocolPath;

    public void setPostProcessingProtocolFile(Path protocolPath)
    {
        this.postProcessingProtocolPath = protocolPath;
    }

    private ForkJoinPool threadPool;
    private List<Map.Entry<String, Long>> chronometers;

    public void startExecution()
    {
        panel.getBtnStop().addActionListener(this::onStopExecutionRequested);
        panel.getBtnStop().setEnabled(true);

        chronometers = new ArrayList<>();
        threadPool = new ForkJoinPool(Runtime.getRuntime().availableProcessors());
        threadPool.submit(() -> {
            Chronometer generalChrono = new Chronometer("Complete Execution");
            try
            {
                initModel();
                prepareModelExecution(); // Creates model execution environment
                setInput(); // Sets model input on execution environment
                runModel(); // Uses pre-processed inputs to run the TF model in exec env.
                showResults();
                notifyExecutionFinished();
            }
            catch (Exception e)
            {
                e.printStackTrace();
                notifyError(e.getMessage());
            }
            finally
            {
                chronometers.add(CollectionUtils.createEntry("Complete execution", generalChrono.getNanos()));
                SwingUtilities.invokeLater(() -> {
                    panel.getBtnStop().setEnabled(false);
                    panel.getBtnStop().removeActionListener(this::onStopExecutionRequested);
                    panel.resetProgress();
                    panel.getBtnEditParameters().setEnabled(true);
                    panel.getBtnClose().setEnabled(true);
                });
            }
            return null;
        });
    }

    private void initModel() throws Exception
    {
        notifyProgress(Double.NaN, "Loading model...");
        Chronometer initChronometer = new Chronometer("Model loading");
        try
        {
            boolean loadModel = false;
            if (isModelAlreadyLoaded())
            {
                if (!isModelEqualToLoadedModule(modelBasePath, modelDescriptor))
                {
                    unloadDeepLearningModel();
                    loadModel = true;
                }
                else
                {
                    notifyProgress(0, "Model alerady loaded.\n");
                }
            }
            else
            {
                loadModel = true;
            }

            if (loadModel)
            {
                loadDeepLearningModel();
                notifyProgress(0, "Model loaded.\n");
            }
        }
        finally
        {
            chronometers.add(CollectionUtils.createEntry("Model loading", initChronometer.getNanos()));
        }

    }

    private Model dlModel;

    private void loadDeepLearningModel() throws Exception
    {
    	EngineInfo.setStaticJarsDirectory(Paths.get("C:\\Users\\angel\\OneDrive\\Documentos\\pasteur\\test171").toString());
    	ModelWeight ww = modelDescriptor.getWeights();
    	String format = ww.getSelectedWeightsFormat();
    	String version = ww.getSelectedVersion();
        EngineInfo engineInfo = EngineInfo.defineDLEngine(format, version);
        dlModel = Model.createDeepLearningModel(modelBasePath.toString(), ww.getWeights(ww.getSelectedWeightsFormat()).getSource(), engineInfo);
        dlModel.setModelName(modelDescriptor.getName());
        dlModel.loadModel();
    }

    private void unloadDeepLearningModel()
    {
        dlModel.closeModel();
        dlModel = null;
    }

    private boolean isModelAlreadyLoaded()
    {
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
    	String modelSource = weights.getWeights(weights.getSelectedWeightsFormat()).getSource();
        return dlModel.getModelName().equals(descriptor.getName()) 
        		&& dlModel.getModelFolder().equals(basePath.toString())
                && dlModel.getModelSource().equals(modelSource);
    }

    private DeepLearningExecutionEnvironment modelExecution;

    private void prepareModelExecution()
    {
        Chronometer prepostChronometer = new Chronometer("Pre/Post-processing loading");
        try
        {
            WorkFlow preWorkFlow = null;
            if (preProcessingProtocolPath != null)
            {
                final Document xml = XMLUtil.loadDocument(preProcessingProtocolPath.toFile());

                // Discard invalid files
                if (xml == null)
                    throw new IllegalArgumentException(preProcessingProtocolPath + " is not a valid protocol file");

                notifyProgress(Double.NaN, "Loading pre-processing workflow...");
                preWorkFlow = new WorkFlow(true);
                if (BlocksML.getInstance().loadWorkFlow(xml, preWorkFlow))
                    notifyProgress(Double.NaN, "Done.\n");
                else
                    notifyError("Pre-processing protocol was not correctly loaded");
            }

            WorkFlow postWorkFlow = null;
            if (postProcessingProtocolPath != null)
            {
                final Document xml = XMLUtil.loadDocument(postProcessingProtocolPath.toFile());

                // Discard invalid files
                if (xml == null)
                    throw new IllegalArgumentException(postProcessingProtocolPath + " is not a valid protocol file");
                notifyProgress(Double.NaN, "Loading post-processing workflow...");
                postWorkFlow = new WorkFlow(true);
                BlocksML.getInstance().loadWorkFlow(xml, postWorkFlow);
                notifyProgress(Double.NaN, "Done.\n");
            }

            modelExecution = new DeepLearningExecutionEnvironment(dlModel, preWorkFlow, postWorkFlow, modelDescriptor);
        }
        finally
        {
            chronometers.add(CollectionUtils.createEntry("Pre/Post-processing loading", prepostChronometer.getNanos()));
        }

    }

    private void setInput()
    {
    	modelDescriptor.getInputTensors().forEach(t -> {
            Entry<String, Object> inputEntry =
                    modelExecutionParameters.getOrDefault(t.getName(), CollectionUtils.createEntry(null, null));
            modelExecution.addInput(t.getName(), inputEntry.getValue());
        });
    }

    private ModelExecutionResult modelExecutionResult;

    private void runModel() throws Exception
    {
        notifyProgress(Double.NaN, "Execution started.\n");
        Chronometer executionChrono = new Chronometer("Model execution");
        MessageProgressListener progressListener = (p, m) -> {
            notifyProgress(p, m);
            return false;
        };
        modelExecution.addProgressListener(progressListener);
        try
        {
            modelExecutionResult = modelExecution.call();
            chronometers.addAll(modelExecutionResult.getChronometers());
        }
        finally
        {
            modelExecution.removeProgressListener(progressListener);
            chronometers
                    .add(CollectionUtils.createEntry("Model execution (pre+predict+post)", executionChrono.getNanos()));
        }
    }

    private void showResults()
    {
        if (!modelExecutionResult.getAvailableObjectOutputs().isEmpty() && !Icy.getMainInterface().isHeadLess())
        {
            notifyProgress(0.99, "Post-processing protocol has some output available... showing it.");
            Set<String> outputs = modelExecutionResult.getAvailableObjectOutputs();
            for (String outputName : outputs)
            {
                Object object = modelExecutionResult.getResultObject(outputName);
                if (object instanceof Sequence)
                    Icy.getMainInterface().addSequence((Sequence) object);
            }
        }
    }

    private void notifyExecutionFinished()
    {
        modelExecutionFinishListeners.forEach(l -> l.actionPerformed(null));
    }

    private void onStopExecutionRequested(ActionEvent e)
    {
        panel.getBtnStop().setEnabled(false);
        if (threadPool != null)
        {
            threadPool.shutdownNow();
            try
            {
                threadPool.awaitTermination(3, TimeUnit.SECONDS);
            }
            catch (InterruptedException ex)
            {
                ex.printStackTrace();
                panel.notifyError("Could not interrupt model execution" + ex.getMessage());
                MessageDialog.showDialog("Error interrupting execution", ex.getMessage(), MessageDialog.ERROR_MESSAGE);
            }
            finally
            {
                threadPool = null;
                panel.getBtnStop().removeActionListener(this::onStopExecutionRequested);
                panel.resetProgress();
                panel.getBtnEditParameters().setEnabled(true);
                panel.getBtnClose().setEnabled(true);
            }
        }
    }

    private void notifyProgress(double progress, String message)
    {
        SwingUtilities.invokeLater(() -> panel.notifyProgress(progress, message));
    }

    private void notifyError(String message)
    {
        SwingUtilities.invokeLater(() -> panel.notifyError(message));
    }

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

    public String getExecutionLog()
    {
        return panel.getTextAreaLog().getText();
    }

    public List<Map.Entry<String, Long>> getChronometers()
    {
        return chronometers;
    }
}
