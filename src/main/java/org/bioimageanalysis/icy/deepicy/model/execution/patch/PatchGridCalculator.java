package org.bioimageanalysis.icy.deepicy.model.execution.patch;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.DeepLearningModel;
import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.ShapeSpec;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.tools.stream.StreamUtils;

import icy.sequence.Sequence;
import icy.type.dimension.Dimension5D;

/**
 * A calculator for the size of each patch and the patch grid associated to input images when applying a given TensorFlow model.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class PatchGridCalculator implements Callable<PatchSpec>
{

    private ModelDescriptor descriptor;
    private Map<String, Object> inputValuesMap;

    /**
     * Class to calculate the patch specifications given a series of inputs
     * and their specifications
     * @param descriptor
     * 	the specifications of each input
     */
    private PatchGridCalculator(ModelDescriptor descriptor)
    {
    	this.descriptor = descriptor;
    }
     public static PatchGridCalculator build(DeepLearningModel model) {
    	 return new PatchGridCalculator(model.getDescriptor());
     }

    /**
     * Computes the patch size adapted for the input sequence using the model tensor specification.
     * 
     * @return The patch specifications to use for this model and the input sequence.
     */
    @Override
    public PatchSpec call() throws RuntimeException
    {
    	List<TensorSpec> inputTensors = findInputImageTensorSpec();
        List<Sequence>inputSequence = findInputSequences(inputTensors);
        List<TensorSpec> outputTensorSpecs = findOutputImageTensorsForInput(inputTensors);
        PatchSpec patchSpecs = computePatchSpecs(inputTensorSpec, outputTensorSpecs, inputSequence);
        return patchSpecs;
    }

    /**
     * Get the input tensors that correspond to images
     * @return list of tensor specs corresponding to each of the input image tensors
     */
    private List<TensorSpec> findInputImageTensorSpec()
    {
        return this.descriptor.getInputTensors().stream().filter(tr -> tr.getType() == "image")
                .collect(Collectors.toList());
    }

    /**
     * Get the list of sequences that correspond to each of the tensors
     * @param inputTensorSpec
     * 	the list of input tensors
     * @return the list of input images
     * @throws NoSuchElementException if there is an image missing for each of the input tensors
     */
    private List<Sequence> findInputSequences(List<TensorSpec> inputTensorSpec) throws NoSuchElementException
    {
    	List<Sequence> seqList = inputTensorSpec.stream()
							    	.filter(t -> inputValuesMap.get(t.getName()) != null)
							    	.map(im -> (Sequence) inputValuesMap.get(im.getName()))
									.collect(Collectors.toList());
        if (seqList.size() != inputTensorSpec.size()) {
        	List<String> missing = inputTensorSpec.stream()
							    	.filter(t -> inputValuesMap.get(t.getName()) == null)
							    	.map(im -> im.getName())
									.collect(Collectors.toList());
        	String errMsg = "Could not find input sequence for the following tensors:\n";
        	for (int i = 0; i < missing.size(); i ++) {
        		errMsg += " -" + missing.get(i);
        	}
            throw new NoSuchElementException(errMsg);
        }

        return seqList;
    }

    private PatchSpec computePatchSpecs(TensorSpec inputTensorSpec, List<TensorSpec> outputTensorSpecs,
            Sequence inputSequence)
    {
        int[] inputPatchSize = inputTensorSpec.getProcessingPatch();

        float[][] paddingSize = new float[2][5];
        // REgard that the input halo represents the output halo + offset 
        // and must be divisible by 0.5. The input halo always follows the "xyzct"
        // Axes order
        float[] halo = inputTensorSpec.getHalo();

        if (!isPyramidalModel() && inputTensorSpec.getTiling()) {
            paddingSize = outputTensorSpecs.stream()
                    .map(StreamUtils.wrapFunction(outTensorSpec -> computePadding(outTensorSpec)))
                    .reduce((res, p) -> {
                        for (int i = 0; i < res.length; i++)
                        {
                            res[i] = Math.max(res[i], p[i]);
                        }
                        return res;
                    })
                    .get();
        }

        int[] outputPatchSize =
                IntStream.range(0, inputPatchSize.length).map(i -> inputPatchSize[i] - 2 * paddingSize[i]).toArray();
        int[] inputSequenceSize = convertDimenision5dToIntArray(inputSequence.getDimension5D());

        int[] patchGridSize;

        if (isTilingEnabled())
        {
            patchGridSize = IntStream.range(0, outputPatchSize.length)
                    .map(i -> (int) Math.ceil((double) inputSequenceSize[i] / (double) outputPatchSize[i]))
                    .toArray();
        }
        else
        {
            patchGridSize = new int[] {1, 1, 1, 1, 1};
        }

        return PatchSpec.create(inputPatchSize, patchGridSize, paddingSize, outputPatchSize);
    }

    private int[] computeInputPatchSize(TensorSpec inputTensorSpec, Sequence inputSequence)
    {
        int[] inputSequenceSize = convertDimenision5dToIntArray(inputSequence.getDimension5D());

        int[] patchSize = new int[] {1, 1, 1, 1, 1};
        int[] patchMinSize = new int[] {1, 1, 1, 1, 1};
        int[] patchStepSize = new int[] {1, 1, 1, 1, 1};
        initializePatchSizes(inputTensorSpec, patchSize, patchMinSize, patchStepSize, inputSequenceSize);
        adaptInputPatchSize(patchSize, patchMinSize, patchStepSize, inputSequenceSize);
        return patchSize;
    }

    private int[] convertDimenision5dToIntArray(Dimension5D.Integer dim)
    {
        return new int[] {dim.sizeX, dim.sizeY, dim.sizeC, dim.sizeZ, dim.sizeT};
    }

    private void initializePatchSizes(TensorSpec inputTensorSpec, int[] patchSize, int[] patchMinSize,
            int[] patchStepSize, int[] inputSequenceSize)
    {
        int[] inputAxesIndices = getTensorAxesIndices(inputTensorSpec);
        for (int i = 0; i < inputAxesIndices.length; i++)
        {
            if (inputAxesIndices[i] != -1)
            {
            	ShapeSpec aa = inputTensorSpec.getShape();
            	int[] bb = aa.getPatchRecomendedSize();
            	int[] cc = aa.getPatchMinimumSize();
            	int[] dd = aa.getPatchPositionStep();
            	int recommendedP = bb[inputAxesIndices[i]];
            	if (bb[inputAxesIndices[i]] == 0 && dd[inputAxesIndices[i]] != 0) {
            		int aux = (int) Math.floor((inputSequenceSize[i] - cc[inputAxesIndices[i]]) / dd[inputAxesIndices[i]]);
            		recommendedP = aux * dd[inputAxesIndices[i]] + cc[inputAxesIndices[i]];
            	} else if (bb[inputAxesIndices[i]] == 0 && dd[inputAxesIndices[i]] == 0) {
            		recommendedP = cc[inputAxesIndices[i]];
            	}
                patchSize[i] = recommendedP;
                patchMinSize[i] = inputTensorSpec.getShape().getPatchMinimumSize()[inputAxesIndices[i]];
                patchStepSize[i] = inputTensorSpec.getShape().getPatchPositionStep()[inputAxesIndices[i]];
            }
        }
    }

    private int[] getTensorAxesIndices(TensorSpec inputTensorSpec)
    {
        int[] axesIndices = new int[] {-1, -1, -1, -1, -1};
        int axesLength = inputTensorSpec.getAxesOrder().length();
        for (int i = 0; i < axesLength; i++)
        {
            switch (Character.toLowerCase(inputTensorSpec.getAxesOrder().charAt(i)))
            {
                case 'x':
                    axesIndices[0] = i;
                    break;
                case 'y':
                    axesIndices[1] = i;
                    break;
                case 'c':
                    axesIndices[2] = i;
                    break;
                case 'z':
                    axesIndices[3] = i;
                    break;
                case 't':
                    axesIndices[4] = i;
                    break;

                default:
                    break;
            }
        }
        return axesIndices;
    }

    private void adaptInputPatchSize(int[] patchSize, int[] patchMinSize, int[] patchStepSize,
            int[] inputSequenceSize)
    {
    	boolean pyramidal = isPyramidalModel();
    	boolean isTiling = isTilingEnabled();
        if (pyramidal || !isTiling)
        {
            for (int i = 0; i < 5; i++)
            {
                if (patchStepSize[i] != 0 && patchSize[i] != inputSequenceSize[i])
                {
                    patchSize[i] = (int) Math.ceil((double) (inputSequenceSize[i] - patchMinSize[i]) / patchStepSize[i])
                            * patchStepSize[i] + patchMinSize[i];
                }
                else if (patchSize[i] < inputSequenceSize[i] && patchStepSize[i] == 0)
                {
                    throw new RuntimeException(
                            "This model does not accept images larger than " + Arrays.toString(patchSize)
                                    + " (xyczt).");
                }
            }
        }

    }

    /**
     * Find out whether the model has pyramidal structure or not
     * @return whether the model has pyramidal structure or not
     */
    private boolean isPyramidalModel()
    {
        return descriptor.getConfig().getDeepImageJ().isPyramidalModel();
    }

    /**
     * Whether the model allows tiling or not
     * @return whether the model allows tiling or not
     */
    private boolean isTilingEnabled()
    {
        return descriptor.getConfig().getDeepImageJ().isAllowTiling();
    }

    private int[] computePadding(TensorSpec outTensorSpec)
    {
        int[] padding = new int[] {0, 0, 0, 0, 0};

        int[] outputAxesIndices = getTensorAxesIndices(outTensorSpec);
        for (int i = 0; i < outputAxesIndices.length; i++)
        {
            if (outputAxesIndices[i] != -1 && i != 2)
            {

                padding[i] = (int) Math.ceil(-1 * (double) outTensorSpec.getShape().getOffset()[outputAxesIndices[i]]
                        / (double) outTensorSpec.getShape().getScale()[outputAxesIndices[i]])
                        + (int) Math.ceil((double) outTensorSpec.getHalo()[outputAxesIndices[i]]
                                / (double) outTensorSpec.getShape().getScale()[outputAxesIndices[i]]);
            }
        }
        return padding;
    }
    
    /**
     * Convert the Icy Sequence int[] into another int[] which follows the axes order
     * of a tensor of interest
     * @param seqSize
     * 	icy sequence size array
     * @param axes
     * 	axes order of the tensor of interest
     * @return a size array in the order of the tensor of interest
     */
    public static int[] icySeqAxesOrderToWantedOrder(int[] seqSize, String axes) {
    	String icyAxesOrder = "xyzbc".toUpperCase();
    	return convertArrayToWantedAxesOrder(seqSize, icyAxesOrder, axes);
    }
    
    /**
     * Convert the array following given axes order into
     *  another int[] which follows the target axes order
     * @param size
     * 	original array following the original axes order
     * @param orginalAxes
     * 	axes order of the original array
     * @param targetAxes
     * 	axes order of the target array
     * @return a size array in the order of the tensor of interest
     */
    public static int[] convertArrayToWantedAxesOrder(int[] size, String orginalAxes, String targetAxes) {
    	String[] axesArr = targetAxes.toUpperCase().split("");
    	int[] finalSize = new int[targetAxes.length()];
    	for (int i = 0; i < finalSize.length; i ++) {
    		int ind = orginalAxes.indexOf(axesArr[i]);
    		if (ind == -1)
    			continue;
    		finalSize[i] = size[ind];
    	}
    	return finalSize;
    }

}
