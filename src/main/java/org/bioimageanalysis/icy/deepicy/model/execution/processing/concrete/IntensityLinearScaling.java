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
 * Intensity linear scaling processor.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class IntensityLinearScaling implements SequencePreProcessor, SequencePostProcessor
{

    public static class Builder
    {
        /**
         * Creates a processor applying a linear scaling on the input sequence.
         * 
         * @param input
         *        Input sequence.
         * @param gain
         *        The intensity multiplier.
         * @param offset
         *        The intensity added to each pixel on the input sequence.
         * @return The sequence processor ready to be called.
         */
        public static IntensityLinearScaling create(Sequence input, float gain, float offset)
        {
            IntensityLinearScaling processor = new IntensityLinearScaling();
            processor.targetSequence = input;
            processor.gain = gain;
            processor.offset = offset;
            return processor;
        }
    }

    private Sequence targetSequence;
    private double gain;
    private double offset;

    private IntensityLinearScaling()
    {
    }

    private Sequence result;

    @Override
    public Void call() throws SequenceProcessorException
    {
        try
        {
            result = new Sequence(OMEUtil.createOMEXMLMetadata(targetSequence.getOMEXMLMetadata()),
                    targetSequence.getName() + "_linscaled(" + gain + ", " + offset + ")");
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
                    double binValue = planeCursor.get(x, y, c) * gain + offset;
                    resultPlaneCursor.setSafe(x, y, c, binValue);
                }
            }
        }
        resultPlaneCursor.commitChanges();

        result.setImage(t, z, resultPlane);
    }

    /**
     * The scaling result sequence.
     */
    @Override
    public Sequence getResult()
    {
        return result;
    }

}
