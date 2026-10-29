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

import java.io.File;
import java.io.IOException;

import javax.swing.SwingUtilities;

import fr.icy.extension.plugin.annotation_.IcyPluginCategory;
import fr.icy.extension.plugin.annotation_.IcyPluginName;
import fr.icy.extension.plugin.annotation_.IcyPluginTags;
import org.bioimageanalysis.icy.deepicy.gui.consumers.DenoisingAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.extension.plugin.PluginLauncher;
import fr.icy.extension.plugin.abstract_.PluginActionable;
import fr.icy.gui.frame.IcyFrame;
import fr.icy.gui.frame.IcyFrameEvent;
import fr.icy.gui.frame.IcyFrameListener;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.gui.custom.DenoisingPluginUI;
import io.bioimage.modelrunner.gui.custom.denoise.DenoisingEffort;
import io.bioimage.modelrunner.gui.custom.denoise.DenoisingImages;
import io.bioimage.modelrunner.gui.custom.denoise.DenoisingInstaller;
import io.bioimage.modelrunner.gui.custom.denoise.DenoisingMethod;
import io.bioimage.modelrunner.gui.custom.denoise.DenoisingNoiseStructure;
import io.bioimage.modelrunner.gui.custom.denoise.DenoisingService;
import io.bioimage.modelrunner.model.special.denoise.DenoisingConfig;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.real.FloatType;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarFloat;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.VarSequence;

/** Launches JDLL denoising in Icy and exposes it as a Protocol block. */
@IcyPluginName("DeepIcy Denoising")
@IcyPluginCategory("DeepIcy")
@IcyPluginTags({"Deep", "DL", "DeepLearning", "Denoising"})
public class DeepIcyDenoising extends PluginActionable implements Block {

    private boolean protocolBlock;
    private VarSequence inputImage;
    private VarSequence outputImage;
    private EzVarText method;
    private EzVarText effort;
    private EzVarText noiseStructure;
    private EzVarText device;
    private EzVarFloat strength;

    @Override
    public void run() {
        if (!protocolBlock) {
            display();
            return;
        }
        try {
            runProtocol();
        } catch (Exception e) {
            throw new RuntimeException("Denoising failed", e);
        }
    }

    private void display() {
        File models = new File("models");
        if (!models.isDirectory() && !models.mkdir()) {
            throw new RuntimeException(
                    "Unable to create 'models' folder inside Icy directory. Please create it yourself.");
        }
        DenoisingAdapter adapter = new DenoisingAdapter();
        SwingUtilities.invokeLater(() -> {
            DenoisingPluginUI gui = new DenoisingPluginUI(adapter, new IcyGui());
            IcyFrame frame = new IcyFrame("deepIcy Denoising");
            frame.addFrameListener(closeListener(gui));
            frame.add(gui);
            frame.pack();
            frame.setVisible(true);
            frame.setResizable(true);
            frame.setSize(900, 720);
            addIcyFrame(frame);
        });
    }

    private static IcyFrameListener closeListener(DenoisingPluginUI gui) {
        return new IcyFrameListener() {
            @Override public void icyFrameClosed(IcyFrameEvent event) { gui.close(); }
            @Override public void icyFrameOpened(IcyFrameEvent event) {}
            @Override public void icyFrameClosing(IcyFrameEvent event) {}
            @Override public void icyFrameIconified(IcyFrameEvent event) {}
            @Override public void icyFrameDeiconified(IcyFrameEvent event) {}
            @Override public void icyFrameActivated(IcyFrameEvent event) {}
            @Override public void icyFrameDeactivated(IcyFrameEvent event) {}
            @Override public void icyFrameInternalized(IcyFrameEvent event) {}
            @Override public void icyFrameExternalized(IcyFrameEvent event) {}
        };
    }

    public static void main(String[] args) throws IOException {
        Icy.main(args);
        PluginLauncher.start(ExtensionLoader.getPlugin(DeepIcyDenoising.class.getName()));
    }

    @Override
    public void declareInput(VarList inputMap) {
        inputImage = new VarSequence("Input image", null);
        method = new EzVarText("Denoising method", labels(DenoisingMethod.values()),
                DenoisingMethod.FAST.ordinal(), false);
        effort = new EzVarText("Effort", labels(DenoisingEffort.values()),
                DenoisingEffort.BALANCED.ordinal(), false);
        noiseStructure = new EzVarText("Noise structure", labels(DenoisingNoiseStructure.values()),
                DenoisingNoiseStructure.AUTO.ordinal(), false);
        strength = new EzVarFloat("Strength", 1.0f, 0.0f, 1.0f, 0.05f);
        device = new EzVarText("Device", new String[] {"CPU", "CUDA", "MPS"}, 0, false);
        protocolBlock = true;
        inputMap.add("inputImage", inputImage);
        inputMap.add("method", method.getVariable());
        inputMap.add("effort", effort.getVariable());
        inputMap.add("noiseStructure", noiseStructure.getVariable());
        inputMap.add("strength", strength.getVariable());
        inputMap.add("device", device.getVariable());
    }

    @Override
    public void declareOutput(VarList outputMap) {
        outputImage = new VarSequence("Denoised image", null);
        outputMap.add("outputImage", outputImage);
    }

    private <T extends RealType<T> & NativeType<T>> void runProtocol() throws Exception {
        Sequence source = inputImage.getValue();
        if (source == null) throw new IOException("No input image was provided.");

        RandomAccessibleInterval<T> input = SequenceRaiManager.convert(source, "xyczt");
        String axes = DenoisingImages.axesFor(input.numDimensions());
        DenoisingConfig config = DenoisingConfig.builder()
                .method(selected(DenoisingMethod.values(), method.getValue()).getId())
                .effort(selected(DenoisingEffort.values(), effort.getValue()).getId())
                .noiseStructure(selected(DenoisingNoiseStructure.values(), noiseStructure.getValue()).getId())
                .device(device.getValue().toLowerCase())
                .axes(axes)
                .build();

        DenoisingService service = new DenoisingService(new DenoisingInstaller());
        try {
            RandomAccessibleInterval<FloatType> denoised = service.run(
                    config, input, false, null, null);
            RandomAccessibleInterval<T> blended = DenoisingImages.blend(
                    input, denoised, strength.getValue());
            Sequence result = SequenceRaiManager.convert(blended, axes);
            result.setName(source.getName() + "_denoised");
            outputImage.setValue(result);
        } finally {
            service.close();
        }
    }

    private static String[] labels(Object[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) labels[i] = values[i].toString();
        return labels;
    }

    private static <E extends Enum<E>> E selected(E[] values, String label) {
        for (E value : values) {
            if (value.toString().equals(label)) return value;
        }
        throw new IllegalArgumentException("Unsupported option: " + label);
    }
}
