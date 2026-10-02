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
import ij.measure.ResultsTable;

import java.util.HashMap;

/**
 * Class that manages the shape of nd4j arrays
 *
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class ImgLib2hapeUtils {

    /**
     * Creates a tensor shape using the size of the provided sequence and the dimension order of the tensors.
     *
     * @param sequence       Sequence used to create shape sizes.
     * @param tensorDimOrder Array of size 2 to 5 with the dimension position on the tensor of the sequence dimensions (X=0, Y=1, C=2, Z=3, T=4).
     *                       E.g. tensor order: T, X, Y, C, then tensorDimOrder = [4, 0, 1, 2], in this case only images at z=0 will be used.
     * @return Shape with the image dimensions in the desired order.
     */
    public static long[] fromSequence(Sequence sequence, int[] tensorDimOrder) {
        long[] dimensionSizes = new long[tensorDimOrder.length];
        for (int i = 0; i < dimensionSizes.length; i++) {
            int dim = tensorDimOrder[i];
            if (dim == 0) {
                dimensionSizes[i] = sequence.getSizeX();
            }
            else if (dim == 1) {
                dimensionSizes[i] = sequence.getSizeY();
            }
            else if (dim == 2) {
                dimensionSizes[i] = sequence.getSizeC();
            }
            else if (dim == 3) {
                dimensionSizes[i] = sequence.getSizeZ();
            }
            else if (dim == 4) {
                dimensionSizes[i] = sequence.getSizeT();
            }
        }
        return dimensionSizes;
    }

    /**
     * Creates a tensor shape from an int array
     *
     * @param shapeArr int array with the size of each dimension
     * @return Shape with the image dimensions in the desired order.
     */
    public static long[] fromArray(int[] shapeArr) {
        long[] dimensionSizes = new long[shapeArr.length];
        for (int i = 0; i < dimensionSizes.length; i++) {
            dimensionSizes[i] = (long) shapeArr[i];
        }
        return dimensionSizes;
    }

    /**
     * Creates a tensor shape using the size of the provided Table and the dimension order of the tensors.
     *
     * @param table          ResultsTable used to create shape sizes.
     * @param tensorDimOrder Array of size 2 to 5 with the dimension position on the tensor of the sequence dimensions (X=0, Y=1, C=2, Z=3, T=4).
     *                       E.g. tensor order: T, X, Y, C, then tensorDimOrder = [4, 0, 1, 2], in this case only images at z=0 will be used.
     * @return Shape with the ResultsTable dimensions in the desired order.
     */
    public static long[] fromResultsTable(ResultsTable table, int[] tensorDimOrder) {
        // Map the dimensions integer (ie x->0, y->1, c->2, z->3, t->4)
        HashMap<Long, Long> dimsMap = new HashMap<Long, Long>();
        dimsMap.put((long) 2, (long) table.getLastColumn() + 1);
        dimsMap.put((long) 3, (long) table.getColumnAsDoubles(0).length);
        // Batch size is always one in tables
        dimsMap.put((long) 4, (long) 1);
        long[] dimensionSizes = new long[tensorDimOrder.length];
        for (int i = 0; i < dimensionSizes.length; i++) {
            dimensionSizes[i] = dimsMap.get((long) tensorDimOrder[i]);
        }
        return dimensionSizes;
    }

}
