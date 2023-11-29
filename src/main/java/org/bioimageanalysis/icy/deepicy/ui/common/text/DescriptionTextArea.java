package org.bioimageanalysis.icy.deepicy.ui.common.text;

import javax.swing.JPanel;
import javax.swing.JScrollBar;

import java.awt.GridBagLayout;
import javax.swing.JLabel;

import java.awt.Desktop;
import java.awt.GridBagConstraints;
import javax.swing.JScrollPane;
import java.awt.Insets;
import java.awt.event.AdjustmentEvent;
import java.awt.event.AdjustmentListener;
import java.io.IOException;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JEditorPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;

import org.apposed.appose.Conda;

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
    String text = "";
    private int waitingIter = 0;
    
    private static String INITIAL_HTML = "<html><head>" +
            "<style>" +
            ".red-text { color: red; }" +
            ".black-text { color: black; }" +
            "</style></head><body>";
    private static String CLOSING_HTML = "</body></html>";
    /**
     * Look to avoid concurrency problems when updating the editor pane
     */
    private SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");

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
        textHtml.setText(INITIAL_HTML + CLOSING_HTML); 
        scrollPaneHtml.setViewportView(textHtml);
        text = textHtml.getText();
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
        textHtml.setText(formatHTML(html));
        textHtml.setCaretPosition(0);
    }

    /**
     * Sets the HTML text to be displayed and moves the caret until the end of the text
     * 
     * @param html
     *        HTML text.
     * @throws NullPointerException
     *         If the HTML text is null.
     */
    public void setHtmlAndDontMoveCaret(String html) throws NullPointerException {
        Objects.requireNonNull(html, "HTML text is null");
        HTMLDocument doc = (HTMLDocument) textHtml.getDocument();
        HTMLEditorKit editorKit = (HTMLEditorKit) textHtml.getEditorKit();
        try {
            doc.remove(0, doc.getLength());
            editorKit.insertHTML(doc, doc.getLength(), formatHTML(html), 0, 0, null);
        } catch (BadLocationException | IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * @return HTML text shown in this component.
     */
    public String getHtml()
    {
        return textHtml.getText();
    }

    public void addHtml(String html) {
        if (html == null) return;
        if (html.trim().isEmpty()) {
        	html = manageEmptyMessage(html);
        } else {
        	waitingIter = 0;
        }
        String nContent = formatHTML(html);
        
        SwingUtilities.invokeLater(() -> {
            try {
                HTMLDocument doc = (HTMLDocument) textHtml.getDocument();
                HTMLEditorKit editorKit = (HTMLEditorKit) textHtml.getEditorKit();
            	editorKit.insertHTML(doc, doc.getLength(), nContent, 0, 0, null);
                textHtml.setCaretPosition(doc.getLength());
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
    
    public static String formatHTML(String html) {
	    html = html.replace(System.lineSeparator(), "<br>")
	            .replace("    ", "&emsp;")
	            .replace("  ", "&ensp;")
	            .replace(" ", "&nbsp;");
	
	    if (html.startsWith(Conda.ERR_STREAM_UUUID)) {
	    	html = "<span style=\"color: red;\">" + html.replace(Conda.ERR_STREAM_UUUID, "") + "</span>";
	    } else {
	    	html = "<span style=\"color: black;\">" + html + "</span>";
	    }
	    return html;
    }
    
    private String manageEmptyMessage(String html) {
    	if (html.trim().isEmpty() && waitingIter == 0) {
        	html = sdf.format(Calendar.getInstance().getTime()) + " -- Working, this operation migh take several minutes .";
        	waitingIter += 1;
        } else if (html.trim().isEmpty() && waitingIter % 3 == 1) {
        	html = sdf.format(Calendar.getInstance().getTime()) + " -- Working, this operation migh take several minutes . .";
        	int len = html.length() - (" .").length() + System.lineSeparator().length();
        	SwingUtilities.invokeLater(() -> {
        		HTMLDocument doc = (HTMLDocument) textHtml.getDocument();
        		try {doc.remove(doc.getLength() - len, len);} catch (BadLocationException e) {}
        	});
        	waitingIter += 1;
        } else if (html.trim().isEmpty() && waitingIter % 3 == 2) {
        	html = sdf.format(Calendar.getInstance().getTime()) + " -- Working, this operation migh take several minutes . . .";
        	int len = html.length() - (" .").length() + System.lineSeparator().length();
        	SwingUtilities.invokeLater(() -> {
        		HTMLDocument doc = (HTMLDocument) textHtml.getDocument();
        		try {doc.remove(doc.getLength() - len, len);} catch (BadLocationException e) {}
        	});
        	waitingIter += 1;
        } else if (html.trim().isEmpty() && waitingIter % 3 == 0) {
        	html = sdf.format(Calendar.getInstance().getTime()) + " -- Working, this operation migh take several minutes .";
        	int len = html.length() + (" . .").length() + System.lineSeparator().length();
        	SwingUtilities.invokeLater(() -> {
        		HTMLDocument doc = (HTMLDocument) textHtml.getDocument();
        		try {doc.remove(doc.getLength() - len, len);} catch (BadLocationException e) {}
        	});
        	waitingIter += 1;
        }
    	return html;
    }

}
