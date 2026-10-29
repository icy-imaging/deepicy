/*
 * Copyright (c) 2010-2026. Institut Pasteur.
 *
 * This file is part of Icy.
 * Icy is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Icy is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Icy. If not, see <https://www.gnu.org/licenses/>.
 */

package plugins.carlosuc3m.deepicy;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.extension.plugin.PluginLauncher;
import fr.icy.extension.plugin.abstract_.PluginActionable;
import fr.icy.extension.plugin.annotation_.IcyPluginCategory;
import fr.icy.extension.plugin.annotation_.IcyPluginName;
import fr.icy.extension.plugin.annotation_.IcyPluginTags;
import fr.icy.gui.dialog.MessageDialog;
import fr.icy.gui.frame.IcyFrame;
import fr.icy.gui.frame.IcyFrameEvent;
import fr.icy.gui.frame.IcyFrameListener;
import fr.icy.model.sequence.Sequence;
import fr.icy.shared.logging.CustomLevel;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptorFactory;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.gui.Gui;
import io.bioimage.modelrunner.gui.GuiUtils;
import io.bioimage.modelrunner.tensor.Tensor;
import io.bioimage.modelrunner.utils.Constants;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.apposed.appose.util.Messages;
import org.bioimageanalysis.icy.deepicy.engines.Runner;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.Var;
import plugins.adufour.vars.lang.VarSequence;
import plugins.adufour.vars.util.VarListener;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * TODO ADAPT PROTOCOL BLOCK FOR SEVERAL INPUTS
 * <p>
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 *
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando
 */
@IcyPluginName("DeepIcy")
@IcyPluginCategory("DeepIcy")
@IcyPluginTags({"Deep", "DL", "DeepLearning"})
public class DeepIcy extends PluginActionable implements Block {
    private static final Logger LOGGER = Logger.getLogger(DeepIcy.class.getName());

    /**
     * Differentiates whether the plugin is being executed in GUI mode or in Protocol Block mode
     */
    private boolean isProtocolBlock = false;

    private Map<String, ModelDescriptor> modelsMap;

    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText selectModelFolder;
    /**
     * Protocol Block GUI component that displays the selected model
     */
    private EzVarText selectModelName;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private VarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;

    final private static String LOADING_MODELS_STR = "Loading models...";
    final private static String SELECT_MODEL_STR = "Please select a model";

    final private static String IMAGE_NOT_SELECTED_HEADER = "Please select an image";
    final private static String IMAGE_NOT_SELECTED_MSG = "In order to run the Protocol, and image must be selected as input tensor";

    final private static String MODEL_EXECUTION_HEADER = "Error during the execution of the model";

    /**
     * Listener that updates the Protocol Block when a model is selected
     */
    final private VarListener<String> modelListener = new VarListener<String>() {

        @Override
        public void valueChanged(Var<String> source, String oldValue, String newValue) {
            if (!oldValue.equals(newValue) && !newValue.equals(SELECT_MODEL_STR)) {
                ModelDescriptor descriptor = modelsMap.get(DeepIcy.this.selectModelFolder.getValue());
                DeepIcy.this.selectModelName.setValue(descriptor.getName());
                ;
            }
            else if (!oldValue.equals(newValue) && newValue.equals(SELECT_MODEL_STR)) {
                DeepIcy.this.selectModelName.setValue("");
                ;
            }
        }

        @Override
        public void referenceChanged(Var<String> source, Var<? extends String> oldReference,
                                     Var<? extends String> newReference) {
        }
    };


    @Override
    public void run() {
        if (!isProtocolBlock) {
            display();
        }
        else {
            if (!checkBlockInputs())
                return;
            runProtocolBlock();
        }
    }

    private void display() {
        File modelsDir = new File("models");
        if (!modelsDir.isDirectory() && !modelsDir.mkdir())
            throw new RuntimeException("Unable to create 'models' folder inside ImageJ/Fiji directory. Please create it yourself.");
        SwingUtilities.invokeLater(() -> {
            Gui gui = new Gui(new IcyGui());
            gui.setPreferredSize(new Dimension(600, 700));
            IcyFrame frame = new IcyFrame("deepIcy");
            Runnable callback = () -> frame.dispose();
            gui.setCancelCallback(callback);
            frame.addFrameListener(new IcyFrameListener() {

                @Override
                public void icyFrameClosed(IcyFrameEvent e) {
                    gui.onClose();
                }

                @Override
                public void icyFrameOpened(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameClosing(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameIconified(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameDeiconified(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameActivated(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameDeactivated(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameInternalized(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameExternalized(IcyFrameEvent e) {
                }

            });
            frame.add(gui);
            frame.pack();
            frame.setVisible(true);
            frame.setResizable(true);
            addIcyFrame(frame);
        });
    }

    public static void main(String[] args) throws IOException {
        Icy.main(args);
        PluginLauncher.start(ExtensionLoader.getPlugin(DeepIcy.class.getName()));
    }

    @Override
    public void declareInput(VarList inputMap) {
        isProtocolBlock = true;
        initializeBlockVars();
        selectModelFolder.getVariable().addListener(modelListener);
        inputMap.add("inputImage", selectImage);
        inputMap.add("modelFolderSelector", selectModelFolder.getVariable());
        inputMap.add("modelNameSelector", selectModelName.getVariable());
    }


    private void initializeBlockVars() {
        selectModelFolder = new EzVarText("Model folder", new String[]{LOADING_MODELS_STR}, 0, false);

        List<ModelDescriptor> models = ModelDescriptorFactory.getModelsAtLocalRepo(new File("models").getAbsolutePath());
        List<String> modelsList = new ArrayList<String>();
        modelsList.add(SELECT_MODEL_STR);
        modelsList.addAll(models.stream().map(i -> new File(i.getModelPath()).getName()).collect(Collectors.toList()));
        String[] modelsArr = modelsList.toArray(new String[modelsList.size()]);
        selectModelFolder.setDefaultValues(modelsArr, 0, false);
        selectModelName = new EzVarText("Model name", "", 1);
        selectImage = new VarSequence("Input image", null);

        modelsMap = new HashMap<String, ModelDescriptor>();
        for (ModelDescriptor md : models) {
            modelsMap.put(new File(md.getModelPath()).getName(), md);
        }
        selectModelName.getVariable().setEnabled(false);
    }

    @Override
    public void declareOutput(VarList outputMap) {
        outputImage = new VarSequence("Output image", null);
        outputMap.add("outputImageSelector", outputImage);
    }

    /**
     * Check if the introduced inputs to the block are correct
     *
     * @return true if they are or false otherwise
     */
    private boolean checkBlockInputs() {
        return checkImageIsSelected();
    }

    /**
     * Method to check that there is an image selected for the protocol
     *
     * @return true if there is an image selected and false otherwise
     */
    private boolean checkImageIsSelected() {
        if (this.selectImage.getValue() != null)
            return true;
        MessageDialog.showDialog(IMAGE_NOT_SELECTED_HEADER, IMAGE_NOT_SELECTED_MSG,
                JOptionPane.ERROR_MESSAGE);
        return false;
    }

    private void runProtocolBlock() {
        try {
            if (modelsMap.get(selectModelFolder.getValue()) != null)
                runProtocolBlockModelLocally(modelsMap.get(selectModelFolder.getValue()));
            else {
                ModelDescriptor md = ModelDescriptorFactory.readFromLocalFile(selectModelFolder.getValue() + File.separator + Constants.RDF_FNAME);
                runProtocolBlockModelLocally(md);
            }
        }
        catch (Exception ex) {
            MessageDialog.showDialog(MODEL_EXECUTION_HEADER, Messages.stackTrace(ex), JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * MEthod executed when the Protocol specifies that the model has to be run on locally
     *
     * @param model specs of the model
     * @throws Exception if any error happens during the execution of the model locally
     */
    private <T extends RealType<T> & NativeType<T>>
    void runProtocolBlockModelLocally(ModelDescriptor model) throws Exception {
        if (Thread.interrupted())
            throw new InterruptedException("Interrupted before model loading");
        try (Runner runner = Runner.create(model)) {
            runner.load();
            Map<String, Object> map = new HashMap<String, Object>();
            map.put(runner.getDescriptor().getInputTensors().get(0).getName(), selectImage.getValue());
            List<Tensor<T>> list = new IcyGui().convertToInputTensors(map, runner.getDescriptor());
            List<Tensor<T>> outs = runner.run(list);
            for (Tensor<T> tt : outs) {
                // TODO why isEDTAlive??
                if (!GuiUtils.isEDTAlive())
                    return;
                Sequence im = SequenceRaiManager.convert(tt.getData(), tt.getAxesOrderString());
                this.outputImage.setValue(im);
            }
        }
        catch (LoadModelException | RunModelException | IOException e) {
            LOGGER.log(CustomLevel.ERROR, "Error running model locally.", e);
        }
    }
}
