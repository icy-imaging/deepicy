package org.bioimageanalysis.icy.deepicy.model.description;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Define each of the sample inputs spedified in the yaml file
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class SampleInputs {
	private String sampleInputsString;
	private URL sampleInputsUrl;
	private Path sampleInputPath;
	
    /**
     * Creates a {@link SampleInputs} instance.
     * 
     * @param label
     * 	label of the badge, e.g. 'Open in Colab' 
     * @param icon
     * 	optional String e.g. 'https://colab.research.google.com/assets/colab-badge.svg'
     * @param url
     * 	e.g. 'https://colab.research.google.com/github/HenriquesLab/ZeroCostDL4Mic/blob/master/Colab_notebooks/U-net_2D_ZeroCostDL4Mic.ipynb' 
     * @return The creates instance.
     */
    public static SampleInputs build(String sampleInputUrl)
    {
    	SampleInputs sampleInput = new SampleInputs();
        if (sampleInputUrl == null)
        	return null;
        sampleInput.sampleInputsString = sampleInputUrl;
        sampleInput.createSampleInputURL();
        sampleInput.createSampleInputPath();
        sampleInput.createSampleInputPath();
        return sampleInput;        
    }
    
    /**
     * Try to create an URL for the sample input if it is specified as an URL
     */
    private void createSampleInputURL() {
		try {
			sampleInputsUrl = new URL(sampleInputsString);
		} catch (MalformedURLException e) {
		}
    }
    
    /**
     * Create the Path to a sample input if it is defined in the yaml file as a local file
     */
    private void createSampleInputPath() {
    	sampleInputPath = Paths.get(sampleInputsString);
    	if (!sampleInputPath.toFile().exists())
    		sampleInputPath = null;
    }

	@Override
    public String toString()
    {
		String str = "SampleInput {";
		str += " string=" + sampleInputsString;
		if (sampleInputsUrl != null)
			str += " url=" + sampleInputsUrl.toString();
		if (sampleInputPath != null)
			str += " path=" + sampleInputPath.toString();
		str += " }";
        return str;
    }

}
