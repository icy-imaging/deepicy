package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.bioimage.modelrunner.tensor.Tensor;
import io.bioimage.modelrunner.tensor.Utils;
import icy.image.IcyBufferedImage;
import icy.roi.BooleanMask2D;
import plugins.kernel.roi.roi2d.ROI2DArea;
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
import net.imglib2.view.Views;

/**
 * Class that converts Icy Tensors {@link Tensor} into Icy Sequences
 * @author Carlos Javier Garcia Lopez de Haro
 *
 */
public class ImgLib2ToROI {
    /**
     * Utility class.
     */
    private ImgLib2ToROI()
    {
    }

    public static < T extends RealType< T > & NativeType< T > >
    List<ROI2DAreaPainter> build(Tensor<T> tensor) throws IllegalArgumentException
    {
		return build(tensor.getData(), tensor.getAxesOrder());
    }

    public static < T extends RealType< T > & NativeType< T > >
    List<ROI2DAreaPainter> build(RandomAccessibleInterval<T> data, String axesOrder) throws IllegalArgumentException
    {
    	return build(data, Tensor.convertToTensorDimOrder(axesOrder));
    }

    public static < T extends Type< T > > 
    List<ROI2DAreaPainter> build(RandomAccessibleInterval<T> data, int[] axesOrder) throws IllegalArgumentException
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

	private static List<ROI2DArea> buildFromTensorByte(RandomAccessibleInterval<ByteType> rai, String axes) {
        // Create result sequence
		List<boolean[]> rois = new ArrayList<boolean[]>();
		String inverseSequenceAxes = "cbzyx";
		String sequenceAxes = "cbzyx";
		int[] icySize = {1, 1, 1, 1, 1};
		String targetAxes = "";
		for (int i = 0; i < inverseSequenceAxes.length(); i ++) {
			int ind = axes.indexOf(inverseSequenceAxes.split("")[i]);
			if (ind != -1) {
				targetAxes += inverseSequenceAxes.split("")[i];
				icySize[icySize .length - 1 - i] = (int) rai.dimensionsAsLongArray()[ind];
			}
		}
		int[] transformation = new int[axes.length()];
		for (int i = 0; i < targetAxes.length(); i ++) {
			axes.indexOf(targetAxes.split("")[i]);
		}
		int flatSize = 1;
		for (long ll : rai.dimensionsAsLongArray()) { flatSize *= ll; }
		Cursor<ByteType> tensorCursor = Views.flatIterable(Utils.rearangeAxes(rai, transformation)).cursor();
		int c = -1;
		while (tensorCursor.hasNext()) {
			c ++;
			tensorCursor.fwd();
        	byte val = tensorCursor.get().getByte();
        	if (val == 0) continue;
        	else if (rois.size() <  val - 1) {
        		for (int i = 0; i < val - rois.size(); i ++)
        			rois.add(new boolean[flatSize]);
        	}
        	rois.get(val)[c] = true;
		}
		List<ROI2DArea> finalRois = new ArrayList<ROI2DArea>();
		for (int i = 0; i < rois.size(); i ++) {
			BooleanMask2D mask2d = new BooleanMask2D(new Rectangle(icySize[0], icySize[1]), rois.get(i));
			finalRois.add(new ROI2DArea(mask2d));
		}
		return finalRois;
	}

	private static List<ROI2DAreaPainter> buildFromTensorByte(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<ByteType> rai) {
        // Create result sequence
		List<ROI2DAreaPainter> rois = new ArrayList<ROI2DAreaPainter>();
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

	private static List<ROI2DAreaPainter> buildFromTensorFloat(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<FloatType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorDouble(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<DoubleType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorInt(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<IntType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorUByte(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<UnsignedByteType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorLong(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<LongType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorUInt(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<UnsignedIntType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorUShort(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<UnsignedShortType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorShort(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<ShortType> rai) {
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

	private static List<ROI2DAreaPainter> buildFromTensorBoolean(int[] seqSize, int[] seqDimOrder, RandomAccessibleInterval<NativeBoolType> rai) {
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

    private static int[] getSequenceSize(int[] seqDimOrder, long[] shape)
    {
        int[] dims = new int[] {1, 1, 1, 1, 1};
        for (int i = 0; i < seqDimOrder.length; i ++) {
        	dims[seqDimOrder[i]] = (int) shape[i];
        }
        return dims;
    }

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
