/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.execution.processing;

/**
 * An exception occurring during a processor execution.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class SequenceProcessorException extends RuntimeException
{
    private static final long serialVersionUID = 4773942631232861863L;

    /**
     * Creates an exception without a cause.
     * 
     * @param message
     *        The message.
     */
    public SequenceProcessorException(String message)
    {
        super(message);
    }

    /**
     * Creates an exception with a cause and message.
     * 
     * @param message
     *        The message.
     * @param cause
     *        The cause.
     */
    public SequenceProcessorException(String message, Throwable cause)
    {
        super(message, cause);
    }

}
