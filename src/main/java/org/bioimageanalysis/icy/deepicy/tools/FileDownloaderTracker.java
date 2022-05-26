package org.bioimageanalysis.icy.deepicy.tools;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.tools.listener.MessageProgressListener;
import org.bioimageanalysis.icy.deepicy.tools.listener.ProgressBarListener;

import icy.gui.dialog.MessageDialog;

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
     * List of {@link ProgressBarListener} that notify the progress to the main GUI
     */
    private List<ProgressBarListener> progressBarListeners;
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
	 * Set where the progress bar should start. 
	 */
	private double progressBarStart = 0;
	/**
	 * Number od times the download size has been checked and it has not changed
	 */
	private int nTimesNoChange = 0;
	/**
	 * Size of the model foler or file at which the download has been stuck
	 */
	private long stuckDownloadSize = 0;
	/**
	 * The thread where the actual download is being done
	 */
	private Thread parentThread;
	
	/**
	 * Constructor of the class that tracks the download of a file
	 */
	private FileDownloaderTracker() {
        this.progressListeners = new ArrayList<>();
        this.progressBarListeners = new ArrayList<>();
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
	 * Set the parent thread so the the download can be stopped when it is blocked
	 * @param parentThread
	 * 	the thread of the download
	 */
	public void setParentThread(Thread parentThread) {
		this.parentThread = parentThread;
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
     * Set where the progress bar is going to start
     * @param start
     * 	from where does the progress bar start
     * 	
     */
    public void setProgressStart(double start) {
    	progressBarStart = start;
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
		String msg;
		if (modelSizeGb > 1000) {
			double modelSizeMb = Math.round(100 * modelSizeGb / 1024.0) / 100; 
			msg = name + " size: " + modelSizeMb + " GB";
		} else if (modelSizeGb <= 0){
			double modelSizeKb = fileSize / 1024.0;
			msg = name + " size: " + modelSizeKb + " KB";
			modelSizeKb = Math.round(modelSizeKb * 100) / 100;
		} else {
			modelSizeGb = Math.round(modelSizeGb * 100) / 100;
			msg = name + " size: " + modelSizeGb + " MB";
		}
		System.out.println("\n" + msg);
		if (progressBarListeners.size() != 0) 
			notifyProgress(progressBarStart);
		else if (progressListeners.size() != 0) 
			notifyProgress(progressBarStart, msg);
    }

	@Override
	public void run() {
		long currentFileSize = 0;
		timer = System.nanoTime();
		long auxTimer = System.nanoTime();
		printFileSize();
		long prevFileSize = 0;
		while (!thread.isInterrupted() && currentFileSize < fileSize && parentThread.isAlive()) {
			currentFileSize = getFileOrDirSize();
			if ((System.nanoTime() - auxTimer) > 10 * Math.pow(10, 9)) {
				auxTimer = System.nanoTime();
				setProgress(currentFileSize);
				if (!checkThereIsDownload(currentFileSize, prevFileSize))
					return;
			}
			prevFileSize = getFileOrDirSize(); 
		}
		setProgress(getFileOrDirSize());
		if (thread.isInterrupted()) {
			return;
		}
	}
	
	/**
	 * Checks if the download size has changed after 20 seconds. If not assume the download
	 * has stopped due to some errors and throws an exception.
	 * This method also stops the download if it has been stopped for more than 2 minutes
	 * 
	 * @param currentFileSize
	 * 	size of the model at the moment
	 * @param prevFileSize
	 * 	size of the model the previous time it was checked
	 * @return true if there is something being downloaded or false otherwise
	 */
	private boolean checkThereIsDownload(long currentFileSize, long prevFileSize) {
		if (currentFileSize == prevFileSize && stuckDownloadSize == currentFileSize) {
			nTimesNoChange ++;
		} else if (currentFileSize == prevFileSize && stuckDownloadSize != currentFileSize) {
			stuckDownloadSize = currentFileSize;
			nTimesNoChange = 1;
		} else {
			nTimesNoChange = 0;
		}
		if (currentFileSize == prevFileSize && nTimesNoChange == 2) {
			MessageDialog.showDialog("Download seems to have stopped before compleition.\n"
					  + "It might be due to an unstable internet connection\n"
					  + "or to some faulty links on the rdf.yaml.\n"
					  + "To get more into about the status of the download,\n"
					  + "go to the output window to see more details.\n"
					  + "If you want to stop the download at any moment, clic on 'Stop'.\n"
					  + "You can try downloading the same model in the BioImage.io website.", MessageDialog.ERROR_MESSAGE);
			return true;
		} else if (nTimesNoChange > 7 && parentThread != null) {
			MessageDialog.showDialog("Download stopped.\n"
					+ "Try downloading the same model in the BioImage.io website.", MessageDialog.ERROR_MESSAGE);
			parentThread.interrupt();
			return false;
		} else {
			return true;
		}
	}
	
	/**
	 * Update the progress on the user interface looking at the size that has already
	 * been downloaded
	 * @param currentFileSize
	 * 	the size of the file downloaded at the moment
	 */
	private void setProgress(long currentFileSize) {
		double progress = ((double) Math.round(currentFileSize * 1000 / fileSize)) / 10;
		if (progressBarListeners.size() != 0) {
			progressBarStart = progress;
			notifyProgress(progressBarStart);
		} else if (progressListeners.size() != 0) {
			String name = new File(filename).getName();
			// time in seconds with 3 decimals
			double time = Math.round((System.nanoTime() - timer) / Math.pow(10, 6)) / Math.pow(10, 3);
			String progressString = Math.round(currentFileSize / fileSize) + "%"
					+ " (" + time + " s)\n";
			notifyProgress(progressBarStart, name + ": " + progressString);
		}
		
	}
	
	/**
	 * Get the size of the wanted file, being either a file or directory 
	 * @return the size in bytes
	 */
	public long getFileOrDirSize() {
		File ff = new File(filename);
		if (ff.isDirectory()) {
		      try (Stream<Path> walk = Files.walk(ff.toPath())) {
		          return walk.filter(Files::isRegularFile)
		                  .mapToLong(FileDownloaderTracker::getSizeFromPath).sum();
		      } catch (IOException e) {
		          System.out.printf("IO errors %s", e);
		          return 0;
		      }
		} else if (ff.isFile()) {
			return ff.length();
		} else {
			return 0;
		}
		
	}
	
	/**
	 * Get the size of a file specifying the path
	 * @param p
	 * 	path of a file
	 * @return the size, if there is any error, returns 0
	 */
	private static long getSizeFromPath(Path p) {
        try {
            return Files.size(p);
        } catch (IOException e) {
            System.out.printf("Failed to get size of %s%n%s", p, e);
            return 0L;
        }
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
     * Adds a listener called when an execution progress is announced.
     * 
     * @param listener
     *        The listener.
     */
    public void addProgressBarListener(ProgressBarListener listener)
    {
        progressBarListeners.add(listener);
    }

    private void notifyProgress(double progress, String message)
    {
    	SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                progressListeners.forEach(l -> l.notifyProgress(progress, message));
            }
    	});
    }

    private void notifyProgress(double progress)
    {
    	System.out.println(progress + "% downloaded");
    	SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                progressBarListeners.forEach(l -> l.notifyProgress(progress));
            }
    	});
    }

}
