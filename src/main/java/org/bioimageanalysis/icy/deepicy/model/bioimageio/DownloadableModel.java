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
	 * Constructor that contains all the info and is able to download a BioImage.io model
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private DownloadableModel(ModelDescriptor descriptor) {
		retriveDownloadModelLinks(descriptor);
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
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void retriveDownloadModelLinks(ModelDescriptor descriptor) {
		downloadableLinks = new ArrayList<Map<String, String>>();
		String downloadURL = descriptor.getDownload_url();
		if (downloadURL != null && checkURL(downloadURL)) {
			Map<String, String> map = new HashMap<String, String>();
			map.put("download_url", downloadURL);
			downloadableLinks.add(map);
			return;
		}
		addAttachments(descriptor);
		addRDF(descriptor);
		addSampleInputs(descriptor);
		addSampleOutputs(descriptor);
		addTestInputs(descriptor);
		addTestOutputs(descriptor);
		addWeights(descriptor);
	}
	
	/**
	 * Add weight links to the downloadable links
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addWeights(ModelDescriptor descriptor) {
		ModelWeight weights = descriptor.getWeights();
		int c = 0;
		for (String ww : weights.getEnginesList()) {
			try {
				WeightFormatInterface w = weights.getWeightsByIdentifier(ww);
				if (w.getSource() != null && checkURL(w.getSource())) {
					Map<String, String> map = new HashMap<String, String>();
					map.put("weights_" + c ++, w.getSource());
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
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addTestInputs(ModelDescriptor descriptor) {
		List<String> sampleInps = descriptor.getTest_inputs();
		int c = 0;
		for (String ss : sampleInps) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("test_input_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the test outputs to the dowloadable links
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addTestOutputs(ModelDescriptor descriptor) {
		List<String> sampleOuts = descriptor.getTest_outputs();
		int c = 0;
		for (String ss : sampleOuts) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("test_output_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the sample inputs to the dowloadable links
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addSampleInputs(ModelDescriptor descriptor) {
		List<String> sampleInps = descriptor.getSample_inputs();
		int c = 0;
		for (String ss : sampleInps) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("sample_input_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the sample outputs to the dowloadable links
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addSampleOutputs(ModelDescriptor descriptor) {
		List<String> sampleOuts = descriptor.getSample_outputs();
		int c = 0;
		for (String ss : sampleOuts) {
			if (ss != null && checkURL(ss)) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("sample_output_" + c ++, ss);
				downloadableLinks.add(map);
			}
		}
	}
	
	/**
	 * Add the rdf.yaml file to the downloadable links of the model
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addRDF(ModelDescriptor descriptor) {
		String rdf = descriptor.getRDFSource();
		if (rdf != null && checkURL(rdf)) {
			Map<String, String> map = new HashMap<String, String>();
			map.put("rdf_source", rdf);
			downloadableLinks.add(map);
		}
	}
	
	/**
	 * Add the attachment files to the downloadable links of the model
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addAttachments(ModelDescriptor descriptor) {
		Map<String, Object> attachments = descriptor.getAttachments();
		int c = 0;
		for (String kk : attachments.keySet()) {
			if (attachments.get(kk) instanceof String && checkURL((String) attachments.get(kk))) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("attachment_" + c ++, (String) attachments.get(kk));
				downloadableLinks.add(map);
			} else if (attachments.get(kk) instanceof URL) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("attachment_" + c ++, ((URL) attachments.get(kk)).toString());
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

}
