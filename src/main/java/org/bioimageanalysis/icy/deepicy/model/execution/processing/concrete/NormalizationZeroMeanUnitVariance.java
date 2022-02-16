/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.execution.processing.concrete;

import org.bioimageanalysis.icy.deepicy.model.execution.processing.SequencePostProcessor;
import org.bioimageanalysis.icy.deepicy.model.execution.processing.SequencePreProcessor;

import icy.sequence.Sequence;

/**
 * @author Daniel Felipe Gonzalez Obando
 */
public class NormalizationZeroMeanUnitVariance implements SequencePreProcessor, SequencePostProcessor
{

    public static class Builder
    {
        public static NormalizationZeroMeanUnitVariance create(Sequence input, double[] mean, double[] std)
        {
            NormalizationZeroMeanUnitVariance processor = new NormalizationZeroMeanUnitVariance();
            processor.targetSequence = input;
            processor.mean = mean;
            processor.std = std;
            return processor;
        }
    }

    public Sequence targetSequence;
    public double[] mean;
    public double[] std;

    private NormalizationZeroMeanUnitVariance()
    {
    }

    @Override
    public Void call() throws Exception
    {
        // TODO Auto-generated method stub
        return null;
    }

    Sequence result;

    @Override
    public Sequence getResult()
    {
        return result;
    }

}
