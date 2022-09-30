package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.deepimagej;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bioimageanalysis.icy.deeplearning.tensor.RaiArrayUtils;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;

import ij.measure.ResultsTable;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.integer.ByteType;
import net.imglib2.type.numeric.integer.IntType;
import net.imglib2.type.numeric.integer.UnsignedByteType;
import net.imglib2.type.numeric.real.DoubleType;
import net.imglib2.type.numeric.real.FloatType;
import net.imglib2.util.Util;

/**
 * Class to convert DeepImageJ result tables {@link ResultsTable} into {@link Tensor},
 * {@link RandomAccessibleInterval} and viceversa
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class ImgLib2ToResultsTable {
	
	/**
	 * Convert {@link Tensor} into {@link ResultsTable}
	 * @param tt
	 * 	tensor to be converted
	 * @return results table 
	 */
	public static ResultsTable build(Tensor tt) {
		assertList(tt);
		return build(tt.getData(), tt.getAxesOrder());
		
	}
    
	/**
	 * Convert an {@link INDArray} into a {@link ResultsTable} following a wanted axes order
	 * @param data
	 * 	the indarray containing the data
	 * @param axesOrder
	 * 	order of the rows and columns in the table specified as a String
	 * @return the corresponding table
	 */
	public static <T extends Type<T>> ResultsTable build(RandomAccessibleInterval<T> data, String axesOrder) {
		return build(data, Tensor.convertToTensorDimOrder(axesOrder));
	}
    
	/**
	 * Convert an {@link RandomAccessibleInterval} into a {@link ResultsTable} following a wanted axes order
	 * @param data
	 * 	the indarray containing the data
	 * @param axesOrder
	 * 	order of the rows and columns in the table specified as an int array
	 * @return the corresponding table
	 */
	public static <T extends Type<T>> ResultsTable build(RandomAccessibleInterval<T> data, int[] axesOrder) {
   	 	T dtype = Util.getTypeFromInterval(data);
		// TODO adapt to several batch sizes
   	 	long[] dataShape = data.dimensionsAsLongArray();
		// Check if the axes order is valid
		checkTensorDimOrder(dataShape, axesOrder);
		// Add missing dimensions to the tensor axes order. The missing dimensions
		// are added at the end
		int[] completeDimOrder = completeTableDimensions(axesOrder);
		// Get the order of the tensor with respect to the axes of an ideal list (brc)
       int[] seqDimOrder = getTableDimOrder(completeDimOrder);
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
     * This method copies the information from a tensor (NDArray) to an int ResultsTable. 
     * NOTE: For the moment only works for batch size = 1
	 * @param listSize
	 * 	size of the tensor for every dimension existing in
	 * a list
	 * @param listDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	list order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (ResultsTable) with all the data
	 */
	private static <T extends Type<T>> ResultsTable buildFromTensorInt(int[] listSize, int[] listDimOrder, RandomAccessibleInterval<T> rai) {
		int[] flatImageArray = RaiArrayUtils.intArray( (RandomAccessibleInterval<IntType>) rai);
		IntBuffer intBuffer = IntBuffer.wrap(flatImageArray);
        // Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        // Create result List
        int numRows = listSize[1];
		ResultsTable table = new ResultsTable(numRows);
        int[] auxCounter = new int[3];
		for (int batch = 0; batch < listSize[0]; batch ++) {
			auxCounter[listDimOrder[0]] = batch;
			for (int rows = 0; rows < listSize[1]; rows ++) {
				auxCounter[listDimOrder[1]] = rows;
				for (int cols = 0; cols < listSize[2]; cols ++) {
					auxCounter[listDimOrder[2]] = cols;
					int pos = getFlatPosOfNDArray(auxCounter, tensorShape);
					table.setValue(cols, rows, (double) intBuffer.get(pos));
				}
			}
		}
		return table;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a float ResultsTable 
     * NOTE: For the moment only works for batch size = 1
	 * @param listSize
	 * 	size of the tensor for every dimension existing in
	 * a list
	 * @param listDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	list order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (ResultsTable) with all the data
	 */
	private static <T extends Type<T>> ResultsTable buildFromTensorFloat(int[] listSize, int[] listDimOrder, RandomAccessibleInterval<T> rai) {
		float[] flatImageArray = RaiArrayUtils.floatArray((RandomAccessibleInterval<FloatType>) rai);
		FloatBuffer floatBuffer = FloatBuffer.wrap(flatImageArray);
        // Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        // Create result List
        int numRows = listSize[1];
		ResultsTable table = new ResultsTable(numRows);
        int[] auxCounter = new int[3];
		for (int batch = 0; batch < listSize[0]; batch ++) {
			auxCounter[listDimOrder[0]] = batch;
			for (int rows = 0; rows < listSize[1]; rows ++) {
				auxCounter[listDimOrder[1]] = rows;
				for (int cols = 0; cols < listSize[2]; cols ++) {
					auxCounter[listDimOrder[2]] = cols;
					int pos = getFlatPosOfNDArray(auxCounter, tensorShape);
					table.setValue(cols, rows, (double) floatBuffer.get(pos));
				}
			}
		}
		return table;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a float ResultsTable. 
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
	private static <T extends Type<T>> ResultsTable buildFromTensorDouble(int[] listSize, int[] listDimOrder, RandomAccessibleInterval<T> rai) {
		double[] flatImageArray = RaiArrayUtils.doubleArray( (RandomAccessibleInterval<DoubleType>) rai);
		DoubleBuffer doubleBuffer = DoubleBuffer.wrap(flatImageArray);
        // Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        // Create result List
        int numRows = listSize[1];
		ResultsTable table = new ResultsTable(numRows);
        int[] auxCounter = new int[3];
		for (int batch = 0; batch < listSize[0]; batch ++) {
			auxCounter[listDimOrder[0]] = batch;
			for (int rows = 0; rows < listSize[1]; rows ++) {
				auxCounter[listDimOrder[1]] = rows;
				for (int cols = 0; cols < listSize[2]; cols ++) {
					auxCounter[listDimOrder[2]] = cols;
					int pos = getFlatPosOfNDArray(auxCounter, tensorShape);
					table.setValue(cols, rows, (double) doubleBuffer.get(pos));
				}
			}
		}
		return table;
	}
	
    /**
     * Method to obtain the index of a position in a flat array obtained from an NDArray
     * @param pos
     * 	array containing positions per axes
     * @param size
     * 	the size of the NDArray per dimension
     * @return the position on a flat array obtained from an NDArray
     */
    static int getFlatPosOfNDArray(int[] pos, int[] size){
    	int flatPos = 
    			(int) (pos[0] * (size[1] * size[2])
		+ pos[1] * (size[2])
		+ pos[2]);
    	return flatPos;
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
        if (dims[0] > 1)
        	throw new IllegalArgumentException("ImageJ ResultsTables can only be displayed if batch_size = 1.");
        return dims;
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
    static int[] completeTableDimensions(int[] tensorDimOrder) {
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

    /**
     * Get the tensor dimensions order with respect to ImageJ's dimensions order ([brc]).
     * @param tensorDimOrder
     * 	axes order of a tensor
     * @return
     * 	axes order of a tensor with respect to ImageJ's axes order
     */
    static int[] getTableDimOrder(int[] tensorDimOrder)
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
     * Checks whether a {@link Tensor} can be represented as a {@link ResultsTable}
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
     * Checks whether a {@link RandomAccessibleInterval} can be represented as a {@link ResultsTable}
     * @param arr
     * 	the INDArray to check
     */
    private static <T extends Type<T>> void assertList(RandomAccessibleInterval<T> arr) {
    	if (arr.dimensionsAsLongArray().length > 3) {
    		throw new IllegalArgumentException("Icy can only represent tensors as list when they have at most 3 dimensions. "
    				+ "The INDArray od interest has " + arr.dimensionsAsLongArray().length + " dimensions.");
    	}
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
}
