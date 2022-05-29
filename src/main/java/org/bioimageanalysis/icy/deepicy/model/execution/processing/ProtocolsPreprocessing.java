package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.File;
import java.util.HashMap;
import java.util.List;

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
// TODO add possibility to add parameters to the protocol files
public class ProtocolsPreprocessing {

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
		return outDic;
	}
	
	/**
	 * Run an Icy Protocol for pre-processing on the wanted image
	 * 
	 * @return HashMap with the output of the protocol processing defined by 
	 * its tensor name
	 */
	private HashMap<String, Object> runPreprocessing() {
		HashMap<String, Object> outs = new HashMap<String, Object>();
        if (this.preWorkFlow != null)
        {
            System.out.println("Input variables: " + tensorName);
            List<BlockDescriptor> preBlockDescriptors = preWorkFlow.getBlockDescriptors(true);
            try
            {
                BlockDescriptor inputBlock =
                        BlockDescriptor.findInputBlockDescriptor(tensorName, preBlockDescriptors);
                ((Var<Sequence>) inputBlock.getVariable()).setValue(seq);
            }
            catch (Exception e)
            {
                System.err.println(
                        "Could not set input variable " + tensorName + " for protocols pre processing: " + e.getMessage());
            }
            preWorkFlow.runWorkFlow(true);
            BlockDescriptor outputBlock =
                    BlockDescriptor.findOutputBlockDescriptor(tensorName, preBlockDescriptors);
            while (outputBlock.getStatus() == BlockDescriptor.BlockStatus.DIRTY)
            {
                if (Thread.interrupted())
                    break;

                ThreadUtil.sleep(100);
            }
            Object value = outputBlock.getVariable().getValue();
            outs.put(tensorName, value);
        }
        return outs;
	}
}
