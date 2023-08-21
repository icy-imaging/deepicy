package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;

import java.util.Arrays;

import io.bioimage.modelrunner.tensor.Tensor;

import icy.image.IcyBufferedImage;
import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;
import net.imglib2.Cursor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.Img;
import net.imglib2.type.NativeType;
import net.imglib2.type.Type;
import net.imglib2.type.logic.NativeBoolType;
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
import net.imglib2.util.Util;
import net.imglib2.view.IntervalView;

/**
 * Class that converts Icy Tensors {@link Tensor} into Icy Sequences
 * @author Carlos Javier Garcia Lopez de Haro
 *
 */
public class ImgLib2ToSequence {
    /**
     * Utility class.
     */
    private ImgLib2ToSequence()
    {
    }

    /**
     * Build an Icy sequence using the information from a {@link Tensor}
     * @param tensor
     * 	NDArray containing the data to be transferred to the sequence
     * @return an Icy sequence with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static Sequence build(Tensor tensor) throws IllegalArgumentException
    {
		return build(tensor.getData(), tensor.getAxesOrder());
    }

    /**
     * Build an Icy sequence using the information from an {@link INDArray} arranged with some
     * particular axes order specified with axesOrder
     * 
     * @param data
     * 	INDArray containing the data to be transferred to the sequence
     * @param axesOrder
     * 	order of the axes in the tensor in String form
     * @return an Icy sequence with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static < T extends RealType< T > & NativeType< T > > Sequence build(RandomAccessibleInterval<T> data, String axesOrder) throws IllegalArgumentException
    {
    	return build(data, Tensor.convertToTensorDimOrder(axesOrder));
    }

    /**
     * Build an Icy sequence using the information from an {@link INDArray} arranged with some
     * particular axes order specified with axesOrder
     * 
     * @param data
     * 	INDArray containing the data to be transferred to the sequence
     * @param axesOrder
     * 	order of the axes in the tensor in int array form
     * @return an Icy sequence with the information of the tensor
     * @throws IllegalArgumentException
     */
    public static < T extends Type< T > > Sequence build(RandomAccessibleInterval<T> data, int[] axesOrder) throws IllegalArgumentException
    {
    	Type<T> dtype = Util.getTypeFromInterval(data);
		// TODO adapt to several batch sizes
    	long[] dataShape = data.dimensionsAsLongArray();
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
        if (dtype instanceof IntType)
        {
            return buildFromTensorInt(seqSize, seqDimOrder, (RandomAccessibleInterval<IntType>) data);
        }
        else if (dtype instanceof UnsignedIntType)
        {
            return buildFromTensorUInt(seqSize, seqDimOrder, (RandomAccessibleInterval<UnsignedIntType>) data);
        }
        else if (dtype instanceof ByteType)
        {
            return buildFromTensorByte(seqSize, seqDimOrder, (RandomAccessibleInterval<ByteType>) data);
        }
        else if (dtype instanceof UnsignedByteType)
        {
            return buildFromTensorUByte(seqSize, seqDimOrder, (RandomAccessibleInterval<UnsignedByteType>) data);
        }
        else if (dtype instanceof ShortType)
        {
            return buildFromTensorShort(seqSize, seqDimOrder, (RandomAccessibleInterval<ShortType>) data);
        }
        else if (dtype instanceof UnsignedShortType)
        {
            return buildFromTensorUShort(seqSize, seqDimOrder, (RandomAccessibleInterval<UnsignedShortType>) data);
        }
        else if (dtype instanceof LongType)
        {
            return buildFromTensorLong(seqSize, seqDimOrder, (RandomAccessibleInterval<LongType>) data);
        }
        else if (dtype instanceof FloatType)
        {
            return buildFromTensorFloat(seqSize, seqDimOrder, (RandomAccessibleInterval<FloatType>) data);
        }
        else if (dtype instanceof DoubleType)
        {
            return buildFromTensorDouble(seqSize, seqDimOrder, (RandomAccessibleInterval<DoubleType>) data);
        }
        else if (dtype instanceof NativeBoolType)
        {
            return buildFromTensorBoolean(seqSize, seqDimOrder, (RandomAccessibleInterval<NativeBoolType>) data);
        } else {
            throw new IllegalArgumentException("Unsupported tensor type: " + dtype);
        }
    }

	/**
     * This method copies the information from a tensor (NDArray) to a float Icy Sequence. 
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
	 * @return image (Icy sequence) with all the data
	 */
	private static Sequence buildFromTensorByte(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<ByteType> rai) {
        // Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.BYTE);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<ByteType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<ByteType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<ByteType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	byte val = tensorCursor.get().getByte();
        	// TODO remove
        	int[] icyInd = {auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]]};
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	 * @param seqSize
	 * 	size of the tensor for every dimension existing in
	 * a sequence
	 * @param seqDimOrder
	 * 	oder of the tensor dimensions (axes) with respect to the
	 * 	sequence order
	 * @param tensor
	 * 	tensor from where the info will be taken
	 * @return image (Icy sequence) with all the data
	 */
	private static Sequence buildFromTensorFloat(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<FloatType> rai) {
        // Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.FLOAT);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<FloatType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<FloatType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<FloatType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	float val = tensorCursor.get().getRealFloat();
        	// TODO remove
        	int[] icyInd = {auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]]};
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorDouble(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<DoubleType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.DOUBLE);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<DoubleType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<DoubleType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<DoubleType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	double val = tensorCursor.get().getRealDouble();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorInt(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<IntType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.INT);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<IntType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<IntType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<IntType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	int val = tensorCursor.get().getInteger();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorUByte(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<UnsignedByteType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.INT);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<UnsignedByteType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<UnsignedByteType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<UnsignedByteType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	int val = tensorCursor.get().get();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorLong(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<LongType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.LONG);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<LongType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<LongType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<LongType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	long val = tensorCursor.get().get();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorUInt(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<UnsignedIntType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.UINT);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<UnsignedIntType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<UnsignedIntType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<UnsignedIntType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	long val = tensorCursor.get().get();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorUShort(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<UnsignedShortType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.USHORT);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<UnsignedShortType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<UnsignedShortType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<UnsignedShortType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	int val = tensorCursor.get().getInteger();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
	private static Sequence buildFromTensorShort(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<ShortType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.SHORT);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<ShortType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<ShortType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<ShortType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	int val = tensorCursor.get().getInteger();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
		}
		cursor.commitChanges();
		sequence.endUpdate();
		return sequence;
	}

	/**
     * This method copies the information from a tensor (NDArray) to a boolean Icy Sequence. 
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
	private static Sequence buildFromTensorBoolean(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<NativeBoolType> rai) {
		// Create result sequence
        Sequence sequence = createSequence(seqSize, icy.type.DataType.BYTE);// Fill the sequence with the NDArray data using cursors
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
		int[] auxInd = {0, 0, 0, 0, 0};
		Cursor<NativeBoolType> tensorCursor;
		if (rai instanceof IntervalView)
			tensorCursor = ((IntervalView<NativeBoolType>) rai).cursor();
		else if (rai instanceof Img)
			tensorCursor = ((Img<NativeBoolType>) rai).cursor();
		else
			throw new IllegalArgumentException("Fourth parameter has to be an instance of " + Img.class 
					+ " or " + IntervalView.class);
		while (tensorCursor.hasNext()) {
			tensorCursor.fwd();
			long[] cursorPos = tensorCursor.positionAsLongArray();
        	for (int i = 0; i < cursorPos.length; i ++) {
        		auxInd[i] = (int) cursorPos[i];
        	}
        	int val = tensorCursor.get().getInteger();
        	cursor.set(auxInd[seqDimOrder[0]], auxInd[seqDimOrder[1]], auxInd[seqDimOrder[3]], auxInd[seqDimOrder[4]], auxInd[seqDimOrder[2]], val);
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
}
