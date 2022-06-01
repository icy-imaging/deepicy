package org.bioimageanalysis.icy.deepicy.tools;

import java.util.stream.IntStream;

import icy.image.IcyBufferedImage;
import icy.sequence.Sequence;
import icy.sequence.SequenceCursor;
import icy.sequence.SequenceUtil;
import icy.type.DataType;

/**
 * Utility class for {@link Sequence} objects.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos GArcia Lopez de Haro
 */
public final class SequenceUtils
{

    private SequenceUtils()
    {
    }

    public static Sequence createSequence(DataType dataType, int[] size)
    {
        Sequence seq = new Sequence();
        seq.beginUpdate();
        for (int t = 0; t < size[4]; t++)
        {
            for (int z = 0; z < size[3]; z++)
            {
                seq.setImage(t, z, new IcyBufferedImage(size[0], size[1], size[2], dataType));
            }
        }
        seq.endUpdate();
        return seq;
    }

    /**
     * Copies values from source to target sequences starting at the source offset position as the origin in target sequence and taking the given size. This
     * method assumes the target sequence is already initialized with all the needed space.
     * 
     * @param sourceSequence
     *        Source data sequence.
     * @param targetSequence
     *        Target sequence.
     * @param newSourceOffset
     *        Position in source sequence to start the copy from. Must be of length 5.
     * @param paddingBottomRight
     *        the size of the padding at the bottom or right sides for the special case
     *        of the last patch at which some extra memory can be saved
     */
    public static void copySequenceData(Sequence sourceSequence, Sequence targetSequence, int[] sourceOffset,
            int[] paddingBottomRight)
    {
        int[] sourceSequenceSize = getSequenceSizeArray(sourceSequence);
        int[] size = getSequenceSizeArray(targetSequence);
        // Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] newSourceOffset = IntStream.range(0, sourceOffset.length)
        		.map(i -> Math.min(sourceOffset[i], sourceSequenceSize[i] + paddingBottomRight[i] - size[i]))
        		.toArray();
        int[] internalSourceOffset = IntStream.range(0, sourceSequenceSize.length)
                .map(i -> Math.min(sourceSequenceSize[i], Math.max(0, newSourceOffset[i])))
                .toArray();
        int[] internalTargetOffset = IntStream.range(0, sourceSequenceSize.length)
                .map(i -> internalSourceOffset[i] - newSourceOffset[i])
                .toArray();
        int[] internalSize = IntStream.range(0, sourceSequenceSize.length)
                .map(i -> Math.max(0,
                        Math.min(newSourceOffset[i] + size[i], sourceSequenceSize[i]) - internalSourceOffset[i]))
                .toArray();

        sourceSequence.beginUpdate();
        targetSequence.beginUpdate();
        SequenceCursor sourceCursor = new SequenceCursor(sourceSequence);
        SequenceCursor targetCursor = new SequenceCursor(targetSequence);
        for (int t = 0; t < internalSize[4]; t++)
        {
            for (int z = 0; z < internalSize[3]; z++)
            {
                for (int c = 0; c < internalSize[2]; c++)
                {
                    for (int y = 0; y < internalSize[1]; y++)
                    {
                        for (int x = 0; x < internalSize[0]; x++)
                        {
                            targetCursor.setSafe(
                                    internalTargetOffset[0] + x,
                                    internalTargetOffset[1] + y,
                                    internalTargetOffset[3] + z,
                                    internalTargetOffset[4] + t,
                                    internalTargetOffset[2] + c,
                                    sourceCursor.get(
                                            internalSourceOffset[0] + x,
                                            internalSourceOffset[1] + y,
                                            internalSourceOffset[3] + z,
                                            internalSourceOffset[4] + t,
                                            internalSourceOffset[2] + c));
                        }
                    }
                }
            }
        }
        targetCursor.commitChanges();
        sourceSequence.endUpdate();
        targetSequence.endUpdate();
    }

    /**
     * Creates an array containing the 5-dimensional size of the given sequence.
     * 
     * @param s
     *        Target sequence
     * @return Array of length 5 with the sequence size in XYCZT order.
     */
    public static int[] getSequenceSizeArray(Sequence s)
    {
        return new int[] {s.getSizeX(), s.getSizeY(), s.getSizeC(), s.getSizeZ(), s.getSizeT()};
    }

    /**
     * Uses the {@code patchSequence} to fill the {@code resultSequence} at the {@code resultOffset} position. The copied interval in the patch is given by the
     * {@code patchOffset} and the {@code patchSize}.</br>
     * <b>Note:</b> The changes on the result sequence are not commited. Please call the {@link Sequence#dataChanged()} when done with the resultSequence.
     * 
     * @param resultSequence
     *        The sequence where the data is pasted at.
     * @param patchSequence
     *        The sequence where the data is copied from.
     * @param newResultOffset
     *        The position in the result sequence where the data is pasted.
     * @param paddingFront
     *        The position in the patch sequence where the copy starts.
     * @param areaOfInterestSize
     *        The length on each axis to be copied from the patch sequence.
     *        This size only corresponds to the area of interest, the pixels
     *        corresponding to padding are left out
     */
    public static void fillSequenceAt(Sequence resultSequence, Sequence patchSequence, int[] resultOffset,
            int[] paddingFront, int[] areaOfInterestSize)
    {
    	int[] finalSize = getSequenceSizeArray(resultSequence);
    	// Recalculate the source offset for the case it is the last patch,
        // so no extra memory is used during memory and only the halo has to be
        // mirrored
        int[] newResultOffset = IntStream.range(0, resultOffset.length)
        		.map(i -> Math.min(resultOffset[i], finalSize[i] - areaOfInterestSize[i]))
        		.toArray();
        resultSequence.beginUpdate();
        patchSequence.beginUpdate();
        SequenceCursor resultIterator = new SequenceCursor(resultSequence);
        SequenceCursor patchIterator = new SequenceCursor(patchSequence);
        int xResult, yResult, cResult, zResult, tResult;
        int x, y, c, z, t;
        for (t = 0; t < areaOfInterestSize[4]; t++)
        {
            tResult = newResultOffset[4] + t;
            if (tResult >= 0 && tResult < resultSequence.getSizeT())
            {
                for (z = 0; z < areaOfInterestSize[3]; z++)
                {
                    zResult = newResultOffset[3] + z;
                    if (zResult >= 0 && zResult < resultSequence.getSizeZ())
                    {
                        for (c = 0; c < areaOfInterestSize[2]; c++)
                        {
                            cResult = newResultOffset[2] + c;
                            if (cResult >= 0 && cResult < resultSequence.getSizeC())
                            {
                                for (y = 0; y < areaOfInterestSize[1]; y++)
                                {
                                    yResult = newResultOffset[1] + y;
                                    if (yResult >= 0 && yResult < resultSequence.getSizeY())
                                    {
                                        for (x = 0; x < areaOfInterestSize[0]; x++)
                                        {
                                            xResult = newResultOffset[0] + x;
                                            if (xResult >= 0 && xResult < resultSequence.getSizeX())
                                            {
                                                resultIterator.setSafe(
                                                        xResult, yResult, zResult,
                                                        tResult, cResult,
                                                        patchIterator.get(
                                                                paddingFront[0] + x, paddingFront[1] + y,
                                                                paddingFront[3] + z,
                                                                paddingFront[4] + t, paddingFront[2] + c));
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
        resultIterator.commitChanges();
        resultSequence.endUpdate();
        patchSequence.endUpdate();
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
        						.map(i -> patchStart[i] < 0 ? patchStart[i] * - 1 : 0).toArray();
        int[] paddingBack = IntStream.range(0, patchStart.length)
							.map(i -> patchStart[i] + patchSize[i] > imSize[i] 
											? patchStart[i] + patchSize[i] - imSize[i] : 0).toArray();
        patchSequence.beginUpdate();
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
        patchSequence.endUpdate();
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
	 * Converts a Sequence into the wanted type. 
	 * @param seq
	 * 	the sequence to be converted
	 * @param type
	 * 	the target data type of the array as a String
	 * @return the NDArray of the wanted data type
	 * @throws InterruptedException 
	 */
    // TODO be careful with type conversion
	public static Sequence convertToType(Sequence seq, String type) throws IllegalArgumentException, InterruptedException {
		if (type.toLowerCase().equals("float64") && seq.getDataType_() == DataType.DOUBLE) {
    		return seq;
    	} else if (type.toLowerCase().equals("float64")) {
			return SequenceUtil.convertToType(seq, DataType.DOUBLE, false);
    	} else if (type.toLowerCase().equals("int8") && seq.getDataType_() == DataType.BYTE) {
    		return seq;
    	} else if (type.toLowerCase().equals("int8")) {
    		return SequenceUtil.convertToType(seq, DataType.BYTE, false);
    	} else if (type.toLowerCase().equals("uint8") && seq.getDataType_() == DataType.UINT) {
    		return seq;
    	} else if (type.toLowerCase().equals("uint8")) {
    		return SequenceUtil.convertToType(seq, DataType.UINT, false);
    	} else if (type.toLowerCase().equals("float32") && seq.getDataType_() == DataType.FLOAT) {
    		return seq;
    	} else if (type.toLowerCase().equals("float32")) {
    		return SequenceUtil.convertToType(seq, DataType.FLOAT, false);
    	} else if (type.toLowerCase().equals("int32") && seq.getDataType_() == DataType.INT) {
    		return seq;
    	} else if (type.toLowerCase().equals("int32")) {
    		return SequenceUtil.convertToType(seq, DataType.INT, false);
    	} else if (type.toLowerCase().equals("int64") && seq.getDataType_() == DataType.LONG) {
    		return seq;
    	} else if (type.toLowerCase().equals("int64")) {
    		return SequenceUtil.convertToType(seq, DataType.LONG, false);
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ DataType.DOUBLE.toString() + ", " + DataType.BYTE.toString() + ", "
					+ DataType.UINT.toString() + ", " + DataType.FLOAT.toString() + ", "
					+ DataType.INT.toString() + ", " + DataType.LONG.toString() + ".");
    	}
	}

	/**
	 * Converts a Sequence into the wanted type. 
	 * @param seq
	 * 	the sequence to be converted
	 * @param type
	 * 	the target data type of the array
	 * @return the NDArray of the wanted data type
	 * @throws InterruptedException 
	 */
	public static void convertToType(Sequence seq, DataType type) throws IllegalArgumentException, InterruptedException {
		if (type == DataType.DOUBLE || type == DataType.BYTE || type == DataType.FLOAT
				|| type == DataType.INT || type == DataType.LONG) {
			SequenceUtil.convertToType(seq, type, false);
    	} else {
    		throw new IllegalArgumentException("The only supported types for DeepIcy models are: "
    				+ DataType.DOUBLE.name() + ", " + DataType.BYTE.name() + ", "
					+ DataType.FLOAT.name() + ", " + DataType.INT.name() + ", "
					+ DataType.LONG.name() + ".");
    	}
	}
}
