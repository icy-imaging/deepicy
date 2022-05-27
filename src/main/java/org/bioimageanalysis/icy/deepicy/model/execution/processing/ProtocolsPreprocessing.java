package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bioimageanalysis.icy.deepicy.model.execution.tf1.TensorFlowModelExecution;
import org.w3c.dom.Document;

import icy.sequence.Sequence;
import icy.system.thread.ThreadUtil;
import icy.util.XMLUtil;
import io.minio.errors.InvalidArgumentException;
import plugins.adufour.blocks.lang.BlockDescriptor;
import plugins.adufour.blocks.lang.WorkFlow;
import plugins.adufour.blocks.util.BlocksML;
import plugins.adufour.vars.lang.Var;

/**
 * Class that handles the Icy Protocols pre-processing transformations 
 * and the tensors produced by them
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class ProtocolsPreprocessing {
	/**
	 * String containing the path to the pre-processing protocol file
	 */
	private String protocolFile;
	/**
	 * Name of the tensor that is going to be pre-processed
	 */
	private String tensorName;
	/**
	 * Sequence containing the information of the tensor pre-processed
	 */
	private Sequence seq;
	private WorkFlow preWorkFlow;
	
	/**
	 * Create pre-processing object that contains the path to a pre-processing protocol file
	 * @param protocolFile
	 * 	file that contains the Icy protocols to run pre-processing
	 * @throws InvalidArgumentException if the file does not correspond to an Icy protocol file
	 */
	private ProtocolsPreprocessing(String protocolFile) throws InvalidArgumentException, Exception {
        WorkFlow preWorkFlow = null;
        if (protocolFile != null)
        {
            final Document xml = XMLUtil.loadDocument(new File(protocolFile));

            // Discard invalid files
            if (xml == null)
                throw new IllegalArgumentException(protocolFile + " is not a valid protocol file");

            preWorkFlow = new WorkFlow(true);
            if (BlocksML.getInstance().loadWorkFlow(xml, preWorkFlow)) {
            	// TODO improve exception
            	throw new Exception();
            }
            this.protocolFile = protocolFile;
            this.preWorkFlow = preWorkFlow;
        }
	}
	
	/**
	 * Create an Icy Protocols pre-processing object
	 * @param protocolFile
	 * 	path to the protocol file containing the icy protocol
	 * @return the Icy Protocol pre-processing object
	 * @throws InvalidArgumentException if the file path provided does not correspond to
	 * 	an Icy protocol
	 */
	public static ProtocolsPreprocessing definePreprocessing(String protocolFile) throws InvalidArgumentException, Exception {
		return new ProtocolsPreprocessing(protocolFile);
	}
	
	/**
	 * Executes the Icy protocol pre-processing on the provided Icy sequence with
	 * the corresponding tensor name
	 * @param tensorName
	 * 	name of the tensor where preprocessing is going to be executed
	 * @param seq
	 * 	sequence containing the information about the tensor
	 * @return a Map with the resulting image after pre-processing and the corresponding name
	 */
	public HashMap<String, Object> execute(String tensorName, Sequence seq) {
		this.tensorName = tensorName;
		this.seq = seq;
		HashMap<String, Object> outDic = runPreprocessing();
		outDic.put(this.tensorName, this.seq);
		return outDic;
	}
	
	/**
	 * Run an Icy Protocol for pre-processing on the wanted image
	 */
	private HashMap<String, Object> runPreprocessing() {
        if (this.preWorkFlow != null)
        {
            List<BlockDescriptor> preBlockDescriptors = preWorkFlow.getBlockDescriptors(true);
            Set<String> inputNames = new HashSet<>(inputValuesMap.keySet());
            inputNames.forEach(inputName -> {
                try
                {
                    BlockDescriptor inputBlock =
                            BlockDescriptor.findInputBlockDescriptor(inputName, preBlockDescriptors);
                    ((Var<Sequence>) inputBlock.getVariable()).setValue((Sequence) inputValuesMap.get(inputName));
                }
                catch (Exception e)
                {
                    System.err.println(
                            "Could not set input variable " + inputName + " for pre processing: " + e.getMessage());
                }
            });
            preWorkFlow.runWorkFlow(true);
            inputNames.forEach(inputName -> {
                BlockDescriptor outputBlock =
                        BlockDescriptor.findOutputBlockDescriptor(inputName, preBlockDescriptors);
                while (outputBlock.getStatus() == BlockDescriptor.BlockStatus.DIRTY)
                {
                    if (Thread.interrupted())
                        break;

                    ThreadUtil.sleep(100);
                }
                Object value = outputBlock.getVariable().getValue();
                inputValuesMap.put(inputName, value);
            });
            System.out.println("Input variables: " + inputNames);
        }
	}
	


    private void executeStandardPostProcessing(WorkFlow postProcessingProtocol)
    {/*
    	
        if (postProcessingProtocol != null)
        {
            List<BlockDescriptor> postBlockDescriptors = postProcessingProtocol.getBlockDescriptors(true);
            Set<String> outputNames = new HashSet<>(result.getAvailableObjectOutputs());

            System.out.println("Output variables: " + outputNames);
            outputNames.forEach(outputName -> {
                try
                {
                    Sequence outputSequence = (Sequence) result.getResultObject(outputName);
                    outputSequence.updateChannelsBounds(true);
                    BlockDescriptor inputBlock =
                            BlockDescriptor.findInputBlockDescriptor(outputName, postBlockDescriptors);
                    @SuppressWarnings("unchecked")
                    Var<Sequence> seqVar = ((Var<Sequence>) inputBlock.getVariable()); // Should be a sequence
                    seqVar.setValue(outputSequence);
                }
                catch (Exception e)
                {
                    System.err.println(
                            "Could not set output variable " + outputName + " for post processing: " + e.getMessage());
                }
            });
            postProcessingProtocol.runWorkFlow(true);

            outputNames.forEach(outputName -> {
                BlockDescriptor outputBlock =
                        BlockDescriptor.findOutputBlockDescriptor(outputName, postBlockDescriptors);
                while (outputBlock.getStatus() == BlockDescriptor.BlockStatus.DIRTY)
                {
                    if (Thread.interrupted())
                        break;

                    ThreadUtil.sleep(100);
                }
                Object value = outputBlock.getVariable().getValue();
                result.setResultObject(outputName, value);
            });
        }
        */
    }

    @SuppressWarnings("unchecked")
    private void executeCustomPreProcessing()
    {
    	/*
        if (preProcessingProtocol != null)
        {
            List<BlockDescriptor> preBlockDescriptors = preProcessingProtocol.getBlockDescriptors(true);
            Set<String> inputNames = new HashSet<>(inputValuesMap.keySet());
            inputNames.forEach(inputName -> {
                try
                {
                    BlockDescriptor inputBlock =
                            BlockDescriptor.findInputBlockDescriptor(inputName, preBlockDescriptors);
                    ((Var<Sequence>) inputBlock.getVariable()).setValue((Sequence) inputValuesMap.get(inputName));
                }
                catch (Exception e)
                {
                    System.err.println(
                            "Could not set input variable " + inputName + " for pre processing: " + e.getMessage());
                }
            });
            preProcessingProtocol.runWorkFlow(true);
            inputNames.forEach(inputName -> {
                BlockDescriptor outputBlock =
                        BlockDescriptor.findOutputBlockDescriptor(inputName, preBlockDescriptors);
                while (outputBlock.getStatus() == BlockDescriptor.BlockStatus.DIRTY)
                {
                    if (Thread.interrupted())
                        break;

                    ThreadUtil.sleep(100);
                }
                Object value = outputBlock.getVariable().getValue();
                inputValuesMap.put(inputName, value);
            });
            System.out.println("Input variables: " + inputNames);
        }
        */
    }
}
