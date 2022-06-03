package org.bioimageanalysis.icy.deepicy.model.deepimagej.tensor;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.nd4j.linalg.api.buffer.DataType;
import org.nd4j.linalg.api.ndarray.INDArray;

import ij.measure.ResultsTable;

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
