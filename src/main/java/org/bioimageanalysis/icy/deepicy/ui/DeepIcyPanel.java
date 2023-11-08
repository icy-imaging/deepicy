package org.bioimageanalysis.icy.deepicy.ui;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JPanel;

/**
 * The DeepIcy panel UI component. 
 * It is a simple {@link JPanel} with a grid bag layout that contains the current state panel.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class DeepIcyPanel extends JPanel
{
    private static final long serialVersionUID = 5062462741343228125L;

    /**
     * Create the panel.
     */
    public DeepIcyPanel()
    {
        createUI();
    }

    /**
     * Sets the layout and the preferred dimension 500 width by 400 height.
     */
    private void createUI()
    {
        setGridBagLayout();
        setPreferredSize(new Dimension(500, 400));
    }

    /**
     * Sets the layout as grid bag.
     */
    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {0, 0};
        gridBagLayout.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {1.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);
    }

    private JPanel currentPanel;

    /**
     * Sets the given panel as the active panel replacing the previously set panel.
     * 
     * @param panel
     *        The panel to be set as active.
     */
    public void setCurrentPanel(JPanel panel)
    {
        if (currentPanel != null)
        {
            remove(currentPanel);
            currentPanel = null;
        }

        GridBagConstraints gbc_panel = new GridBagConstraints();
        gbc_panel.insets = new Insets(20, 20, 20, 20);
        gbc_panel.fill = GridBagConstraints.BOTH;
        gbc_panel.gridx = 0;
        gbc_panel.gridy = 0;
        add(panel, gbc_panel);
        currentPanel = panel;
        revalidate();
        repaint();
    }
    
    public JPanel getCurrentPanel() {
    	return this.currentPanel;
    }
}
