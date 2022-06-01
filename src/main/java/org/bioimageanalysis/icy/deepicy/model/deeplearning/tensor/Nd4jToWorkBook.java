package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;

import java.util.Arrays;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.nd4j.linalg.api.buffer.DataType;
import org.nd4j.linalg.api.ndarray.INDArray;

import icy.image.IcyBufferedImage;
import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;

/**
 * Class that converts Icy Tensors {@link Tensor} into Icy Workbook
 * @author Carlos Javier Garcia Lopez de Haro
 *
 */
public class Nd4jToWorkBook {
    /**
     * Utility class.
     */
    private Nd4jToWorkBook()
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
     * Build an Icy Workbook using the information from an {@link INDArray} arranged with some
     * particular axes order specified with axesOrder
     * 
     * @param data
     * 	INDArray containing the data to be transferred to the sequence
     * @param axesOrder
     * 	order of the axes in the tensor in String form
     * @return an Icy Workbook with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static Workbook build(INDArray data, String axesOrder) throws IllegalArgumentException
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
    public static Workbook build(INDArray data, int[] axesOrder) throws IllegalArgumentException
    {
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
        int[] seqSize = getSequenceSize(axesOrder, dataShape);
        // Create an Icy sequence of the same type of the tensor
        // TODO fix these datatypes
        if (dtype == DataType.INT32 || dtype == DataType.INT8
        		|| dtype == DataType.UINT8)
        {
            return buildFromTensorInt(icy.type.DataType.INT, seqSize, seqDimOrder, data.data().asInt());
        }
        else if (dtype == DataType.FLOAT)
        {
            return buildFromTensorFloat(icy.type.DataType.FLOAT, seqSize, seqDimOrder, data.data().asFloat());
        }
        else if (dtype == DataType.DOUBLE)
        {
            return buildFromTensorDouble(icy.type.DataType.DOUBLE, seqSize, seqDimOrder, data.data().asDouble());
        } else {
            throw new IllegalArgumentException("Unsupported tensor type: " + dtype);
        }
    }

	/**
     * This method copies the information from a tensor (NDArray) to a float Icy Workbook. 
     * NOTE: For the moment only works for batch size = 1
	 * @param dtype
	 * 	data type of the icy image to be created
	 * @param seqSize
	 * 	size of the tensor for every dimension existing in
	 * a sequence
	 * @param seqDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	sequence order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (Icy Workbook) with all the data
	 */
	private static Sequence buildFromTensorFloat(icy.type.DataType dtype, int[] seqSize, int[] seqDimOrder, float[] flatImageArray) {

        // Create result sequence
        Sequence sequence = createSequence(seqSize, dtype);// Fill the sequence with the NDArray data using cursors
        sequence.beginUpdate();
        SequenceCursor cursor = new SequenceCursor(sequence);	
        // Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [xyzbc] but in this plugin
        // to keep the convention with ImageJ and Fiji, we will always act as
        // they were [xyczb]. That is why in the following command, after
        // tensorSize[seqDimOrder[1]], it goes tensorSize[seqDimOrder[4]],
        // instead of tensorSize[seqDimOrder[2]], because seqSize uses 
        // Icy axes, but seqDimOrder refers to the tensor from ImageJ axes
        int[] tensorShape = new int[5];
        tensorShape[seqDimOrder[0]] = seqSize[0]; tensorShape[seqDimOrder[1]] = seqSize[1];
        tensorShape[seqDimOrder[2]] = seqSize[2]; tensorShape[seqDimOrder[3]] = seqSize[3];
        tensorShape[seqDimOrder[4]] = seqSize[4];
		int pos = 0;
		int[] auxInd = {0, 0, 0, 0, 0};
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			auxInd[0] = i0;
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				auxInd[1] = i1;
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					auxInd[2] = i2;
					for (int i3 = 0; i3 < tensorShape[3]; i3 ++) {
						auxInd[3] = i3;
						for (int i4 = 0; i4 < tensorShape[4]; i4 ++) {
							auxInd[4] = i4;
							cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], (float) flatImageArray[pos ++]);
						}
					}
				}
			}
		}
		cursor.commitChanges();
		sequence.endUpdate();
		return sequence;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a float Icy Workbook. 
     * NOTE: For the moment only works for batch size = 1
	 * @param dtype
	 * 	data type of the icy image to be created
	 * @param tensorSize
	 * 	size of the tensor for every dimension existing in
	 * a sequence
	 * @param seqDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	sequence order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return list (Icy Workbook) with all the data
	 */
	private static Workbook buildFromTensorDouble(icy.type.DataType dtype, int[] seqSize, int[] seqDimOrder, double[] flatImageArray) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, dtype);
        sequence.beginUpdate();
        // Fill the sequence with the NDArray data using cursors
		SequenceCursor cursor = new SequenceCursor(sequence);
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [xyzbc] but in this plugin
        // to keep the convention with ImageJ and Fiji, we will always act as
        // they were [xyczb]. That is why in the following command, after
        // tensorSize[seqDimOrder[1]], it goes tensorSize[seqDimOrder[4]],
        // instead of tensorSize[seqDimOrder[2]], because seqSize uses 
        // Icy axes, but seqDimOrder refers to the tensor from ImageJ axes
        int[] tensorShape = new int[5];
        tensorShape[seqDimOrder[0]] = seqSize[0]; tensorShape[seqDimOrder[1]] = seqSize[1];
        tensorShape[seqDimOrder[2]] = seqSize[2]; tensorShape[seqDimOrder[3]] = seqSize[3];
        tensorShape[seqDimOrder[4]] = seqSize[4];
		int pos = 0;
		int[] auxInd = {0, 0, 0, 0, 0};
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			auxInd[0] = i0;
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				auxInd[1] = i1;
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					auxInd[2] = i2;
					for (int i3 = 0; i3 < tensorShape[3]; i3 ++) {
						auxInd[3] = i3;
						for (int i4 = 0; i4 < tensorShape[4]; i4 ++) {
							auxInd[4] = i4;
							cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], (double) flatImageArray[pos ++]);
						}
					}
				}
			}
		}
		cursor.commitChanges();
		sequence.endUpdate();
		return sequence;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a float Icy Sequence. 
     * NOTE: For the moment only works for batch size = 1
	 * @param dtype
	 * 	data type of the icy image to be created
	 * @param tensorSize
	 * 	size of the tensor for every dimension existing in
	 * a sequence
	 * @param seqDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	sequence order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return image (Icy sequence) with all the data
	 */
	private static Workbook buildFromTensorInt(icy.type.DataType dtype, int[] seqSize, int[] seqDimOrder, int[] flatImageArray) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, dtype);
        sequence.beginUpdate();
        // Fill the sequence with the NDArray data using cursors
		SequenceCursor cursor = new SequenceCursor(sequence);
		// Create an array with the shape of the tensor for every dimension in Icy
        // REcall that Icy axes are organized as [xyzbc] but in this plugin
        // to keep the convention with ImageJ and Fiji, we will always act as
        // they were [xyczb]. That is why in the following command, after
        // tensorSize[seqDimOrder[1]], it goes tensorSize[seqDimOrder[4]],
        // instead of tensorSize[seqDimOrder[2]], because seqSize uses 
        // Icy axes, but seqDimOrder refers to the tensor from ImageJ axes
        int[] tensorShape = new int[5];
        tensorShape[seqDimOrder[0]] = seqSize[0]; tensorShape[seqDimOrder[1]] = seqSize[1];
        tensorShape[seqDimOrder[2]] = seqSize[2]; tensorShape[seqDimOrder[3]] = seqSize[3];
        tensorShape[seqDimOrder[4]] = seqSize[4];
		int pos = 0;
		int[] auxInd = {0, 0, 0, 0, 0};
		for (int i0 = 0; i0 < tensorShape[0]; i0 ++) {
			auxInd[0] = i0;
			for (int i1 = 0; i1 < tensorShape[1]; i1 ++) {
				auxInd[1] = i1;
				for (int i2 = 0; i2 < tensorShape[2]; i2 ++) {
					auxInd[2] = i2;
					for (int i3 = 0; i3 < tensorShape[3]; i3 ++) {
						auxInd[3] = i3;
						for (int i4 = 0; i4 < tensorShape[4]; i4 ++) {
							auxInd[4] = i4;
							cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], (int) flatImageArray[pos ++]);
						}
					}
				}
			}
		}
		cursor.commitChanges();
		sequence.endUpdate();
		return sequence;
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
     * follows the ImageJ axes order -> xyczt
     * @param seqDimOrder
     * 	order of the dimensions of the Icy sequence with respect to the tensor
     * @param shape
     * 	shape of the dimensions of the data
     * @return array containing the size for each dimension
     */
    private static int[] getSequenceSize(int[] seqDimOrder, long[] shape)
    {
        int[] dims = new int[] {1, 1, 1, 1, 1};
        for (int i = 0; i < seqDimOrder.length; i ++) {
        	dims[seqDimOrder[i]] = (int) shape[i];
        }
        return dims;
    }

    /**
     * Create a sequence of the wanted size and data type
     * @param size
     * 	wanted size of the sequence in the order [xyczt]
     * @param type
     * 	type of the sequence
     * @return empty Icy sequence of the wanted type and dimensions
     */
    private static Sequence createSequence(int[] size, icy.type.DataType type)
    {
        Sequence seq = new Sequence();
        int t, z;
        for (t = 0; t < size[4]; t++)
        {
            for (z = 0; z < size[3]; z++)
            {
                seq.setImage(t, z, new IcyBufferedImage(size[0], size[1], size[2], type));
            }
        }
        return seq;
    }
    
    // TODO improve efficiency
    /**
     * Add to the tensor axes order array the dimensions missing,
     * the dimensions are always added at the end.
     * For example, for a tensor with axes [byxc], its tensorDimOrder
     * would be transformed from [4,1,0,2] to [4,1,0,2,3] ([byxcz])
     * @param tensorDimOrder; axes order of the tensor
     * @return new axes order with dimensions at the end
     */
    private static int[] completeImageDimensions(int[] tensorDimOrder) {
    	int nTotalImageDims = 5;
    	int nTensorDims = tensorDimOrder.length;
    	int missingDims = nTotalImageDims - nTensorDims;
    	int[] missingDimsArr = new int[missingDims];
    	int c = 0;
    	for (int ii : new int[] {0, 1, 2, 3, 4}) {
    		if (Arrays.stream(tensorDimOrder).noneMatch(i -> i == ii))
    			missingDimsArr[c ++] = ii;
    	}
    	int[] completeDims = new int[nTotalImageDims];
        System.arraycopy(tensorDimOrder, 0, completeDims, 0, tensorDimOrder.length);
        System.arraycopy(missingDimsArr, 0, completeDims, tensorDimOrder.length, missingDimsArr.length);
    	return completeDims;
    }

    /**
     * Get the tensor dimensions order with respect to ImageJ's dimensions order ([xyczt]).
     * For example, for some tensor axes order is [bcyx], the tensorDimOrder will be
     * [4, 2, 1, 0], this method will map the dimensions to the axes order of ImageJ ([xyczt]).
     * Dimension X is on the fourth axis of the tensor, dimension Y on the third and so on, so
     * the result would be [3, 2, 1, -1, 0] (because axis Z is not presetn).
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
     * Checks whether a {@link INDArray} can be represented as a {@link Workbook}
     * @param arr
     * 	the INDArray to check
     */
    private static void assertList(INDArray arr) {
    	if (arr.shape().length > 3) {
    		throw new IllegalArgumentException("Icy can only represent tensors as list when they have at most 3 dimensions. "
    				+ "The INDArray od interest has " + arr.shape().length + " dimensions.");
    	}
    }
}
