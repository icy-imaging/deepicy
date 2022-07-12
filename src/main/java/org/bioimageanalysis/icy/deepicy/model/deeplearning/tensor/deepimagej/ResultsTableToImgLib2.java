package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.deepimagej;

import java.util.HashMap;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.ImgLib2hapeUtils;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;

import icy.sequence.Sequence;
import ij.measure.ResultsTable;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.Img;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.real.FloatType;

/**
 * Class that converts Sequences into NDArrays {@link RandomAccessibleInterval} which are the backend for Icy Tensors
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class ResultsTableToImgLib2 {

    /**
     * Not used (Utility class).
     */
    private ResultsTableToImgLib2()
    {
    }

    /**
     * Creates a {@link RandomAccessibleInterval} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The tensor dimension order as a String. e.g. bcyx
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the sequence type is not supported.
     */
    public static <T extends Type<T>> RandomAccessibleInterval<T> build(ResultsTable table, String tensorDimOrder) {
    	int[] tensorDimOrderArr = Tensor.convertToTensorDimOrder(tensorDimOrder);
    	return build(table, tensorDimOrderArr);
    }

    /**
     * Creates a {@link RandomAccessibleInterval} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the sequence type is not supported.
     */
    private static <T extends Type<T>> RandomAccessibleInterval<T> build(ResultsTable table, int[] tensorDimOrder)
    {
        return buildFloat(table, tensorDimOrder);
    }

    /**
     * Creates a float-typed {@link RandomAccessibleInterval} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param table
     *        The ResultsTable to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static <T extends Type<T>> RandomAccessibleInterval<T> buildFloat(ResultsTable table, int[] tensorDimOrder)
    {
        // TODO allow different batch sizes
        int[] tensorDims = getTensorCompleteTensorDimensions(table, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		float[] matImage = new float[tensorDims[0] * tensorDims[1] * tensorDims[2]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[3];
		int pos = 0;
		for (int batch = 0; batch < tensorDims[orderCorrespondence[0]]; batch ++) {
			auxCounter[orderCorrespondence[0]] = batch;
			for (int row = 0; row < tensorDims[orderCorrespondence[1]]; row ++) {
				auxCounter[orderCorrespondence[1]] = row;
				for (int col = 0; col < tensorDims[orderCorrespondence[2]]; col ++) {	
					auxCounter[orderCorrespondence[2]] = col;
					pos = ImgLib2ToResultsTable.getFlatPosOfNDArray(auxCounter, tensorDims);
					matImage[pos] = (float) table.getValueAsDouble(col, row);
				}
			}
		}
		Img<FloatType> tensor = ArrayImgs.floats(matImage, 
				ImgLib2hapeUtils.fromResultsTable(table, tensorDimOrder));
		return (RandomAccessibleInterval<T>) tensor;
    }

	/**
	 * Create an array where each position corresponds to the size 
	 * of the tensor that will be created. The array has all the possible
	 * dimensions of a sequence. For example for a sequence with X->255,
	 * Y->256, C->3, Z->1, B->1, and axes order "BYXC" (which will be represented
	 * by the variable 'arrayDimOrder' as [4, 1, 0, 2]), the resulting array
	 * would be [1, 256, 256, 3, 1]
	 * @param sequence: image from which the tensor will be created
	 * @param arrayDimOrder: axes order of the tensor
	 * @return array with the size of each tensor in the corresponding dimension
	 */
    private static int[] getTensorCompleteTensorDimensions(ResultsTable table, int[] arrayDimOrder)
    {
    	// Map the dimensions integer (ie x->0, y->1, c->2, z->3, t->4)
		HashMap<Integer, Integer> dimsMap = new HashMap<Integer, Integer>();
		dimsMap.put(2, table.getLastColumn() + 1);
		dimsMap.put(3, table.getColumnAsDoubles(0).length);
		// Batch size is always one in tables
		dimsMap.put(4, 1);
		int[] tensorDims = new int[] {1, 1, 1};
		for (int i = 0; i < arrayDimOrder.length; i ++)
			tensorDims[i] = dimsMap.get(arrayDimOrder[i]);
    	return tensorDims;
    }

    /**
     * Computes the sequence dimension order with respect to the tensor dimensions.
     * 
     * @param tensorDimOrder
     *        The Tensor dimension order.
     * @return The sequence dimension order.
     */
    private static int[] getSequenceDimOrder(int[] tensorDimOrder)
    {
    	tensorDimOrder = ImgLib2ToResultsTable.completeTableDimensions(tensorDimOrder);
        return ImgLib2ToResultsTable.getTableDimOrder(tensorDimOrder);
    }
}
