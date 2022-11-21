package org.bioimageanalysis.icy.deepicy.model.bioimageio;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;

import javax.net.ssl.HttpsURLConnection;

import org.bioimageanalysis.icy.deepicy.ui.common.logger.Log;
import org.bioimageanalysis.icy.deeplearning.versionmanagement.AvailableDeepLearningVersions;

import com.google.gson.Gson;
import com.google.gson.internal.LinkedTreeMap;

public class BioEngineAvailableModels {

	private ArrayList<LinkedTreeMap<String, String>> collection;
	private ArrayList<String> conversion_logs;
	private String description;
	private String format_version;
	private String name;
	private ArrayList<String> tags;
	private String type;
	private String version;

	
	public static AvailableDeepLearningVersions load()
    {
        BufferedReader br = new BufferedReader(new InputStreamReader(
                AvailableDeepLearningVersions.class.getClassLoader().getResourceAsStream("availableDLVersions.json")));
        Gson g = new Gson();
        AvailableDeepLearningVersions availableVersions = g.fromJson(br, AvailableDeepLearningVersions.class);
        return availableVersions;
    }

	/**
	 * Method used to read a yaml or json file from a server as a raw string
	 * @param url
	 * 	String url of the file
	 * @return a String representation of the file. It is null if the file was not accessed
	 */
	public static void main(String[] args) {

		HttpsURLConnection con = null;
		String url = "https://raw.githubusercontent.com/bioimage-io/bioengine-model-runner/gh-pages/manifest.bioengine.json";
		try {
			URL u = new URL(url);
			con = (HttpsURLConnection) u.openConnection();
			con.connect();
			InputStream inputStream = con.getInputStream();
			InputStreamReader inpStreamReader = new InputStreamReader(inputStream);
	        BufferedReader br = new BufferedReader(inpStreamReader);
	        Gson g = new Gson();
	        BioEngineAvailableModels availableVersions = g.fromJson(br, BioEngineAvailableModels.class);
	        System.out.print(false);
	        br.close();
	        inpStreamReader.close();
	        inputStream.close();
		} 
		catch (MalformedURLException ex) {
			System.out.println(Log.getCurrentTime() + " -- BioImage.io: There has been an error accessing the API. No model retrieved");
			ex.printStackTrace();
		} 
		catch (IOException ex) {
			System.out.println(Log.getCurrentTime() + " -- BioImage.io: There has been an error accessing the API. No model retrieved");
			ex.printStackTrace();
		} 
	}
}
