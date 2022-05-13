package org.bioimageanalysis.icy.deepicy.tools;

import java.util.stream.IntStream;

import org.nd4j.linalg.api.buffer.DataType;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import icy.main.Icy;
import icy.sequence.Sequence;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.Nd4jShapeUtils;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.Nd4jToSequence;

/**
 * Class that makes the same thing that {@link SequenceUtils} but for {@link INDArray} so arrays can be used
 * in the execution.
 * This class handles mirroring and tiling for NDArrays
 * Utility class for {@link INDArray} objects.
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
 */

// TODO improve efficiency and code repetition regarding the data types
public final class Nd4jUtils
{

    private Nd4jUtils()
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
    public static void copyNDArrayData(INDArray sourceNDArray, INDArray targetNDArray, int[] sourceOffset,
            int[] paddingBottomRight)
    {
    	if (sourceNDArray.dataType() == DataType.INT64) {
    		copyNDArrayDataLong(sourceNDArray, targetNDArray, sourceOffset,
            paddingBottomRight);
    	} else if (sourceNDArray.dataType() == DataType.FLOAT) {
    		copyNDArrayDataFloat(sourceNDArray, targetNDArray, sourceOffset,
    	            paddingBottomRight);
    	} else if (sourceNDArray.dataType() == DataType.INT32) {
    		copyNDArrayDataInt(sourceNDArray, targetNDArray, sourceOffset,
    	            paddingBottomRight);
    	} else if (sourceNDArray.dataType() == DataType.INT8) {
    		copyNDArrayDataByte(sourceNDArray, targetNDArray, sourceOffset,
    	            paddingBottomRight);
    	} else if (sourceNDArray.dataType() == DataType.DOUBLE) {
    		copyNDArrayDataDouble(sourceNDArray, targetNDArray, sourceOffset,
    	            paddingBottomRight);
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ icy.type.DataType.DOUBLE.toString() + ", " + icy.type.DataType.BYTE.toString() + ", "
					+ icy.type.DataType.UINT.toString() + ", " + icy.type.DataType.FLOAT.toString() + ", "
					+ icy.type.DataType.INT.toString() + ", " + icy.type.DataType.LONG.toString() + ".");
    	}
    }
    
    private static void copyNDArrayDataLong(INDArray sourceNDArray, INDArray targetNDArray, int[] sourceOffset,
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

        long[] arr = sourceNDArray.data().asLong();
        long[] targetArr = targetNDArray.data().asLong();
        int[] internalSourceOffset5D = to5DFillWith0(internalSourceOffset);
        int[] newSourceOffset5D = to5DFillWith0(newSourceOffset);
        int[] internalSize5D = to5DFillWith1(internalSize);
        int[] size5D = to5DFillWith1(size);
        int[] sourceSize5D = to5DFillWith1(sourceSize);
        for (int d0 = internalSourceOffset5D[0]; d0 < internalSourceOffset5D[0] + internalSize5D[0]; d0++)
        {
            for (int d1 = internalSourceOffset5D[1]; d1 < internalSourceOffset5D[1] + internalSize5D[1]; d1++)
            {
                for (int d2 = internalSourceOffset5D[2]; d2 < internalSourceOffset5D[2] + internalSize5D[2]; d2++)
                {
                    for (int d3 = internalSourceOffset5D[3]; d3 < internalSourceOffset5D[3] + internalSize5D[3]; d3++)
                    {
                        for (int d4 = internalSourceOffset5D[4]; d4 < internalSourceOffset5D[4] + internalSize5D[4]; d4++)
                        {
                        	int d0T = d0 - newSourceOffset5D[0]; int d1T = d1 - newSourceOffset5D[1];
                        	int d2T = d2 - newSourceOffset5D[2]; int d3T = d3 - newSourceOffset5D[3];
                        	int d4T = d4 - newSourceOffset5D[4];

                        	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                        	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, size5D);
                        	targetArr[flatTargetPos] = arr[flatSourcePos];
                        }
                    }
                }
            }
        }
        targetNDArray.data().setData(targetArr);
    }
    
    private static void copyNDArrayDataFloat(INDArray sourceNDArray, INDArray targetNDArray, int[] sourceOffset,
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

        float[] arr = sourceNDArray.data().asFloat();
        float[] targetArr = targetNDArray.data().asFloat();
        int[] internalSourceOffset5D = to5DFillWith0(internalSourceOffset);
        int[] newSourceOffset5D = to5DFillWith0(newSourceOffset);
        int[] internalSize5D = to5DFillWith1(internalSize);
        int[] size5D = to5DFillWith1(size);
        int[] sourceSize5D = to5DFillWith1(sourceSize);
        for (int d0 = internalSourceOffset5D[0]; d0 < internalSourceOffset5D[0] + internalSize5D[0]; d0++)
        {
            for (int d1 = internalSourceOffset5D[1]; d1 < internalSourceOffset5D[1] + internalSize5D[1]; d1++)
            {
                for (int d2 = internalSourceOffset5D[2]; d2 < internalSourceOffset5D[2] + internalSize5D[2]; d2++)
                {
                    for (int d3 = internalSourceOffset5D[3]; d3 < internalSourceOffset5D[3] + internalSize5D[3]; d3++)
                    {
                        for (int d4 = internalSourceOffset5D[4]; d4 < internalSourceOffset5D[4] + internalSize5D[4]; d4++)
                        {
                        	int d0T = d0 - newSourceOffset5D[0]; int d1T = d1 - newSourceOffset5D[1];
                        	int d2T = d2 - newSourceOffset5D[2]; int d3T = d3 - newSourceOffset5D[3];
                        	int d4T = d4 - newSourceOffset5D[4];

                        	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                        	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, size5D);
                        	targetArr[flatTargetPos] = arr[flatSourcePos];
                        }
                    }
                }
            }
        }
        targetNDArray.data().setData(targetArr);
    }
    
    private static void copyNDArrayDataDouble(INDArray sourceNDArray, INDArray targetNDArray, int[] sourceOffset,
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

        double[] arr = sourceNDArray.data().asDouble();
        double[] targetArr = targetNDArray.data().asDouble();
        int[] internalSourceOffset5D = to5DFillWith0(internalSourceOffset);
        int[] newSourceOffset5D = to5DFillWith0(newSourceOffset);
        int[] internalSize5D = to5DFillWith1(internalSize);
        int[] size5D = to5DFillWith1(size);
        int[] sourceSize5D = to5DFillWith1(sourceSize);
        for (int d0 = internalSourceOffset5D[0]; d0 < internalSourceOffset5D[0] + internalSize5D[0]; d0++)
        {
            for (int d1 = internalSourceOffset5D[1]; d1 < internalSourceOffset5D[1] + internalSize5D[1]; d1++)
            {
                for (int d2 = internalSourceOffset5D[2]; d2 < internalSourceOffset5D[2] + internalSize5D[2]; d2++)
                {
                    for (int d3 = internalSourceOffset5D[3]; d3 < internalSourceOffset5D[3] + internalSize5D[3]; d3++)
                    {
                        for (int d4 = internalSourceOffset5D[4]; d4 < internalSourceOffset5D[4] + internalSize5D[4]; d4++)
                        {
                        	int d0T = d0 - newSourceOffset5D[0]; int d1T = d1 - newSourceOffset5D[1];
                        	int d2T = d2 - newSourceOffset5D[2]; int d3T = d3 - newSourceOffset5D[3];
                        	int d4T = d4 - newSourceOffset5D[4];

                        	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                        	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, size5D);
                        	targetArr[flatTargetPos] = arr[flatSourcePos];
                        }
                    }
                }
            }
        }
        targetNDArray.data().setData(targetArr);
    }
    
    private static void copyNDArrayDataByte(INDArray sourceNDArray, INDArray targetNDArray, int[] sourceOffset,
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

        byte[] arr = sourceNDArray.data().asBytes();
        byte[] targetArr = targetNDArray.data().asBytes();
        int[] internalSourceOffset5D = to5DFillWith0(internalSourceOffset);
        int[] newSourceOffset5D = to5DFillWith0(newSourceOffset);
        int[] internalSize5D = to5DFillWith1(internalSize);
        int[] size5D = to5DFillWith1(size);
        int[] sourceSize5D = to5DFillWith1(sourceSize);
        for (int d0 = internalSourceOffset5D[0]; d0 < internalSourceOffset5D[0] + internalSize5D[0]; d0++)
        {
            for (int d1 = internalSourceOffset5D[1]; d1 < internalSourceOffset5D[1] + internalSize5D[1]; d1++)
            {
                for (int d2 = internalSourceOffset5D[2]; d2 < internalSourceOffset5D[2] + internalSize5D[2]; d2++)
                {
                    for (int d3 = internalSourceOffset5D[3]; d3 < internalSourceOffset5D[3] + internalSize5D[3]; d3++)
                    {
                        for (int d4 = internalSourceOffset5D[4]; d4 < internalSourceOffset5D[4] + internalSize5D[4]; d4++)
                        {
                        	int d0T = d0 - newSourceOffset5D[0]; int d1T = d1 - newSourceOffset5D[1];
                        	int d2T = d2 - newSourceOffset5D[2]; int d3T = d3 - newSourceOffset5D[3];
                        	int d4T = d4 - newSourceOffset5D[4];

                        	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                        	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, size5D);
                        	targetArr[flatTargetPos] = arr[flatSourcePos];
                        }
                    }
                }
            }
        }
        targetNDArray.data().setData(targetArr);
    }
    
    private static void copyNDArrayDataInt(INDArray sourceNDArray, INDArray targetNDArray, int[] sourceOffset,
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

        int[] arr = sourceNDArray.data().asInt();
        int[] targetArr = targetNDArray.data().asInt();
        int[] internalSourceOffset5D = to5DFillWith0(internalSourceOffset);
        int[] newSourceOffset5D = to5DFillWith0(newSourceOffset);
        int[] internalSize5D = to5DFillWith1(internalSize);
        int[] size5D = to5DFillWith1(size);
        int[] sourceSize5D = to5DFillWith1(sourceSize);
        for (int d0 = internalSourceOffset5D[0]; d0 < internalSourceOffset5D[0] + internalSize5D[0]; d0++)
        {
            for (int d1 = internalSourceOffset5D[1]; d1 < internalSourceOffset5D[1] + internalSize5D[1]; d1++)
            {
                for (int d2 = internalSourceOffset5D[2]; d2 < internalSourceOffset5D[2] + internalSize5D[2]; d2++)
                {
                    for (int d3 = internalSourceOffset5D[3]; d3 < internalSourceOffset5D[3] + internalSize5D[3]; d3++)
                    {
                        for (int d4 = internalSourceOffset5D[4]; d4 < internalSourceOffset5D[4] + internalSize5D[4]; d4++)
                        {
                        	int d0T = d0 - newSourceOffset5D[0]; int d1T = d1 - newSourceOffset5D[1];
                        	int d2T = d2 - newSourceOffset5D[2]; int d3T = d3 - newSourceOffset5D[3];
                        	int d4T = d4 - newSourceOffset5D[4];

                        	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                        	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, size5D);
                        	targetArr[flatTargetPos] = arr[flatSourcePos];
                        }
                    }
                }
            }
        }
        targetNDArray.data().setData(targetArr);
    }

    /**
     * Creates an array containing the size of the given {@link NDArray}.
     * It is the same as teh shape
     * 
     * @param s
     *        Target NDArray
     * @return int array with the shape of the NDArray
     */
    public static int[] getNDArraySizeArray(INDArray s)
    {
    	long[] longShape = s.shape();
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
    public static void fillNDArrayAt(INDArray resultNDArray, INDArray patchNDArray, int[] resultOffset,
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
        if (patchNDArray.dataType() == DataType.INT8) {
        	fillByte(patchNDArray, resultNDArray, paddingFront5D, newPaddingFront,
        			areaOfInterestSize5D, sourceSize5D, finalSize5D);
        } else if (patchNDArray.dataType() == DataType.FLOAT) {
        	fillFloat32(patchNDArray, resultNDArray, paddingFront5D, newPaddingFront,
        			areaOfInterestSize5D, sourceSize5D, finalSize5D);
        } else if (patchNDArray.dataType() == DataType.INT64) {
        	fillInt64(patchNDArray, resultNDArray, paddingFront5D, newPaddingFront,
        			areaOfInterestSize5D, sourceSize5D, finalSize5D);
        } else if (patchNDArray.dataType() == DataType.DOUBLE) {
        	fillFloat64(patchNDArray, resultNDArray, paddingFront5D, newPaddingFront,
        			areaOfInterestSize5D, sourceSize5D, finalSize5D);
        } else {
        	new IllegalArgumentException("");
        }
    }
    
    /**
     * Fill nd4j array with data from another array with the data type byte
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
    private static void fillByte(INDArray patchNDArray, INDArray resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
        int d4T, d3T, d2T, d1T, d0T;
        int d4, d3, d2, d1, d0;
        byte[] arr = patchNDArray.data().asBytes();
        byte[] targetArr = resultNDArray.data().asBytes();
        
        for (d0 = paddingFront5D[0]; d0 < paddingFront5D[0] + areaOfInterestSize5D[0]; d0++)
        {
            d0T = newPaddingFront[0] + d0 - paddingFront5D[0];
            if (d0T >= 0 && d0T < finalSize5D[4])
            {
                for (d1 = paddingFront5D[1]; d1 < paddingFront5D[1] + areaOfInterestSize5D[1]; d1++)
                {
                    d1T = newPaddingFront[1] + d1 - paddingFront5D[1];
                    if (d1T >= 0 && d1T < finalSize5D[1])
                    {
                        for (d2 = paddingFront5D[2]; d2 < paddingFront5D[2] + areaOfInterestSize5D[2]; d2++)
                        {
                            d2T = newPaddingFront[2] + d2 - paddingFront5D[2];
                            if (d2T >= 0 && d2T < finalSize5D[2])
                            {
                                for (d3 = paddingFront5D[3]; d3 < paddingFront5D[3] + areaOfInterestSize5D[3]; d3++)
                                {
                                    d3T = newPaddingFront[3] + d3 - paddingFront5D[3];
                                    if (d3T >= 0 && d3T < finalSize5D[3])
                                    {
                                        for (d4 = paddingFront5D[4]; d4 < paddingFront5D[4] + areaOfInterestSize5D[4]; d4++)
                                        {
                                            d4T = newPaddingFront[4] + d4 - paddingFront5D[4];
                                            if (d4T >= 0 && d4T < finalSize5D[4])
                                            {
                                            	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                                            	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, finalSize5D);
                                            	targetArr[flatTargetPos] = arr[flatSourcePos];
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
    private static void fillFloat32(INDArray patchNDArray, INDArray resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
        int d4T, d3T, d2T, d1T, d0T;
        int d4, d3, d2, d1, d0;
        float[] arr = patchNDArray.data().asFloat();
        float[] targetArr = resultNDArray.data().asFloat();
        
        for (d0 = paddingFront5D[0]; d0 < paddingFront5D[0] + areaOfInterestSize5D[0]; d0++)
        {
            d0T = newPaddingFront[0] + d0 - paddingFront5D[0];
            if (d0T >= 0 && d0T < finalSize5D[0])
            {
                for (d1 = paddingFront5D[1]; d1 < paddingFront5D[1] + areaOfInterestSize5D[1]; d1++)
                {
                    d1T = newPaddingFront[1] + d1 - paddingFront5D[1];
                    if (d1T >= 0 && d1T < finalSize5D[1])
                    {
                        for (d2 = paddingFront5D[2]; d2 < paddingFront5D[2] + areaOfInterestSize5D[2]; d2++)
                        {
                            d2T = newPaddingFront[2] + d2 - paddingFront5D[2];
                            if (d2T >= 0 && d2T < finalSize5D[2])
                            {
                                for (d3 = paddingFront5D[3]; d3 < paddingFront5D[3] + areaOfInterestSize5D[3]; d3++)
                                {
                                    d3T = newPaddingFront[3] + d3 - paddingFront5D[3];
                                    if (d3T >= 0 && d3T < finalSize5D[3])
                                    {
                                        for (d4 = paddingFront5D[4]; d4 < paddingFront5D[4] + areaOfInterestSize5D[4]; d4++)
                                        {
                                            d4T = newPaddingFront[4] + d4 - paddingFront5D[4];
                                            if (d4T >= 0 && d4T < finalSize5D[4])
                                            {
                                            	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                                            	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, finalSize5D);
                                            	targetArr[flatTargetPos] = arr[flatSourcePos];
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
     * Fill nd4j array with data from another array with the data type float 64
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
    private static void fillFloat64(INDArray patchNDArray, INDArray resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
        int d4T, d3T, d2T, d1T, d0T;
        int d4, d3, d2, d1, d0;
        double[] arr = patchNDArray.data().asDouble();
        double[] targetArr = resultNDArray.data().asDouble();
        
        for (d0 = paddingFront5D[0]; d0 < paddingFront5D[0] + areaOfInterestSize5D[0]; d0++)
        {
            d0T = newPaddingFront[0] + d0 - paddingFront5D[0];
            if (d0T >= 0 && d0T < finalSize5D[4])
            {
                for (d1 = paddingFront5D[1]; d1 < paddingFront5D[1] + areaOfInterestSize5D[1]; d1++)
                {
                    d1T = newPaddingFront[1] + d1 - paddingFront5D[1];
                    if (d1T >= 0 && d1T < finalSize5D[1])
                    {
                        for (d2 = paddingFront5D[2]; d2 < paddingFront5D[2] + areaOfInterestSize5D[2]; d2++)
                        {
                            d2T = newPaddingFront[2] + d2 - paddingFront5D[2];
                            if (d2T >= 0 && d2T < finalSize5D[2])
                            {
                                for (d3 = paddingFront5D[3]; d3 < paddingFront5D[3] + areaOfInterestSize5D[3]; d3++)
                                {
                                    d3T = newPaddingFront[3] + d3 - paddingFront5D[3];
                                    if (d3T >= 0 && d3T < finalSize5D[3])
                                    {
                                        for (d4 = paddingFront5D[4]; d4 < paddingFront5D[4] + areaOfInterestSize5D[4]; d4++)
                                        {
                                            d4T = newPaddingFront[4] + d4 - paddingFront5D[4];
                                            if (d4T >= 0 && d4T < finalSize5D[4])
                                            {
                                            	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                                            	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, finalSize5D);
                                            	targetArr[flatTargetPos] = arr[flatSourcePos];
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
     * Fill nd4j array with data from another array with the data type int64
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
    private static void fillInt64(INDArray patchNDArray, INDArray resultNDArray, int[] paddingFront5D,
    		int[] newPaddingFront, int[] areaOfInterestSize5D, int[] sourceSize5D, int[] finalSize5D) {
        int d4T, d3T, d2T, d1T, d0T;
        int d4, d3, d2, d1, d0;
        long[] arr = patchNDArray.data().asLong();
        long[] targetArr = resultNDArray.data().asLong();
        
        for (d0 = paddingFront5D[0]; d0 < paddingFront5D[0] + areaOfInterestSize5D[0]; d0++)
        {
            d0T = newPaddingFront[0] + d0 - paddingFront5D[0];
            if (d0T >= 0 && d0T < finalSize5D[4])
            {
                for (d1 = paddingFront5D[1]; d1 < paddingFront5D[1] + areaOfInterestSize5D[1]; d1++)
                {
                    d1T = newPaddingFront[1] + d1 - paddingFront5D[1];
                    if (d1T >= 0 && d1T < finalSize5D[1])
                    {
                        for (d2 = paddingFront5D[2]; d2 < paddingFront5D[2] + areaOfInterestSize5D[2]; d2++)
                        {
                            d2T = newPaddingFront[2] + d2 - paddingFront5D[2];
                            if (d2T >= 0 && d2T < finalSize5D[2])
                            {
                                for (d3 = paddingFront5D[3]; d3 < paddingFront5D[3] + areaOfInterestSize5D[3]; d3++)
                                {
                                    d3T = newPaddingFront[3] + d3 - paddingFront5D[3];
                                    if (d3T >= 0 && d3T < finalSize5D[3])
                                    {
                                        for (d4 = paddingFront5D[4]; d4 < paddingFront5D[4] + areaOfInterestSize5D[4]; d4++)
                                        {
                                            d4T = newPaddingFront[4] + d4 - paddingFront5D[4];
                                            if (d4T >= 0 && d4T < finalSize5D[4])
                                            {
                                            	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize5D);
                                            	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, finalSize5D);
                                            	targetArr[flatTargetPos] = arr[flatSourcePos];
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
    private static void mirrorAlongFrontPaddingOfDInt(int[] targetArr, int[] patchSize, 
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
    private static void mirrorAlongBackPaddingOfDInt(int[] targetArr, int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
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
    private static void mirrorAlongFrontPaddingOfDDouble(double[] targetArr, int[] patchSize, 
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
    private static void mirrorAlongBackPaddingOfDDouble(double[] targetArr, int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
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
    private static void mirrorAlongFrontPaddingOfDLong(long[] targetArr, int[] patchSize, 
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
    private static void mirrorAlongBackPaddingOfDLong(long[] targetArr, int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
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
    private static void mirrorAlongFrontPaddingOfDByte(byte[] targetArr, int[] patchSize, 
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
    private static void mirrorAlongBackPaddingOfDByte(byte[] targetArr, int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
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
		INDArray out = Nd4j.zeros(ndarray.dataType(), Nd4jShapeUtils.fromArray(patchSize));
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
	public static INDArray convertToType(INDArray ndarray, String type) throws IllegalArgumentException {
		if (type.toLowerCase().equals("int64")) {
			return convertToType(ndarray, DataType.INT64);
    	} else if (type.toLowerCase().equals("float32") || type.toLowerCase().equals("float")) {
			return convertToType(ndarray, DataType.FLOAT);
    	} else if (type.toLowerCase().equals("int32") || type.toLowerCase().equals("int")) {
			return convertToType(ndarray, DataType.INT32);
    	} else if (type.toLowerCase().equals("int8") || type.toLowerCase().equals("byte")) {
			return convertToType(ndarray, DataType.INT8);
    	} else if (type.toLowerCase().equals("float64") || type.toLowerCase().equals("double")) {
			return convertToType(ndarray, DataType.DOUBLE);
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ icy.type.DataType.DOUBLE.toString() + ", " + icy.type.DataType.BYTE.toString() + ", "
					+ icy.type.DataType.UINT.toString() + ", " + icy.type.DataType.FLOAT.toString() + ", "
					+ icy.type.DataType.INT.toString() + ", " + icy.type.DataType.LONG.toString() + ".");
    	}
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
	public static INDArray convertToType(INDArray ndarray, DataType type) throws IllegalArgumentException {
		INDArray newNDArray;
		if (type == DataType.INT64) {
			long[] arr = ndarray.data().asLong();
			ndarray.data().setData(new long[] {0});
			ndarray.data().destroy();
			ndarray.close();
			newNDArray = Nd4j.create(arr, ndarray.shape(), ndarray.dataType());
		} else if (type == DataType.FLOAT) {
			float[] arr = ndarray.data().asFloat();
			ndarray.data().setData(new float[] {0});
			ndarray.data().destroy();
			ndarray.close();
			newNDArray = Nd4j.create(arr, ndarray.shape(), ndarray.dataType());
		} else if (type == DataType.INT32) {
			int[] arr = ndarray.data().asInt();
			ndarray.data().setData(new int[] {0});
			ndarray.data().destroy();
			ndarray.close();
			newNDArray = Nd4j.create(arr, ndarray.shape(), ndarray.dataType());
		} else if (type == DataType.INT8) {
			byte[] arr = ndarray.data().asBytes();
			ndarray.data().setData(new byte[] {0});
			ndarray.data().destroy();
			ndarray.close();
			newNDArray = Nd4j.create(arr, ndarray.shape(), ndarray.dataType());
		} else if (type == DataType.DOUBLE) {
			double[] arr = ndarray.data().asDouble();
			ndarray.data().setData(new double[] {0});
			ndarray.data().destroy();
			ndarray.close();
			newNDArray = Nd4j.create(arr, ndarray.shape(), ndarray.dataType());
		} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ icy.type.DataType.DOUBLE.toString() + ", " + icy.type.DataType.BYTE.toString() + ", "
					+ icy.type.DataType.UINT.toString() + ", " + icy.type.DataType.FLOAT.toString() + ", "
					+ icy.type.DataType.INT.toString() + ", " + icy.type.DataType.LONG.toString() + ".");
    	}
		return newNDArray;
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
