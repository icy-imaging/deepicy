package org.bioimageanalysis.icy.deepicy.model.execution.patch;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.DeepLearningModel;
import org.bioimageanalysis.icy.deepicy.model.description.ShapeSpec;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.tools.stream.StreamUtils;

import icy.sequence.Sequence;
import icy.type.dimension.Dimension5D;

/**
 * A calculator for the size of each patch and the patch grid associated to input images when applying a given TensorFlow model.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class PatchGridCalculator implements Callable<PatchSpec>
{

    /**
     * Builder class for {@link PatchGridCalculator} instances.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    public static class Builder
    {

        private DeepLearningModel targetModel;
        private Map<String, Object> inputValuesMap;

        /**
         * Creates a builder instance associating a TF model.
         * 
         * @param targetModel
         *        The model associated for this builder.
         */
        public Builder(DeepLearningModel targetModel)
        {
            Objects.requireNonNull(targetModel, "Target model is null");
            this.targetModel = targetModel;
        }

        /**
         * Sets the inputs map to be used during the grid calculation.
         * 
         * @param inputValuesMap
         *        Inputs map.
         * @return This builder with the inputs map set.
         */
        public Builder inputMap(Map<String, Object> inputValuesMap)
        {
            Objects.requireNonNull(inputValuesMap, "Inputs map is null");
            this.inputValuesMap = inputValuesMap;
            return this;
        }

        /**
         * Creates the grid calculator instance ready to be called.
         * 
         * @return Grid calculator instance.
         */
        public PatchGridCalculator build()
        {
            Objects.requireNonNull(inputValuesMap, "Inputs map is null");

            PatchGridCalculator calculator = new PatchGridCalculator();
            calculator.targetModel = targetModel;
            calculator.inputValuesMap = inputValuesMap;
            return calculator;
        }

    }

    private DeepLearningModel targetModel;
    private Map<String, Object> inputValuesMap;

    /**
     * Use the Builder class instead.
     */
    private PatchGridCalculator()
    {
    }

    /**
     * Computes the patch size adapted for the input sequence using the model tensor specification.
     * 
     * @return The patch specifications to use for this model and the input sequence.
     */
    @Override
    public PatchSpec call() throws RuntimeException
    {
        TensorSpec inputTensorSpec = findInputImageTensorSpec();
        Sequence inputSequence = findInputSequence(inputTensorSpec);
        List<TensorSpec> outputTensorSpecs = findOutputImageTensorsForInput(inputTensorSpec);
        PatchSpec patchSpecs = computePatchSpecs(inputTensorSpec, outputTensorSpecs, inputSequence);
        return patchSpecs;
    }

    private TensorSpec findInputImageTensorSpec() throws NoSuchElementException
    {
        return this.targetModel.getDescriptor().getInputTensors().stream().filter(tr -> tr.getType() == "image")
                .findFirst()
                .get();
    }

    private Sequence findInputSequence(TensorSpec inputTensorSpec) throws NoSuchElementException
    {
        Sequence inputSequence = (Sequence) inputValuesMap.get(inputTensorSpec.getName());
        if (inputSequence == null)
            throw new NoSuchElementException("Could not find input sequence for tensor " + inputTensorSpec.getName());

        return inputSequence;
    }

    private List<TensorSpec> findOutputImageTensorsForInput(TensorSpec inputTensorSpec)
    {
        String inputName = inputTensorSpec.getName();
        return targetModel.getDescriptor().getOutputTensors().stream()
                .filter(tr -> inputName.equals(tr.getShape().getReferenceInput()))
                .collect(Collectors.toList());
    }

    private PatchSpec computePatchSpecs(TensorSpec inputTensorSpec, List<TensorSpec> outputTensorSpecs,
            Sequence inputSequence)
    {
        int[] inputPatchSize = computeInputPatchSize(inputTensorSpec, inputSequence);

        int[] paddingSize;

        if (isPyramidalModel())
        {
            paddingSize = new int[5];
        }
        else
        {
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

    private boolean isPyramidalModel()
    {
        return targetModel.getDescriptor().getConfig().getDeepImageJ().isPyramidalModel();
    }

    private boolean isTilingEnabled()
    {
        return targetModel.getDescriptor().getConfig().getDeepImageJ().isAllowTiling();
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
    	String[] axesArr = axes.toUpperCase().split("");
    	int[] finalSize = new int[axes.length()];
    	for (int i = 0; i < finalSize.length; i ++) {
    		int ind = icyAxesOrder.indexOf(axesArr[i]);
    		if (ind == -1)
    			continue;
    		finalSize[i] = seqSize[ind];
    	}
    	return finalSize;
    }

}
