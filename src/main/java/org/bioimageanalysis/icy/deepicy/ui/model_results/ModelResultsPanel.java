package org.bioimageanalysis.icy.deepicy.ui.model_results;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.bioimageanalysis.icy.deepicy.ui.common.text.DescriptionTextArea;

public class ModelResultsPanel extends JPanel
{
    private static final long serialVersionUID = 2336313278946972269L;

    public ModelResultsPanel()
    {
        createUI();
    }

    private DescriptionTextArea descriptionTextArea;
    private JButton btnReRun;
    private JButton btnEditParameters;
    private JButton btnClose;

    private void createUI()
    {
        setGridBagLayout();
        addTitleLabel();
        addResultsPanel();
        addActionsPanel();
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {0, 0, 0, 0};
        gridBagLayout.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {0.0, 1.0, 0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    private void addTitleLabel()
    {
        JLabel lblNewLabel = new JLabel("Execution Results");
        lblNewLabel.setFont(
                new Font("Arial", lblNewLabel.getFont().getStyle() | Font.BOLD, lblNewLabel.getFont().getSize() + 5));
        lblNewLabel.setHorizontalAlignment(SwingConstants.CENTER);
        GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
        gbc_lblNewLabel.insets = new Insets(0, 0, 5, 0);
        gbc_lblNewLabel.gridx = 0;
        gbc_lblNewLabel.gridy = 0;
        add(lblNewLabel, gbc_lblNewLabel);
    }

    private void addResultsPanel()
    {
        JPanel panelResults = new JPanel();
        GridBagConstraints gbc_panelResults = new GridBagConstraints();
        gbc_panelResults.insets = new Insets(0, 0, 5, 0);
        gbc_panelResults.fill = GridBagConstraints.BOTH;
        gbc_panelResults.gridx = 0;
        gbc_panelResults.gridy = 1;
        add(panelResults, gbc_panelResults);
        GridBagLayout gbl_panelResults = new GridBagLayout();
        gbl_panelResults.columnWidths = new int[] {7, 0};
        gbl_panelResults.rowHeights = new int[] {20, 0};
        gbl_panelResults.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gbl_panelResults.rowWeights = new double[] {1.0, Double.MIN_VALUE};
        panelResults.setLayout(gbl_panelResults);

        descriptionTextArea = new DescriptionTextArea();
        GridBagConstraints gbc_descriptionTextArea = new GridBagConstraints();
        gbc_descriptionTextArea.fill = GridBagConstraints.BOTH;
        gbc_descriptionTextArea.gridx = 0;
        gbc_descriptionTextArea.gridy = 0;
        panelResults.add(descriptionTextArea, gbc_descriptionTextArea);
    }

    private void addActionsPanel()
    {
        JPanel panelActionButtons = new JPanel();
        GridBagConstraints gbc_panelActionButtons = new GridBagConstraints();
        gbc_panelActionButtons.anchor = GridBagConstraints.SOUTH;
        gbc_panelActionButtons.fill = GridBagConstraints.HORIZONTAL;
        gbc_panelActionButtons.gridx = 0;
        gbc_panelActionButtons.gridy = 2;
        add(panelActionButtons, gbc_panelActionButtons);
        GridBagLayout gbl_panelActionButtons = new GridBagLayout();
        gbl_panelActionButtons.columnWidths = new int[] {0, 0, 0, 0, 0};
        gbl_panelActionButtons.rowHeights = new int[] {0, 0};
        gbl_panelActionButtons.columnWeights = new double[] {1.0, 0.0, 0.0, 0.0, Double.MIN_VALUE};
        gbl_panelActionButtons.rowWeights = new double[] {0.0, Double.MIN_VALUE};
        panelActionButtons.setLayout(gbl_panelActionButtons);

        btnReRun = new JButton("Run Again");
        GridBagConstraints gbc_btnReRun = new GridBagConstraints();
        gbc_btnReRun.insets = new Insets(0, 0, 0, 5);
        gbc_btnReRun.fill = GridBagConstraints.BOTH;
        gbc_btnReRun.gridx = 1;
        gbc_btnReRun.gridy = 0;
        panelActionButtons.add(btnReRun, gbc_btnReRun);

        btnEditParameters = new JButton("Edit Parameters");
        GridBagConstraints gbc_btnEditParameters = new GridBagConstraints();
        gbc_btnEditParameters.insets = new Insets(0, 0, 0, 5);
        gbc_btnEditParameters.fill = GridBagConstraints.BOTH;
        gbc_btnEditParameters.gridx = 2;
        gbc_btnEditParameters.gridy = 0;
        panelActionButtons.add(btnEditParameters, gbc_btnEditParameters);

        btnClose = new JButton("Close");
        GridBagConstraints gbc_btnClose = new GridBagConstraints();
        gbc_btnClose.fill = GridBagConstraints.BOTH;
        gbc_btnClose.insets = new Insets(0, 0, 0, 0);
        gbc_btnClose.gridx = 3;
        gbc_btnClose.gridy = 0;
        panelActionButtons.add(btnClose, gbc_btnClose);
    }

    public void setResults(String html)
    {
        this.descriptionTextArea.setHtml(html);
    }

    public void addButtonReRunActionListener(ActionListener listener)
    {
        this.btnReRun.addActionListener(listener);
    }

    public void removeButtonReRunActionListener(ActionListener listener)
    {
        this.btnReRun.removeActionListener(listener);
    }

    public void addButtonEditParametersActionListener(ActionListener listener)
    {
        this.btnEditParameters.addActionListener(listener);
    }

    public void removeButtonEditParametersActionListener(ActionListener listener)
    {
        this.btnEditParameters.removeActionListener(listener);
    }

    public void addButtonCloseActionListener(ActionListener listener)
    {
        this.btnClose.addActionListener(listener);
    }

    public void removeButtonCloseActionListener(ActionListener listener)
    {
        this.btnClose.removeActionListener(listener);
    }
}
