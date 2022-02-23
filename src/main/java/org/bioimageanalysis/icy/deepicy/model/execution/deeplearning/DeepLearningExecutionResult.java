package org.bioimageanalysis.icy.deepicy.model.execution.deeplearning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.DeepLearningModel;
import org.bioimageanalysis.icy.deepicy.model.execution.ModelExecutionResult;
import org.bioimageanalysis.icy.deeplearning.Model;
import org.bioimageanalysis.icy.deeplearning.Tensor;

import icy.sequence.Sequence;

/**
 * Holds the result of the execution of a TensorFlow model.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class DeepLearningExecutionResult implements ModelExecutionResult
{
    private Model model;
    private Map<String, Tensor> resultMap;
    private Map<String, Object> resultObjectMap;
    private List<Map.Entry<String, Long>> chronometers;

    /**
     * Creates an instance with empty collections for results, resultObjects and chronometers.
     */
    public DeepLearningExecutionResult()
    {
        this.resultMap = new HashMap<>();
        this.resultObjectMap = new HashMap<>();
        this.chronometers = new ArrayList<>();
    }

    /**
     * Sets the value of a result tensor associated to a key.
     * 
     * @param name
     *        The name of the tensor.
     * @param value
     *        The tensor.
     */
    public void setResult(String name, Tensor value)
    {
        this.resultMap.put(name, value);
    }

    /**
     * Sets the model used to perform the prediction.
     * 
     * @param model
     *        The model.
     */
    public void setDescription(Model model)
    {
        this.model = model;
    }

    /**
     * Adds the given chronometers to the internal list.
     * 
     * @param chronos
     *        The list of chronometers to be added.
     */
    public void setChronometers(List<Map.Entry<String, Long>> chronos)
    {
        chronometers.clear();
        chronometers.addAll(chronos);
    }

    @Override
    public List<Map.Entry<String, Long>> getChronometers()
    {
        return chronometers;
    }

    /**
     * @return The available tensor names in the result.
     */
    public Set<String> getAvailableOutputs()
    {
        return this.resultMap.keySet();
    }

    /**
     * Retrieves the tensor with the provided name and converts it into a {@link Sequence}.
     * 
     * @param name
     *        The tensor name.
     * @return A sequence made out of the tensor.
     */
    public Sequence getSequence(String name)
    {/*
        NDArray tensor = this.resultMap.get(name);
        if (tensor == null)
            throw new IllegalArgumentException("Tensor with name \"" + name + "\" is not present.");

        Sequence outputSequence = SequenceBuilder.build(tensor,
                convertToTensorDimOrder(model.getOutputTensorShape(name)));
                */
        return null;
    }

    /**
     * Retrieves the axis represented in each dimension of the tensor based on its textual description (e.g. byxc -> [4, 1, 0, 2])
     * 
     * @param dimOrder
     *        The textual axis order of the tensor.
     * @return The axis index array of the tensor.
     * @throws IllegalArgumentException
     *         If an unknown dimension is found.
     */
    private int[] convertToTensorDimOrder(String dimOrder) throws IllegalArgumentException
    {
        int[] tensorDimOrder = new int[dimOrder.length()];
        int hasB = 0, hasI = 0, hasT = 0;
        for (int i = 0; i < dimOrder.length(); i++)
        {
            switch (dimOrder.charAt(i))
            {
                case 'b':
                    tensorDimOrder[i] = 4;
                    hasB = 1;
                    break;
                case 'i':
                    tensorDimOrder[i] = 4;
                    hasI = 1;
                    break;
                case 't':
                    tensorDimOrder[i] = 4;
                    hasT = 1;
                    break;
                case 'c':
                    tensorDimOrder[i] = 2;
                    break;
                case 'z':
                    tensorDimOrder[i] = 3;
                    break;
                case 'y':
                    tensorDimOrder[i] = 1;
                    break;
                case 'x':
                    tensorDimOrder[i] = 0;
                    break;
                default:
                    throw new IllegalArgumentException(
                            "Illegal axis for tensor dim order " + dimOrder + " (" + dimOrder.charAt(i)
                                    + ")");
            }
        }
        if (hasB + hasI + hasT > 1)
            throw new IllegalArgumentException("Has at least two of b, i or t at the same time.");
        return tensorDimOrder;
    }

    @Override
    public Set<String> getAvailableObjectOutputs()
    {
        return this.resultObjectMap.keySet();
    }

    @Override
    public void setResultObject(String name, Object value)
    {
        resultObjectMap.put(name, value);
    }

    @Override
    public Object getResultObject(String name)
    {
        return resultObjectMap.get(name);
    }

    @Override
    public void close()
    {
        //resultMap.values().forEach(Tensor::close);
    }
}
