package org.bioimageanalysis.icy.deepicy.ui;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import io.bioimage.samj.Installer;

/**
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class SamIcyPanel extends JPanel implements ActionListener
{
    private static final long serialVersionUID = 506235236228125L;

    private JButton installBtn = new JButton("Install");
    private JButton encodeBtn = new JButton("Encode");

    private JRadioButton esamRadioBtn = new JRadioButton("EfficientSAM");
    private JRadioButton samRadioBtn = new JRadioButton("SAM");
    
    private String path;

    private Boolean esamInstalled = null;
    private Boolean samInstalled = null;
    private Installer installer;
    

    /**
     * Create the panel.
     */
    public SamIcyPanel(String path)
    {
    	this.path = path;
		installer = Installer.createInstaller(path);
        createUI();
    }

    /**
     * Sets the layout and the preferred dimension 500 width by 400 height.
     */
    private void createUI()
    {
        setGridBagLayout();
        setPreferredSize(new Dimension(600, 500));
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
    
    private void addInstallButton() {
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 1;
        this.installBtn.addActionListener(this);
        add(this.installBtn, gbc_lblTitle);
    }
    
    private void addEncodeButton() {
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 3;
        this.encodeBtn.addActionListener(this);
        add(this.encodeBtn, gbc_lblTitle);
    }
    
    private void addImageSelector() {
    	
    }
    
    private void addRadioButton() {
        ButtonGroup bg = new ButtonGroup();
        bg.add(esamRadioBtn);
        bg.add(samRadioBtn);
        esamRadioBtn.addActionListener(this);
        samRadioBtn.addActionListener(this);
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        this.encodeBtn.addActionListener(this);
        
        JPanel bgJ = new JPanel();
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {0, 0};
        gridBagLayout.rowHeights = new int[] {0};
        gridBagLayout.columnWeights = new double[] {1.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[] {1.0};
        bgJ.setLayout(gridBagLayout);
        bgJ.add(esamRadioBtn);
        bgJ.add(samRadioBtn);
        add(bgJ, gbc_lblTitle);
    }

	@Override
	public void actionPerformed(ActionEvent e) {
		if (e.getSource() == esamRadioBtn) {
			esamRadioBtn.setSelected(true);
			samRadioBtn.setSelected(false);
			if (esamInstalled != null)
				esamInstalled = installer.checkEfficientSAMPackageInstalled() && installer.checkEfficientSAMSmallWeightsDownloaded();
			if (esamInstalled) {
				installBtn.setText("EfficientSAM installed");
				installBtn.setEnabled(false);
			} else {
				installBtn.setText("Install EfficientSAM");
				installBtn.setEnabled(true);
			}
		} else if (e.getSource() == samRadioBtn) {
			samRadioBtn.setSelected(true);
			esamRadioBtn.setSelected(false);
			if (samInstalled != null)
				samInstalled = installer.checkSAMPackageInstalled() && installer.checkSAMWeightsDownloaded();
			if (samInstalled) {
				installBtn.setText("SAM installed");
				installBtn.setEnabled(false);
			} else {
				installBtn.setText("Install SAM");
				installBtn.setEnabled(true);
			}
		} else if (e.getSource() == installBtn && installBtn.getText().equals("Install SAM")) {
			installer.installSAM();
			samRadioBtn = true;
		} else if (e.getSource() == installBtn && installBtn.getText().equals("Install EfficientSAM")) {
			installer.installEfficientSAMSmall();
			esamRadioBtn = true;
		}
		
	}
}
