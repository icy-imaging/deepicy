package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deeplearning.tensor.RaiArrayUtils;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;

import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.integer.ByteType;
import net.imglib2.type.numeric.integer.IntType;
import net.imglib2.type.numeric.integer.UnsignedByteType;
import net.imglib2.type.numeric.real.DoubleType;
import net.imglib2.type.numeric.real.FloatType;
import net.imglib2.util.Util;
import plugins.adufour.workbooks.IcySpreadSheet;
import plugins.adufour.workbooks.Workbooks;

/**
 * Class that converts Icy Tensors {@link Tensor} into Icy Workbook
 * @author Carlos Javier Garcia Lopez de Haro
 *
 */
public class ImgLib2ToWorkBook {
    /**
     * Utility class.
     */
    private ImgLib2ToWorkBook()
    {
    }

    /**
     * Build an Icy Workbook using the information from a {@link Tensor}
     * @param tensor
     * 	NDArray containing the data to be transferred to the sequence
     * @return an Icy Workbook with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static Workbook build(Tensor tensor) throws IllegalArgumentException
    {
    	assertList(tensor);
		return build(tensor.getData(), tensor.getAxesOrder());
    }

    /**
     * Build an Icy Workbook using the information from an {@link RandomAccessibleInterval} arranged with some
     * particular axes order specified with axesOrder
     * 
     * @param data
     * 	INDArray containing the data to be transferred to the sequence
     * @param axesOrder
     * 	order of the axes in the tensor in String form
     * @return an Icy Workbook with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static <T extends Type<T>> Workbook build(RandomAccessibleInterval<T> data, String axesOrder) throws IllegalArgumentException
    {
    	assertList(data);
    	return build(data, Tensor.convertToTensorDimOrder(axesOrder));
    }

    /**
     * Build an Icy Workbook using the information from an {@link INDArray} arranged with some
     * particular axes order specified with axesOrder
     * 
     * @param data
     * 	INDArray containing the data to be transferred to the sequence
     * @param axesOrder
     * 	order of the axes in the tensor in int array form
     * @return an Icy Workbook with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static <T extends Type<T>> Workbook build(RandomAccessibleInterval<T> data, int[] axesOrder) throws IllegalArgumentException
    {
    	 T dtype = Util.getTypeFromInterval(data);
		// TODO adapt to several batch sizes
    	long[] dataShape = data.dimensionsAsLongArray();
		// Check if the axes order is valid
		checkTensorDimOrder(dataShape, axesOrder);
		// Add missing dimensions to the tensor axes order. The missing dimensions
		// are added at the end
		int[] completeDimOrder = completeImageDimensions(axesOrder);
		// Get the order of the tensor with respect to the axes of an ideal list (brc)
        int[] seqDimOrder = getSequenceDimOrder(completeDimOrder);
        // GEt the size of the tensor for every dimension existing in an Icy sequence
        int[] seqSize = getListSize(seqDimOrder, completeTableSize(dataShape));
        // Create an Icy sequence of the same type of the tensor
        // TODO fix these datatypes
        if (dtype instanceof IntType || dtype instanceof ByteType
        		|| dtype instanceof UnsignedByteType)
        {
            return buildFromTensorInt(seqSize, seqDimOrder, data);
        }
        else if (dtype instanceof FloatType)
        {
            return buildFromTensorFloat(seqSize, seqDimOrder, data);
        }
        else if (dtype instanceof DoubleType)
        {
            return buildFromTensorDouble(seqSize, seqDimOrder, data);
        } else {
            throw new IllegalArgumentException("Unsupported tensor type: " + dtype);
        }
    }

	/**
     * This method copies the information from a tensor (NDArray) to an int Icy Workbook. 
     * NOTE: For the moment only works for batch size = 1
	 * @param listSize
	 * 	size of the tensor for every dimension existing in
	 * a list
	 * @param listDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	list order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (Icy Workbook) with all the data
	 */
	private static <T extends Type<T>> Workbook buildFromTensorInt(int[] listSize, int[] listDimOrder, RandomAccessibleInterval<T> rai) {
		int[] flatImageArray = RaiArrayUtils.intArray( (RandomAccessibleInterval<IntType>) rai);
		IntBuffer intBuffer = IntBuffer.wrap(flatImageArray);
        // Create result List
		Workbook wb = Workbooks.createEmptyWorkbook();
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        int[] auxCounter = new int[3];
		for (int i0 = 0; i0 < listSize[0]; i0 ++) {
			auxCounter[listDimOrder[0]] = i0;
			IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + i0);
			for (int i1 = 0; i1 < listSize[1]; i1 ++) {
				auxCounter[listDimOrder[1]] = i1;
				int[] row = new int[listSize[2]];
				for (int i2 = 0; i2 < listSize[2]; i2 ++) {
					auxCounter[listDimOrder[2]] = i2;
					int pos = getFlatPosOfNDArray(auxCounter, tensorShape);
					row[i2] = (int) intBuffer.get(pos);
				}
		        sheet.setRow(i1, row);
			}
		}
		return wb;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a float Icy Workbook. 
     * NOTE: For the moment only works for batch size = 1
	 * @param listSize
	 * 	size of the tensor for every dimension existing in
	 * a list
	 * @param listDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	list order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (Icy Workbook) with all the data
	 */
	private static <T extends Type<T>> Workbook buildFromTensorFloat(int[] listSize, int[] listDimOrder, RandomAccessibleInterval<T> rai) {
		float[] flatImageArray = RaiArrayUtils.floatArray((RandomAccessibleInterval<FloatType>) rai);
		FloatBuffer floatBuffer = FloatBuffer.wrap(flatImageArray);
        // Create result List
		Workbook wb = Workbooks.createEmptyWorkbook();
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        int[] auxCounter = new int[3];
		for (int i0 = 0; i0 < listSize[0]; i0 ++) {
			auxCounter[listDimOrder[0]] = i0;
			IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + i0);
			for (int i1 = 0; i1 < listSize[1]; i1 ++) {
				auxCounter[listDimOrder[1]] = i1;
				float[] row = new float[listSize[2]];
				for (int i2 = 0; i2 < listSize[2]; i2 ++) {
					auxCounter[listDimOrder[2]] = i2;
					int pos = getFlatPosOfNDArray(auxCounter, tensorShape);
					row[i2] = (float) floatBuffer.get(pos);
				}
		        sheet.setRow(i1, row);
			}
		}
		return wb;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a float Icy Workbook. 
     * NOTE: For the moment only works for batch size = 1
	 * @param listSize
	 * 	size of the tensor for every dimension existing in
	 * a list
	 * @param listDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	list order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (Icy Workbook) with all the data
	 */
	private static <T extends Type<T>> Workbook buildFromTensorDouble(int[] listSize, int[] listDimOrder, RandomAccessibleInterval<T> rai) {
		double[] flatImageArray = RaiArrayUtils.doubleArray( (RandomAccessibleInterval<DoubleType>) rai);
		DoubleBuffer doubleBuffer = DoubleBuffer.wrap(flatImageArray);
        // Create result List
		Workbook wb = Workbooks.createEmptyWorkbook();
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        int[] auxCounter = new int[3];
		for (int i0 = 0; i0 < listSize[0]; i0 ++) {
			auxCounter[listDimOrder[0]] = i0;
			IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + i0);
			for (int i1 = 0; i1 < listSize[1]; i1 ++) {
				auxCounter[listDimOrder[1]] = i1;
				double[] row = new double[listSize[2]];
				for (int i2 = 0; i2 < listSize[2]; i2 ++) {
					auxCounter[listDimOrder[2]] = i2;
					int pos = getFlatPosOfNDArray(auxCounter, tensorShape);
					row[i2] = (double) doubleBuffer.get(pos);
				}
		        sheet.setRow(i1, row);
			}
		}
		return wb;
	}
	
    /**
     * Method to obtain the index of a position in a flat array obtained from an NDArray
     * @param pos
     * 	array containing positions per axes
     * @param size
     * 	the size of the NDArray per dimension
     * @return the position on a flat array obtained from an NDArray
     */
    public static int getFlatPosOfNDArray(int[] pos, int[] size){
    	int flatPos = 
    			(int) (pos[0] * (size[1] * size[2])
		+ pos[1] * (size[2])
		+ pos[2]);
    	return flatPos;
    }
	
	/**
	 * Check that the dimensions order provided is compatible with
	 * the output array given. If it is not, the method throws an exception,
	 * if it is, nothing happens
	 * @param dataShape
	 * 	shape of the data array
	 * @param tensorDimOrder
	 * 	dimensions (axes) order given
	 * @throws IllegalArgumentException if the dimensions do not have the same length
	 */
    private static void checkTensorDimOrder(long[] dataShape, int[] tensorDimOrder)
            throws IllegalArgumentException
    {
        if (tensorDimOrder.length != dataShape.length)
        {
            throw new IllegalArgumentException(
                    "Tensor dim order array length is different than number of dimensions in tensor ("
                            + tensorDimOrder.length + " != " + dataShape.length + ")");
        }
    }

    /**
     * Get the size of each of the dimensions expressed in an array that
     * follows the ImageJ axes order -> brc
     * @param seqDimOrder
     * 	order of the dimensions of the Icy List with respect to the tensor
     * @param shape
     * 	shape of the dimensions of the data
     * @return array containing the size for each dimension
     */
    private static int[] getListSize(int[] seqDimOrder, long[] shape)
    {
        int[] dims = new int[] {1, 1, 1};
        for (int i = 0; i < seqDimOrder.length; i ++) {
        	dims[seqDimOrder[i]] = (int) shape[i];
        }
        return dims;
    }
    
    /**
     * Get the complete table in the three dimensions allowed to tables
     * @param tableSize
     * 	the size of the table
     * @return the new size of the table expanding to complete dimensions
     */
    private static long[] completeTableSize(long[] tableSize) {
    	long[] completeTableSize = new long[] {1, 1, 1};
    	for (int i = 0; i < tableSize.length; i ++) {
    		completeTableSize[i] = tableSize[i];
    	}
    	return completeTableSize;
    }
    
    // TODO improve efficiency
    /**
     * Add to the tensor axes order array the dimensions missing,
     * the dimensions are always added at the end.
     * For example, for a tensor with axes [bc], its tensorDimOrder
     * would be transformed from  to [bcr].
     * The tensor axes representation for lists is:
     * r = 3, i = 3, b = 4, c = 2
     * @param tensorDimOrder; axes order of the tensor
     * @return new axes order with dimensions at the end
     */
    private static int[] completeImageDimensions(int[] tensorDimOrder) {
    	int nTotalImageDims = 3;
    	int nTensorDims = tensorDimOrder.length;
    	int missingDims = nTotalImageDims - nTensorDims;
    	int[] missingDimsArr = new int[missingDims];
    	int c = 0;
    	for (int ii : new int[] {2, 3, 4}) {
    		if (Arrays.stream(tensorDimOrder).noneMatch(i -> i == ii))
    			missingDimsArr[c ++] = ii;
    	}
    	int[] completeDims = new int[nTotalImageDims];
        System.arraycopy(tensorDimOrder, 0, completeDims, 0, tensorDimOrder.length);
        System.arraycopy(missingDimsArr, 0, completeDims, tensorDimOrder.length, missingDimsArr.length);
    	return completeDims;
    }

    /**
     * Get the tensor dimensions order with respect to ImageJ's dimensions order ([brc]).
     * @param tensorDimOrder
     * 	axes order of a tensor
     * @return
     * 	axes order of a tensor with respect to ImageJ's axes order
     */
    private static int[] getSequenceDimOrder(int[] tensorDimOrder)
    {
    	List<Integer> neededOrder = new ArrayList<Integer>();
    	neededOrder.add(4); neededOrder.add(3); neededOrder.add(2);
        int[] seqDimOrder = new int[] {-1, -1, -1};
        for (int i = 0; i < tensorDimOrder.length; i++)
        {
            seqDimOrder[i] = neededOrder.indexOf(tensorDimOrder[i]);
        }
        return seqDimOrder;
    }
    
    /**
     * Checks whether a {@link Tensor} can be represented as a {@link Workbook}
     * @param arr
     * 	the tensor to check
     */
    private static void assertList(Tensor arr) {
    	if (arr.isImage()) {
    		throw new IllegalArgumentException("In order to display a tensor as a List, it cannot be "
    				+ "defined as an image. To do so: tensor.setIsImage(false)");
    	}
    	if (arr.getShape().length > 3) {
    		throw new IllegalArgumentException("Icy can only represent tensors as list when they have at most 3 dimensions. "
    				+ "The tensor '" + arr.getName() + "' has " + arr.getShape().length + " dimensions ("
    				+ arr.getAxesOrderString() + ").");
    	}
    }
    
    /**
     * Checks whether a {@link RandomAccessibleInterval} can be represented as a {@link Workbook}
     * @param arr
     * 	the INDArray to check
     */
    private static <T extends Type<T>> void assertList(RandomAccessibleInterval<T> arr) {
    	if (arr.dimensionsAsLongArray().length > 3) {
    		throw new IllegalArgumentException("Icy can only represent tensors as list when they have at most 3 dimensions. "
    				+ "The INDArray od interest has " + arr.dimensionsAsLongArray().length + " dimensions.");
    	}
    }
}
