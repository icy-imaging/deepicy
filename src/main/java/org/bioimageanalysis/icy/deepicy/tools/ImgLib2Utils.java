package org.bioimageanalysis.icy.deepicy.tools;

import java.util.stream.IntStream;


import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.ImgLib2hapeUtils;

import net.imglib2.RandomAccess;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.Type;
import net.imglib2.type.numeric.integer.ByteType;
import net.imglib2.type.numeric.integer.IntType;
import net.imglib2.type.numeric.real.DoubleType;

/**
 * Class to handle {@link ImgLib2} operations, as mirroring or tiling
 * Utility class for {@link ImgLib2} objects.
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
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
    public static <T extends Type<T>> void copyNDArrayData(RandomAccessibleInterval<T> sourceNDArray, RandomAccessibleInterval<T> targetNDArray, int[] sourceOffset,
            int[] paddingBottomRight) {
        int[] sourceSize = getNDArraySizeArray(sourceNDArray);
        int[] size = getNDArraySizeArray(targetNDArray);
        // Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] newSourceOffset = IntStream.range(0, sourceOffset.length)
        		.map(i -> Math.min(sourceOffset[i], sourceSize[i] + paddingBottomRight[i] - size[i]))
        		.toArray();
        int[] internalSourceOffset = IntStream.range(0, sourceSize.length)
                .map(i -> Math.min(sourceSize[i], Math.max(0, newSourceOffset[i])))
                .toArray();
        int[] internalSize = IntStream.range(0, sourceSize.length)
                .map(i -> Math.max(0,
                        Math.min(newSourceOffset[i] + size[i], sourceSize[i]) - internalSourceOffset[i]))
                .toArray();

        RandomAccess<T> sourceRA = sourceNDArray.randomAccess();
        RandomAccess<T> targetRA = targetNDArray.randomAccess();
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
                        	
                        	for (int dim = 0; dim < sourceNDArray.dimensionsAsLongArray().length; dim ++) {
                        		sourceRA.setPosition(sourcePos[dim], dim);
                        		targetRA.setPosition(targetPos[dim], dim);
                        	}
                        	targetRA.get().set(sourceRA.get());
                        }
                    }
                }
            }
        }
    }

    /**
     * Creates an array containing the size of the given {@link NDArray}.
     * It is the same as teh shape
     * 
     * @param s
     *        Target NDArray
     * @return int array with the shape of the NDArray
     */
    public static <T extends Type<T>> int[] getNDArraySizeArray(RandomAccessibleInterval<T> s)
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
    public static <T extends Type<T>> void fillNDArrayAt(RandomAccessibleInterval<T> resultNDArray, RandomAccessibleInterval<T> patchNDArray, int[] resultOffset,
            int[] paddingFront, int[] areaOfInterestSize)
    {
    	int[] sourceSize = getNDArraySizeArray(patchNDArray);
    	int[] finalSize = getNDArraySizeArray(resultNDArray);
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
        fillRAI(patchNDArray, resultNDArray, paddingFront5D, newPaddingFront,
        			areaOfInterestSize5D, sourceSize5D, finalSize5D);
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
    private static <T extends Type<T>> void fillRAI(RandomAccessibleInterval<T> patchNDArray, RandomAccessibleInterval<T> resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
        RandomAccess<T> sourceRA = patchNDArray.randomAccess();
        RandomAccess<T> targetRA = resultNDArray.randomAccess();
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
                                            	for (int dim = 0; dim < patchNDArray.dimensionsAsLongArray().length; dim ++) {
                                            		sourceRA.setPosition(sourcePos[dim], dim);
                                            		targetRA.setPosition(targetPos[dim], dim);
                                            	}
                                            	targetRA.get().set(sourceRA.get());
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
        resultNDArray.data().setData(targetArr);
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
    public static void addMirrorToPatchNDArray(INDArray inputNDArr, INDArray patchNDArr,
            int[] newPatchStart, int[][] padding) {
    	int[] patchSize = getNDArraySizeArray(patchNDArr);
    	int[] imSize = getNDArraySizeArray(inputNDArr);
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
        mirrorNDArray5D(patchNDArr, to5DFillWith1(patchSize),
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
    private static void mirrorNDArray5D(INDArray patchNDArr, int[] patchSize, int[] paddingFront, int[] paddingBack)
    {
    	if (patchNDArr.dataType() == DataType.FLOAT) {
    		float[] targetArr = patchNDArr.data().asFloat();
	    	for (int d = 0; d < patchSize.length; d ++) {
	        	mirrorAlongFrontPaddingOfDFloat(targetArr, patchSize, paddingFront, paddingBack, d);
	        	mirrorAlongBackPaddingOfDFloat(targetArr, patchSize, paddingFront, paddingBack, d);
	    	}
	    	patchNDArr.data().setData(targetArr);
    	} else if (patchNDArr.dataType() == DataType.DOUBLE) {
    		double[] targetArr = patchNDArr.data().asDouble();
	    	for (int d = 0; d < patchSize.length; d ++) {
	        	mirrorAlongFrontPaddingOfDDouble(targetArr, patchSize, paddingFront, paddingBack, d);
	        	mirrorAlongBackPaddingOfDDouble(targetArr, patchSize, paddingFront, paddingBack, d);
	    	}
	    	patchNDArr.data().setData(targetArr);
    	} else if (patchNDArr.dataType() == DataType.INT32) {
    		int[] targetArr = patchNDArr.data().asInt();
	    	for (int d = 0; d < patchSize.length; d ++) {
	        	mirrorAlongFrontPaddingOfDInt(targetArr, patchSize, paddingFront, paddingBack, d);
	        	mirrorAlongBackPaddingOfDInt(targetArr, patchSize, paddingFront, paddingBack, d);
	    	}
	    	patchNDArr.data().setData(targetArr);
    	} else if (patchNDArr.dataType() == DataType.INT64) {
    		long[] targetArr = patchNDArr.data().asLong();
	    	for (int d = 0; d < patchSize.length; d ++) {
	        	mirrorAlongFrontPaddingOfDLong(targetArr, patchSize, paddingFront, paddingBack, d);
	        	mirrorAlongBackPaddingOfDLong(targetArr, patchSize, paddingFront, paddingBack, d);
	    	}
	    	patchNDArr.data().setData(targetArr);
    	} else if (patchNDArr.dataType() == DataType.INT8) {
    		byte[] targetArr = patchNDArr.data().asBytes();
	    	for (int d = 0; d < patchSize.length; d ++) {
	        	mirrorAlongFrontPaddingOfDByte(targetArr, patchSize, paddingFront, paddingBack, d);
	        	mirrorAlongBackPaddingOfDByte(targetArr, patchSize, paddingFront, paddingBack, d);
	    	}
	    	patchNDArr.data().setData(targetArr);
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ icy.type.DataType.DOUBLE.toString() + ", " + icy.type.DataType.BYTE.toString() + ", "
					+ icy.type.DataType.UINT.toString() + ", " + icy.type.DataType.FLOAT.toString() + ", "
					+ icy.type.DataType.INT.toString() + ", " + icy.type.DataType.LONG.toString() + ".");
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
    private static void mirrorAlongFrontPaddingOfDFloat(float[] targetArr, int[] patchSize, 
    				int[] paddingFront, int[] paddingBack, int d) {
    	int[] arrayNoDim = IntStream.range(0, patchSize.length).filter(i -> i != d).toArray();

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

    		                int targetPos = getFlatPosOfNDArray(dims[0], dims[1], dims[2], dims[3], dims[4], patchSize);
    		                int sourcePos = getFlatPosOfNDArray(dimM[0], dimM[1], dimM[2], dimM[3], dimM[4], patchSize);
    		                targetArr[targetPos] = targetArr[sourcePos];
    		    		}
    	    		}
        		}
    		}
    	}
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
    private static void mirrorAlongBackPaddingOfDFloat(float[] targetArr, int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
    	int[] paddingBackStart = IntStream.range(0, patchSize.length)
    			.map(i -> patchSize[i] - paddingBack[i]).toArray();
    	int[] arrayNoDim = IntStream.range(0, patchSize.length).filter(i -> i != d).toArray();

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

    		                int targetPos = getFlatPosOfNDArray(dims[0], dims[1], dims[2], dims[3], dims[4], patchSize);
    		                int sourcePos = getFlatPosOfNDArray(dimM[0], dimM[1], dimM[2], dimM[3], dimM[4], patchSize);
    		                targetArr[targetPos] = targetArr[sourcePos];
    		    		}
    	    		}
        		}
    		}
    	}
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
    
    /**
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
    public static int getFlatPosOfNDArray(int d0, int d1, int d2, int d3, int d4, int[] size){
    	int flatPos = 
    			d0 * (size[1] * size[2] * size[3] * size[4])
    			+ d1 * (size[2] * size[3] * size[4])
    			+ d2 * (size[3] * size[4])
    			+ d3 * (size[4])
    			+ d4;
    	return flatPos;
    }
    
    /**
     * Method to overwrite an INDArray with the data contained in a Number array
     * @param arr
     * 	the data to be written in the NDArray
     * @param ndArray
     * 	the INDArray to be overwritten
     * @return the overwritten INDArray
     * @throws IllegalArgumentExceptionif the data type of the INDArray is not supported
     */
    public static INDArray overwriteNDArray(byte[] arr, INDArray ndArray) throws IllegalArgumentException {
    	if (ndArray.dataType() == DataType.INT64) {
    		ndArray.data().setData(ByteArrayUtils.convertIntoSignedInt64(arr));
    	} else if (ndArray.dataType() == DataType.FLOAT) {
    		ndArray.data().setData(ByteArrayUtils.convertIntoSignedFloat32(arr));
    	} else if (ndArray.dataType() == DataType.INT32) {
    		ndArray.data().setData(ByteArrayUtils.convertIntoSignedInt32(arr));
    	} else if (ndArray.dataType() == DataType.INT8) {
    		ndArray.data().setData(arr);
    	} else if (ndArray.dataType() == DataType.DOUBLE) {
    		ndArray.data().setData(ByteArrayUtils.convertIntoSignedFloat64(arr));
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ icy.type.DataType.DOUBLE.toString() + ", " + icy.type.DataType.BYTE.toString() + ", "
					+ icy.type.DataType.UINT.toString() + ", " + icy.type.DataType.FLOAT.toString() + ", "
					+ icy.type.DataType.INT.toString() + ", " + icy.type.DataType.LONG.toString() + ".");
    	}
    	return ndArray;
    }

    /**
     * MEthod that creates an NDArray patch of a given size and data type.
     * @param ndarray
     * 	original INDArray from where the tiles will be extracted. It is needed
     * 	because the NDAmanager associated to every INDArray has to be the same
     * @param patchSize
     * 	size of the tile
     * @return anNDArray filled with zeros with the wanted shape
     */
	public static INDArray createZerosNDArraySameDType(INDArray ndarray, int[] patchSize) {
		INDArray out = Nd4j.zeros(ndarray.dataType(), ImgLib2hapeUtils.fromArray(patchSize));
		return out;
	}

	/**
	 * Converts an NDArray into the wanted type. This method creates a new NDArray and closes
	 * the previous one
	 * @param ndarray
	 * 	the NDArray to be converted
	 * @param type
	 * 	the target data type of the array
	 * @return the NDArray of the wanted data type
	 */
	public static void convertToType(INDArray ndarray, String type) throws IllegalArgumentException {
		if (type.toLowerCase().equals("int64")) {
    		ndarray.castTo(DataType.INT64);
    	} else if (type.toLowerCase().equals("float32") || type.toLowerCase().equals("float")) {
    		ndarray.castTo(DataType.FLOAT);
    	} else if (type.toLowerCase().equals("int32") || type.toLowerCase().equals("int")) {
    		ndarray.castTo(DataType.INT32);
    	} else if (type.toLowerCase().equals("int8") || type.toLowerCase().equals("byte")) {
    		ndarray.castTo(DataType.INT8);
    	} else if (type.toLowerCase().equals("float64") || type.toLowerCase().equals("double")) {
    		ndarray.castTo(DataType.DOUBLE);
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ icy.type.DataType.DOUBLE.toString() + ", " + icy.type.DataType.BYTE.toString() + ", "
					+ icy.type.DataType.UINT.toString() + ", " + icy.type.DataType.FLOAT.toString() + ", "
					+ icy.type.DataType.INT.toString() + ", " + icy.type.DataType.LONG.toString() + ".");
    	}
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
