package org.bioimageanalysis.icy.deepicy.model.bioimageio;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;

/**
 * Class to manage the downloading of models from the BioImage.io
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class DownloadableModel {
	
	private ArrayList<String> downloadableLinks;
	
	private DownloadableModel(ModelDescriptor descriptor) {
		retriveDownloadModelLinks(descriptor);
	}
	
	public static DownloadableModel build(ModelDescriptor descriptor) {
		return new DownloadableModel(descriptor);
	}
	
	private void retriveDownloadModelLinks(ModelDescriptor descriptor) {
		String downloadURL = descriptor.getDownload_url();
		if (downloadURL != null && checkURL(downloadURL)) {
			downloadableLinks = new ArrayList<String>();
			downloadableLinks.add(downloadURL);
			return;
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
