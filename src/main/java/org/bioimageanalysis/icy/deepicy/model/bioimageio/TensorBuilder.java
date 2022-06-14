package org.bioimageanalysis.icy.deepicy.model.bioimageio;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.HashMap;

import icy.main.Icy;
import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;
import icy.type.DataType;

/**
 * A BioEngine buffer builder for {@link Sequence} objects.
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public final class TensorBuilder
{

    /**
     * Not used (Utility class).
     */
    private TensorBuilder()
    {
    }

    /**
     * Creates a {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the sequence type is not supported.
     */
    public static Buffer build(Sequence sequence, int[] tensorDimOrder)
    {
        switch (sequence.getDataType_())
        {
            case BYTE:
                return buildByte(sequence, tensorDimOrder);
            case UBYTE:
                return buildUByte(sequence, tensorDimOrder);
            case SHORT: // TensorFlow has not dedicated short type, so shorts are converted to ints.
            case USHORT:
                return buildUInt16(sequence, tensorDimOrder);
            case INT:
            case UINT:
                return buildInt(sequence, tensorDimOrder);
            case FLOAT:
                return buildFloat(sequence, tensorDimOrder);
            case DOUBLE:
                return buildDouble(sequence, tensorDimOrder);
            default:
                throw new IllegalArgumentException("The image has an unsupported type: " + sequence.getDataType_());
        }
    }

    /**
     * Creates a unsigned byte-typed {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    public static ByteBuffer buildByte(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.BYTE)
            throw new IllegalArgumentException("Image is not of byte type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		byte[] matImage = new byte[tensorDims[0] * tensorDims[1] * tensorDims[2] * tensorDims[3] * tensorDims[4]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		int pos = 0;
		for (int t0 = 0; t0 < tensorDims[0]; t0 ++) {
			auxCounter[0] = t0;
			for (int t1 = 0; t1 < tensorDims[1]; t1 ++) {
				auxCounter[1] = t1;
				for (int t2 = 0; t2 < tensorDims[2]; t2 ++) {	
					auxCounter[2] = t2;
					for (int t3 = 0; t3 < tensorDims[3]; t3 ++) {
						auxCounter[3] = t3;
						for (int t4 = 0; t4 < tensorDims[4]; t4 ++) {	
							auxCounter[4] = t4;
							matImage[pos ++] = (byte) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
						}
					}	
				}
			}
		}

		ByteBuffer outBuff = ByteBuffer.wrap(matImage);
		return outBuff;
    }

    /**
     * Creates a unsigned byte-typed {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    public static ByteBuffer buildUByte(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.UBYTE)
            throw new IllegalArgumentException("Image is not of byte type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		byte[] matImage = new byte[tensorDims[0] * tensorDims[1] * tensorDims[2] * tensorDims[3] * tensorDims[4]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		int pos = 0;
		for (int t0 = 0; t0 < tensorDims[0]; t0 ++) {
			auxCounter[0] = t0;
			for (int t1 = 0; t1 < tensorDims[1]; t1 ++) {
				auxCounter[1] = t1;
				for (int t2 = 0; t2 < tensorDims[2]; t2 ++) {	
					auxCounter[2] = t2;
					for (int t3 = 0; t3 < tensorDims[3]; t3 ++) {
						auxCounter[3] = t3;
						for (int t4 = 0; t4 < tensorDims[4]; t4 ++) {	
							auxCounter[4] = t4;
							double val = cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
							matImage[pos ++] = (byte) (val - 128);
						}
					}	
				}
			}
		}

		ByteBuffer outBuff = ByteBuffer.wrap(matImage);
		return outBuff;
    }

    /**
     * Creates a integer-typed {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    public static IntBuffer buildInt(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.SHORT && sequence.getDataType_() != DataType.USHORT
                && sequence.getDataType_() != DataType.INT && sequence.getDataType_() != DataType.UINT)
            throw new IllegalArgumentException("Image is not of int type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		int[] matImage = new int[tensorDims[0] * tensorDims[1] * tensorDims[2] * tensorDims[3] * tensorDims[4]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		int pos = 0;
		for (int t0 = 0; t0 < tensorDims[0]; t0 ++) {
			auxCounter[0] = t0;
			for (int t1 = 0; t1 < tensorDims[1]; t1 ++) {
				auxCounter[1] = t1;
				for (int t2 = 0; t2 < tensorDims[2]; t2 ++) {	
					auxCounter[2] = t2;
					for (int t3 = 0; t3 < tensorDims[3]; t3 ++) {
						auxCounter[3] = t3;
						for (int t4 = 0; t4 < tensorDims[4]; t4 ++) {	
							auxCounter[4] = t4;
							matImage[pos ++] = (int) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
						}
					}	
				}
			}
		}

		IntBuffer outBuff = IntBuffer.wrap(matImage);
		return outBuff;
    }

    /**
     * Creates a integer-typed {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    public static ShortBuffer buildUInt16(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() !=  DataType.USHORT)
            throw new IllegalArgumentException("Image is not of int type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		short[] matImage = new short[tensorDims[0] * tensorDims[1] * tensorDims[2] * tensorDims[3] * tensorDims[4]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		int pos = 0;
		for (int t0 = 0; t0 < tensorDims[0]; t0 ++) {
			auxCounter[0] = t0;
			for (int t1 = 0; t1 < tensorDims[1]; t1 ++) {
				auxCounter[1] = t1;
				for (int t2 = 0; t2 < tensorDims[2]; t2 ++) {	
					auxCounter[2] = t2;
					for (int t3 = 0; t3 < tensorDims[3]; t3 ++) {
						auxCounter[3] = t3;
						for (int t4 = 0; t4 < tensorDims[4]; t4 ++) {	
							auxCounter[4] = t4;
							matImage[pos ++] = (short) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
						}
					}	
				}
			}
		}

		ShortBuffer outBuff = ShortBuffer.wrap(matImage);
		return outBuff;
    }

    /**
     * Creates a float-typed {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    public static FloatBuffer buildFloat(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.FLOAT)
            throw new IllegalArgumentException("Image is not of float type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		float[] matImage = new float[tensorDims[0] * tensorDims[1] * tensorDims[2] * tensorDims[3] * tensorDims[4]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		int pos = 0;
		for (int t0 = 0; t0 < tensorDims[0]; t0 ++) {
			auxCounter[0] = t0;
			for (int t1 = 0; t1 < tensorDims[1]; t1 ++) {
				auxCounter[1] = t1;
				for (int t2 = 0; t2 < tensorDims[2]; t2 ++) {	
					auxCounter[2] = t2;
					for (int t3 = 0; t3 < tensorDims[3]; t3 ++) {
						auxCounter[3] = t3;
						for (int t4 = 0; t4 < tensorDims[4]; t4 ++) {	
							auxCounter[4] = t4;
							matImage[pos ++] = (float) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
						}
					}	
				}
			}
		}

		FloatBuffer outBuff = FloatBuffer.wrap(matImage);
		return outBuff;
    }

    /**
     * Creates a double-typed {@link Tensor} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The tensor created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    public static DoubleBuffer buildDouble(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.DOUBLE)
            throw new IllegalArgumentException("Image is not of float type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Create a float array of four dimensions out of an 
		// ImagePlus object
		double[] matImage = new double[tensorDims[0] * tensorDims[1] * tensorDims[2] * tensorDims[3] * tensorDims[4]];
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		int pos = 0;
		for (int t0 = 0; t0 < tensorDims[0]; t0 ++) {
			auxCounter[0] = t0;
			for (int t1 = 0; t1 < tensorDims[1]; t1 ++) {
				auxCounter[1] = t1;
				for (int t2 = 0; t2 < tensorDims[2]; t2 ++) {	
					auxCounter[2] = t2;
					for (int t3 = 0; t3 < tensorDims[3]; t3 ++) {
						auxCounter[3] = t3;
						for (int t4 = 0; t4 < tensorDims[4]; t4 ++) {	
							auxCounter[4] = t4;
							matImage[pos ++] = (byte) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
						}
					}	
				}
			}
		}

		DoubleBuffer outBuff = DoubleBuffer.wrap(matImage);
		return outBuff;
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
    private static int[] getTensorCompleteTensorDimensions(Sequence sequence, int[] arrayDimOrder)
    {
    	// Map the dimensions integer (ie x->0, y->1, c->2, z->3, t->4)
		HashMap<Integer, Integer> dimsMap = new HashMap<Integer, Integer>();
		dimsMap.put(0, sequence.getSizeX());
		dimsMap.put(1, sequence.getSizeY());
		dimsMap.put(2, sequence.getSizeC());
		dimsMap.put(3, sequence.getSizeZ());
		dimsMap.put(4, sequence.getSizeT());
		int[] tensorDims = new int[] {1, 1, 1, 1, 1};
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
    	tensorDimOrder = tensorDimOrderAllDims(tensorDimOrder);
        int[] imgDimOrder = new int[] {-1, -1, -1, -1, -1};
        for (int i = 0; i < tensorDimOrder.length; i++)
        {
            imgDimOrder[tensorDimOrder[i]] = i;
        }
        return imgDimOrder;
    }
    
    /**
     * Create a dimensions (axes) order array that contains all the possible dimensions,
     * adding the ones misisng from teh tensor at the end of the array
     * @param tensorDimOrder
     * 	the tensor axes order in array form
     * @return the tensor axes order but with all the possible dims
     */
    private static int[] tensorDimOrderAllDims(int[] tensorDimOrder) {
    	int[] longDimOrder = new int[5];
    	// Auxiliary array with dimensions ordered
    	int[] auxArr = new int[] {0,1,2,3,4};
    	int i;
    	for (i = 0; i < tensorDimOrder.length; i ++) {
    		longDimOrder[i] = tensorDimOrder[i];
    		auxArr[tensorDimOrder[i]] = -1;
    	}
    	
    	for (int aa : auxArr) {
    		if (aa != -1) 
    			longDimOrder[i ++] = aa;
    	}
    	return longDimOrder;
    }
}
