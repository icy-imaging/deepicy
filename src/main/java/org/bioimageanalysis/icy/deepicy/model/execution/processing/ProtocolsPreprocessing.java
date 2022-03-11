package org.bioimageanalysis.icy.deepicy.model.execution.processing;

import icy.sequence.Sequence;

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
	
	private ProtocolsPreprocessing(String protocolFile) {
		
	}
	
	public static ProtocolsPreprocessing definePreprocessin(String protocolFile) {
		return new ProtocolsPreprocessing(protocolFile);
	}
	
	public void execute(String tensorName, Sequence seq) {
		
	}

}
