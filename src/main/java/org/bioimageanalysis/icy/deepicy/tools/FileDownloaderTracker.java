package org.bioimageanalysis.icy.deepicy.tools;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bioimageanalysis.icy.deepicy.tools.listener.MessageProgressListener;

/**
 * Class that tracks the download of a file from the Internet and prints the progress in the GUI
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class FileDownloaderTracker implements Runnable{
    /**
     * List of {@link MessageProgressListener} that notidy the progress to the main GUI
     */
    private List<MessageProgressListener> progressListeners;
    /**
     * Path to the file whose download is going to be tracked
     */
    private String filename;
    /**
     * Size of the file whose download is going to be tracked
     */
    private double fileSize;
    /**
     * Thread that opens this thread. Used to monitor when the stop button has been pressed
     */
    private Thread thread;
	
	/**
	 * Constructor of the class that tracks the download of a file
	 */
	public FileDownloaderTracker() {
        this.progressListeners = new ArrayList<>();
	}

    /**
     * Adds a listener called when an execution progress is announced.
     * 
     * @param listener
     *        The listener.
     */
    public void addProgressListener(MessageProgressListener listener)
    {
        progressListeners.add(listener);
    }

    /**
     * Removes a listener called when an execution progress is announced.
     * 
     * @param listener
     *        The listener.
     */
    public void removeProgressListener(MessageProgressListener listener)
    {
        progressListeners.remove(listener);
    }

    private void notifyProgress(double progress, String message)
    {
        progressListeners.forEach(l -> l.notifyProgress(progress, message));
    }
    
    /**
     * Set the name in the local repo of the file to be downloaded
     * @param filename
     * 	the path to the file
     */
    public void setFilename(String filename) {
    	this.filename = filename;
    }
    
    /**
     * Set the size of the file to be downloaded
     * @param fileSize
     * 	size of the file in bytes
     */
    public void setFileSize(double fileSize) {
    	this.fileSize = fileSize;
    }

	@Override
	public void run() {
		while (!thread.isInterrupted()) {
			
		}
	}

}
