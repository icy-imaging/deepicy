package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bioimageanalysis.icy.deepicy.model.execution.deeplearning.ModelExecutionResult;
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
	
	/**
	 * Create pre-processing object that contains the path to a pre-processing protocol file
	 * @param protocolFile
	 * 	file that contains the Icy protocols to run pre-processing
	 * @throws InvalidArgumentException if the file does not correspond to an Icy protocol file
	 */
	private ProtocolsPreprocessing(String protocolFile) throws InvalidArgumentException {
		if (!(new File(protocolFile).isFile()))
				throw new InvalidArgumentException("The provided protocol file is not a file.");
		if (protocolFile.endsWith(".xml"))
			throw new InvalidArgumentException("The provided protocol file should be an .xml file.");
		this.protocolFile = protocolFile;
		
	}
	
	/**
	 * Create an Icy Protocols pre-processing object
	 * @param protocolFile
	 * 	path to the protocol file containing the icy protocol
	 * @return the Icy Protocol pre-processing object
	 * @throws InvalidArgumentException if the file path provided does not correspond to
	 * 	an Icy protocol
	 */
	public static ProtocolsPreprocessing definePreprocessing(String protocolFile) throws InvalidArgumentException {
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
		runPreprocessing();
		HashMap<String, Object> outDic = new HashMap<String, Object>();
		outDic.put(this.tensorName, this.seq);
		return outDic;
	}
	
	/**
	 * Run an Icy Protocol for pre-processing on the wanted image
	 */
	private void runPreprocessing() {
        final Document xml = XMLUtil.loadDocument(new File(protocolFile));
        // Discard invalid files
        if (xml == null)
            throw new IllegalArgumentException(protocolFile + " is not a valid protocol file");

        WorkFlow preWorkFlow = new WorkFlow(true);
        if (!BlocksML.getInstance().loadWorkFlow(xml, preWorkFlow))
            throw new IllegalArgumentException("Unable to load Icy Protocol in " + protocolFile + ".");
        preWorkFlow.runWorkFlow(true);
	}
	


    private void executeStandardPostProcessing(ModelExecutionResult result)
    {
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
    }

    @SuppressWarnings("unchecked")
    private void executeCustomPreProcessing()
    {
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
    }
}
