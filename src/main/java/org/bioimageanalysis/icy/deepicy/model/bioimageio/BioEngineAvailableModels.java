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
import org.bioimageanalysis.icy.deeplearning.utils.Constants;
import org.bioimageanalysis.icy.deeplearning.versionmanagement.AvailableDeepLearningVersions;

import com.google.gson.Gson;
import com.google.gson.internal.LinkedTreeMap;

public class BioEngineAvailableModels {

	/**
	 * Collection of models available at the bioengine
	 */
	private ArrayList<LinkedTreeMap<String, String>> collection;
	/**
	 * Logs for the CI of the Bioengine
	 */
	private ArrayList<String> conversion_logs;
	/**
	 * Description of the file
	 */
	private String description;
	/**
	 * Format version
	 */
	private String format_version;
	/**
	 * Name of the file
	 */
	private String name;
	/**
	 * Tags fo the file
	 */
	private ArrayList<String> tags;
	/***
	 * Type of the file
	 */
	private String type;
	/**
	 * Version of the file
	 */
	private String version;

	/**
	 * URL of the Json file containing the bioengine compatible models json
	 */
	final private static String BIOENGINE_COMPATIBLE_JSON = 
			"https://raw.githubusercontent.com/bioimage-io/bioengine-model-runner/gh-pages/manifest.bioengine.json";

	/**
	 * Method that parses the json file that contains all the supported models by the BioEngine
	 * @return obejct containing the spported models by the bioengine
	 * @throws IOException if the bioengine website cannot 
	 * be accessed or if there is any error parsing the json
	 */
	public static BioEngineAvailableModels load() throws IOException
    {
		HttpsURLConnection con;
		try {
			URL url = new URL(BIOENGINE_COMPATIBLE_JSON);
			con = (HttpsURLConnection) url.openConnection();
		} catch (IOException ex) {
			throw new IOException("Unable to access the following link: " + BIOENGINE_COMPATIBLE_JSON
					+ System.lineSeparator() + "Please, check your Internet connection. If the site does "
					+ "not exist, please report it at : " + Constants.ISSUES_LINK);
		}
		try (InputStream inputStream = con.getInputStream();
			InputStreamReader inpStreamReader = new InputStreamReader(inputStream);
		    BufferedReader br = new BufferedReader(inpStreamReader);){
	        Gson g = new Gson();
	        return g.fromJson(br, BioEngineAvailableModels.class); 
		} catch (IOException ex) {
			throw new IOException("Unable to parse JSON that contains BioEngine compatible models at: "
					+ System.lineSeparator() + BIOENGINE_COMPATIBLE_JSON + System.lineSeparator()
					+ ex.getCause().toString());
		}
    }
}
