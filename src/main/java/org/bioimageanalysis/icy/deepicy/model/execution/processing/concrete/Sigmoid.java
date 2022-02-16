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
 * Intensity sigmoid pre/post processor.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class Sigmoid implements SequencePreProcessor, SequencePostProcessor
{

    public static class Builder
    {
        /**
         * Creates a sigmoid processor applying a sigmoid function to the input sequence.
         * 
         * @param input
         *        The input sequence.
         * @return The processor ready to be called.
         */
        public static Sigmoid create(Sequence input)
        {
            Sigmoid processor = new Sigmoid();
            processor.targetSequence = input;
            return processor;
        }
    }

    public Sequence targetSequence;

    private Sigmoid()
    {
    }

    private Sequence result;

    @Override
    public Void call() throws SequenceProcessorException
    {
        try
        {
            result = new Sequence(OMEUtil.createOMEXMLMetadata(targetSequence.getOMEXMLMetadata()),
                    targetSequence.getName() + "_sigmoid");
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
                    double binValue = 1d / (1d + Math.exp(-planeCursor.get(x, y, c)));
                    resultPlaneCursor.setSafe(x, y, c, binValue);
                }
            }
        }
        resultPlaneCursor.commitChanges();

        result.setImage(t, z, resultPlane);
    }

    /**
     * @return The result sequence with the sigmoid applied.
     */
    @Override
    public Sequence getResult()
    {
        return result;
    }

}
