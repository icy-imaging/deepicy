package org.bioimageanalysis.icy.deepicy.tools;

import java.util.stream.IntStream;
import java.util.stream.LongStream;

import net.imglib2.Cursor;
import net.imglib2.RandomAccess;
import net.imglib2.RandomAccessible;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.real.FloatType;
import net.imglib2.util.Util;
import net.imglib2.view.IntervalView;
import net.imglib2.view.Views;
import net.imglib2.IterableInterval;
import net.imglib2.img.array.ArrayImg;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.img.basictypeaccess.array.FloatArray;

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
        long[] size = targetNDArray.dimensionsAsLongArray();
        // Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        long[] newSourceOffset = LongStream.range(0, sourceOffset.length)
        		.map(i -> Math.min(sourceOffset[(int) i], sourceSize[(int) i] + paddingBottomRight[(int) i] - size[(int) i]))
        		.toArray();
        long[] internalSourceOffset = LongStream.range(0, sourceSize.length)
                .map(i -> Math.min(sourceSize[(int) i], Math.max(0, newSourceOffset[(int) i])))
                .toArray();
        long[] internalSize = LongStream.range(0, sourceSize.length)
                .map(i -> Math.max(0,
                        Math.min(newSourceOffset[(int) i] + size[(int) i], sourceSize[(int) i]) - internalSourceOffset[(int) i]))
                .toArray();
        long[] targetRaiStart = LongStream.range(0, sourceSize.length)
        			.map(i -> internalSourceOffset[(int) i] - newSourceOffset[(int) i]).toArray();
        IntervalView<T> sourceTile = Views.offsetInterval( sourceNDArray, internalSourceOffset, internalSize );
        IntervalView<T> targetTile = Views.offsetInterval( targetNDArray, targetRaiStart, internalSize );

    	double[] sourceArr = Util.asDoubleArray((Iterable<? extends RealType<?>>) sourceNDArray); //RaiArrayUtils.floatArray((RandomAccessibleInterval<FloatType>) sourceNDArray);
    	double[] targetArr = Util.asDoubleArray((Iterable<? extends RealType<?>>) targetNDArray); //RaiArrayUtils.floatArray((RandomAccessibleInterval<FloatType>) targetNDArray);
    	int[] sourceSize5D = to5DFillWith1(sourceSize);
    	int[] targetSize5D = to5DFillWith1(size);
        int[] internalSourceOffset5D = to5DFillWith0(internalSourceOffset);
        int[] newSourceOffset5D = to5DFillWith0(newSourceOffset);
        int[] internalSize5D = to5DFillWith1(internalSize);
        int[] sourcePos = new int[5];
        int[] targetPos = new int[5];
        for (sourcePos[0] = internalSourceOffset5D[0]; sourcePos[0] < internalSourceOffset5D[0] + internalSize5D[0]; sourcePos[0]++)
        {
            for (sourcePos[1] = internalSourceOffset5D[1]; sourcePos[1] < internalSourceOffset5D[1] + internalSize5D[1]; sourcePos[1]++)
            {
                for (sourcePos[2] = internalSourceOffset5D[2]; sourcePos[2] < internalSourceOffset5D[2] + internalSize5D[2]; sourcePos[2]++)
                {
                    for (sourcePos[3] = internalSourceOffset5D[3]; sourcePos[3] < internalSourceOffset5D[3] + internalSize5D[3]; sourcePos[3]++)
                    {
                        for (sourcePos[4] = internalSourceOffset5D[4]; sourcePos[4] < internalSourceOffset5D[4] + internalSize5D[4]; sourcePos[4]++)
                        {
                        	for (int i = 0; i < sourcePos.length; i ++)
                        		targetPos[i] = sourcePos[i] - newSourceOffset5D[i];

                        	int flatSourcePos = multidimensionalIntoFlatIndex(sourcePos, sourceSize5D);
                        	int flatTargetPos = multidimensionalIntoFlatIndex(targetPos, targetSize5D);
                        	targetArr[flatTargetPos] = sourceArr[flatSourcePos];
                        }
                    }
                }
            }
        }
        if (!(targetNDArray instanceof ArrayImg) && !(((ArrayImg<FloatType, ?>) targetNDArray).update(null) instanceof FloatArray))
        	targetNDArray = (RandomAccessibleInterval<T>) ArrayImgs.doubles(targetArr, targetNDArray.dimensionsAsLongArray());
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
    	int[] sourceSize = getRaiSizeArray(patchNDArray);
    	int[] finalSize = getRaiSizeArray(resultNDArray);
    	// Transform all the arrays into 5 dimensions to standarize them
    	int[] sourceSize5D = to5DFillWith1(sourceSize);
    	int[] finalSize5D = to5DFillWith1(finalSize);
    	int[] resultOffset5D = to5DFillWith0(resultOffset);
    	int[] areaOfInterestSize5D = to5DFillWith1(areaOfInterestSize);
    	int[] paddingFront5D = to5DFillWith0(paddingFront);
    	// Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] newPaddingFront = IntStream.range(0, resultOffset5D.length)
        		.map(i -> Math.min(resultOffset5D[i], finalSize5D[i] - areaOfInterestSize5D[i]))
        		.toArray();        

        //Icy.getMainInterface().addSequence(ImgLib2ToSequence.build(resultNDArray, "bcyx"));
        fillRaiFromOtherRai(patchNDArray, resultNDArray, paddingFront5D, newPaddingFront,
        			areaOfInterestSize5D, sourceSize5D, finalSize5D);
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
    
    /** TODO
     * TODO
     * TODO creating new images with the arrays is too inefficient
     * Fill nd4j array with data from another array with the data type float32
     * @param patchNDArray
     * 	where the data is taken
     * @param resultNDArray
     * 	the object to be overwritten
     * @param paddingFront5D
     * 	data to know when to start copying
     * @param newPaddingFront
     * 	data to know when to start copying
     * @param areaOfInterestSize5D
     * 	the size to be copied
     * @param sourceSize5D
     * 	size of the source
     * @param finalSize5D
     * 	size of the target
     */
    private static <T extends Type<T>> void fillRaiFromOtherRai(RandomAccessibleInterval<T> patchNDArray, RandomAccessibleInterval<T> resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
    	double[] sourceArr = Util.asDoubleArray((Iterable<? extends RealType<?>>) patchNDArray);
    	double[] targetArr = Util.asDoubleArray((Iterable<? extends RealType<?>>) resultNDArray);
        int[] sourcePos = new int[5];
        int[] targetPos = new int[5];
        for (sourcePos[0] = paddingFront5D[0]; sourcePos[0] < paddingFront5D[0] + areaOfInterestSize5D[0]; sourcePos[0]++)
        {
        	targetPos[0] = newPaddingFront[0] + sourcePos[0] - paddingFront5D[0];
            if (targetPos[0] >= 0 && targetPos[0] < finalSize5D[0])
            {
                for (sourcePos[1] = paddingFront5D[1]; sourcePos[1] < paddingFront5D[1] + areaOfInterestSize5D[1]; sourcePos[1]++)
                {
                	targetPos[1] = newPaddingFront[1] + sourcePos[1] - paddingFront5D[1];
                    if (targetPos[1] >= 0 && targetPos[1] < finalSize5D[1])
                    {
                        for (sourcePos[2] = paddingFront5D[2]; sourcePos[2] < paddingFront5D[2] + areaOfInterestSize5D[2]; sourcePos[2]++)
                        {
                        	targetPos[2] = newPaddingFront[2] + sourcePos[2] - paddingFront5D[2];
                            if (targetPos[2] >= 0 && targetPos[2] < finalSize5D[2])
                            {
                                for (sourcePos[3] = paddingFront5D[3]; sourcePos[3] < paddingFront5D[3] + areaOfInterestSize5D[3]; sourcePos[3]++)
                                {
                                	targetPos[3] = newPaddingFront[3] + sourcePos[3] - paddingFront5D[3];
                                    if (targetPos[3] >= 0 && targetPos[3] < finalSize5D[3])
                                    {
                                        for (sourcePos[4] = paddingFront5D[4]; sourcePos[4] < paddingFront5D[4] + areaOfInterestSize5D[4]; sourcePos[4]++)
                                        {
                                        	targetPos[4] = newPaddingFront[4] + sourcePos[4] - paddingFront5D[4];
                                            if (targetPos[4] >= 0 && targetPos[4] < finalSize5D[4])
                                            {
                                            	int flatSourcePos = multidimensionalIntoFlatIndex(sourcePos, sourceSize5D);
                                            	int flatTargetPos = multidimensionalIntoFlatIndex(targetPos, finalSize5D);
                                            	targetArr[flatTargetPos] = sourceArr[flatSourcePos];

                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!(resultNDArray instanceof ArrayImg) && !(((ArrayImg<FloatType, ?>) resultNDArray).update(null) instanceof FloatArray))
            resultNDArray = (RandomAccessibleInterval<T>) ArrayImgs.doubles(targetArr, resultNDArray.dimensionsAsLongArray());
    }
    
    /**
     * Fill nd4j array with data from another array with the data type float32
     * @param patchNDArray
     * 	where the data is taken
     * @param resultNDArray
     * 	the object to be overwritten
     * @param paddingFront5D
     * 	data to know when to start copying
     * @param newPaddingFront
     * 	data to know when to start copying
     * @param areaOfInterestSize5D
     * 	the size to be copied
     * @param sourceSize5D
     * 	size of the source
     * @param finalSize5D
     * 	size of the target
     */
    private static <T extends Type<T>> void fillRaiFromOtherRai2(RandomAccessibleInterval<T> patchNDArray, RandomAccessibleInterval<T> resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
        RandomAccess<T> sourceRA = patchNDArray.randomAccess();
        RandomAccess<T> targetRA = resultNDArray.randomAccess();
		//Cursor< T > targetCursor = ((IterableInterval< T >) resultNDArray).localizingCursor();
        int[] sourcePos = new int[5];
        int[] targetPos = new int[5];
        final long[] spos = new long[ sourceRA.numDimensions() ];
        final long[] tpos = new long[ sourceRA.numDimensions() ];
        for (sourcePos[0] = paddingFront5D[0]; sourcePos[0] < paddingFront5D[0] + areaOfInterestSize5D[0]; sourcePos[0]++)
        {
        	targetPos[0] = newPaddingFront[0] + sourcePos[0] - paddingFront5D[0];
            if (targetPos[0] >= 0 && targetPos[0] < finalSize5D[0])
            {
                for (sourcePos[1] = paddingFront5D[1]; sourcePos[1] < paddingFront5D[1] + areaOfInterestSize5D[1]; sourcePos[1]++)
                {
                	targetPos[1] = newPaddingFront[1] + sourcePos[1] - paddingFront5D[1];
                    if (targetPos[1] >= 0 && targetPos[1] < finalSize5D[1])
                    {
                        for (sourcePos[2] = paddingFront5D[2]; sourcePos[2] < paddingFront5D[2] + areaOfInterestSize5D[2]; sourcePos[2]++)
                        {
                        	targetPos[2] = newPaddingFront[2] + sourcePos[2] - paddingFront5D[2];
                            if (targetPos[2] >= 0 && targetPos[2] < finalSize5D[2])
                            {
                                for (sourcePos[3] = paddingFront5D[3]; sourcePos[3] < paddingFront5D[3] + areaOfInterestSize5D[3]; sourcePos[3]++)
                                {
                                	targetPos[3] = newPaddingFront[3] + sourcePos[3] - paddingFront5D[3];
                                    if (targetPos[3] >= 0 && targetPos[3] < finalSize5D[3])
                                    {
                                        for (sourcePos[4] = paddingFront5D[4]; sourcePos[4] < paddingFront5D[4] + areaOfInterestSize5D[4]; sourcePos[4]++)
                                        {
                                        	targetPos[4] = newPaddingFront[4] + sourcePos[4] - paddingFront5D[4];
                                            if (targetPos[4] >= 0 && targetPos[4] < finalSize5D[4])
                                            {
                                            	/*
                                            	for (int dim = 0; dim < patchNDArray.dimensionsAsLongArray().length; dim ++) {
                                            		sourceRA.setPosition(sourcePos[dim], dim);
                                            		targetRA.setPosition(targetPos[dim], dim);
                                            	}
                                            	*/
                                            	//System.out.println("Source " + Arrays.toString(sourceRA.positionAsLongArray()) + " -- Target " + Arrays.toString(targetRA.positionAsDoubleArray()));
                                            	for (int dim = 0; dim < patchNDArray.dimensionsAsLongArray().length; dim ++) {
                                            		spos[dim] = sourcePos[dim];
                                            		tpos[dim] = targetPos[dim];
                                            	}
                                            	//System.out.println("Source pos: " + Arrays.toString(spos) + " -- Target pos: " + Arrays.toString(tpos));
                                            	//sourceRA.setPosition(Point.wrap(tpos));
                                            	//targetRA.setPosition(Point.wrap(tpos));
                                            	T sPoint = sourceRA.setPositionAndGet(spos);
                                        		T tPoint = targetRA.setPositionAndGet(tpos);
                                        		tPoint.set(sPoint);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
    	int[] patchSize = getRaiSizeArray(patchNDArr);
    	int[] imSize = getRaiSizeArray(inputNDArr);
    	// Recalculate when the patch starts w.r.t. the source image for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] patchStart = IntStream.range(0, newPatchStart.length)
        		.map(i -> Math.min(newPatchStart[i], imSize[i] + padding[1][i] - patchSize[i]))
        		.toArray();
        int[] paddingFront = IntStream.range(0, patchStart.length)
        						.map(i -> patchStart[i] < 0 ? patchStart[i] * -1 : 0).toArray();
        int[] paddingBack = IntStream.range(0, patchStart.length)
							.map(i -> patchStart[i] + patchSize[i] > imSize[i] 
											? patchStart[i] + patchSize[i] - imSize[i] : 0).toArray();
        mirrorRai5D(patchNDArr, to5DFillWith1(patchSize),
        		to5DFillWith0(paddingFront), to5DFillWith0(paddingBack));
    }

    /**
     * Mirror a {@link INDArray} with 5 dimensions given some padding at the front and some padding at the back.
     * @param patchNDArr
     * 	the NDArray to be mirrored 
     * @param patchSize
     * 	total size of the patch (NDArray), including the part to be mirrored and the other one
     * @param paddingFront
     * 	pixels per dimension to be mirrored at the start of the NDArray (from x=0, y=0....)
     * @param paddingBack
     * 	pixels per dimension to be mirrored at the end of the NDArray (until x=patchSizeX, y=patchSizeY....)
     * 
     */
    private static <T extends Type<T>> void mirrorRai5D(RandomAccessibleInterval<T> patchNDArr, int[] patchSize, int[] paddingFront, int[] paddingBack)
    {
    	for (int d = 0; d < patchSize.length; d ++) {
        	mirrorAlongFrontPaddingOfD(patchNDArr, patchSize, paddingFront, paddingBack, d);
        	mirrorAlongBackPaddingOfD(patchNDArr, patchSize, paddingFront, paddingBack, d);
    	}
    }

    /**
     * Mirror a {@link NDArray} with 5 dimensions given some padding at the front and some padding at the back
     * This method is in charge of mirroring the front padding (the pixels at the beginning of the NDArray).
     * @param targetArr
     * 	the NDArray to be mirrored as a flat JAva Number array
     * @param patchSize
     * 	total size of the patch (NDArray), including the part to be mirrored and the other one
     * @param paddingFront
     * 	pixels per dimension to be mirrored at the start of the NDArray (from x=0, y=0....)
     * @param paddingBack
     * 	pixels per dimension to be mirrored at the end of the NDArray (until x=patchSizeX, y=patchSizeY....)
     * 
     */
    private static <T extends Type<T>> void mirrorAlongFrontPaddingOfD(RandomAccessibleInterval<T> targetArr, int[] patchSize, 
    				int[] paddingFront, int[] paddingBack, int d) {
    	int[] arrayNoDim = IntStream.range(0, patchSize.length).filter(i -> i != d).toArray();

    	double[] arr = Util.asDoubleArray((Iterable<? extends RealType<?>>) targetArr);
    	int[] dims = new int[5];
    	int[] dimM = new int[5];
    	
    	for (int d0 = 0; d0 < paddingFront[d];  d0 ++) {
    		dims[d] = d0;
    		dimM[d] = mirrorPosition(d0, paddingFront[d], patchSize[d] - paddingBack[d]);
    		
    		for (int d1 = 0; d1 < patchSize[arrayNoDim[0]];  d1 ++) {
        		dims[arrayNoDim[0]] = d1;
        		dimM[arrayNoDim[0]] = d1;
    			for (int d2 = 0; d2 < patchSize[arrayNoDim[1]];  d2 ++) {
    	    		dims[arrayNoDim[1]] = d2;
    	    		dimM[arrayNoDim[1]] = d2;
    				for (int d3 = 0; d3 < patchSize[arrayNoDim[2]];  d3 ++) {
    		    		dims[arrayNoDim[2]] = d3;
    		    		dimM[arrayNoDim[2]] = d3;
    					for (int d4 = 0; d4 < patchSize[arrayNoDim[3]];  d4 ++) {
    			    		dims[arrayNoDim[3]] = d4;
    			    		dimM[arrayNoDim[3]] = d4;
                        	
                        	int flatSourcePos = multidimensionalIntoFlatIndex(dimM, patchSize);
                        	int flatTargetPos = multidimensionalIntoFlatIndex(dims, patchSize);
                        	arr[flatTargetPos] = arr[flatSourcePos];
    		    		}
    	    		}
        		}
    		}
    	}
        if (!(targetArr instanceof ArrayImg) && !(((ArrayImg<FloatType, ?>) targetArr).update(null) instanceof FloatArray))
        	targetArr = (RandomAccessibleInterval<T>) ArrayImgs.doubles(arr, targetArr.dimensionsAsLongArray());
    }

    /**
     * Mirror a {@link NDArray} with 5 dimensions given some padding at the front and some padding at the back
     * This method is in charge of mirroring the back padding (the pixels at the end of the NDArray).
     * @param targetArr
     * 	the NDArray to be mirrored as a flat JAva Number array
     * @param patchSize
     * 	total size of the patch (NDArray), including the part to be mirrored and the other one
     * @param paddingFront
     * 	pixels per dimension to be mirrored at the start of the NDArray (from x=0, y=0....)
     * @param paddingBack
     * 	pixels per dimension to be mirrored at the end of the NDArray (until x=patchSizeX, y=patchSizeY....)
     * 
     */
    private static <T extends Type<T>> void mirrorAlongBackPaddingOfD(RandomAccessibleInterval<T> targetArr, int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
    	int[] paddingBackStart = IntStream.range(0, patchSize.length)
    			.map(i -> patchSize[i] - paddingBack[i]).toArray();
    	int[] arrayNoDim = IntStream.range(0, patchSize.length).filter(i -> i != d).toArray();

    	double[] arr = Util.asDoubleArray((Iterable<? extends RealType<?>>) targetArr);
    	int[] dims = new int[5];
    	int[] dimM = new int[5];
    	
    	for (int d0 = paddingBackStart[d]; d0 < paddingBackStart[d] + paddingBack[d];  d0 ++) {
    		dims[d] = d0;
    		dimM[d] = mirrorPosition(d0, paddingFront[d], paddingBackStart[d]);
    		
    		for (int d1 = 0; d1 < patchSize[arrayNoDim[0]];  d1 ++) {
        		dims[arrayNoDim[0]] = d1;
        		dimM[arrayNoDim[0]] = d1;
    			for (int d2 = 0; d2 < patchSize[arrayNoDim[1]];  d2 ++) {
    	    		dims[arrayNoDim[1]] = d2;
    	    		dimM[arrayNoDim[1]] = d2;
    				for (int d3 = 0; d3 < patchSize[arrayNoDim[2]];  d3 ++) {
    		    		dims[arrayNoDim[2]] = d3;
    		    		dimM[arrayNoDim[2]] = d3;
    					for (int d4 = 0; d4 < patchSize[arrayNoDim[3]];  d4 ++) {
    			    		dims[arrayNoDim[3]] = d4;
    			    		dimM[arrayNoDim[3]] = d4;
                        	
                        	int flatSourcePos = multidimensionalIntoFlatIndex(dimM, patchSize);
                        	int flatTargetPos = multidimensionalIntoFlatIndex(dims, patchSize);
                        	arr[flatTargetPos] = arr[flatSourcePos];
    		    		}
    	    		}
        		}
    		}
    	}
        if (!(targetArr instanceof ArrayImg) && !(((ArrayImg<FloatType, ?>) targetArr).update(null) instanceof FloatArray))
        	targetArr = (RandomAccessibleInterval<T>) ArrayImgs.doubles(arr, targetArr.dimensionsAsLongArray());
    }

    /**
     * Mirror the position along a certain axis in the same tensor. Find the source position
     * from which the target position will copy the value.
     * @param pos
     * 	position to be mirrored, target position
     * @param frontPaddingStart
     * 	number of pixels at the beginning of the tensor in the same dimension to be mirrored
     * @param backPaddingStart
     * 	number of pixels at the end of the tensor in the same dimension to be mirrored
     * @return the index of the source position along the axis
     */
    private static int mirrorPosition(int pos, int frontPaddingStart, int backPaddingStart)
    {
        if (pos < frontPaddingStart)
        {
            int period = backPaddingStart - frontPaddingStart; // valid interval length
            int length = (frontPaddingStart - pos); // distance from front padding
            length = length < 0 ? (-length) + 1 : length;
            length = length % ((2 * period) - 1); // Reduce to 2 x period
            length = (length >= period) ? 2 * period - length : length; // invert if >= period
            return frontPaddingStart + length - 1;
        }
        else if (pos >= backPaddingStart)
        {
            int period = backPaddingStart - frontPaddingStart; // valid interval length
            int length = pos - backPaddingStart; // distance from back padding
            length = length < 0 ? (-length) + 1 : length;
            length = length % ((2 * period) - 1); // Reduce to 2 x period
            length = (length >= period) ? 2 * period - 1 - length : length; // invert if >= period
            return (backPaddingStart - 1) - length;
        }
        else
        {
            return pos;
        }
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
