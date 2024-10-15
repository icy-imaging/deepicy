package org.bioimageanalysis.icy.deepicy.ui.common.text;

import javax.swing.JPanel;
import java.awt.GridBagLayout;
import javax.swing.JLabel;

import java.awt.Desktop;
import java.awt.GridBagConstraints;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import java.awt.Insets;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Objects;

import javax.swing.JEditorPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;

/**
 * A text box used to get inputs from the user.
 * 
 * @author Carlos Javier Garcia Lopez de Haro
 */
public class TextBox extends JPanel
{
    private static final long serialVersionUID = 1828357211515435743L;
    private JLabel lblTitle;
    private JTextField textString;

    /**
     * Creates the panel.
     */
    public TextBox(String title, boolean editable)
    {
        createUI(title, editable);
    }

    private void createUI(String title, boolean editable)
    {
        setGridBagLayout();
        addTitle(title);
        addText(editable);
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {1, 0};
        gridBagLayout.columnWeights = new double[] {0.0, 1.0};
        gridBagLayout.rowWeights = new double[] {0.0, 1.0};
        setLayout(gridBagLayout);
    }

    private void addTitle(String title)
    {
        lblTitle = new JLabel(title);
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 5);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);
    }

    private void addText(boolean editable)
    {
        textString = new JTextField();
        textString.setEditable(editable);
    	GridBagConstraints gbc_textString = new GridBagConstraints();
        gbc_textString.gridwidth = 2;
        gbc_textString.fill = GridBagConstraints.BOTH;
        gbc_textString.gridx = 1;
        gbc_textString.gridy = 0;
        add(textString, gbc_textString);

    }

    /**
     * Sets the HTML text to be displayed.
     * 
     * @param text
     *        text to be displayed
     * @throws NullPointerException
     *         If the text is null.
     */
    public void setText(String text) throws NullPointerException
    {
        Objects.requireNonNull(text, "The text string should not be empty.");
        textString.setText(text);
    }

    /**
     * @return text shown in this component.
     */
    public String getText()
    {
        return textString.getText();
    }

    /**
     * @return return the text field component.
     */
    public JTextField getTextField()
    {
        return textString;
    }

}
