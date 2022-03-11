package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import java.io.File;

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
	
	private ProtocolsPreprocessing(String protocolFile) throws InvalidArgumentException {
		if (!(new File(protocolFile).isFile()))
				throw new InvalidArgumentException("The provided protocol file is not a file.");
		if (protocolFile.endsWith(".xml"))
			throw new InvalidArgumentException("The provided protocol file should be an .xml file.");
		this.protocolFile = protocolFile;
		
	}
	
	public static ProtocolsPreprocessing definePreprocessing(String protocolFile) throws InvalidArgumentException {
		return new ProtocolsPreprocessing(protocolFile);
	}
	
	public void execute(String tensorName, Sequence seq) {
		this.tensorName = tensorName;
		this.seq = seq;
	}
	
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
