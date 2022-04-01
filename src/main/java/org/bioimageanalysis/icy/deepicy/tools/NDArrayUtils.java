package org.bioimageanalysis.icy.deepicy.tools;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.NDArrayToSequence;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.ShapeUtils;

import icy.main.Icy;
import icy.sequence.Sequence;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDManager;
import ai.djl.ndarray.types.DataType;
import ai.djl.ndarray.types.Shape;

/**
 * Class that makes the same thing that {@link SequenceUtils} but for {@link NDArray} so arrays can be used
 * in the execution.
 * This class handles mirroring and tiling for NDArrays
 * Utility class for {@link NDArray} objects.
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando 
 */
public final class NDArrayUtils
{

    private NDArrayUtils()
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
    public static void copyNDArrayData(NDArray sourceNDArray, NDArray targetNDArray, int[] sourceOffset,
            int[] paddingBottomRight)
    {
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

        Number[] arr = sourceNDArray.toArray();
        Number[] targetArr = targetNDArray.toArray();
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
        targetNDArray = overwriteNDArray(targetArr, targetNDArray);
    }

    /**
     * Creates an array containing the 5-dimensional size of the given sequence.
     * 
     * @param s
     *        Target NDArray
     * @return Array of length 5 containing the dims along x,y,c,z and b
     */
    public static int[] getNDArraySizeArray(NDArray s)
    {
    	Shape shape = s.getShape();
    	int nDims = shape.dimension();
    	long[] longShape = shape.getShape();
    	int[] intShape = new int[longShape.length];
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
    public static void fillNDArrayAt(NDArray resultNDArray, NDArray patchNDArray, int[] resultOffset,
            int[] patchOffset, int[] areaOfInterestSize)
    {
    	int[] sourceSize = getNDArraySizeArray(patchNDArray);
    	int[] finalSize = getNDArraySizeArray(resultNDArray);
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
        for (d0 = patchOffset[0]; d0 < patchOffset[0] + areaOfInterestSize[0]; d0++)
        {
            d0T = newResultOffset[0] + d0 - patchOffset[0];
            if (d0T >= 0 && d0T < finalSize[4])
            {
                for (d1 = patchOffset[1]; d1 < patchOffset[1] + areaOfInterestSize[1]; d1++)
                {
                    d1T = newResultOffset[1] + d1 - patchOffset[1];
                    if (d1T >= 0 && d1T < finalSize[1])
                    {
                        for (d2 = patchOffset[2]; d2 < patchOffset[2] + areaOfInterestSize[2]; d2++)
                        {
                            d2T = newResultOffset[2] + d2 - patchOffset[2];
                            if (d2T >= 0 && d2T < finalSize[2])
                            {
                                for (d3 = patchOffset[3]; d3 < patchOffset[3] + areaOfInterestSize[3]; d3++)
                                {
                                    d3T = newResultOffset[3] + d3 - patchOffset[3];
                                    if (d3T >= 0 && d3T < finalSize[3])
                                    {
                                        for (d4 = patchOffset[4]; d4 < patchOffset[4] + areaOfInterestSize[4]; d4++)
                                        {
                                            d4T = newResultOffset[4] + d4 - patchOffset[4];
                                            if (d4T >= 0 && d4T < finalSize[4])
                                            {

                                            	int flatSourcePos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, sourceSize);
                                            	int flatTargetPos = getFlatPosOfNDArray(d0T, d1T, d2T, d3T, d4T, finalSize);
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
        resultNDArray = overwriteNDArray(targetArr, resultNDArray);
    }

    /**TODO
     * TODO
     * TODO IMPROVE EFFICIENCY OF THE MIRRORING
     * Takes the {@code inputSequence} and adds a mirror on the areas out of the patch (specified by patchStart and patchSize). Boundaries are checked with both
     * the input and the patch sequences. The result is added to the {@code patchSequence}.</br>
     * <b>Note:</b> The changes made to the patch are not committed. Please call {@link Sequence#dataChanged()} when changed.
     * 
     * @param inputNDArr
     *        The NDArray the patch was taken from.
     * @param patchNDArr
     *        The patch extracted from the input NDArray.
     * @param patchStart
     *        The patch position in the input NDArray.
     * @param patchSize
     *        The patch size without any padding (the output patch size).
     */
    public static void addMirrorToPatchNDArray(NDArray inputNDArr, NDArray patchNDArr,
            int[] newPatchStart, int[][] padding) {
    	Sequence inp = NDArrayToSequence.build(inputNDArr, new int[] {4,2,1,0}, "float32");
    	inp.setName("inp");
    	Icy.getMainInterface().addSequence(inp);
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

        Number[] arr = inputNDArr.toArray();
        Number[] targetArr = patchNDArr.toArray();
        mirrorNDArray5DAlt(arr, targetArr, to5DFillWith1(imSize), to5DFillWith1(patchSize),
        		to5DFillWith0(paddingFront), to5DFillWith0(paddingBack));
        patchNDArr = overwriteNDArray(targetArr, patchNDArr);
    	Sequence patch = NDArrayToSequence.build(patchNDArr, new int[] {4,2,1,0}, "float32");
    	Icy.getMainInterface().addSequence(patch);
    }

    private static void mirrorNDArray5DAlt(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack)
    {
    	for (int d = 0; d < imSize.length; d ++) {
        	mirrorAlongFrontPaddingOfD(arr, targetArr, imSize,
                    patchSize, paddingFront, paddingBack, d);
        	mirrorAlongBackPaddingOfD(arr, targetArr, imSize,
                    patchSize, paddingFront, paddingBack, d);
    	}
    }
    
    private static void mirrorAlongFrontPaddingOfD(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	int[] array = { 0, 1, 2, 3, 4 };
    	int[] arrayNoDim = Arrays.stream( array ).filter( value -> value != d ).toArray();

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
    
    private static void mirrorAlongFrontPaddingOfD2(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	int[] array = { 0, 1, 2, 3, 4 };
    	int[] arrayNoDim = Arrays.stream( array ).filter( value -> value != d ).toArray();

    	int[] dims = new int[5];
    	int[] dimM = new int[5];
    	
    	for (int d0 = 0; d0 < paddingFront[d];  d0 ++) {
    		dims[d] = d0;
    		dimM[d] = mirrorPosition(d0, paddingFront[d], patchSize[d] - paddingBack[d]);
    		
    		for (int d1 = 0; d1 < imSize[arrayNoDim[0]];  d1 ++) {
        		dims[arrayNoDim[0]] = d1 + paddingFront[arrayNoDim[0]];
        		dimM[arrayNoDim[0]] = d1;
    			for (int d2 = 0; d2 < imSize[arrayNoDim[1]];  d2 ++) {
    	    		dims[arrayNoDim[1]] = d2 + paddingFront[arrayNoDim[1]];
    	    		dimM[arrayNoDim[1]] = d2;
    				for (int d3 = 0; d3 < imSize[arrayNoDim[2]];  d3 ++) {
    		    		dims[arrayNoDim[2]] = d3 + paddingFront[arrayNoDim[2]];
    		    		dimM[arrayNoDim[2]] = d3;
    					for (int d4 = 0; d4 < imSize[arrayNoDim[3]];  d4 ++) {
    			    		dims[arrayNoDim[3]] = d4 + paddingFront[arrayNoDim[3]];
    			    		dimM[arrayNoDim[3]] = d4;

    		                int targetPos = getFlatPosOfNDArray(dims[0], dims[1], dims[2], dims[3], dims[4], patchSize);
    		                int sourcePos = getFlatPosOfNDArray(dimM[0], dimM[1], dimM[2], dimM[3], dimM[4], imSize);
    		                targetArr[targetPos] = arr[sourcePos];
    		    		}
    	    		}
        		}
    		}
    	}
    }
    
    private static void mirrorAlongBackPaddingOfD(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
    	int[] paddingBackStart = IntStream.range(0, imSize.length)
    			.map(i -> patchSize[i] - paddingBack[i]).toArray();
    	int[] array = { 0, 1, 2, 3, 4 };
    	int[] arrayNoDim = Arrays.stream( array ).filter( value -> value != d ).toArray();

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
    
    private static void mirrorAlongBackPaddingOfD2(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d) {
    	
    	int[] paddingBackStart = IntStream.range(0, imSize.length)
    			.map(i -> patchSize[i] - paddingBack[i]).toArray();
    	int[] array = { 0, 1, 2, 3, 4 };
    	int[] arrayNoDim = Arrays.stream( array ).filter( value -> value != d ).toArray();

    	int[] dims = new int[5];
    	int[] dimM = new int[5];
    	
    	for (int d0 = paddingBackStart[d]; d0 < paddingBackStart[d] + paddingBack[d];  d0 ++) {
    		dims[d] = d0;
    		dimM[d] = mirrorPosition(d0, paddingFront[d], paddingBackStart[d]);
    		
    		for (int d1 = 0; d1 < imSize[arrayNoDim[0]];  d1 ++) {
        		dims[arrayNoDim[0]] = d1 + paddingFront[arrayNoDim[0]];
        		dimM[arrayNoDim[0]] = d1;
    			for (int d2 = 0; d2 < imSize[arrayNoDim[1]];  d2 ++) {
    	    		dims[arrayNoDim[1]] = d2 + paddingFront[arrayNoDim[1]];
    	    		dimM[arrayNoDim[1]] = d2;
    				for (int d3 = 0; d3 < imSize[arrayNoDim[2]];  d3 ++) {
    		    		dims[arrayNoDim[2]] = d3 + paddingFront[arrayNoDim[2]];
    		    		dimM[arrayNoDim[2]] = d3;
    					for (int d4 = 0; d4 < imSize[arrayNoDim[3]];  d4 ++) {
    			    		dims[arrayNoDim[3]] = d4 + paddingFront[arrayNoDim[3]];
    			    		dimM[arrayNoDim[3]] = d4;

    		                int targetPos = getFlatPosOfNDArray(dims[0], dims[1], dims[2], dims[3], dims[4], patchSize);
    		                int sourcePos = getFlatPosOfNDArray(dimM[0], dimM[1], dimM[2], dimM[3], dimM[4], imSize);
    		                targetArr[targetPos] = arr[sourcePos];
    		    		}
    	    		}
        		}
    		}
    	}
    }

    private static void mirrorNDArray5D(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack)
    {
        int paddingBackStartD0 = patchSize[0] - paddingBack[0];
        // top d0 padding
        for (int d0 = 0; d0 < paddingFront[0]; d0 ++)
        {
            mirrorNDArray4D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0,
            		mirrorPosition(d0, paddingFront[0], paddingBackStartD0));
        }

        // internal d0 padding
        for (int d0 = paddingFront[0]; d0 < paddingBackStartD0; d0 ++)
        {
            mirrorNDArray4D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d0);
        }

        // bottom d0 padding
        for (int d0 = paddingBackStartD0; d0 < patchSize[0]; d0 ++)
        {
            mirrorNDArray4D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, 
            		d0, mirrorPosition(d0, paddingFront[0], paddingBackStartD0));
        }
    }

    private static void mirrorNDArray4D(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d0, int mirrorD0)
    {
        int paddingBackStartD1 = patchSize[1] - paddingBack[1];
        // top d1 padding
        for (int d1 = 0; d1 < paddingFront[1]; d1 ++)
        {
            mirrorNDArray3D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d1,
            		mirrorD0, mirrorPosition(d1, paddingFront[1], paddingBackStartD1));
        }

        // internal d1 padding
        for (int d1 = paddingFront[1]; d1 < paddingBackStartD1; d1 ++)
        {
            mirrorNDArray3D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d1, mirrorD0, d1);
        }

        // bottom d1 padding
        for (int d1 = paddingBackStartD1; d1 < patchSize[1]; d1 ++)
        {
            mirrorNDArray3D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d1,
            		mirrorD0, mirrorPosition(d1, paddingFront[1], paddingBackStartD1));
        }
    }

    private static void mirrorNDArray3D(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d0, int d1, int mirrorD0 , int mirrorD1)
    {
        int paddingBackStartD2 = patchSize[2] - paddingBack[2];
        // top Z padding
        for (int d2 = 0; d2 < paddingFront[2]; d2++)
        {
            mirrorNDArray2D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d1,
                    d2, mirrorD0 , mirrorD1, mirrorPosition(d2, paddingFront[2], paddingBackStartD2));
        }

        // internal Z padding
        for (int d2 = paddingFront[2]; d2 < paddingBackStartD2; d2++)
        {
            mirrorNDArray2D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d1, d2, mirrorD0 , mirrorD1, d2);
        }

        // bottom Z padding
        for (int d2 = paddingBackStartD2; d2 < patchSize[2]; d2++)
        {
            mirrorNDArray2D(arr, targetArr, imSize, patchSize, paddingFront, paddingBack, d0, d1,
                    d2, mirrorD0 , mirrorD1, mirrorPosition(d2, paddingFront[2], paddingBackStartD2));
        }
    }

    private static void mirrorNDArray2D(Number[] arr, Number[] targetArr, int[] imSize,
            int[] patchSize, int[] paddingFront, int[] paddingBack, int d0, int d1, int d2, int mirrorD0 , int mirrorD1, int mirrorD2)
    {
        int paddingBackStartD3 = patchSize[3] - paddingBack[3];
        int paddingBackStartD4 = patchSize[4] - paddingBack[4];

        // front d3 padding
        for (int d3 = 0; d3 < paddingFront[3]; d3++)
        {
            int mirrorD3 = mirrorPosition(d3, paddingFront[3], paddingBackStartD3);
            // left d4 padding
            for (int d4 = 0; d4 < paddingFront[4]; d4++)
            {
                int mirrorD4 = mirrorPosition(d4, paddingFront[4], paddingBackStartD4);
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, mirrorD3, mirrorD4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }

            // center d4 padding
            for (int d4 = paddingFront[4]; d4 < paddingBackStartD4; d4++)
            {
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, mirrorD3, d4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }

            // right d4 padding
            for (int d4 = paddingBackStartD4; d4 < patchSize[4]; d4++)
            {
                int mirrorD4 = mirrorPosition(d4, paddingFront[4], paddingBackStartD4);
                
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, mirrorD3, mirrorD4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }
        }

        // center d3 padding
        for (int d3 = paddingFront[3]; d3 < paddingBackStartD3; d3++)
        {
            // left d4 padding
            for (int d4 = 0; d4 < paddingFront[4]; d4++)
            {
                int mirrorD4 = mirrorPosition(d4, paddingFront[4], paddingBackStartD4);
                
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, d3, mirrorD4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }

            // right d4 padding
            for (int d4 = paddingBackStartD4; d4 < patchSize[4]; d4++)
            {
                int mirrorD4 = mirrorPosition(d4, paddingFront[4], paddingBackStartD4);
                
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, d3, mirrorD4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }

        }
        // back d3 padding
        for (int d3 = paddingBackStartD3; d3 < patchSize[3]; d3++)
        {
            int mirrorD3 = mirrorPosition(d3, paddingFront[3], paddingBackStartD3);
            // left d4 padding
            for (int d4 = 0; d4 < paddingFront[4]; d4++)
            {
                int mirrorD4 = mirrorPosition(d4, paddingFront[4], paddingBackStartD4);
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, mirrorD3, mirrorD4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }

            // center d4 padding
            for (int d4 = paddingFront[4]; d4 < paddingBackStartD4; d4++)
            {
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, mirrorD3, d4, imSize);
                targetArr[targetPos] = arr[sourcePos];
            }

            // right d4 padding
            for (int d4 = paddingBackStartD4; d4 < patchSize[4]; d4++)
            {
                int mirrorD4 = mirrorPosition(d4, paddingFront[4], paddingBackStartD4);                
                int targetPos = getFlatPosOfNDArray(d0, d1, d2, d3, d4, patchSize);
                int sourcePos = getFlatPosOfNDArray(mirrorD0, mirrorD1, mirrorD2, mirrorD3, mirrorD4, imSize);
                targetArr[targetPos] = arr[sourcePos];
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
    
    /**
     * Method to obtain the indez of a position in a flat array obtained from an NDArray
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
     * Method to overwrite an NDarray with teh data contained in a Number arrat
     * @param arr
     * 	the data to be written in the NDArray
     * @param ndArray
     * 	the NDArray to be overwritten
     * @return the overwritten NDArray
     * @throws IllegalArgumentExceptionif the data type of the NDArray is not supported
     */
    public static NDArray overwriteNDArray(Number[] arr, NDArray ndArray) throws IllegalArgumentException {
    	if (ndArray.getDataType() == DataType.INT64) {
    		ndArray.set(castArrToLong(arr));
    	} else if (ndArray.getDataType() == DataType.FLOAT32) {
    		ndArray.set(castArrToFloat(arr));
    	} else if (ndArray.getDataType() == DataType.INT32) {
    		ndArray.set(castArrToInt(arr));
    	} else if (ndArray.getDataType() == DataType.INT8) {
    		ndArray.set(castArrToByte(arr));
    	} else if (ndArray.getDataType() == DataType.FLOAT64) {
    		ndArray.set(castArrToDouble(arr));
    	} else {
    		throw new IllegalArgumentException("Overwriting not supported for the NDArray Data Type ("
    				+ ndArray.getDataType().asNumpy() + "). Only supported types are: "
    				+ DataType.INT64.asNumpy() + ", " + DataType.FLOAT32.asNumpy() + ", "
					+ DataType.INT32.asNumpy() + ", " + DataType.INT8.asNumpy() + ", "
					+ DataType.FLOAT64.asNumpy() + ".");
    	}
    	return ndArray;
    }
    
    /**
     * Cast Number Array into a float array
     * @param arr
     * 	the number array
     * @return the float array
     */
    private static float[] castArrToFloat(Number[] arr) {
    	float[] floatArr = new float[arr.length];
    	for (int i = 0; i < arr.length; i ++)
    		floatArr[i] = (float) arr[i];
    	return floatArr;
    }
    
    /**
     * Cast Number Array into a int array
     * @param arr
     * 	the number array
     * @return the int array
     */
    private static int[] castArrToInt(Number[] arr) {
    	int[] intArr = new int[arr.length];
    	for (int i = 0; i < arr.length; i ++)
    		intArr[i] = (int) arr[i];
    	return intArr;
    }
    
    /**
     * Cast Number Array into a double array
     * @param arr
     * 	the number array
     * @return the double array
     */
    private static double[] castArrToDouble(Number[] arr) {
    	double[] doubleArr = new double[arr.length];
    	for (int i = 0; i < arr.length; i ++)
    		doubleArr[i] = (double) arr[i];
    	return doubleArr;
    }
    
    /**
     * Cast Number Array into a byte array
     * @param arr
     * 	the number array
     * @return the byte array
     */
    private static byte[] castArrToByte(Number[] arr) {
    	byte[] byteArr = new byte[arr.length];
    	for (int i = 0; i < arr.length; i ++)
    		byteArr[i] = (byte) arr[i];
    	return byteArr;
    }
    
    /**
     * Cast Number Array into a long array
     * @param arr
     * 	the number array
     * @return the long array
     */
    private static long[] castArrToLong(Number[] arr) {
    	long[] longArr = new long[arr.length];
    	for (int i = 0; i < arr.length; i ++)
    		longArr[i] = (short) arr[i];
    	return longArr;
    }

    /**
     * MEthod that creates an NDArray patch of a given size.
     * @param ndarray
     * 	original ndarray from where the tiles will be extracted. It is needed
     * 	because the NDAmanager associated to every NDArray has to be the same
     * @param patchSize
     * 	size of the tile
     * @return anNDArray filled with zeros with the wanted shape
     */
	public static NDArray createPatchNDArray(NDArray ndarray, int[] patchSize) {
		NDManager manager = ndarray.getManager();
		NDArray out = manager.zeros(ShapeUtils.fromArray(patchSize), ndarray.getDataType());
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
	public static NDArray convertToType(NDArray ndarray, DataType type) throws IllegalArgumentException {
		Number[] arr = ndarray.toArray();
		NDManager mm  = ndarray.getManager();
		NDArray newNDArray;
		if (type == DataType.INT64) {
    		newNDArray = mm.create(castArrToLong(arr), ndarray.getShape());
    	} else if (type == DataType.FLOAT32) {
    		newNDArray = mm.create(castArrToFloat(arr), ndarray.getShape());
    	} else if (type == DataType.INT32) {
    		newNDArray = mm.create(castArrToInt(arr), ndarray.getShape());
    	} else if (type == DataType.INT8) {
    		newNDArray = mm.create(castArrToByte(arr), ndarray.getShape());
    	} else if (type == DataType.FLOAT64) {
    		newNDArray = mm.create(castArrToDouble(arr), ndarray.getShape());
    	} else {
    		throw new IllegalArgumentException("Overwriting not supported for the NDArray Data Type ("
    				+ type + "). Only supported types are: "
    				+ DataType.INT64.asNumpy() + ", " + DataType.FLOAT32.asNumpy() + ", "
					+ DataType.INT32.asNumpy() + ", " + DataType.INT8.asNumpy() + ", "
					+ DataType.FLOAT64.asNumpy() + ".");
    	}
		ndarray.close();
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
