package org.bioimageanalysis.icy.deepicy.model.deepimagej.tensor;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.nd4j.linalg.api.buffer.DataType;
import org.nd4j.linalg.api.ndarray.INDArray;

import ij.measure.ResultsTable;
import plugins.adufour.workbooks.IcySpreadSheet;
import plugins.adufour.workbooks.Workbooks;

/**
 * Class to convert DeepImageJ result tables {@link ResultsTable} into {@link Tensor},
 * {@link INDArray} and viceversa
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class TablesAndTensors {
	
	/**
	 * Convert {@link Tensor} into {@link ResultsTable}
	 * @param tt
	 * 	tensor to be converted
	 * @return results table 
	 */
	public static ResultsTable tensorToTable(Tensor tt) {
		assertList(tt);
		return build(tt.getData(), tt.getAxesOrder());
		
	}
    
	public static ResultsTable build(INDArray data, int[] axesOrder) {
   	 	DataType dtype = data.dataType();
		// TODO adapt to several batch sizes
   	 	long[] dataShape = data.shape();
		// Check if the axes order is valid
		checkTensorDimOrder(dataShape, axesOrder);
		// Add missing dimensions to the tensor axes order. The missing dimensions
		// are added at the end
		int[] completeDimOrder = completeImageDimensions(axesOrder);
		// Get the order of the tensor with respect to the axes of an ImageJ sequence
       int[] seqDimOrder = getSequenceDimOrder(completeDimOrder);
       // GEt the size of the tensor for every dimension existing in an Icy sequence
       int[] seqSize = getListSize(axesOrder, dataShape);
       // Create an Icy sequence of the same type of the tensor
       // TODO fix these datatypes
       if (dtype == DataType.INT32 || dtype == DataType.INT8
       		|| dtype == DataType.UINT8)
       {
           return buildFromTensorInt(seqSize, seqDimOrder, data.data().asNioInt());
       }
       else if (dtype == DataType.FLOAT)
       {
           return buildFromTensorFloat(seqSize, seqDimOrder, data.data().asNioFloat());
       }
       else if (dtype == DataType.DOUBLE)
       {
           return buildFromTensorDouble(seqSize, seqDimOrder, data.data().asNioDouble());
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
	private static ResultsTable buildFromTensorInt(int[] listSize, int[] listDimOrder, IntBuffer flatImageArray) {

        // Create result List
		Workbook wb = Workbooks.createEmptyWorkbook();
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
		int pos = 0;
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + i0);
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				int[] row = new int[tensorShape[2]];
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					row[i2] = (int) flatImageArray.get(pos ++);
				}
		        sheet.setRow(i1, row);
			}
		}
		return wb;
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
	private static ResultsTable buildFromTensorFloat(int[] listSize, int[] listDimOrder, FloatBuffer flatImageArray) {

		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
        // Create result List
        int numRows = 
		ResultsTable table = new ResultsTable(new int[] {3,3});
		table.c
		int pos = 0;
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + i0);
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				float[] row = new float[tensorShape[2]];
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					row[i2] = (float) flatImageArray.get(pos ++);
				}
		        sheet.setRow(i1, row);
			}
		}
		return wb;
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
	private static ResultsTable buildFromTensorDouble(int[] listSize, int[] listDimOrder, DoubleBuffer flatImageArray) {

        // Create result List
		Workbook wb = Workbooks.createEmptyWorkbook();
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [brc] 
        int[] tensorShape = new int[3];
        tensorShape[listDimOrder[0]] = listSize[0]; tensorShape[listDimOrder[1]] = listSize[1];
        tensorShape[listDimOrder[2]] = listSize[2];
		int pos = 0;
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + i0);
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				double[] row = new double[tensorShape[2]];
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					row[i2] = (double) flatImageArray.get(pos ++);
				}
		        sheet.setRow(i1, row);
			}
		}
		return wb;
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
        int[] dims = new int[] {1, 1, 1, 1, 1};
        for (int i = 0; i < seqDimOrder.length; i ++) {
        	dims[seqDimOrder[i]] = (int) shape[i];
        }
        // As axes ints for list tensors are 2,3 and 4 take the last 3 parts of the array
        dims = Arrays.copyOfRange(dims, 2, 5);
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
        int[] seqDimOrder = new int[] {-1, -1, -1, -1, -1};
        for (int i = 0; i < tensorDimOrder.length; i++)
        {
            seqDimOrder[tensorDimOrder[i]] = i;
        }
        // As axes ints for list tensors are 2,3 and 4 take the last 3 parts of the array
        seqDimOrder = Arrays.copyOfRange(seqDimOrder, 2, 5);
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
     * Checks whether a {@link INDArray} can be represented as a {@link ResultsTable}
     * @param arr
     * 	the INDArray to check
     */
    private static void assertList(INDArray arr) {
    	if (arr.shape().length > 3) {
    		throw new IllegalArgumentException("Icy can only represent tensors as list when they have at most 3 dimensions. "
    				+ "The INDArray od interest has " + arr.shape().length + " dimensions.");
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
