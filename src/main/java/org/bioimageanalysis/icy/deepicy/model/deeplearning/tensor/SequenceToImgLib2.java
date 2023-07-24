package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;

import java.util.HashMap;
import java.util.stream.LongStream;

import io.bioimage.modelrunner.tensor.Tensor;

import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;
import icy.type.DataType;
import net.imglib2.Cursor;
import net.imglib2.img.Img;
import net.imglib2.img.array.ArrayImgFactory;
import net.imglib2.type.numeric.NumericType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.integer.ByteType;
import net.imglib2.type.numeric.integer.IntType;
import net.imglib2.type.numeric.integer.LongType;
import net.imglib2.type.numeric.integer.ShortType;
import net.imglib2.type.numeric.integer.UnsignedByteType;
import net.imglib2.type.numeric.integer.UnsignedIntType;
import net.imglib2.type.numeric.integer.UnsignedShortType;
import net.imglib2.type.numeric.real.DoubleType;
import net.imglib2.type.numeric.real.FloatType;

/**
 * Class that converts Sequences into ImgLib2 images {@link Img} which are the backend for Icy Tensors
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class SequenceToImgLib2 {

    /**
     * Not used (Utility class).
     */
    private SequenceToImgLib2()
    {
    }

    /**
     * Creates a {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The tensor dimension order as a String. e.g. bcyx
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the sequence type is not supported.
     */
    public static < T extends NumericType< T > & RealType< T > > Img< T > build(Sequence sequence, String tensorDimOrder) {
    	int[] tensorDimOrderArr = Tensor.convertToTensorDimOrder(tensorDimOrder);
    	return build(sequence, tensorDimOrderArr);
    }

    /**
     * Creates a {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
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
    private static < T extends NumericType< T > & RealType< T > > Img< T > build(Sequence sequence, int[] tensorDimOrder)
    {
        switch (sequence.getDataType_())
        {
            case BYTE:
            	return (Img) buildByte(sequence, tensorDimOrder);
            case UBYTE:
            	return (Img) buildUByte(sequence, tensorDimOrder);
            case SHORT:
            	return (Img) buildShort(sequence, tensorDimOrder);
            case USHORT:
            	return (Img) buildUShort(sequence, tensorDimOrder);
            case INT:
            	return (Img) buildInt(sequence, tensorDimOrder);
            case UINT:
            	return (Img) buildUInt(sequence, tensorDimOrder);
            case FLOAT:
            	return (Img) buildFloat(sequence, tensorDimOrder);
            case DOUBLE:
            	return (Img) buildDouble(sequence, tensorDimOrder);
            case LONG:
            	return (Img) buildLong(sequence, tensorDimOrder);
            default:
                throw new IllegalArgumentException("The image has an unsupported type: " + sequence.getDataType_());
        }
    }

    /**
     * Creates a unsigned byte-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img< ByteType > buildByte(Sequence sequence, int[] tensorDimOrder)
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
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< ByteType > factory = new ArrayImgFactory<>( new ByteType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< ByteType > tensor = factory.create( tensorSize );
        Cursor<ByteType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	byte val = (byte) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }

    /**
     * Creates a unsigned byte-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img< UnsignedByteType > buildUByte(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.UBYTE)
            throw new IllegalArgumentException("Image is not of ubyte type: " + sequence.getDataType_());
        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< UnsignedByteType > factory = new ArrayImgFactory<>( new UnsignedByteType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< UnsignedByteType > tensor = factory.create( tensorSize );
        Cursor<UnsignedByteType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	double val = cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set((int) val);
        }
		return tensor;
    }

    /**
     * Creates a unsigned byte-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img< ShortType > buildShort(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.SHORT)
            throw new IllegalArgumentException("Image is not of short type: " + sequence.getDataType_());
        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< ShortType > factory = new ArrayImgFactory<>( new ShortType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< ShortType > tensor = factory.create( tensorSize );
        Cursor<ShortType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	byte val = (byte) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }

    /**
     * Creates a unsigned byte-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img< UnsignedShortType > buildUShort(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.USHORT)
            throw new IllegalArgumentException("Image is not of ushort type: " + sequence.getDataType_());
        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< UnsignedShortType > factory = new ArrayImgFactory<>( new UnsignedShortType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< UnsignedShortType > tensor = factory.create( tensorSize );
        Cursor<UnsignedShortType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	double val = cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set((int) val);
        }
		return tensor;
    }

    /**
     * Creates a integer-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img<IntType> buildInt(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.INT)
            throw new IllegalArgumentException("Image is not of int type: " + sequence.getDataType_());
        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< IntType > factory = new ArrayImgFactory<>( new IntType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< IntType > tensor = factory.create( tensorSize );
        Cursor<IntType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	int val = (int) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }

    /**
     * Creates a integer-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img<UnsignedIntType> buildUInt(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.UINT)
            throw new IllegalArgumentException("Image is not of uint type: " + sequence.getDataType_());
        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< UnsignedIntType > factory = new ArrayImgFactory<>( new UnsignedIntType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< UnsignedIntType > tensor = factory.create( tensorSize );
        Cursor<UnsignedIntType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	double val = cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set((long) val);
        }
		return tensor;
    }

    /**
     * Creates a integer-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img<LongType> buildLong(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.LONG)
            throw new IllegalArgumentException("Image is not of long type: " + sequence.getDataType_());
        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< LongType > factory = new ArrayImgFactory<>( new LongType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< LongType > tensor = factory.create( tensorSize );
        Cursor<LongType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	long val = (int) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }

    /**
     * Creates a float-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img<FloatType> buildFloat(Sequence sequence, int[] tensorDimOrder)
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
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< FloatType > factory = new ArrayImgFactory<>( new FloatType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< FloatType > tensor = factory.create( tensorSize );
        Cursor<FloatType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	float val = (float) cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }

    /**
     * Creates a double-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param sequence
     *        The sequence to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img<DoubleType> buildDouble(Sequence sequence, int[] tensorDimOrder)
    {
        if (sequence.getDataType_() != DataType.DOUBLE)
            throw new IllegalArgumentException("Image is not of double type: " + sequence.getDataType_());

        // TODO allow different batch sizes
        // Create a cursor
        SequenceCursor cursor = new SequenceCursor(sequence);
        int[] tensorDims = getTensorCompleteTensorDimensions(sequence, tensorDimOrder);
		// Find the correspondence between the sequence axes order and
		// the tensor axes order
		int[] orderCorrespondence = getSequenceDimOrder(tensorDimOrder);
		// Make sure the array is written from last dimension to first dimension.
		// For example, for CYX we first iterate over all the X, then over the Y and then 
		// over the C
		int[] auxCounter = new int[5];
		final ArrayImgFactory< DoubleType > factory = new ArrayImgFactory<>( new DoubleType() );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< DoubleType > tensor = factory.create( tensorSize );
        Cursor<DoubleType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] position = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < position.length; i ++) {
        		auxCounter[i] = (int) position[i];
        	}
        	double val = cursor.get(auxCounter[orderCorrespondence[0]], auxCounter[orderCorrespondence[1]], auxCounter[orderCorrespondence[3]], auxCounter[orderCorrespondence[4]], auxCounter[orderCorrespondence[2]]);
        	tensorCursor.get().set(val);
        }
		return tensor;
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
     * adding the ones missing from the tensor at the end of the array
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
