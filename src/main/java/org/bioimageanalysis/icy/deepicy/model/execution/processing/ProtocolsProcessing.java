package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * Class that handles the Icy Protocols processing transformations 
 * and the tensors produced by them
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
// TODO add possibility to add parameters to the protocol files
public class ProtocolsProcessing {

	/**
	 * Name of the tensor that is going to be processed
	 */
	private String tensorName;
	/**
	 * Sequence containing the information of the tensor processed
	 */
	private Sequence seq;
	/**
	 * Ready to execute protocols workflow built from a protocols file
	 */
	private WorkFlow workFlow;
	
	/**
	 * Create processing object that contains the path to a processing protocol file
	 * @param protocolFile
	 * 	file that contains the Icy protocols to run processing
	 * @throws InvalidArgumentException if the file does not correspond to an Icy protocol file
	 */
	private ProtocolsProcessing(String protocolFile) throws InvalidArgumentException {
        if (protocolFile != null)
        {
            final Document xml = XMLUtil.loadDocument(new File(protocolFile));

            // Discard invalid files
            if (xml == null)
                throw new IllegalArgumentException(protocolFile + " is not a valid protocol file");

            workFlow = new WorkFlow(true);
            if (!BlocksML.getInstance().loadWorkFlow(xml, workFlow)) {
            	workFlow = null;
            	throw new InvalidArgumentException("Unable to load Protocols processing from protocols file: " + protocolFile);
            }
        }
	}
	
	/**
	 * Create an Icy Protocols processing object
	 * @param protocolFile
	 * 	path to the protocol file containing the icy protocol
	 * @return the Icy Protocol processing object
	 * @throws InvalidArgumentException if the file path provided does not correspond to
	 * 	an Icy protocol
	 */
	public static ProtocolsProcessing defineProcessing(String protocolFile) throws InvalidArgumentException {
		return new ProtocolsProcessing(protocolFile);
	}
	
	/**
	 * Executes the Icy protocol processing on the provided Icy sequence with
	 * the corresponding tensor name
	 * @param tensorName
	 * 	name of the tensor where processing is going to be executed
	 * @param seq
	 * 	sequence containing the information about the tensor
	 * @return a Map with the resulting image after processing and the corresponding name
	 */
	public LinkedHashMap<String, Object> execute(String tensorName, Sequence seq) {
		this.tensorName = tensorName;
		this.seq = seq;
		LinkedHashMap<String, Object> outDic = runProcessing();
		return outDic;
	}
	
	/**
	 * Run an Icy Protocol for processing on the wanted image
	 * 
	 * @return HashMap with the output of the protocol processing defined by 
	 * its tensor name
	 */
	private LinkedHashMap<String, Object> runProcessing() {
		LinkedHashMap<String, Object> outs = new LinkedHashMap<String, Object>();
        if (this.workFlow != null)
        {
            System.out.println("Input variables: " + tensorName);
            List<BlockDescriptor> blockDescriptors = workFlow.getBlockDescriptors(true);
            try
            {
                BlockDescriptor inputBlock =
                        BlockDescriptor.findInputBlockDescriptor(tensorName, blockDescriptors);
                ((Var<Sequence>) inputBlock.getVariable()).setValue(seq);
            }
            catch (Exception e)
            {
                System.err.println(
                        "Could not set input variable " + tensorName + " for protocols processing: " + e.getMessage());
            }
            workFlow.runWorkFlow(true);
            BlockDescriptor outputBlock =
                    BlockDescriptor.findOutputBlockDescriptor(tensorName, blockDescriptors);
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
