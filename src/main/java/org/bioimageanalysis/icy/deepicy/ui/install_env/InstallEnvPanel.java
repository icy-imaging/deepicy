package org.bioimageanalysis.icy.deepicy.ui.install_env;

import icy.gui.frame.IcyFrame;

import java.awt.*;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.ui.common.text.DescriptionTextArea;

/**
 * Class to create a new window that displays the progress specified by a String consumer
 *
 * @author Carlos Garcia Lopez de Haro
 */
/**
 * TODO
 * TODO
 * TODO
 * TODO reorganize the code to create a more logical and robust class
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class InstallEnvPanel {
    private IcyFrame installFrame;
    private DescriptionTextArea outputArea;
    private static String DEAFULT_TITLE = "Python environment installation with Micromamba";

    private InstallEnvPanel(String title) {
        buildOutputFrame(title);
    }

    public static InstallEnvPanel build() {
        return new InstallEnvPanel(DEAFULT_TITLE);
    }

    public static InstallEnvPanel build(String title) {
        return new InstallEnvPanel(title);
    }

    private void buildOutputFrame(String title) {
	    // Create window to get output console
    	SwingUtilities.invokeLater(new Runnable()
	    {
	        @Override
	        public void run()
	        {
	            installFrame = new IcyFrame(title, true, true);
	            outputArea = new DescriptionTextArea();
	            outputArea.setAutoscrolls(true);
	            installFrame.getContentPane().setLayout(new GridLayout());
	            installFrame.setSize(700, 300);
	            installFrame.setVisible(true);
	            installFrame.addToDesktopPane();
	            installFrame.requestFocus();
	            installFrame.setResizable(true);
	
	            installFrame.getContentPane().add(outputArea);
	            installFrame.validate();
	            installFrame.setVisible(true);
	        }
	    });
	}
    
    public Consumer<String> getInstallationProgressConsumer() {
    	Consumer<String> progressConsumer = (String b) -> {
    		outputArea.addHtml(b);
    		/*
    		SwingUtilities.invokeLater(() -> {
		    		outputArea.addHtml(b);
		    		outputArea.validate();
		            installFrame.validate();
    			});
    			*/
    		};
		return progressConsumer;
    }
    
    public void close() {
    	if (outputArea != null)
    		SwingUtilities.invokeLater(() -> {
        		outputArea.removeAll();
        		outputArea = null;
        	});	
    	if (installFrame != null)
    		SwingUtilities.invokeLater(() -> {
	        	installFrame.removeAll();
	        	installFrame.close();
	        	installFrame.dispose();
	        	installFrame = null;
	    	});	
    }
}
