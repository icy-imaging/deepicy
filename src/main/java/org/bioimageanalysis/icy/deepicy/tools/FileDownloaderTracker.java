package org.bioimageanalysis.icy.deepicy.tools;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.bioimageanalysis.icy.deepicy.tools.listener.MessageProgressListener;

/**
 * Class that tracks the download of a file from the Internet and prints the progress in the GUI
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class FileDownloaderTracker implements Runnable{
    /**
     * List of {@link MessageProgressListener} that notify the progress to the main GUI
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
     * Time at start of the download
     */
	private long timer;
	
	/**
	 * Constructor of the class that tracks the download of a file
	 */
	private FileDownloaderTracker() {
        this.progressListeners = new ArrayList<>();
	}
	
	/**
	 * Build  {@link FileDownloaderTracker} with the filename and file size
	 * @param filename
	 * 	String path to the file of interest
	 * @param filesize
	 * 	size of the file of interest in bytes
	 * @return the {@link FileDownloaderTracker}
	 */
	public static FileDownloaderTracker build(String filename, double filesize) {
		FileDownloaderTracker fd = new FileDownloaderTracker();
		fd.setFilename(filename);
		fd.setFileSize(filesize);
		return fd;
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
     * Removes all the listeners called when an execution progress is announced.
     * 
     */
    public void removeAllProgressListener()
    {
    	if (progressListeners == null || progressListeners.size() == 0)
    		return;
    	for (MessageProgressListener listener : progressListeners)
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
    
    /**
     * Set the thread of the method that called this thread.
     * This is purely informative, to know when the caller
     * thread has been stopped
     * @param thread
     */
    public void setCallerThread(Thread thread) {
    	this.thread = thread;
    }
    
    /**
     * Method to print the file size of the target file in a readable way
     */
    private void printFileSize() {
		String name = new File(filename).getName();
		double modelSizeGb = fileSize / (1024.0 * 1024);
		if (modelSizeGb > 1000) {
			double modelSizeMb = Math.round(100 * modelSizeGb / 1024.0) / 100; 
			notifyProgress(0.0001, name + " size: " + modelSizeMb + " GB\n");
		} else {
			modelSizeGb = Math.round(modelSizeGb * 100) / 100;
			notifyProgress(0.0001, name + " size: " + modelSizeGb + " MB\n");
		}
    }

	@Override
	public void run() {
		long currentFileSize = 0;
		timer = System.nanoTime();
		long auxTimer = System.nanoTime();
		printFileSize();
		String name = new File(filename).getName();
		while (!thread.isInterrupted() && currentFileSize < fileSize) {
			currentFileSize = new File(filename).length();
			if ((System.nanoTime() - auxTimer) > (3 * Math.pow(10, 9))) {
				auxTimer = System.nanoTime();
				// time in seconds with 3 decimals
				double time = Math.round((System.nanoTime() - timer) / Math.pow(10, 6)) / Math.pow(10, 3);
				String progress = Math.round(currentFileSize * 100 / fileSize) + "%"
						+ " (" + time + " s)\n";
				notifyProgress(0.01, name + ": " + progress);
			}
		}
		if (thread.isInterrupted()) {
			removeAllProgressListener();
			return;
		}
		notifyProgress(0.01, name + ": 100%\n");
		removeAllProgressListener();
	}

}
