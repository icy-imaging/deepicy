package org.bioimageanalysis.icy.deepicy.tools;

import java.util.Arrays;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.ImgLib2ToSequence;

import icy.main.Icy;
import icy.sequence.Sequence;
import net.imglib2.Cursor;
import net.imglib2.RandomAccess;
import net.imglib2.RandomAccessible;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.Img;
import net.imglib2.img.ImgFactory;
import net.imglib2.img.cell.CellImgFactory;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.real.FloatType;
import net.imglib2.util.Util;
import net.imglib2.view.IntervalView;
import net.imglib2.view.Views;
import net.imglib2.IterableInterval;
import net.imglib2.IterableRealInterval;
import net.imglib2.loops.LoopBuilder;

/**
 * Class to handle {@link ImgLib2} operations, as mirroring or tiling
 * Utility class for {@link ImgLib2} objects.
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
 * 
 * TODO adopt imglib2
 */

public final class ImgLib2Utils
{

    private ImgLib2Utils()
    {
    }

    /**
     * Copies values from source to target NDArrays starting at the source offset position as the origin in target NDArrays and taking the given size. This
     * method assumes the target NDArray is already initialized with all the needed space.
     * 
     * @param sourceNDArray
     *        Source data INDArray.
     * @param targetNDArray
     *        Target INDArray.
     * @param newSourceOffset
     *        Position in source sequence to start the copy from. Must be of length 5.
     * @param paddingBottomRight
     *        the size of the padding at the bottom or right sides for the special case
     *        of the last patch at which some extra memory can be saved
     */
    public static <T extends Type<T>> void copyRaiData(RandomAccessibleInterval<T> sourceNDArray, RandomAccessibleInterval<T> targetNDArray, int[] sourceOffset,
            int[] paddingBottomRight) {
        long[] sourceSize = sourceNDArray.dimensionsAsLongArray();
        long[] targetSize = targetNDArray.dimensionsAsLongArray();
        // Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        long[] newSourceOffset = LongStream.range(0, sourceOffset.length)
        		.map(i -> Math.min(sourceOffset[(int) i], sourceSize[(int) i] + paddingBottomRight[(int) i] - targetSize[(int) i]))
        		.toArray();
        long[] internalSourceOffset = LongStream.range(0, sourceSize.length)
                .map(i -> Math.min(sourceSize[(int) i], Math.max(0, newSourceOffset[(int) i])))
                .toArray();
        long[] internalSize = LongStream.range(0, sourceSize.length)
                .map(i -> Math.max(0,
                        Math.min(newSourceOffset[(int) i] + targetSize[(int) i], sourceSize[(int) i]) - internalSourceOffset[(int) i]))
                .toArray();
        long[] targetRaiStart = LongStream.range(0, sourceSize.length)
        			.map(i -> internalSourceOffset[(int) i] - newSourceOffset[(int) i]).toArray();
        IntervalView<T> sourceTile = Views.offsetInterval( sourceNDArray, internalSourceOffset, internalSize );
        IntervalView<T> targetTile = Views.offsetInterval( targetNDArray, targetRaiStart, internalSize );
        LoopBuilder.setImages( sourceTile, targetTile )
				.multiThreaded()
				.forEachPixel( (i, j) -> j.set( i ) );
        Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(targetNDArray, "bcyx"));
    }

    /**
     * Creates an array containing the size of the given {@link NDArray}.
     * It is the same as teh shape
     * 
     * @param s
     *        Target NDArray
     * @return int array with the shape of the NDArray
     */
    public static <T extends Type<T>> int[] getRaiSizeArray(RandomAccessibleInterval<T> s)
    {
    	long[] longShape = s.dimensionsAsLongArray();
    	int nDims = longShape.length;
    	int[] intShape = new int[longShape.length];
    	for (int i = 0; i < nDims; i ++)
    		intShape[i] = (int) longShape[i];
        return intShape;
    }

    /**
     * Uses the {@code patchSequence} to fill the {@code resultSequence} at the {@code resultOffset} position. The copied interval in the patch is given by the
     * {@code patchOffset} and the {@code patchSize}.</br>
     * 
     * @param resultNDArray
     *        The sequence where the data is pasted at.
     * @param patchNDArray
     *        The sequence where the data is copied from.
     * @param newResultOffset
     *        The position in the result sequence where the data is pasted.
     * @param patchOffset5D
     *        The position in the patch sequence where the copy starts.
     * @param areaOfInterestSize5D
     *        The length on each axis to be copied from the patch sequence.
     *        This size only corresponds to the area of interest, the pixels
     *        corresponding to padding are left out
     */
    public static <T extends Type<T>> void fillRaiAt(RandomAccessibleInterval<T> resultNDArray, RandomAccessibleInterval<T> patchNDArray, int[] resultOffset,
            int[] paddingFront, int[] areaOfInterestSize)
    {
        //Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(patchNDArray, "bcyx"));
        //IntervalView<T> test = Views.offsetInterval(patchNDArray, new long[] {0,0,0,0}, new long[] {1,2,512, 512});
        //Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(test, "bcyx"));
        long[] finalSize = resultNDArray.dimensionsAsLongArray();
    	// Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        long[] newPaddingFront = LongStream.range(0, resultOffset.length)
        		.map(i -> Math.min(resultOffset[(int) i], finalSize[(int) i] - areaOfInterestSize[(int) i]))
        		.toArray();        
        long[] startSource = LongStream.range(0, paddingFront.length)
        		.map(i -> newPaddingFront[(int)i] < 0 ? -1 * newPaddingFront[(int)i] + paddingFront[(int)i]
        												: paddingFront[(int)i]).toArray();
        long[] startTarget = LongStream.range(0, paddingFront.length)
        		.map(i -> Math.max(0, newPaddingFront[(int) i])).toArray();
        long[] endTarget = LongStream.range(0, paddingFront.length)
        		.map(i -> Math.min(finalSize[(int) i], newPaddingFront[(int) i] + areaOfInterestSize[(int) i]))
        		.toArray();
        long[] intervalSize = LongStream.range(0, paddingFront.length)
        		.map(i -> endTarget[(int) i] - startTarget[(int) i]).toArray();

        //final ImgFactory< T > factory = ((Img<T>) patchNDArray).factory();
        //final ImgFactory< FloatType > factory = Util.getArrayOrCellImgFactory( patchNDArray, new FloatType() );
        final ImgFactory< FloatType > factory = new CellImgFactory<>( new FloatType(), 5 );
        final Img< T > outputImg = (Img<T>) factory.create( new long[] {1,2,512,512} );
		/*
		IntervalView<T> resultInterval = Views.offsetInterval(outputImg, startTarget, intervalSize);
        IntervalView<T> patchInterval = Views.offsetInterval(patchNDArray, startSource, intervalSize);
        Cursor<T> cursorInput = patchInterval.cursor();
        Cursor<T> cursorOutput = resultInterval.cursor();
    	System.out.println("patch" + Arrays.toString(cursorInput.positionAsDoubleArray()));
    	System.out.println("result" + Arrays.toString(cursorOutput.positionAsDoubleArray()));

		while ( cursorInput.hasNext() && cursorOutput.hasNext())
		{
        	// move both cursors forward by one pixel
			cursorInput.fwd();
        	cursorOutput.fwd();
        	
			// set the value of this pixel of the output image to the same as the input,
			// every Type supports T.set( T type )
        	
        	cursorOutput.get().set( cursorInput.get() );
		}
        Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(outputImg, "bcyx"));
        LoopBuilder.setImages( patchInterval, resultInterval )
							.multiThreaded()
							.forEachPixel( (i, j) -> {
								j.set( i );
							});
        System.out.print(false);
        */
		int channelPos = 1;
        int nChannels = (int) intervalSize[channelPos];
        intervalSize[channelPos] = 1;
    	startTarget[channelPos] = 0;
    	startSource[channelPos] = 0;
        for (int ii = 0; ii < nChannels; ii ++) {
        	startTarget[channelPos] = ii;
        	startSource[channelPos] = ii;
            IntervalView<T> resultInterval = Views.offsetInterval(outputImg, startTarget, intervalSize);
            IntervalView<T> patchInterval = Views.offsetInterval(patchNDArray, startSource, intervalSize);
            LoopBuilder.setImages( patchInterval, resultInterval )
    							.multiThreaded()
    							.forEachPixel( (i, j) -> j.set( i ) );
        	Sequence aa = ImgLib2ToSequence.build(resultInterval, "bcyx");
        	aa.setName("result: " + ii);
        	Sequence bb = ImgLib2ToSequence.build(patchInterval, "bcyx");
        	bb.setName("patch: " + ii);
            //Icy.getMainInterface().addSequence(aa);
            //Icy.getMainInterface().addSequence(bb);
        }
        Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(outputImg, "bcyx"));
    } 
	/**
	 * Copy from a source that is just RandomAccessible to an IterableInterval. Latter one defines
	 * size and location of the copy operation. It will query the same pixel locations of the
	 * IterableInterval in the RandomAccessible. It is up to the developer to ensure that these
	 * coordinates match.
	 *
	 * Note that both, input and output could be Views, Img or anything that implements
	 * those interfaces.
	 *
	 * @param source - a RandomAccess as source that can be infinite
	 * @param target - an IterableInterval as target
	 */
	public static < T extends Type< T > > void copy( final RandomAccessible< T > source,
		final IterableInterval< T > target )
	{
		// create a cursor that automatically localizes itself on every move
		Cursor< T > targetCursor = target.localizingCursor();
		RandomAccess< T > sourceRandomAccess = source.randomAccess();
 
		// iterate over the input cursor
		while ( targetCursor.hasNext())
		{
			// move input cursor forward
			targetCursor.fwd();
 
			// set the output cursor to the position of the input cursor
			sourceRandomAccess.setPosition( targetCursor );
 
			// set the value of this pixel of the output image, every Type supports T.set( T type )
			targetCursor.get().set( sourceRandomAccess.get() );
		}
	}

    /**
     * Takes the {@code INDArray} and adds a mirror on the areas out of the patch (specified by patchStart and patchSize). Boundaries are checked with both
     * the input and the patch sequences. The result is added to the {@code patchSequence}.</br>
     * 
     * @param inputNDArr
     *        The INDArray the patch was taken from.
     * @param patchNDArr
     *        The patch extracted from the input INDArray.
     * @param newPatchStart
     *        The patch position in the input INDArray. First array start of the 
     *        front padding and second array, start of the back.
     * @param patchSize
     *        The patch size without any padding (the output patch size).
     */
    public static <T extends Type<T>> void addMirrorToPatchRai(RandomAccessibleInterval<T> inputNDArr, RandomAccessibleInterval<T> patchNDArr,
            int[] newPatchStart, int[][] padding) {
    	long[] patchSize = patchNDArr.dimensionsAsLongArray();
    	long[] imSize = inputNDArr.dimensionsAsLongArray();
    	// Recalculate when the patch starts w.r.t. the source image for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        long[] patchStart = LongStream.range(0, newPatchStart.length)
        		.map(i -> Math.min(newPatchStart[(int) i], imSize[(int) i] + padding[1][(int) i] - patchSize[(int) i]))
        		.toArray();
        long[] paddingFront = LongStream.range(0, patchStart.length)
        						.map(i -> patchStart[(int) i] < 0 ? patchStart[(int) i] * -1 : 0).toArray();
        long[] startInterval = LongStream.range(0, patchStart.length)
				.map(i -> -1 * paddingFront[(int) i]).toArray();
        Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(patchNDArr, "bcyx"));
        patchNDArr = Views.offsetInterval( Views.expandMirrorDouble(inputNDArr, paddingFront), 
        									startInterval, patchNDArr.dimensionsAsLongArray());
        Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(patchNDArr, "bcyx"));
        
    }
    
    /** TODO remove
     * Method to obtain the index of a position in a flat array obtained from an NDArray
     * @param d0
     * 	the position along axis 0
     * @param d1
     * 	the position along axis 1
     * @param d2
     * 	the position along axis 2
     * @param d3
     * 	the position along axis 3
     * @param d4
     * 	the position along axis 4
     * @param size
     * 	the size of the NDArray per dimension
     * @return the position on a flat array obtained from an NDArray
     */
    public static int getFlatPosOfArray(int d0, int d1, int d2, int d3, int d4, int[] size){
    	int flatPos = 
    			d0 * (size[1] * size[2] * size[3] * size[4])
    			+ d1 * (size[2] * size[3] * size[4])
    			+ d2 * (size[3] * size[4])
    			+ d3 * (size[4])
    			+ d4;
    	return flatPos;
    }
	
	/**
	 * Obtain a flat index position from a multidimensional index position
	 * @param ind
	 * 	the multidimensional indexes
	 * @param size
	 * 	size of the tensor
	 * @return the index of the position as if it was a flat array
	 */
	public static int multidimensionalIntoFlatIndex(int[] ind, int[] size){
		int flat = 0;
		for (int i = 0; i < ind.length; i ++) {
			int inter = ind[i];
			for (int j = i + 1; j < size.length; j ++)
				inter *= size[j];
			flat += inter;
		}
    	return flat;
	}
	
	/**
	 * Create a copy of the int array but with 5 dimension. The difference in dimensions
	 * is compensated by 0s
	 * @param arr
	 * 	the array to be extended
	 * @return array extended with zeros
	 */
	public static int[] to5DFillWith0(int[] arr) {
		int[] nArr = new int[5];
		for (int i = 0; i < arr.length; i ++)
			nArr[i] = arr[i];
		return nArr;
	}
	
	/**
	 * Create a copy of the int array but with 5 dimension. The difference in dimensions
	 * is compensated by 1s
	 * @param arr
	 * 	the array to be extended
	 * @return array extended with ones
	 */
	public static int[] to5DFillWith1(int[] arr) {
		int[] nArr = new int[] {1, 1, 1, 1, 1};
		for (int i = 0; i < arr.length; i ++)
			nArr[i] = arr[i];
		return nArr;
	}
}
