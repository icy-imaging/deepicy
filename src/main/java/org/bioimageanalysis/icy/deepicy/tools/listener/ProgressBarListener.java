package org.bioimageanalysis.icy.deepicy.tools.listener;

/**
 * Change the progress bar progress.
 * @author Carlos Garcia Lopez de HAro
 */
public interface ProgressBarListener
{
    /**
     * @param position
     *        Progress position between 0 and 1.
     * @return Not used.
     */
    public boolean notifyProgress(double position);
}
