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

package org.bioimageanalysis.icy.deepicy.utils;

import fr.icy.Icy;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.exceptions.LoadEngineException;
import io.bioimage.modelrunner.gui.adapter.GuiAdapter;
import io.bioimage.modelrunner.gui.adapter.RunnerAdapter;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.view.Views;
import org.bioimageanalysis.icy.deepicy.engines.Runner;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import plugins.tinevez.imglib2icy.ImgLib2IcyFunctions;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class IcyGui implements GuiAdapter {

    @Override
    public String getSoftwareName() {
        return "deepIcy";
    }

    @Override
    public String getSoftwareDescription() {
        return "The Icy Plugin for AI";
    }

    @Override
    public Color getTitleColor() {
        return Color.white;
    }

    @Override
    public Color getSubtitleColor() {
        return Color.white;
    }

    @Override
    public Color getHeaderColor() {
        return Color.gray;
    }

    @Override
    public String getIconPath() {
        return "deepicy_imgs/icy_logo.png";
    }

    @Override
    public String getModelsDir() {
        return new File("models").getAbsolutePath();
    }

    @Override
    public String getEnginesDir() {
        return new File("engines").getAbsolutePath();
    }

    @Override
    public RunnerAdapter createRunner(ModelDescriptor descriptor) throws IOException, LoadEngineException {
        return Runner.create(descriptor);
    }

    @Override
    public RunnerAdapter createRunner(ModelDescriptor descriptor, String enginesPath) throws IOException, LoadEngineException {
        return Runner.create(descriptor, enginesPath);
    }

    @Override
    public List<String> getInputImageNames() {
        List<String> names = new ArrayList<String>();
        names.add(Icy.getMainInterface().getActiveSequence().getName());
        return names;
    }

    @Override
    public <T extends RealType<T> & NativeType<T>> void displayRai(RandomAccessibleInterval<T> rai, String axesOrder, String imTitle) {
        Sequence im = SequenceRaiManager.convert(rai, axesOrder);
        im.setName(imTitle);
        SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(im));

    }

    @Override
    public <T extends RealType<T> & NativeType<T>> List<Tensor<T>> getInputTensors(ModelDescriptor descriptor) {
        Sequence imp = Icy.getMainInterface().getActiveSequence();
        List<Tensor<T>> list = Arrays.asList(buildTensor(imp, descriptor.getInputTensors().get(0)));
        return list;
    }

    @Override
    public <T extends RealType<T> & NativeType<T>> List<Tensor<T>>
    convertToInputTensors(Map<String, Object> inputs, ModelDescriptor descriptor) {
        List<Tensor<T>> inputTensors = new ArrayList<Tensor<T>>();
        for (TensorSpec tt : descriptor.getInputTensors()) {
            Object im = inputs.get(tt.getName());
            if (im == null)
                throw new IllegalArgumentException("Missing input tensor: " + tt.getName());
            else if (!(im instanceof Sequence))
                throw new IllegalArgumentException("Input object should be a Sequence: " + tt.getName());
            Sequence imp = (Sequence) im;
            inputTensors.add(buildTensor(imp, tt));
        }
        return inputTensors;
    }

    private static <T extends RealType<T> & NativeType<T>> Tensor<T> buildTensor(Sequence imp, TensorSpec tensorSpec) {
        RandomAccessibleInterval<T> rai = Views.dropSingletonDimensions((RandomAccessibleInterval<T>) ImgLib2IcyFunctions.wrap(imp));
        String axesOrder = "xy";
        if (imp.getDimension5D().getSizeC() != 1)
            axesOrder += "c";
        if (imp.getDimension5D().sizeZ != 1)
            axesOrder += "z";
        if (imp.getDimension5D().sizeT != 1)
            axesOrder += "b";
        RandomAccessibleInterval<T> nRai = SequenceRaiManager.permute(rai, axesOrder, tensorSpec.getAxesOrder());
        return Tensor.build(tensorSpec.getName(), tensorSpec.getAxesOrder(), nRai);
    }

    @Override
    public void notifyModelUsed(String modelAbsPath) {
        // Not useful here
    }

}
