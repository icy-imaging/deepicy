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
import io.bioimage.modelrunner.gui.custom.StarDistPluginUI;
import io.bioimage.modelrunner.model.python.envs.PixiEnvironmentManager;
import io.bioimage.modelrunner.model.special.stardist.StarDist;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.view.Views;
import org.apposed.appose.BuildException;
import org.bioimageanalysis.icy.deepicy.gui.consumers.StardistAdapter;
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
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 *
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 *
 * @author Carlos Garcia Lopez de Haro
 */
@IcyPluginName("DeepIcy Stardist")
@IcyPluginCategory("DeepIcy")
@IcyPluginTags({"Deep", "DL", "DeepLearning", "Stardist"})
public class DeepIcyStardist extends PluginActionable implements Block {
    private static final Logger LOGGER = Logger.getLogger(DeepIcyStardist.class.getName());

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
    private EzVarFloat threshold;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private VarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;

    private static final String ONE_CHANNEL = "2D_versatile_fluo (1 channel)";

    private static final String THREE_CHANNEL = "2D_versatile_he (3 channel)";

    private static final String CUSTOM_STR = "your custom model (write the path to it)";

    @Override
    public void run() {
        if (this.isProtocolBlock)
            try {
                this.runStardist();
            }
            catch (Exception e) {
                LOGGER.log(CustomLevel.ERROR, "Error running Stardist.", e);
            }
        else
            display();
    }

    private void display() {
        File modelsDir = new File("models");
        if (!modelsDir.isDirectory() && !modelsDir.mkdir())
            throw new RuntimeException("Unable to create 'models' folder inside Icy directory. Please create it yourself.");
        StardistAdapter adapter = new StardistAdapter();
        SwingUtilities.invokeLater(() -> {
            StarDistPluginUI gui = new StarDistPluginUI(adapter, new IcyGui());
            IcyFrame frame = new IcyFrame("deepIcy StarDist");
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
            // TODO remove gui.setCancelCallback(() -> frame.dispose());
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
        PluginLauncher.start(ExtensionLoader.getPlugin(DeepIcyStardist.class.getName()));
    }

    @Override
    public void declareInput(VarList inputMap) {
        selectImage = new VarSequence("Input image", null);
        String[] modelFolderArr = new String[]{ONE_CHANNEL, THREE_CHANNEL, CUSTOM_STR};
        selectModelFolder = new EzVarText("StarDist model", modelFolderArr, 0, true);
        threshold = new EzVarFloat("Detection Threshold", 0.5f, 0, 1, 0.01f);
        isProtocolBlock = true;
        inputMap.add("inputImage", selectImage);
        inputMap.add("stardistModel", selectModelFolder.getVariable());
        inputMap.add("minPercentile", threshold.getVariable());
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
    void runStardist() throws Exception {
        installStarDist();
        if (selectImage.getValue() == null) {
            throw new IOException("No image open");
        }
        RandomAccessibleInterval<T> rai = SequenceRaiManager.convert(selectImage.getValue(), "xyczb");

        try (StarDist model = StarDist.fromFile(getInstallFolder(), null)) {
            RandomAccessibleInterval<T> out = runStarDistOnFramesStack(model, rai);
            Sequence im = SequenceRaiManager.convert(out, "xycb");
            this.outputImage.setValue(im);
        }
    }

    private static <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>>
    RandomAccessibleInterval<T> runStarDistOnFramesStack(StarDist model, RandomAccessibleInterval<R> rai) throws RunModelException {
        rai = addDimsToInput(rai, model.getNChannels());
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
        return Views.stack(batchedOuts.get(0).stream().map(tt -> tt.getData()).collect(Collectors.toList()));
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

    private void installStarDist() throws InterruptedException, RuntimeException, BuildException {
        if (!StarDist.isInstalled()) {
            PixiEnvironmentManager.installRequirements(StarDist.resolvePytorchEnv(), (str) -> {
                if (LOGGER.isLoggable(CustomLevel.DEBUG))
                    LOGGER.log(CustomLevel.DEBUG, str);
            });
        }
    }
}
