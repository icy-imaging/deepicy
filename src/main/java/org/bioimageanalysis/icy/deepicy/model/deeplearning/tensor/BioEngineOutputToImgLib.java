package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.stream.LongStream;

import org.bioimageanalysis.icy.deepicy.model.bioimageio.BioEngineOutputArray;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.bioimageanalysis.icy.deeplearning.utils.IndexingUtils;

import icy.sequence.Sequence;
import net.imglib2.Cursor;
import net.imglib2.img.Img;
import net.imglib2.img.ImgFactory;
import net.imglib2.img.cell.CellImgFactory;
import net.imglib2.type.numeric.NumericType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.integer.ByteType;
import net.imglib2.type.numeric.integer.IntType;
import net.imglib2.type.numeric.integer.LongType;
import net.imglib2.type.numeric.integer.UnsignedByteType;
import net.imglib2.type.numeric.real.DoubleType;
import net.imglib2.type.numeric.real.FloatType;

/**
 * Class that converts Sequences into ImgLib2 images {@link Img} which are the backend for Icy Tensors
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class BioEngineOutputToImgLib {

    /**
     * Not used (Utility class).
     */
    private BioEngineOutputToImgLib()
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
    public static < T extends NumericType< T > & RealType< T > > Img< T > build(BioEngineOutputArray array, String tensorDimOrder) {
    	int[] tensorDimOrderArr = Tensor.convertToTensorDimOrder(tensorDimOrder);
    	return build(array, tensorDimOrderArr);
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
    private static < T extends NumericType< T > & RealType< T > > Img< T > build(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        switch (array.getDType().toLowerCase())
        {
	        case "byte":
	        case "int8":
	        	return (Img<T>) buildByte(array, tensorDimOrder);
	        case "ubyte":
	        case "uint8":
	        	return (Img<T>) buildUByte(array, tensorDimOrder);
            case "int32":
            	return (Img<T>) buildInt(array, tensorDimOrder);
            case "float32":
            case "fp32":
            	return (Img<T>) buildFloat(array, tensorDimOrder);
            case "double":
            case "float64":
            case "fp64":
            	return (Img<T>) buildDouble(array, tensorDimOrder);
            case "long":
            case "int64":
            	return (Img<T>) buildLong(array, tensorDimOrder);
            default:
                throw new IllegalArgumentException("The image has an unsupported type: " + array.getDType());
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
    private static Img< ByteType > buildByte(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        if (!array.getDType().toLowerCase().equals("byte") && !array.getDType().toLowerCase().equals("int8"))
            throw new IllegalArgumentException("Image is not of byte type: " + array.getDType());
        ByteBuffer flatArr = (ByteBuffer) array.getArray();
        int[] tensorDims = array.getShape();
		final ImgFactory< ByteType > factory = new CellImgFactory<>( new ByteType(), 5 );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< ByteType > tensor = factory.create( tensorSize );
        Cursor<ByteType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] cursorPos = tensorCursor.positionAsLongArray();
        	int flatPos = IndexingUtils.multidimensionalIntoFlatIndex(cursorPos, tensorSize);
        	byte val = flatArr.get(flatPos);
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
    private static Img< UnsignedByteType > buildUByte(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        if (!array.getDType().toLowerCase().equals("ubyte") && !array.getDType().toLowerCase().equals("uint8"))
            throw new IllegalArgumentException("Image is not of ubyte type: " + array.getDType());
        IntBuffer flatArr = (IntBuffer) array.getArray();
        int[] tensorDims = array.getShape();
		final ImgFactory< UnsignedByteType > factory = new CellImgFactory<>( new UnsignedByteType(), 5 );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< UnsignedByteType > tensor = factory.create( tensorSize );
        Cursor<UnsignedByteType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] cursorPos = tensorCursor.positionAsLongArray();
        	int flatPos = IndexingUtils.multidimensionalIntoFlatIndex(cursorPos, tensorSize);
        	int val = flatArr.get(flatPos);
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
    private static Img<IntType> buildInt(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        if (!array.getDType().toLowerCase().equals("int32"))
            throw new IllegalArgumentException("Image is not of int32 type: " + array.getDType());
        IntBuffer flatArr = (IntBuffer) array.getArray();
        int[] tensorDims = array.getShape();
		final ImgFactory< IntType > factory = new CellImgFactory<>( new IntType(), 5 );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< IntType > tensor = factory.create( tensorSize );
        Cursor<IntType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] cursorPos = tensorCursor.positionAsLongArray();
        	int flatPos = IndexingUtils.multidimensionalIntoFlatIndex(cursorPos, tensorSize);
        	int val = flatArr.get(flatPos);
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
    private static Img<LongType> buildLong(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        if (!array.getDType().toLowerCase().equals("int64") && !array.getDType().toLowerCase().equals("long"))
            throw new IllegalArgumentException("Image is not of long type: " + array.getDType());
        LongBuffer flatArr = (LongBuffer) array.getArray();
        int[] tensorDims = array.getShape();
		final ImgFactory< LongType > factory = new CellImgFactory<>( new LongType(), 5 );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< LongType > tensor = factory.create( tensorSize );
        Cursor<LongType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] cursorPos = tensorCursor.positionAsLongArray();
        	int flatPos = IndexingUtils.multidimensionalIntoFlatIndex(cursorPos, tensorSize);
        	long val = flatArr.get(flatPos);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }

    /**
     * Creates a float-typed {@link Img} based on the provided {@link Sequence} and the desired dimension order for the resulting tensor.
     * 
     * @param array
     *        The array to be converted.
     * @param tensorDimOrder
     *        The resulting tensor dimension order. e.g. [2,0,1] = the first tensor axis with be associated to the channel dimension of the sequence (2), the
     *        second axis to the x dimension of the sequence (0), and the third tensor axis will be associated to the y dimension of the sequence (1).
     * @return The INDArray created from the sequence.
     * @throws IllegalArgumentException
     *         If the image type is not supported.
     */
    private static Img<FloatType> buildFloat(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        if (!array.getDType().toLowerCase().equals("float32") && !array.getDType().toLowerCase().equals("fp32"))
            throw new IllegalArgumentException("Image is not of float type: " + array.getDType());
        FloatBuffer flatArr = (FloatBuffer) array.getArray();
        int[] tensorDims = array.getShape();
		final ImgFactory< FloatType > factory = new CellImgFactory<>( new FloatType(), 5 );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< FloatType > tensor = factory.create( tensorSize );
        Cursor<FloatType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] cursorPos = tensorCursor.positionAsLongArray();
        	int flatPos = IndexingUtils.multidimensionalIntoFlatIndex(cursorPos, tensorSize);
        	float val = flatArr.get(flatPos);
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
    private static Img<DoubleType> buildDouble(BioEngineOutputArray array, int[] tensorDimOrder)
    {
        if (!array.getDType().toLowerCase().equals("float64") && !array.getDType().toLowerCase().equals("fp64")
        		&& !array.getDType().toLowerCase().equals("double"))
            throw new IllegalArgumentException("Image is not of double type: " + array.getDType());
        DoubleBuffer flatArr = (DoubleBuffer) array.getArray();
        int[] tensorDims = array.getShape();
		final ImgFactory< DoubleType > factory = new CellImgFactory<>( new DoubleType(), 5 );
		long[] tensorSize = LongStream.range(0, tensorDimOrder.length).map(i -> tensorDims[(int) i]).toArray();
        final Img< DoubleType > tensor = factory.create( tensorSize );
        Cursor<DoubleType> tensorCursor = tensor.cursor();
        while (tensorCursor.hasNext()) {
        	tensorCursor.fwd();
        	long[] cursorPos = tensorCursor.positionAsLongArray();
        	int flatPos = IndexingUtils.multidimensionalIntoFlatIndex(cursorPos, tensorSize);
        	double val = flatArr.get(flatPos);
        	tensorCursor.get().set(val);
        }
		return tensor;
    }
}
