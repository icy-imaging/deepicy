package org.bioimageanalysis.icy.deepicy.model.bioimageio;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.weights.ModelWeight;
import org.bioimageanalysis.icy.deepicy.model.description.weights.WeightFormatInterface;

/**
 * Class to manage the downloading of models from the BioImage.io
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class DownloadableModel {
	/**
	 * Array of Strings that contain all the links needed to download a BioImage.io model
	 */
	private ArrayList<Map<String, String>> downloadableLinks;
	/**
	 * Model descriptor containing all the information about the model
	 */
	private ModelDescriptor descriptor;
	/**
	 * Key for the map that contains the download URL of the model 
	 */
	private static String downloadURLKey = "download_url";
	/**
	 * Key for the map that contains the attachments of the model 
	 */
	private static String attachmentsKey = "attachments";
	/**
	 * Key for the map that contains the weights of the model 
	 */
	private static String weightsKey = "weights";
	/**
	 * Key for the map that contains the rdf URL of the model 
	 */
	private static String rdfKey = "rdf_source";
	/**
	 * Key for the map that contains the sample inputs of the model 
	 */
	private static String sampleInputsKey = "sample_input";
	/**
	 * Key for the map that contains the sample outputs of the model 
	 */
	private static String sampleOutputsKey = "sample_output";
	/**
	 * Key for the map that contains the test inputsof the model 
	 */
	private static String testInputsKey = "test_input";
	/**
	 * Key for the map that contains the test outputs of the model 
	 */
	private static String testOutputsKey = "test_output";
	
	/**
	 * Constructor that contains all the info and is able to download a BioImage.io model
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private DownloadableModel(ModelDescriptor descriptor) {
		this.descriptor = descriptor;
		retriveDownloadModelLinks();
	}

	/**
	 * Build a constructor that contains all the info and is able to download a BioImage.io model
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	public static DownloadableModel build(ModelDescriptor descriptor) {
		return new DownloadableModel(descriptor);
	}
	
	/**
	 * Retrieve the list of strings (URLs) that need to be donloaded to create the 
	 * BioImage.io model specified in the rdf.yaml
	 */
	private void retriveDownloadModelLinks() {
		downloadableLinks = new ArrayList<Map<String, String>>();
		String downloadURL = descriptor.getDownload_url();
		if (downloadURL != null && checkURL(downloadURL)) {
			Map<String, String> map = new HashMap<String, String>();
			map.put(downloadURLKey, downloadURL);
			downloadableLinks.add(map);
			return;
		}
		addAttachments();
		addRDF();
		addSampleInputs();
		addSampleOutputs();
		addTestInputs();
		addTestOutputs();
		addWeights();
	}
	
	/**
	 * Add weight links to the downloadable links
	 */
	private void addWeights() {
		ModelWeight weights = descriptor.getWeights();
		int c = 0;
		for (String ww : weights.getEnginesList()) {
			try {
				WeightFormatInterface w = weights.getWeightsByIdentifier(ww);
				if (w.getSource() != null && checkURL(w.getSource())) {
					Map<String, String> map = new HashMap<String, String>();
					map.put(weightsKey + "_" + c ++, w.getSource());
					downloadableLinks.add(map);
				}
			} catch (Exception ex) {
				// The exception is thrown whenever the weight format is not present.
				// This exception will not be thrown here because the weight formats are retrieved from the same object
			}
		}
	}
	
	/**
	 * Add the test inputs to the dowloadable links
	 */
	private void addTestInputs() {
		List<String> sampleInps = descriptor.getTest_inputs();
		int c = 0;
		for (String ss : sampleInps) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put(testInputsKey + "_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the test outputs to the dowloadable links
	 */
	private void addTestOutputs() {
		List<String> sampleOuts = descriptor.getTest_outputs();
		int c = 0;
		for (String ss : sampleOuts) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put(testOutputsKey + "_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the sample inputs to the dowloadable links
	 */
	private void addSampleInputs() {
		List<String> sampleInps = descriptor.getSample_inputs();
		int c = 0;
		for (String ss : sampleInps) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put(sampleInputsKey + "_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the sample outputs to the dowloadable links
	 */
	private void addSampleOutputs() {
		List<String> sampleOuts = descriptor.getSample_outputs();
		int c = 0;
		for (String ss : sampleOuts) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put(sampleOutputsKey + "_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the rdf.yaml file to the downloadable links of the model
	 */
	private void addRDF() {
		String rdf = descriptor.getRDFSource();
		if (rdf != null && checkURL(rdf)) {
			Map<String, String> map = new HashMap<String, String>();
			map.put(rdfKey, rdf);
			downloadableLinks.add(map);
		}
	}
	
	/**
	 * Add the attachment files to the downloadable links of the model
	 */
	private void addAttachments() {
		Map<String, Object> attachments = descriptor.getAttachments();
		int c = 0;
		for (String kk : attachments.keySet()) {
			if (attachments.get(kk) instanceof String && checkURL((String) attachments.get(kk))) {
				Map<String, String> map = new HashMap<String, String>();
				map.put(attachmentsKey + "_" + c ++, (String) attachments.get(kk));
				downloadableLinks.add(map);
			} else if (attachments.get(kk) instanceof URL) {
				Map<String, String> map = new HashMap<String, String>();
				map.put(attachmentsKey + "_" + c ++, ((URL) attachments.get(kk)).toString());
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Check if a String contains a valid URL
	 * @param str
	 * 	str that might contain an URL
	 * @return true if the String corresponds to an URL and false otherwise
	 */
	public static boolean checkURL(String str) {
		try {
			URL url = new URL(str);
		    return true;
		} catch (MalformedURLException e) {
			return false;
		}
	}
	
	/**
	 * Get list of links that need to be downloaded to create a model
	 * @return the list of links to be downloaded
	 */
	public List<String> getListOfLinks() {
		List<String> links = new ArrayList<String>();
		for (Map<String, String> map : this.downloadableLinks) {
			for (String kk : map.keySet())
				links.add(map.get(kk));
		}
		return links;
	}

}
