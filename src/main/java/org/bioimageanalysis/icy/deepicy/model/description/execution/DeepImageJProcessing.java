package org.bioimageanalysis.icy.deepicy.model.description.execution;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;

/** TODO be able to run JAva specific code
 * Class to define the DeepImageJ specific transformations. DeepIcy cannot yet execute
 * the model specific Java transformations of some DeepImageJ models due to the DIJ
 * specific interface that is not implemented in Icy
 * 
 * 
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class DeepImageJProcessing {
	
	/**
	 * List of macro files containing any kind of pre- or post-processing
	 */
	private List<String> macros;
	/**
	 * Whether the processing executes an external executable.
	 */
	private boolean containsJava = false;
	/**
	 * Key used in the rdf.yaml to specify that the processing uses Macro
	 */
	private static String macroKey = "ij.IJ::runMacroFile";
	/**
	 * Key for the specs in the processing map
	 */
	private static String specsKey = "specs";
	/**
	 * Key for the kwargs in the transformations map
	 */
	private static String kwargsKey = "kwargs";
	
	/**
	 * Build the DIJ processing object
	 * @param prediction
	 * 	map from the rdf.yaml containing the info about DIJ processing
	 * @return the object with the needed processing
	 */
	public static DeepImageJProcessing build(Object prediction) {
		DeepImageJProcessing dijProcessing = new DeepImageJProcessing();
		dijProcessing.macros = new ArrayList<String>();
		if (prediction == null) {
			return dijProcessing;
		} else if (prediction instanceof List<?>) {
			dijProcessing.buildFromList((List<Object>) prediction);
		} else if (prediction instanceof HashMap<?, ?>) {
			dijProcessing.buildFromMap((HashMap<String, Object>) prediction);
		}
		return dijProcessing;
		
		
	}
	
	private void buildFromList(List<Object> prediction) {
		
	}
	
	/**
	 * build the {@link #DeepImageJProcessing()} object with information from a map
	 * @param prediction
	 * 	map containing information about DIJ processing
	 */
	private void buildFromMap(HashMap<String, Object> prediction) {
		
		for (Entry<String, Object> entry : prediction.entrySet()) {
			if (entry.getKey().equals(specsKey) && entry.getValue().equals(macroKey))
				macros.add((String) entry.getValue());
			else if (entry.getKey().equals(specsKey))
				containsJava = true;
		}
	}

}
