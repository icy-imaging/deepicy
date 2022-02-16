package org.bioimageanalysis.icy.deepicy.model.execution.processing.concrete;

import org.bioimageanalysis.icy.deepicy.model.execution.processing.SequencePostProcessor;
import org.bioimageanalysis.icy.deepicy.model.execution.processing.SequencePreProcessor;
import org.bioimageanalysis.icy.deepicy.model.execution.processing.SequenceProcessorException;

import icy.image.IcyBufferedImage;
import icy.image.IcyBufferedImageCursor;
import icy.sequence.Sequence;
import icy.sequence.VolumetricImage;
import icy.type.DataType;
import icy.util.OMEUtil;

/**
 * Intensity clipping pre/post processor.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class IntensityClipping implements SequencePreProcessor, SequencePostProcessor
{

    public static class Builder
    {
        /**
         * Creates a clipping processor for the input sequence at the two provided limits.
         * 
         * @param input
         *        Input sequence.
         * @param min
         *        The minimum allowed intensity in the sequence.
         * @param max
         *        The maximum allowed intensity in the sequence.
         * @return The processor ready to be called.
         */
        public static IntensityClipping create(Sequence input, float min, float max)
        {
            IntensityClipping processor = new IntensityClipping();
            processor.targetSequence = input;
            processor.lowValue = min;
            processor.highValue = max;
            return processor;
        }
    }

    private Sequence targetSequence;
    private double lowValue;
    private double highValue;

    private IntensityClipping()
    {
    }

    private Sequence result;

    @Override
    public Void call() throws SequenceProcessorException
    {
        try
        {
            result = new Sequence(OMEUtil.createOMEXMLMetadata(targetSequence.getOMEXMLMetadata()),
                    targetSequence.getName() + "_clipped(" + lowValue + ", " + highValue + ")");
            result.beginUpdate();
            processSequence();
            result.endUpdate();
        }
        catch (Exception e)
        {
            result = null;
            throw new SequenceProcessorException("Exception on clipping: " + e.getMessage(), e);
        }
        return null;
    }

    private void processSequence()
    {
        int tSize = targetSequence.getSizeT();
        for (int t = 0; t < tSize; t++)
        {
            processSequenceFrame(targetSequence.getVolumetricImage(t), t);
        }
    }

    private void processSequenceFrame(VolumetricImage frame, int t)
    {
        int zSize = targetSequence.getSizeZ();
        for (int z = 0; z < zSize; z++)
        {
            processSequencePlane(frame.getImage(z), t, z);
        }
    }

    private void processSequencePlane(IcyBufferedImage plane, int t, int z)
    {
        IcyBufferedImageCursor planeCursor = new IcyBufferedImageCursor(plane);
        int cSize = targetSequence.getSizeC(), ySize = targetSequence.getSizeY(), xSize = targetSequence.getSizeX();
        IcyBufferedImage resultPlane = new IcyBufferedImage(xSize, ySize, cSize, DataType.FLOAT);
        IcyBufferedImageCursor resultPlaneCursor = new IcyBufferedImageCursor(resultPlane);
        for (int c = 0; c < cSize; c++)
        {
            for (int y = 0; y < ySize; y++)
            {
                for (int x = 0; x < xSize; x++)
                {
                    double binValue = Math.max(lowValue, Math.min(highValue, planeCursor.get(x, y, c)));
                    resultPlaneCursor.setSafe(x, y, c, binValue);
                }
            }
        }
        resultPlaneCursor.commitChanges();

        result.setImage(t, z, resultPlane);
    }

    /**
     * @return The clipped result sequence.
     */
    @Override
    public Sequence getResult()
    {
        return result;
    }

}
