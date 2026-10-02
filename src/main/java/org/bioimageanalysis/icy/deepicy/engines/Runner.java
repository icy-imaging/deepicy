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

package org.bioimageanalysis.icy.deepicy.engines;

import fr.icy.Icy;
import fr.icy.io.Loader;
import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.TensorSpec;
import io.bioimage.modelrunner.exceptions.LoadEngineException;
import io.bioimage.modelrunner.gui.adapter.RunnerAdapter;
import io.bioimage.modelrunner.numpy.DecodeNumpy;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;

public class Runner extends RunnerAdapter {

    List<String> inputNames;

    private Runner(ModelDescriptor descriptor) throws IOException, LoadEngineException {
        super(descriptor, Runner.class.getClassLoader());
    }

    private Runner(ModelDescriptor descriptor, String enginesPath)
            throws IOException, LoadEngineException {
        super(descriptor, enginesPath, Runner.class.getClassLoader());
    }

    public static Runner create(ModelDescriptor descriptor) throws IOException, LoadEngineException {
        return new Runner(descriptor);
    }

    public static Runner create(ModelDescriptor descriptor, String enginesPath) throws IOException, LoadEngineException {
        return new Runner(descriptor, enginesPath);
    }

    @Override
    protected <T extends RealType<T> & NativeType<T>>
    LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> displayTestInputs(LinkedHashMap<TensorSpec, String> testInputs) {
        LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>> inputRais = new LinkedHashMap<TensorSpec, RandomAccessibleInterval<T>>();
        for (Entry<TensorSpec, String> input : testInputs.entrySet()) {
            RandomAccessibleInterval<T> rai;
            if (input.getValue().endsWith(".npy")) {
                try {
                    rai = DecodeNumpy.loadNpy(input.getValue());
                    Sequence image = SequenceRaiManager.convert(rai, input.getKey().getAxesOrder());
                    String imTitle = new File(input.getValue()).getName();
                    image.setName(imTitle.substring(0, imTitle.length() - ".npy".length()));
                    SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(image));
                }
                catch (IOException e) {
                    throw new RuntimeException("Unexpected error reading .npy file.");
                }
            }
            else {
                Sequence imp = Loader.loadSequence(input.getValue(), 0, true);
                rai = SequenceRaiManager.convert(imp, input.getKey().getAxesOrder());
                SwingUtilities.invokeLater(() -> Icy.getMainInterface().addSequence(imp));
            }
            inputRais.put(input.getKey(), rai);
        }
        return inputRais;
    }

    @Override
    protected LinkedHashMap<TensorSpec, String> getTestInputs() {
        LinkedHashMap<TensorSpec, String> testInputs = new LinkedHashMap<TensorSpec, String>();
        for (TensorSpec tt : this.descriptor.getInputTensors()) {
            String sampleFile = tt.getTestTensorName();
            if (sampleFile == null || model == null)
                sampleFile = tt.getSampleTensorName();
            if (sampleFile == null)
                throw new RuntimeException("Sample/Test files for input tensor '" + tt.getName() + "' are missing, please download them.");
            File ff = new File(sampleFile);
            if (!ff.isFile())
                ff = new File(descriptor.getModelPath() + File.separator + sampleFile);
            if (!ff.isFile())
                throw new RuntimeException("Sample/Test files for input tensor '" + tt.getName() + "' are missing, please download them.");
            testInputs.put(tt, ff.getAbsolutePath());
        }
        return testInputs;
    }
}
