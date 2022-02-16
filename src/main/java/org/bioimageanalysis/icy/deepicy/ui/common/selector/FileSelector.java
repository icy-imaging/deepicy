/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.ui.common.selector;

import java.awt.GridBagConstraints;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileFilter;

import icy.system.FileDrop;
import icy.system.FileDrop.FileDropListener;

/**
 * @author Daniel Felipe Gonzalez Obando
 */
public class FileSelector extends Selector
{
    private static final long serialVersionUID = -6841313427925289621L;
    public static final String DEFAULT_BUTTON_TEXT = "Select File...";

    /**
     * Listener for file selection events.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    @FunctionalInterface
    public interface FileSelectionListener
    {
        /**
         * Handles file selection events with the selected file as parameter.
         * 
         * @param file
         *        Selected file
         * @return True if the event has been consumed. False otherwise.
         */
        public boolean fileSelected(Path file);
    }

    /**
     * Creates a file selector with default parameters (does not accept files, default button text)
     */
    public FileSelector()
    {
        super();
        createFileUI();
    }

    private JButton btnFileSelection;
    private List<FileSelectionListener> fileSelectionListeners;

    private void createFileUI()
    {
        btnFileSelection = new JButton("Select File...");
        fileSelectionListeners = new ArrayList<>();
        setFileChooser();
        btnFileSelection.addActionListener(this::onFileSelectRequest);
        setFileDropListener();

        GridBagConstraints gbc_fileSelector = new GridBagConstraints();
        gbc_fileSelector.fill = GridBagConstraints.HORIZONTAL;
        gbc_fileSelector.gridx = 1;
        gbc_fileSelector.gridy = 0;
        add(btnFileSelection, gbc_fileSelector);
    }

    private void setFileChooser()
    {
        selectedFile = null;
        fileChooser = new JFileChooser();
        allowDirectorySelection(false);
    }

    public void allowDirectorySelection(boolean allowDirs)
    {
        if (allowDirs)
        {
            fileChooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        }
        else
        {
            fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        }
    }

    private Path selectedFile;
    private JFileChooser fileChooser;

    private void onFileSelectRequest(ActionEvent event)
    {
        if (selectedFile != null)
        {
            fileChooser.setSelectedFile(selectedFile.toFile());
        }
        int result = fileChooser.showOpenDialog(FileSelector.this);
        if (result == JFileChooser.APPROVE_OPTION)
        {
            try
            {
                Path filePath = fileChooser.getSelectedFile().toPath();
                setSelectedFile(filePath, true);
            }
            catch (InvalidPathException ex)
            {
            }
        }
    }

    /**
     * Adds a listener for file selection events.
     * 
     * @param listener
     *        The listener to add.
     */
    public void addFileSelectionListener(FileSelectionListener listener)
    {
        fileSelectionListeners.add(listener);
    }

    /**
     * Removes a listener for file selection events.
     * 
     * @param listener
     *        The listener to remove.
     */
    public void removeFileSelectionListener(FileSelectionListener listener)
    {
        fileSelectionListeners.remove(listener);
    }

    private void fireFileSelectionEvent(Path path)
    {
        fileSelectionListeners.forEach(l -> l.fileSelected(path));
    }

    /**
     * Sets the text displayed in the file selection button.
     * 
     * @param text
     *        Text to display.
     */
    public void setButtonText(String text)
    {
        btnFileSelection.setText(text);
    }

    /**
     * @return Currently selected file. Null is returned if no file is selected.
     */
    public Path getSelectedFile()
    {
        return selectedFile;
    }

    /**
     * Sets the selected file for this selector.
     * 
     * @param filePath
     *        Path of the selected file.
     * @param fireEvent
     *        If true a file selection event is fired.
     */
    public void setSelectedFile(Path filePath, boolean fireEvent)
    {
        selectedFile = filePath;
        btnFileSelection.setText((filePath != null) ? filePath.toString() : DEFAULT_BUTTON_TEXT);
        btnFileSelection.setToolTipText(btnFileSelection.getText());
        if (fireEvent)
        {
            fireFileSelectionEvent(filePath);
        }
    }

    private void setFileDropListener()
    {
        FileDropListener fileDropListener = new FileDropListener()
        {

            @Override
            public void filesDropped(File[] files)
            {
                if (btnFileSelection.isEnabled())
                {
                    Path singleFile = (files != null && files.length >= 1) ? files[0].toPath() : null;

                    if (singleFile != null && (fileChooser.getFileSelectionMode() == JFileChooser.FILES_AND_DIRECTORIES
                            || singleFile.toFile().isFile()))
                    {
                        setSelectedFile(singleFile, true);
                    }
                }

            }
        };

        new FileDrop(btnFileSelection, fileDropListener);
    }

    /**
     * Adds a selection filter to control which files are visible by the file selector.
     * 
     * @param filter
     *        Filter to be added.
     */
    public void addChoosableFileFilter(FileFilter filter)
    {
        if (filter != null)
        {
            fileChooser.addChoosableFileFilter(filter);
            fileChooser.setAcceptAllFileFilterUsed(false);
        }
    }

    /**
     * Removes a selection filter to control which files are visible by the file selector.
     * 
     * @param filter
     *        Filter to be removed.
     */
    public void removeChoosableFileFilter(FileFilter filter)
    {
        fileChooser.removeChoosableFileFilter(filter);
    }

    /**
     * Resets the file selection filters for this selector.
     */
    public void resetChoosableFileFilters()
    {
        fileChooser.resetChoosableFileFilters();
    }

    @Override
    public void setToolTipText(String text)
    {
        super.setToolTipText(text);
        btnFileSelection.setToolTipText(text);
    }

    @Override
    public void setEnabled(boolean enabled)
    {
        super.setEnabled(enabled);
        btnFileSelection.setEnabled(enabled);
    }
}
