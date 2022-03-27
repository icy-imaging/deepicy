package org.bioimageanalysis.icy.deepicy.tools;

import java.nio.Buffer;
import java.util.stream.IntStream;

import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.types.Shape;

/**
 * TCODO class that makes the same thing that SequenceUtils but for Arrays, so arrays can be used
 *  in the execution
 * Utility class for {@link NDArray} objects.
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
 */
public final class ArrayUtils
{

    private ArrayUtils()
    {
    }

    /**
     * Copies values from source to target NDArrays starting at the source offset position as the origin in target NDArrays and taking the given size. This
     * method assumes the target NDArray is already initialized with all the needed space.
     * 
     * @param sourceNDArray
     *        Source data NDArray.
     * @param targetNDArray
     *        Target NDArray.
     * @param newSourceOffset
     *        Position in source sequence to start the copy from. Must be of length 5.
     * @param paddingBottomRight
     *        the size of the padding at the bottom or right sides for the special case
     *        of the last patch at which some extra memory can be saved
     */
    public static void copySequenceData(NDArray sourceNDArray, NDArray targetNDArray, int[] sourceOffset,
            int[] paddingBottomRight)
    {
        int[] sourceSize = getSequenceSizeArray(sourceNDArray);
        int[] size = getSequenceSizeArray(targetNDArray);
        // Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] newSourceOffset = IntStream.range(0, sourceOffset.length)
        		.map(i -> Math.min(sourceOffset[i], sourceSize[i] + paddingBottomRight[i] - size[i]))
        		.toArray();
        int[] internalSourceOffset = IntStream.range(0, sourceSize.length)
                .map(i -> Math.min(sourceSize[i], Math.max(0, newSourceOffset[i])))
                .toArray();
        int[] internalTargetOffset = IntStream.range(0, sourceSize.length)
                .map(i -> internalSourceOffset[i] - newSourceOffset[i])
                .toArray();
        int[] internalSize = IntStream.range(0, sourceSize.length)
                .map(i -> Math.max(0,
                        Math.min(newSourceOffset[i] + size[i], sourceSize[i]) - internalSourceOffset[i]))
                .toArray();

        Number[] arr = sourceNDArray.toArray();
        Number[] targetArr = targetNDArray.toArray();
        for (int d0 = internalSourceOffset[0]; d0 < internalSourceOffset[0] + internalSize[0]; d0++)
        {
            for (int d1 = internalSourceOffset[1]; d1 < internalSourceOffset[1] + internalSize[1]; d1++)
            {
                for (int d2 = internalSourceOffset[2]; d2 < internalSourceOffset[2] + internalSize[2]; d2++)
                {
                    for (int d3 = internalSourceOffset[3]; d3 < internalSourceOffset[3] + internalSize[3]; d3++)
                    {
                        for (int d4 = internalSourceOffset[4]; d4 < internalSourceOffset[4] + internalSize[4]; d4++)
                        {
                        	int d0T = d0 - newSourceOffset[0]; int d1T = d1 - newSourceOffset[1];
                        	int d2T = d2 - newSourceOffset[2]; int d3T = d3 - newSourceOffset[3];
                        	int d4T = d4 - newSourceOffset[4];
                        	
                        	int flatSourcePos = 
                        			d0 * (sourceSize[1] * sourceSize[2] * sourceSize[3] * sourceSize[4])
                        			+ d1 * (sourceSize[2] * sourceSize[3] * sourceSize[4])
                        			+ d2 * (sourceSize[3] * sourceSize[4])
                        			+ d3 * (sourceSize[4])
                        			+ d4;
                        	int flatTargetPos = 
                        			d0T * (size[1] * size[2] * size[3] * size[4])
                        			+ d1T * (size[2] * size[3] * size[4])
                        			+ d2T * (size[3] * size[4])
                        			+ d3T * (size[4])
                        			+ d4T;
                            targetArr[flatTargetPos] = arr[flatSourcePos];
                        }
                    }
                }
            }
        }
        Buffer
        targetNDArray.set(Buffer.targetArr);
    }

    /**
     * Creates an array containing the 5-dimensional size of the given sequence.
     * 
     * @param s
     *        Target NDArray
     * @return Array of length 5 containing the dims along x,y,c,z and b
     */
    public static int[] getSequenceSizeArray(NDArray s)
    {
    	Shape shape = s.getShape();
    	int nDims = shape.dimension();
    	long[] longShape = shape.getShape();
    	int[] intShape = new int[5];
    	for (int i = 0; i < nDims; i ++)
    		intShape[i] = (int) longShape[i];
        return intShape;
    }

    /**
     * Uses the {@code patchSequence} to fill the {@code resultSequence} at the {@code resultOffset} position. The copied interval in the patch is given by the
     * {@code patchOffset} and the {@code patchSize}.</br>
     * <b>Note:</b> The changes on the result sequence are not commited. Please call the {@link Sequence#dataChanged()} when done with the resultSequence.
     * 
     * @param resultNDArray
     *        The sequence where the data is pasted at.
     * @param patchNDArray
     *        The sequence where the data is copied from.
     * @param newResultOffset
     *        The position in the result sequence where the data is pasted.
     * @param patchOffset
     *        The position in the patch sequence where the copy starts.
     * @param areaOfInterestSize
     *        The length on each axis to be copied from the patch sequence.
     *        This size only corresponds to the area of interest, the pixels
     *        corresponding to padding are left out
     */
    public static void fillSequenceAt(NDArray resultNDArray, NDArray patchNDArray, int[] resultOffset,
            int[] patchOffset, int[] areaOfInterestSize)
    {
    	int[] sourceSize = getSequenceSizeArray(patchNDArray);
    	int[] finalSize = getSequenceSizeArray(resultNDArray);
    	// Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] newResultOffset = IntStream.range(0, resultOffset.length)
        		.map(i -> Math.min(resultOffset[i], finalSize[i] - areaOfInterestSize[i]))
        		.toArray();
        int d4T, d3T, d2T, d1T, d0T;
        int d4, d3, d2, d1, d0;
        Number[] arr = patchNDArray.toArray();
        Number[] targetArr = resultNDArray.toArray();
        for (d0 = patchOffset[4]; d0 < patchOffset[4] + areaOfInterestSize[4]; d0++)
        {
            d0T = newResultOffset[4] + d0 - patchOffset[4];
            if (d0T >= 0 && d0T < finalSize[4])
            {
                for (d1 = patchOffset[3]; d1 < patchOffset[3] + areaOfInterestSize[3]; d1++)
                {
                    d1T = newResultOffset[3] + d1 - patchOffset[3];
                    if (d1T >= 0 && d1T < finalSize[3])
                    {
                        for (d2 = patchOffset[2]; d2 < patchOffset[2] + areaOfInterestSize[2]; d2++)
                        {
                            d2T = newResultOffset[2] + d2 - patchOffset[2];
                            if (d2T >= 0 && d2T < finalSize[2])
                            {
                                for (d3 = patchOffset[1]; d3 < patchOffset[1] + areaOfInterestSize[1]; d3++)
                                {
                                    d3T = newResultOffset[1] + d3 - patchOffset[1];
                                    if (d3T >= 0 && d3T < finalSize[1])
                                    {
                                        for (d4 = patchOffset[0]; d4 < patchOffset[0] + areaOfInterestSize[0]; d4++)
                                        {
                                            d4T = newResultOffset[0] + d4 - patchOffset[0];
                                            if (d4T >= 0 && d4T < finalSize[0])
                                            {

                                            	int flatSourcePos = 
                                            			d0 * (sourceSize[1] * sourceSize[2] * sourceSize[3] * sourceSize[4])
                                            			+ d1 * (sourceSize[2] * sourceSize[3] * sourceSize[4])
                                            			+ d2 * (sourceSize[3] * sourceSize[4])
                                            			+ d3 * (sourceSize[4])
                                            			+ d4;
                                            	int flatTargetPos = 
                                            			d0T * (finalSize[1] * finalSize[2] * finalSize[3] * finalSize[4])
                                            			+ d1T * (finalSize[2] * finalSize[3] * finalSize[4])
                                            			+ d2T * (finalSize[3] * finalSize[4])
                                            			+ d3T * (finalSize[4])
                                            			+ d4T;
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
    }

    /**
     * Takes the {@code inputSequence} and adds a mirror on the areas out of the patch (specified by patchStart and patchSize). Boundaries are checked with both
     * the input and the patch sequences. The result is added to the {@code patchSequence}.</br>
     * <b>Note:</b> The changes made to the patch are not committed. Please call {@link Sequence#dataChanged()} when changed.
     * 
     * @param inputSequence
     *        The sequence the patch was taken from.
     * @param patchSequence
     *        The patch extracted from the input sequence.
     * @param patchStart
     *        The patch position in the input sequence.
     * @param patchSize
     *        The patch size without any padding (the output patch size).
     */
    public static void addMirrorToPatchSequence(Sequence inputSequence, Sequence patchSequence,
            int[] newPatchStart, int[][] padding)
    {
    	int[] patchSize = getSequenceSizeArray(patchSequence);
    	int[] imSize = getSequenceSizeArray(inputSequence);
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
        SequenceCursor patchCursorWrite = new SequenceCursor(patchSequence);
        SequenceCursor patchCursorRead = new SequenceCursor(patchSequence);
        for (int t = 0; t < patchSize[4]; t++)
        {
            for (int c = 0; c < patchSize[2]; c++)
            {
                mirrorSequenceCube(patchCursorRead, patchCursorWrite, patchSize, paddingFront, paddingBack, t, c);
            }
        }
        patchCursorWrite.commitChanges();
    }

    private static void mirrorSequenceCube(SequenceCursor patchCursorRead, SequenceCursor patchCursorWrite,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int t, int c)
    {
        int paddingBackStartZ = patchSize[3] - paddingBack[3];
        // top Z padding
        for (int z = 0; z < paddingFront[3]; z++)
        {
            mirrorSequencePlane(patchCursorRead, patchCursorWrite, patchSize, paddingFront, paddingBack, z, t,
                    c, mirrorPosition(z, paddingFront[3], paddingBackStartZ));
        }

        // internal Z padding
        for (int z = paddingFront[3]; z < paddingBackStartZ; z++)
        {
            mirrorSequencePlane(patchCursorRead, patchCursorWrite, patchSize, paddingFront, paddingBack, z, t, c, z);
        }

        // bottom Z padding
        for (int z = paddingBackStartZ; z < patchSize[3]; z++)
        {
            mirrorSequencePlane(patchCursorRead, patchCursorWrite, patchSize, paddingFront, paddingBack, z, t,
                    c, mirrorPosition(z, paddingFront[3], paddingBackStartZ));
        }
    }

    private static void mirrorSequencePlane(SequenceCursor patchCursorRead, SequenceCursor patchCursorWrite,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int z, int t, int c, int mirrorZ)
    {
        int paddingBackStartY = patchSize[1] - paddingBack[1];
        int paddingBackStartX = patchSize[0] - paddingBack[0];

        // front Y padding
        for (int j = 0; j < paddingFront[1]; j++)
        {
            int mirrorY = mirrorPosition(j, paddingFront[1], paddingBackStartY);
            // left X padding
            for (int i = 0; i < paddingFront[0]; i++)
            {
                int mirrorX = mirrorPosition(i, paddingFront[0], paddingBackStartX);
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(mirrorX, mirrorY, mirrorZ, t, c));
            }

            // center X padding
            for (int i = paddingFront[0]; i < paddingBackStartX; i++)
            {
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(i, mirrorY, mirrorZ, t, c));
            }

            // right X padding
            for (int i = paddingBackStartX; i < patchSize[0]; i++)
            {
                int mirrorX = mirrorPosition(i, paddingFront[0], paddingBackStartX);
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(mirrorX, mirrorY, mirrorZ, t, c));
            }
        }

        // center Y padding
        for (int j = paddingFront[1]; j < paddingBackStartY; j++)
        {
            // left X padding
            for (int i = 0; i < paddingFront[0]; i++)
            {
                int mirrorX = mirrorPosition(i, paddingFront[0], paddingBackStartX);
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(mirrorX, j, mirrorZ, t, c));
            }

            // right X padding
            for (int i = paddingBackStartX; i < patchSize[0]; i++)
            {
                int mirrorX = mirrorPosition(i, paddingFront[0], paddingBackStartX);
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(mirrorX, j, mirrorZ, t, c));
            }

        }
        // back Y padding
        for (int j = paddingBackStartY; j < patchSize[1]; j++)
        {
            int mirrorY = mirrorPosition(j, paddingFront[1], paddingBackStartY);
            // left X padding
            for (int i = 0; i < paddingFront[0]; i++)
            {
                int mirrorX = mirrorPosition(i, paddingFront[0], paddingBackStartX);
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(mirrorX, mirrorY, mirrorZ, t, c));
            }

            // center X padding
            for (int i = paddingFront[0]; i < paddingBackStartX; i++)
            {
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(i, mirrorY, mirrorZ, t, c));
            }

            // right X padding
            for (int i = paddingBackStartX; i < patchSize[0]; i++)
            {
                int mirrorX = mirrorPosition(i, paddingFront[0], paddingBackStartX);
                patchCursorWrite.set(i, j, z, t, c,
                        patchCursorRead.get(mirrorX, mirrorY, mirrorZ, t, c));
            }
        }
    }

    private static int mirrorPosition(int pos, int frontPaddingStart, int backPaddingStart)
    {
        if (pos < frontPaddingStart)
        {
            int period = backPaddingStart - frontPaddingStart; // valid interval length
            int length = (frontPaddingStart - pos); // distance from front padding
            length = length < 0 ? (-length) + 1 : length;
            length = length % ((2 * period) - 1); // Reduce to 2 x period
            length = (length >= period) ? 2 * period - length : length; // invert if >= period
            return frontPaddingStart + length;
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
}
