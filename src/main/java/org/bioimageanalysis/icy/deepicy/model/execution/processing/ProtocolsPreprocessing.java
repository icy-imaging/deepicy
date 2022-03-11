package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.File;
import java.util.HashMap;

import org.w3c.dom.Document;

import icy.sequence.Sequence;
import icy.util.XMLUtil;
import io.minio.errors.InvalidArgumentException;
import plugins.adufour.blocks.lang.WorkFlow;
import plugins.adufour.blocks.util.BlocksML;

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
	public HashMap<String, Sequence> execute(String tensorName, Sequence seq) {
		this.tensorName = tensorName;
		this.seq = seq;
		runPreprocessing();
		HashMap<String, Sequence> outDic = new HashMap<String, Sequence>();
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

}
