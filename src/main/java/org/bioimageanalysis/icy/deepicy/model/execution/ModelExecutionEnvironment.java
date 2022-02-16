package org.bioimageanalysis.icy.deepicy.model.execution;

import java.util.Map;
import java.util.concurrent.Callable;

import org.bioimageanalysis.icy.deepicy.tools.listener.MessageProgressListener;

/**
 * Instances of this class represent an execution environment that associate a given model and a set of inputs. Calling this instance will produce a
 * {@link ModelExecutionResult} when the execution is finished.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public interface ModelExecutionEnvironment extends Callable<ModelExecutionResult>
{

    /**
     * Adds an input element to this execution environment.
     * 
     * @param key
     *        The input name.
     * @param value
     *        The object value.
     */
    void addInput(String key, Object value);

    /**
     * @return The unmodifiable map of the input values map.
     */
    Map<String, Object> getInputMap();

    /**
     * Adds a listener called when an execution progress is announced.
     * 
     * @param listener
     *        The listener.
     */
    void addProgressListener(MessageProgressListener listener);

    /**
     * Removes a listener called when an execution progress is announced.
     * 
     * @param listener
     *        The listener.
     */
    void removeProgressListener(MessageProgressListener listener);

    /**
     * Executes the inference for the given inputs and the target model.
     */
    ModelExecutionResult call() throws Exception;

}