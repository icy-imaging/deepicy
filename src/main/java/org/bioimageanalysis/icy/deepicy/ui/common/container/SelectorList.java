package org.bioimageanalysis.icy.deepicy.ui.common.container;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EtchedBorder;

import org.bioimageanalysis.icy.deepicy.ui.common.selector.Selector;

/**
 * A panel containing multiple {@link Selector} elements arranged vertically.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class SelectorList extends JPanel
{
    private static final long serialVersionUID = 8703160963281558321L;
    private JLabel lblTitle;
    private JPanel panelVariables;

    /**
     * Create the panel.
     */
    public SelectorList()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {30, 1};
        gridBagLayout.rowHeights = new int[] {20, 10, 0};
        gridBagLayout.columnWeights = new double[] {0.0, 1.0};
        gridBagLayout.rowWeights = new double[] {0.0, 1.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);

        lblTitle = new JLabel("Inputs:");
        lblTitle.setBackground(Color.WHITE);
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 5);
        gbc_lblTitle.anchor = GridBagConstraints.WEST;
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        add(lblTitle, gbc_lblTitle);

        JScrollPane scrollPaneVariables = new JScrollPane();
        scrollPaneVariables.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
        scrollPaneVariables.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        GridBagConstraints gbc_scrollPaneVariables = new GridBagConstraints();
        gbc_scrollPaneVariables.gridwidth = 2;
        gbc_scrollPaneVariables.fill = GridBagConstraints.BOTH;
        gbc_scrollPaneVariables.gridx = 0;
        gbc_scrollPaneVariables.gridy = 1;
        add(scrollPaneVariables, gbc_scrollPaneVariables);

        panelVariables = new JPanel();
        panelVariables.setBorder(null);
        scrollPaneVariables.setViewportView(panelVariables);
        GridBagLayout gbl_panelVariables = new GridBagLayout();
        gbl_panelVariables.columnWidths = new int[] {0};
        gbl_panelVariables.rowHeights = new int[] {0};
        gbl_panelVariables.columnWeights = new double[] {Double.MIN_VALUE};
        gbl_panelVariables.rowWeights = new double[] {Double.MIN_VALUE};
        panelVariables.setLayout(gbl_panelVariables);

    }

    /**
     * Sets the title of this list, shown in the top left corner of the panel.
     * 
     * @param text
     *        Title to set.
     */
    public void setTitle(String text)
    {
        lblTitle.setText(text);
    }

    /**
     * Removes all selectors from the selectors panel.
     */
    public void removeAllSelectors()
    {
        panelVariables.removeAll();
        GridBagLayout gbl_panelVariables = new GridBagLayout();
        gbl_panelVariables.columnWidths = new int[] {0};
        gbl_panelVariables.rowHeights = new int[] {0};
        gbl_panelVariables.columnWeights = new double[] {Double.MIN_VALUE};
        gbl_panelVariables.rowWeights = new double[] {Double.MIN_VALUE};
        panelVariables.setLayout(gbl_panelVariables);
    }

    /**
     * Appends a selector in the selectors panel.
     * 
     * @param selector
     *        Selector to be added.
     */
    public void addSelector(Selector selector)
    {
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTH;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridwidth = GridBagConstraints.REMAINDER;
        c.insets = new Insets(5, 0, 5, 0);

        panelVariables.add(selector, c);
    }

    /**
     * @return List of selectors currently available in the selectors panel.
     */
    public List<Selector> getSelectors()
    {
        return Arrays.stream(panelVariables.getComponents())
                .map(comp -> (Selector) comp)
                .collect(Collectors.toList());
    }
    
    /**
     * Returns the selector with the wanted name. Regard that selectors cannot
     * share names as they are called as the input of the model they represent.
     * @param tensorName
     * 	the name of the tensor of interest
     * @return the wanted selector
     * @throws Exception if the name is not found or it is repeated
     */
    public Selector getSelectorByName(String tensorName) throws Exception {

        List<Selector> selector = Arrays.stream(panelVariables.getComponents())
                .map(comp -> (Selector) comp)
                .filter(comp -> ((Selector) comp).getTitle().equals(tensorName))
                .collect(Collectors.toList());
        if (selector.size() > 1) {
        	throw new Exception("Two or more input parameters cannot share the same name.");
        } else if (selector.size() != 1) {
        	throw new Exception("No input parameter is called: " + tensorName);
        }
        return selector.get(0);
    }

}
