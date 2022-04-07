package org.bioimageanalysis.icy.deepicy.model.bioimageio;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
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
	private ArrayList<String> downloadableLinks;
	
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
		downloadableLinks = new ArrayList<String>();
		String downloadURL = descriptor.getDownload_url();
		if (downloadURL != null && checkURL(downloadURL)) {
			downloadableLinks.add(downloadURL);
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
		for (String ww : weights.getEnginesList()) {
			try {
				WeightFormatInterface w = weights.getWeightsByIdentifier(ww);
				downloadableLinks.add(w.getSource());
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
		for (String ss : sampleInps) {
			if (ss != null && checkURL(ss)) {
				downloadableLinks.add(ss);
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
		for (String ss : sampleOuts) {
			if (ss != null && checkURL(ss)) {
				downloadableLinks.add(ss);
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
		for (String ss : sampleInps) {
			if (ss != null && checkURL(ss)) {
				downloadableLinks.add(ss);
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
		for (String ss : sampleOuts) {
			if (ss != null && checkURL(ss)) {
				downloadableLinks.add(ss);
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
			downloadableLinks.add(rdf);
		}
	}
	
	/**
	 * Add the attachment files to the downloadable links of the model
	 * @param descriptor
	 * 	information about the model from the rdf.yaml
	 */
	private void addAttachments(ModelDescriptor descriptor) {
		Map<String, Object> attachments = descriptor.getAttachments();
		for (String kk : attachments.keySet()) {
			if (attachments.get(kk) instanceof String && checkURL((String) attachments.get(kk))) {
				downloadableLinks.add((String) attachments.get(kk));
			} else if (attachments.get(kk) instanceof URL) {
				downloadableLinks.add(((URL) attachments.get(kk)).toString());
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
