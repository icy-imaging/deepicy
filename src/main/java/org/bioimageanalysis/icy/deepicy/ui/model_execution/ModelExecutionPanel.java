package org.bioimageanalysis.icy.deepicy.ui.model_execution;

import javax.swing.JPanel;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import java.awt.GridBagConstraints;
import java.awt.Font;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.JProgressBar;
import java.awt.Insets;
import javax.swing.JTextArea;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;

public class ModelExecutionPanel extends JPanel
{
    private static final long serialVersionUID = 3039284147014197259L;

    /**
     * Create the panel.
     */
    public ModelExecutionPanel()
    {
        createUI();
    }

    private void createUI()
    {
        setGridBagLayout();
        addTitle();
        addProgressBar();
        addLogText();
        addProcessButtons();
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {0, 0, 0, 0, 0};
        gridBagLayout.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {0.0, 0.0, 1.0, 0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    private JLabel lblTitle;

    private void addTitle()
    {
        lblTitle = new JLabel("Model Execution");
        lblTitle.setHorizontalAlignment(SwingConstants.CENTER);
        lblTitle.setFont(
                new Font("Arial", lblTitle.getFont().getStyle() | Font.BOLD, lblTitle.getFont().getSize() + 5));
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);
    }

    private JProgressBar progressBar;

    private void addProgressBar()
    {
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        GridBagConstraints gbc_progressBar = new GridBagConstraints();
        gbc_progressBar.insets = new Insets(0, 0, 5, 0);
        gbc_progressBar.fill = GridBagConstraints.HORIZONTAL;
        gbc_progressBar.gridx = 0;
        gbc_progressBar.gridy = 1;
        add(progressBar, gbc_progressBar);
    }

    private JTextArea textAreaLog;

    private void addLogText()
    {
        JScrollPane scrollPaneLog = new JScrollPane();
        scrollPaneLog.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        GridBagConstraints gbc_scrollPaneLog = new GridBagConstraints();
        gbc_scrollPaneLog.insets = new Insets(0, 0, 5, 0);
        gbc_scrollPaneLog.fill = GridBagConstraints.BOTH;
        gbc_scrollPaneLog.gridx = 0;
        gbc_scrollPaneLog.gridy = 2;
        add(scrollPaneLog, gbc_scrollPaneLog);

        textAreaLog = new JTextArea();
        textAreaLog.setEditable(false);
        textAreaLog.setWrapStyleWord(true);
        textAreaLog.setLineWrap(true);
        textAreaLog.setText(
                "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.");
        textAreaLog.setFont(new Font("Monospaced", textAreaLog.getFont().getStyle(), textAreaLog.getFont().getSize()));
        scrollPaneLog.setViewportView(textAreaLog);
    }

    private JButton btnStop;
    private JButton btnEditParameters;
    private JButton btnClose;

    private void addProcessButtons()
    {

        JPanel panelProcessButtons = new JPanel();
        GridBagConstraints gbc_panelProcessButtons = new GridBagConstraints();
        gbc_panelProcessButtons.fill = GridBagConstraints.BOTH;
        gbc_panelProcessButtons.gridx = 0;
        gbc_panelProcessButtons.gridy = 3;
        add(panelProcessButtons, gbc_panelProcessButtons);
        GridBagLayout gbl_panelProcessButtons = new GridBagLayout();
        gbl_panelProcessButtons.columnWidths = new int[] {0, 30, 30, 30, 0};
        gbl_panelProcessButtons.rowHeights = new int[] {21, 0};
        gbl_panelProcessButtons.columnWeights = new double[] {1.0, 0.0, 0.0, 0.0, Double.MIN_VALUE};
        gbl_panelProcessButtons.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        panelProcessButtons.setLayout(gbl_panelProcessButtons);

        btnStop = new JButton("Stop");
        btnStop.setEnabled(false);
        GridBagConstraints gbc_btnStop = new GridBagConstraints();
        gbc_btnStop.insets = new Insets(0, 0, 0, 5);
        gbc_btnStop.gridx = 1;
        gbc_btnStop.gridy = 0;
        panelProcessButtons.add(btnStop, gbc_btnStop);

        btnEditParameters = new JButton("Edit Parameters");
        btnEditParameters.setEnabled(false);
        GridBagConstraints gbc_btnEditParameters = new GridBagConstraints();
        gbc_btnEditParameters.insets = new Insets(0, 0, 0, 5);
        gbc_btnEditParameters.anchor = GridBagConstraints.NORTHWEST;
        gbc_btnEditParameters.gridx = 2;
        gbc_btnEditParameters.gridy = 0;
        panelProcessButtons.add(btnEditParameters, gbc_btnEditParameters);

        btnClose = new JButton("Close");
        btnClose.setEnabled(false);
        GridBagConstraints gbc_btnClose = new GridBagConstraints();
        gbc_btnClose.gridx = 3;
        gbc_btnClose.gridy = 0;
        panelProcessButtons.add(btnClose, gbc_btnClose);
    }

    public String getTitleText()
    {
        return lblTitle.getText();
    }

    public JProgressBar getProgressBar()
    {
        return progressBar;
    }

    public JTextArea getTextAreaLog()
    {
        return textAreaLog;
    }

    public JButton getBtnStop()
    {
        return btnStop;
    }

    public JButton getBtnEditParameters()
    {
        return btnEditParameters;
    }

    public JButton getBtnClose()
    {
        return btnClose;
    }

    public void setEnabled(boolean enabled)
    {
    	SwingUtilities.invokeLater(() -> {
            super.setEnabled(enabled);
            progressBar.setEnabled(enabled);
            textAreaLog.setEnabled(enabled);
            btnStop.setEnabled(enabled);
            btnEditParameters.setEnabled(enabled);
            btnClose.setEnabled(enabled);
    	});
    }

    public void resetLog()
    {
    	SwingUtilities.invokeLater(() -> {
    		textAreaLog.setText("");
    	});
    }

    public void resetProgress()
    {
    	SwingUtilities.invokeLater(() -> {
            this.progressBar.setIndeterminate(false);
            this.progressBar.setValue(0);
    	});
    }

    public void notifyProgress(double progress, String message)
    {
    	SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (Double.isNaN(progress))
                {
                    progressBar.setIndeterminate(true);
                }
                else if (progress >= 0d)
                {
                    progressBar.setIndeterminate(false);
                    progressBar.setValue((int) Math.floor(progress * 100));
                }

                if (message != null)
                {
                    textAreaLog.append(message);
                }
            }
    	});
    }

    public void notifyError(String message)
    {
    	SwingUtilities.invokeLater(() -> {
    		textAreaLog.append(System.lineSeparator() + "ERROR: " + message);
    	});
    }
}
