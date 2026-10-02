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

package org.bioimageanalysis.icy.deepicy.tensor;

import fr.icy.model.sequence.Sequence;
import io.bioimage.modelrunner.tensor.Utils;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.Img;
import net.imglib2.img.array.ArrayImgFactory;
import net.imglib2.loops.LoopBuilder;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.util.Cast;
import net.imglib2.view.Views;
import plugins.tinevez.imglib2icy.ImgLib2IcyFunctions;

public class SequenceRaiManager {

    private static final String ICY_AXES_ORDER = "xyczb";

    public static <T extends RealType<T> & NativeType<T>>
    Sequence convert(RandomAccessibleInterval<T> rai, String axesOrder) {
        axesOrder = axesOrder.toLowerCase().replaceAll("t", "b");
        rai = convertToAxesOrder(rai, axesOrder, ICY_AXES_ORDER);
        return ImgLib2IcyFunctions.wrap(intervalToImg(rai));
    }

    public static <T extends RealType<T> & NativeType<T>>
    RandomAccessibleInterval<T> convertToAxesOrder(RandomAccessibleInterval<T> rai, String axesOrder, String targetAxesOrder) {
        int ogLength = axesOrder.length();
        for (int i = ogLength - 1; i >= 0; i--) {
            if (targetAxesOrder.indexOf(axesOrder.split("")[i]) != -1)
                continue;
            axesOrder = axesOrder.substring(0, i) + axesOrder.substring(i + 1, axesOrder.length());
            rai = Views.hyperSlice(rai, i, 0);
        }
        String newImAxesOrder = addExtraDims(axesOrder, targetAxesOrder);
        for (int i = 0; i < (newImAxesOrder.length() - axesOrder.length()); i++)
            rai = Views.addDimension(rai, 0, 0);
        rai = transposeToAxesOrder(rai, newImAxesOrder, ICY_AXES_ORDER);
        return rai;
    }

    public static <T extends RealType<T> & NativeType<T>>
    RandomAccessibleInterval<T> convert(Sequence imp, String axesOrder) {
        axesOrder = axesOrder.toLowerCase().replace("t", "b");
        RandomAccessibleInterval<T> rai = Views.dropSingletonDimensions(Cast.unchecked(ImgLib2IcyFunctions.wrap(imp)));
        String impAxesOrder = "";
        String[] ijAxesOrder = ICY_AXES_ORDER.split("");
        int[] dims = new int[5];
        dims[1] = imp.getHeight();
        dims[0] = imp.getWidth();
        dims[2] = (int) imp.getDimension5D().getSizeC();
        dims[3] = (int) imp.getDimension5D().getSizeZ();
        dims[4] = (int) imp.getDimension5D().getSizeT();
        for (int i = 0; i < dims.length; i++) {
            if (dims[i] != 1)
                impAxesOrder += ijAxesOrder[i];
        }
        String newImAxesOrder = addExtraDims(impAxesOrder, axesOrder);
        for (int i = 0; i < newImAxesOrder.length() - impAxesOrder.length(); i++)
            rai = Views.addDimension(rai, 0, 0);
        rai = transposeToAxesOrder(rai, newImAxesOrder, axesOrder);
        return rai;
    }

    public static <T extends RealType<T> & NativeType<T>>
    RandomAccessibleInterval<T> permute(RandomAccessibleInterval<T> rai, String ogAxesOrder, String targetAxesOrder) {
        String newImAxesOrder = addExtraDims(ogAxesOrder, targetAxesOrder);
        for (int i = 0; i < newImAxesOrder.length() - ogAxesOrder.length(); i++)
            rai = Views.addDimension(rai, 0, 0);

        return transposeToAxesOrder(rai, newImAxesOrder, targetAxesOrder);
    }

    private static <T extends RealType<T> & NativeType<T>>
    String addExtraDims(String ogAxes, String targetAxes) {
        ogAxes = ogAxes.toLowerCase().replace("t", "b");
        targetAxes = targetAxes.toLowerCase().replace("t", "b");
        for (String ax : targetAxes.split("")) {
            if (ogAxes.contains(ax))
                continue;
            ogAxes += ax;
        }
        return ogAxes;
    }

    private static <T extends RealType<T> & NativeType<T>>
    RandomAccessibleInterval<T> transposeToAxesOrder(RandomAccessibleInterval<T> rai, String ogAxes, String targetAxes) {
        int[] transformation = new int[ogAxes.length()];
        int c = 0;
        for (String ss : targetAxes.split("")) {
            transformation[c++] = ogAxes.indexOf(ss);
        }
        return Utils.rearangeAxes(rai, transformation);
    }

    public static <T extends RealType<T> & NativeType<T>> Img<T> intervalToImg(final RandomAccessibleInterval<T> interval) {
        // create an Img of the same dimensions & pixel type:
        Img<T> img = new ArrayImgFactory<T>(interval.getType()).create(interval);
        // copy every pixel from the view into the new Img:
        LoopBuilder.setImages(interval, img)
                .forEachPixel((in, out) -> out.set(in));
        return img;
    }
}
