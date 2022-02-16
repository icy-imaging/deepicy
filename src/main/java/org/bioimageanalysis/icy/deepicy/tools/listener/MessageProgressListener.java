package org.bioimageanalysis.icy.deepicy.tools.listener;

/**
 * Progress notification listener using string messages.
 * @author Daniel Felipe Gonzalez Obando
 */
public interface MessageProgressListener
{
    /**
     * @param position
     *        Progress position between 0 and 1.
     * @param message
     *        Message to be displayed.
     * @return Not used.
     */
    public boolean notifyProgress(double position, String message);
}
