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
import fr.icy.gui.frame.IcyFrame;
import fr.icy.gui.frame.IcyFrameEvent;
import fr.icy.gui.frame.IcyFrameListener;
import fr.icy.model.sequence.Sequence;
import fr.icy.shared.logging.CustomLevel;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.gui.custom.CellposePluginUI;
import io.bioimage.modelrunner.model.python.envs.PixiEnvironmentManager;
import io.bioimage.modelrunner.model.special.cellpose.Cellpose;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.view.Views;
import org.apposed.appose.BuildException;
import org.apposed.appose.util.Messages;
import org.bioimageanalysis.icy.deepicy.gui.consumers.CellposeAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarFloat;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.VarSequence;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 *
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 *
 * @author Carlos Garcia Lopez de Haro
 */
@IcyPluginName("DeepIcy Cellpose")
@IcyPluginCategory("DeepIcy")
@IcyPluginTags({"Deep", "DL", "DeepLearning", "Cellpose"})
public class DeepIcyCellpose extends PluginActionable implements Block {
    private static final Logger LOGGER = Logger.getLogger(DeepIcyCellpose.class.getName());

    /**
     * Differentiates whether the plugin is being executed in GUI mode or in Protocol Block mode
     */
    private boolean isProtocolBlock = false;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText selectModelFolder;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText cytoColor;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText nucleiColor;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarFloat diameter;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private VarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;

    @Override
    public void run() {
        if (this.isProtocolBlock)
            try {
                this.runCellpose();
            }
            catch (Exception e) {
                LOGGER.log(CustomLevel.ERROR, "Error running Cellpose.", e);
            }
        else
            display();
    }

    private void display() {
        File modelsDir = new File("models");
        if (!modelsDir.isDirectory() && !modelsDir.mkdir())
            throw new RuntimeException("Unable to create 'models' folder inside Icy directory. Please create it yourself.");
        CellposeAdapter adapter = new CellposeAdapter();
        SwingUtilities.invokeLater(() -> {
            CellposePluginUI gui = new CellposePluginUI(adapter, new IcyGui());
            IcyFrame frame = new IcyFrame("deepIcy Cellpose");
            frame.addFrameListener(new IcyFrameListener() {

                @Override
                public void icyFrameClosed(IcyFrameEvent e) {
                    adapter.close();
                    gui.close();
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
            frame.setSize(550, 700);
            addIcyFrame(frame);
        });
    }

    public static void main(String[] args) throws IOException {
        Icy.main(args);
        PluginLauncher.start(ExtensionLoader.getPlugin(DeepIcyCellpose.class.getName()));
    }

    @Override
    public void declareInput(VarList inputMap) {
        selectImage = new VarSequence("Input image", null);
        selectModelFolder = new EzVarText("Cellpose model",
                new String[]{"cyto3", "cyto2", "cyto", "nuclei", "your custom model (write the path to it)"}, 0, true);
        this.cytoColor = new EzVarText("Cytoplasm Color", new String[]{"gray", "red", "green", "blue"}, 0, false);
        this.nucleiColor = new EzVarText("Nuclei Color", new String[]{"gray", "red", "green", "blue"}, 0, false);
        this.diameter = new EzVarFloat("Diameter (-1 for auto)", -1, -1, Integer.MAX_VALUE);
        isProtocolBlock = true;
        inputMap.add("inputImage", selectImage);
        inputMap.add("cellposeModel", selectModelFolder.getVariable());
        inputMap.add("cytoColor", cytoColor.getVariable());
        inputMap.add("nucleiColor", nucleiColor.getVariable());
        inputMap.add("diameter", diameter.getVariable());
    }

    @Override
    public void declareOutput(VarList outputMap) {
        outputImage = new VarSequence("Output image", null);
        outputMap.add("outputImageSelector", outputImage);
    }

    /**
     * MEthod executed when the Protocol specifies that the model has to be run on locally
     *
     * @throws Exception if any error happens during the execution of the model locally
     */
    private <T extends RealType<T> & NativeType<T>>
    void runCellpose() throws Exception {
        installCellpose(weightsInstalled(), Cellpose.isInstalled());
        if (selectImage.getValue() == null) {
            throw new IOException("No image open");
        }
        RandomAccessibleInterval<T> rai = SequenceRaiManager.convert(selectImage.getValue(), "xyczb");
        String selectedModel = this.selectModelFolder.getValue();
        if (selectedModel.equals("cyto3") || selectedModel.equals("cyto2")
                || selectedModel.equals("cyto") || selectedModel.equals("nuclei"))
            selectedModel = Cellpose.findPretrainedModelInstalled(selectedModel, new File("models").getAbsolutePath());
        Cellpose cellpose = null;
        try {
            cellpose = Cellpose.init(selectedModel);
            cellpose.loadModel();
            cellpose.setChannels(new int[]{CellposePluginUI.CHANNEL_MAP.get(this.cytoColor.getValue()),
                    CellposePluginUI.CHANNEL_MAP.get(nucleiColor.getValue())});

            if (diameter.getValue() > 0)
                cellpose.setDiameter(this.diameter.getValue());
            Map<String, RandomAccessibleInterval<T>> out = runCellposeOnFramesStack(cellpose, rai, cytoColor.getValue(), nucleiColor.getValue());
            cellpose.close();
            Sequence im = SequenceRaiManager.convert(out.get("labels"), "xyb");
            this.outputImage.setValue(im);
        }
        catch (Exception ex) {
            cellpose.close();
            throw new RunModelException(Messages.stackTrace(ex));
        }
    }

    private static <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>>
    Map<String, RandomAccessibleInterval<T>> runCellposeOnFramesStack(Cellpose model, RandomAccessibleInterval<R> rai, String cytoColor, String nucleiColor) throws RunModelException {
        model.setChannels(new int[]{CellposePluginUI.CHANNEL_MAP.get(cytoColor), CellposePluginUI.CHANNEL_MAP.get(nucleiColor)});
        rai = addDimsToInput(rai, cytoColor.equals("gray") ? 1 : 3);
        long[] inDims = rai.dimensionsAsLongArray();

        List<List<Tensor<T>>> batchedOuts = new ArrayList<>();
        for (int i = 0; i < rai.dimensionsAsLongArray()[3]; i++) {
            if (LOGGER.isLoggable(CustomLevel.INFO))
                LOGGER.log(CustomLevel.INFO, "Processing " + (i + 1) + "/" + rai.dimensionsAsLongArray()[3]);
            Tensor<R> inIm = Tensor.build("input", "xyc", Views.hyperSlice(rai, 3, i));

            List<Tensor<T>> singleOuts = model.inference(inIm);

            if (batchedOuts.size() == 0) {
                for (int j = 0; j < singleOuts.size(); j++) {
                    batchedOuts.add(new ArrayList<Tensor<T>>());
                }
            }
            for (int j = 0; j < singleOuts.size(); j++) {
                batchedOuts.get(j).add(singleOuts.get(j));
            }

        }
        Map<String, RandomAccessibleInterval<T>> map = new HashMap<String, RandomAccessibleInterval<T>>();
        map.put("labels", Views.stack(batchedOuts.get(0).stream().map(tt -> tt.getData()).collect(Collectors.toList())));
        map.put("flows_0", Views.stack(batchedOuts.get(1).stream().map(tt -> tt.getData()).collect(Collectors.toList())));
        map.put("flows_1", Views.stack(batchedOuts.get(2).stream().map(tt -> tt.getData()).collect(Collectors.toList())));
        map.put("flows_2", Views.stack(batchedOuts.get(3).stream().map(tt -> tt.getData()).collect(Collectors.toList())));
        map.put("image_dn", Views.stack(batchedOuts.get(5).stream().map(tt -> tt.getData()).collect(Collectors.toList())));
        map.put("styles", Views.stack(batchedOuts.get(4).stream().map(tt -> tt.getData()).collect(Collectors.toList())));
        return map;
    }

    private static <R extends RealType<R> & NativeType<R>>
    RandomAccessibleInterval<R> addDimsToInput(RandomAccessibleInterval<R> rai, int nChannels) {
        long[] dims = rai.dimensionsAsLongArray();
        if (dims.length == 2 && nChannels == 1)
            return Views.addDimension(Views.addDimension(rai, 0, 0), 0, 0);
        else if (dims.length == 2)
            throw new IllegalArgumentException("Cyto and nuclei specified for RGB image and image provided is grayscale.");
        else if (dims.length == 3 && dims[2] == nChannels)
            return Views.addDimension(rai, 0, 0);
        else if (dims.length == 3 && nChannels == 1)
            return Views.permute(Views.addDimension(rai, 0, 0), 2, 3);
        else if (dims.length >= 3 && dims[2] == 1 && nChannels == 3)
            throw new IllegalArgumentException("Expected RGB (3 channels) image and got instead grayscale image (1 channel).");
        else if (dims.length == 4 && dims[2] == nChannels)
            return rai;
        else if (dims.length == 5 && dims[2] == nChannels && dims[4] != 1)
            return Views.hyperSlice(rai, 3, 0);
        else if (dims.length == 5 && dims[2] == nChannels && dims[4] == 1)
            return Views.hyperSlice(Views.permute(rai, 3, 4), 3, 0);
        else if (dims.length == 4 && dims[2] != nChannels && nChannels == 1) {
            rai = Views.hyperSlice(rai, 2, 0);
            rai = Views.addDimension(rai, 0, 0);
            return Views.permute(rai, 2, 3);
        }
        else if (dims.length == 5 && dims[2] != nChannels)
            throw new IllegalArgumentException("Expected grayscale (1 channel) image and got instead RGB image (3 channels).");
        else
            throw new IllegalArgumentException("Unsupported dimensions for Cellpose model");
    }

    private void installCellpose(boolean wwInstalled, boolean envInstalled) throws InterruptedException, RuntimeException, BuildException {
        if (wwInstalled && envInstalled)
            return;
        if (!wwInstalled)
            installModelWeights();
        if (!envInstalled)
            installEnv();
    }

    private boolean weightsInstalled() {
        String selectedModel = (String) this.selectModelFolder.getValue();
        if (!selectedModel.equals("cyto3") && !selectedModel.equals("cyto2")
                && !selectedModel.equals("cyto") && !selectedModel.equals("nuclei"))
            return true;
        try {
            String path = Cellpose.findPretrainedModelInstalled(selectedModel, new File("models").getAbsolutePath());
            if (path == null)
                return false;
        }
        catch (Exception e) {
            return false;
        }
        return true;
    }

    private void installModelWeights() {
        if (LOGGER.isLoggable(CustomLevel.INFO))
            LOGGER.log(CustomLevel.INFO, "Downloading model weights...");
        try {
            Consumer<Double> cons = (dd) -> {
                dd = Math.round(dd * 1000) / 10.0;
                if (LOGGER.isLoggable(CustomLevel.INFO))
                    LOGGER.log(CustomLevel.INFO, "Downloading " + selectModelFolder.getValue() + ": " + dd + "%");
            };
            Cellpose.donwloadPretrained(this.selectModelFolder.getValue(), new File("models").getAbsolutePath(), cons);
        }
        catch (IOException | InterruptedException | ExecutionException e) {
            LOGGER.log(CustomLevel.ERROR, "Error downloading model weights.", e);
        }
    }

    private void installEnv() throws InterruptedException, BuildException {
        PixiEnvironmentManager.installRequirements(Cellpose.resolvePytorchEnv(), (str) -> {
            if (LOGGER.isLoggable(CustomLevel.DEBUG))
                LOGGER.log(CustomLevel.DEBUG, str);
        });
    }
}
