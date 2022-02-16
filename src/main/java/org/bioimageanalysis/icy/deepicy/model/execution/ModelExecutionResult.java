package org.bioimageanalysis.icy.deepicy.model.execution;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Represents the result of an model prediction execution.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public interface ModelExecutionResult extends AutoCloseable
{
    /**
     * @return List of (name,time) pairs of the different model execution steps.
     */
    List<Map.Entry<String, Long>> getChronometers();

    /**
     * Sets the value associated to a given result key.
     * 
     * @param name
     *        The result name.
     * @param value
     *        The associated value.
     */
    void setResultObject(String name, Object value);

    /**
     * Retrieves the value for a given result key.
     * 
     * @param name
     *        The result key string.
     * @return The value associated to the provided key. Null is returned if no associated value is found.
     */
    Object getResultObject(String name);

    /**
     * Retrieves the available result keys for this execution.
     * 
     * @return The set of available keys.
     */
    Set<String> getAvailableObjectOutputs();
}