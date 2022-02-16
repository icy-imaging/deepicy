/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.util.concurrent.Callable;

import icy.sequence.Sequence;
import icy.type.DataType;

/**
 * Represents a task executed before or after a TensorFlow model is run. The result is always a sequence of type {@link DataType#FLOAT}.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public interface SequenceProcessor extends Callable<Void>
{
    /**
     * @return The processed result sequence.
     */
    Sequence getResult();
}
