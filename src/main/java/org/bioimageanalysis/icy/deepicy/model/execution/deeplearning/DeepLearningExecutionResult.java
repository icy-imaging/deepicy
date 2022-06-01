package org.bioimageanalysis.icy.deepicy.model.execution.deeplearning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.Nd4jToSequence;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;

import icy.sequence.Sequence;
import plugins.adufour.workbooks.IcySpreadSheet;
import plugins.adufour.workbooks.Workbooks;

/**
 * Holds the result of the execution of a TensorFlow model.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class DeepLearningExecutionResult
{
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

    public Set<String> getAvailableObjectOutputs()
    {
        return this.resultObjectMap.keySet();
    }

    public void setResultObject(String name, Object value)
    {
    	if (value instanceof Sequence) {
    		((Sequence) value).updateChannelsBounds();
    		resultObjectMap.put(name, value);
    	} else if (value instanceof Tensor && ((Tensor) value).isImage()) {
    		Sequence seq = Nd4jToSequence.build((Tensor) value);
    		seq.updateChannelsBounds();
    		resultObjectMap.put(name, seq);
    	} else if (value instanceof Tensor && !((Tensor) value).isImage()) {
    		Sequence seq = Nd4jToSequence.build((Tensor) value);
    		seq.updateChannelsBounds();
    		resultObjectMap.put(name, seq);
    	}
    }
    
    public Workbook displayList(Tensor tt) {
    	if (!tt.isImage())
    		throw new IllegalArgumentException("In order to display a tensor as a List, it cannot be "
    				+ "defined as an image. To do so: tensor.setIsImage(false)");
    	Workbook wb = Workbooks.createEmptyWorkbook();

        // Get a (possibly new) sheet
        IcySpreadSheet sheet = Workbooks.getSheet(wb, "" + 0);

        // Set the header row (all at once, easier to write!)
        sheet.setRow(0, new int[] {2,2}); // etc.
        //Workbooks.show(wb, "Workbook test", false);
        return wb;
    	
    }

    public Object getResultObject(String name)
    {
        return resultObjectMap.get(name);
    }

    public void close()
    {
        //resultMap.values().forEach(Tensor::close);
    }
}
