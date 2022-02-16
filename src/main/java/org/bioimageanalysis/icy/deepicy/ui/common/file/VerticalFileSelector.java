package org.bioimageanalysis.icy.deepicy.ui.common.file;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileFilter;

import icy.system.FileDrop;
import icy.system.FileDrop.FileDropListener;

/**
 * A file selector. Allows users to select a single file on the file chooser or by drag and drop.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class VerticalFileSelector extends JPanel
{
    // TODO Adjust this class to inherit from Selector and integrate it with other selectors.
    private static final long serialVersionUID = 6213498116015234190L;
    private static final String DEFAULT_TITLE_TEXT = "File:";
    private static final String DEFAULT_BUTTON_TEXT = "Select file...";

    /**
     * Creates the panel and sets the logic for file selection.
     */
    public VerticalFileSelector()
    {
        createUI();
        setUILogic();
    }

    private void createUI()
    {
        setGridBagLayout();
        addTitle();
        addFileButton();
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0, 0};
        gridBagLayout.rowHeights = new int[] {0, 0, 0};
        gridBagLayout.columnWeights = new double[] {0.0, 1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {0.0, 0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    private JLabel lblTitle;

    private void addTitle()
    {
        lblTitle = new JLabel(DEFAULT_TITLE_TEXT);
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 5);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);
    }

    private JButton btnSelect;

    private void addFileButton()
    {
        btnSelect = new JButton(DEFAULT_BUTTON_TEXT);
        GridBagConstraints gbc_btnSelect = new GridBagConstraints();
        gbc_btnSelect.fill = GridBagConstraints.HORIZONTAL;
        gbc_btnSelect.gridwidth = 2;
        gbc_btnSelect.gridx = 0;
        gbc_btnSelect.gridy = 1;
        add(btnSelect, gbc_btnSelect);
    }

    /**
     * Sets the logic and initializes the listeners for file selection.
     */
    private void setUILogic()
    {
        setListenerArray();
        setFileChooser();
        setFileDropListener();
    }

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

    private ArrayList<FileSelectionListener> fileSelectionListeners;

    /**
     * Creates the file selection listener array.
     */
    private void setListenerArray()
    {
        fileSelectionListeners = new ArrayList<>(1);
    }

    private Path selectedFile;
    private JFileChooser fileChooser;

    /**
     * Creates the file chooser panel and sets the button event listener to open it.
     */
    private void setFileChooser()
    {
        selectedFile = null;
        fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        btnSelect.addActionListener((e) -> {
            if (selectedFile != null)
            {
                fileChooser.setSelectedFile(selectedFile.toFile());
            }
            int result = fileChooser.showOpenDialog(VerticalFileSelector.this);
            if (result == JFileChooser.APPROVE_OPTION)
            {
                try
                {
                    Path filePath = fileChooser.getSelectedFile().toPath();
                    setSelectedFile(filePath);
                }
                catch (InvalidPathException ex)
                {
                }
            }
        });
    }

    /**
     * Sets the file drag and drop listener to the button, handling these events properly.
     */
    private void setFileDropListener()
    {
        FileDropListener fileDropListener = (File[] files) -> {
            if (isEnabled())
            {
                Path singleFile = (files != null && files.length >= 1) ? files[0].toPath() : null;

                if (singleFile != null && (fileChooser.getFileSelectionMode() == JFileChooser.FILES_AND_DIRECTORIES
                        || singleFile.toFile().isFile()))
                {
                    setSelectedFile(singleFile);
                }
            }
        };

        new FileDrop(btnSelect, fileDropListener);
    }

    private String defaultButtonText = DEFAULT_BUTTON_TEXT;

    /**
     * Sets the default text shown when no file is selected. If the current selection is null, the text is set right away.
     * 
     * @param text
     *        The selector title used when no file is selected.
     */
    public void setDefaultSelectorText(String text)
    {
        defaultButtonText = text;
        if (getSelectedFile() == null)
        {
            btnSelect.setText(defaultButtonText);
        }
    }

    /**
     * Sets the selector title text.
     * 
     * @param title
     *        Title text.
     */
    public void setTitle(String title) throws NullPointerException
    {
        lblTitle.setText((title != null) ? title : DEFAULT_TITLE_TEXT);
    }

    /**
     * @return The title of the selector.
     */
    public String getTitle()
    {
        return lblTitle.getText();
    }

    /**
     * Sets the selected file for this selector.
     * 
     * @param filePath
     *        Path of the selected file.
     * @param fireEvent
     *        If true a file selection event is fired.
     */
    public void setSelectedFile(Path filePath)
    {
        selectedFile = filePath;
        btnSelect.setText((filePath != null) ? filePath.toString() : defaultButtonText);
        btnSelect.setToolTipText(btnSelect.getText());
        fireFileSelectionEvent(filePath);
    }

    private void fireFileSelectionEvent(Path filePath)
    {
        if (isEnabled())
        {
            fileSelectionListeners.forEach(l -> l.fileSelected(filePath));
        }
    }

    /**
     * @return Currently selected file. Null is returned if no file is selected.
     */
    public Path getSelectedFile()
    {
        return selectedFile;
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

    @Override
    public void setEnabled(boolean enabled)
    {
        super.setEnabled(enabled);
        btnSelect.setEnabled(enabled);
        lblTitle.setEnabled(enabled);
    }

}
