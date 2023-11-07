package org.bioimageanalysis.icy.deepicy.ui.common.text;

import javax.swing.JPanel;
import java.awt.GridBagLayout;
import javax.swing.JLabel;

import java.awt.Desktop;
import java.awt.GridBagConstraints;
import javax.swing.JScrollPane;
import java.awt.Insets;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Objects;

import javax.swing.JEditorPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;

/**
 * A description text area that holds html formatted text. It also holds a scrolling pane in case the text is longer that the component visual capacity.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class DescriptionTextArea extends JPanel
{
    private static final long serialVersionUID = 1828357211515435743L;
    private JLabel lblTitle;
    private JEditorPane textHtml;

    /**
     * Creates the panel.
     */
    public DescriptionTextArea()
    {
        createUI();
    }

    private void createUI()
    {
        setGridBagLayout();
        addTitle();
        addTextHtml();
    }

    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {24, 0};
        gridBagLayout.columnWeights = new double[] {0.0, 1.0};
        gridBagLayout.rowWeights = new double[] {0.0, 1.0};
        setLayout(gridBagLayout);
    }

    private void addTitle()
    {
        lblTitle = new JLabel("Description");
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 5);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);
    }

    private void addTextHtml()
    {
        JScrollPane scrollPaneHtml = new JScrollPane();
        scrollPaneHtml.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        GridBagConstraints gbc_scrollPaneHtml = new GridBagConstraints();
        gbc_scrollPaneHtml.gridwidth = 2;
        gbc_scrollPaneHtml.fill = GridBagConstraints.BOTH;
        gbc_scrollPaneHtml.gridx = 0;
        gbc_scrollPaneHtml.gridy = 1;
        add(scrollPaneHtml, gbc_scrollPaneHtml);

        textHtml = new JEditorPane();
        textHtml.setEditable(false);
        textHtml.setContentType("text/html; charset=UTF-8");
        scrollPaneHtml.setViewportView(textHtml);

        enableHyperlinks();
    }

    private HyperlinkListener hyperlinkListener;

    /**
     * Enables hyper links to be clicked, opening the web browser.
     */
    synchronized public void enableHyperlinks()
    {
        if (hyperlinkListener == null)
        {
            hyperlinkListener = new HyperlinkListener()
            {
                public void hyperlinkUpdate(HyperlinkEvent e)
                {
                    if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED)
                    {
                        if (Desktop.isDesktopSupported())
                        {
                            try
                            {
                                Desktop.getDesktop().browse(e.getURL().toURI());
                            }
                            catch (IOException | URISyntaxException e1)
                            {
                                e1.printStackTrace();
                            }
                        }
                    }
                }
            };
        }

        textHtml.addHyperlinkListener(hyperlinkListener);
    }

    /**
     * Disables handling hyper link events.
     */
    synchronized public void disableHyperlinks()
    {
        if (hyperlinkListener != null)
        {
            textHtml.removeHyperlinkListener(hyperlinkListener);
        }
    }

    /**
     * Sets the HTML text to be displayed.
     * 
     * @param html
     *        HTML text.
     * @throws NullPointerException
     *         If the HTML text is null.
     */
    public void setHtml(String html) throws NullPointerException
    {
        Objects.requireNonNull(html, "HTML text is null");
        textHtml.setText(html);
        textHtml.setCaretPosition(0);
    }

    /**
     * @return HTML text shown in this component.
     */
    public String getHtml()
    {
        return textHtml.getText();
    }
    
    public void addHtml(String html) {
    	if (html == null || html.equals(""))
    		return;
    	String currentContent = textHtml.getText();
        html = html.replace(System.lineSeparator(), "<br>");
        html = html.replace("    ", "&emsp;");
        html = html.replace("  ", "&ensp;");
        html = html.replace(" ", "&nbsp;");
        int bodyCloseTagIndex = currentContent.lastIndexOf("</body>");

        // Insert the new text before the closing body tag
        String newContent = new StringBuilder(currentContent)
                .insert(bodyCloseTagIndex, html).toString();

        // Set the new content on the editor pane
        textHtml.setText(newContent);
        // Scroll to the end
        textHtml.setCaretPosition(textHtml.getDocument().getLength());
        
    }


}
