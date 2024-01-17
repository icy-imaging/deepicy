package org.bioimageanalysis.icy.deepicy.ui;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.net.URISyntaxException;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import org.apache.commons.compress.archivers.ArchiveException;

import icy.gui.component.sequence.SequenceChooser;
import io.bioimage.samj.Installer;

/**
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class SamIcyPanel extends JPanel implements ActionListener
{
    private static final long serialVersionUID = 506235236228125L;
    private static final String INSTALL_ESAM_STR = "Install EfficientSAM";
    private static final String INSTALL_SAM_STR = "Install SAM";
    private static final String INSTALLED_ESAM_STR = "EfficientSAM installed";
    private static final String INSTALLED_SAM_STR = "SAM installed";

    private JButton installBtn = new JButton(INSTALL_ESAM_STR);
    private JButton encodeBtn = new JButton("Encode");

    private JRadioButton esamRadioBtn = new JRadioButton("EfficientSAM");
    private JRadioButton samRadioBtn = new JRadioButton("SAM");

    private Boolean esamInstalled = null;
    private Boolean samInstalled = null;
    private Installer installer;
    

    /**
     * Create the panel.
     */
    public SamIcyPanel(String path)
    {
		installer = Installer.createInstaller(path);
        createUI();
    }

    /**
     * Sets the layout and the preferred dimension 500 width by 400 height.
     */
    private void createUI()
    {
        setGridBagLayout();
        setPreferredSize(new Dimension(250, 400));
        addRadioButton();
        addInstallButton();
        addImageSelector();
        addEncodeButton();
        }

    /**
     * Sets the layout as grid bag.
     */
    private void setGridBagLayout()
    {
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {1};
        gridBagLayout.rowHeights = new int[] {1, 1, 1, 1};
        gridBagLayout.columnWeights = new double[] {1.0};
        gridBagLayout.rowWeights = new double[] {1.0, 1.0, 1.0, 1.0};
        setLayout(gridBagLayout);
    }
    
    private void addInstallButton() {
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 1;
        gbc_lblTitle.fill = GridBagConstraints.BOTH;
        this.installBtn.addActionListener(this);
        add(this.installBtn, gbc_lblTitle);
    }
    
    private void addEncodeButton() {
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 3;
        gbc_lblTitle.fill = GridBagConstraints.BOTH;
        this.encodeBtn.addActionListener(this);
        add(this.encodeBtn, gbc_lblTitle);
    }
    
    private void addImageSelector() {
    	SequenceChooser sequenceSelector = new SequenceChooser(true, "No Sequence", 64);
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 1;
        gbc_lblTitle.fill = GridBagConstraints.HORIZONTAL;

        
        JPanel bgJ = new JPanel();
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.rowHeights = new int[] {1, 1};
        gridBagLayout.rowWeights = new double[] {1.0, 1.0};
        gridBagLayout.columnWeights = new double[] {1.0};
        gridBagLayout.columnWidths = new int[] {1};
        bgJ.setLayout(gridBagLayout);
        bgJ.add(sequenceSelector, gbc_lblTitle);
        
        JLabel selecImageLabel = new JLabel("Select image");
        GridBagConstraints gbc_lblTitle2 = new GridBagConstraints();
        gbc_lblTitle2.insets = new Insets(20, 0, 0, 0);
        gbc_lblTitle2.gridx = 0;
        gbc_lblTitle2.gridy = 0;
        //gbc_lblTitle2.fill = GridBagConstraints.BOTH;
        bgJ.add(selecImageLabel, gbc_lblTitle2);

        GridBagConstraints gbc_lblTitle3 = new GridBagConstraints();
        gbc_lblTitle3.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle3.gridx = 0;
        gbc_lblTitle3.gridy = 2;
        gbc_lblTitle3.fill = GridBagConstraints.BOTH;
        add(bgJ, gbc_lblTitle3);
    }
    
    private void addRadioButton() {
        ButtonGroup bg = new ButtonGroup();
        bg.add(esamRadioBtn);
        bg.add(samRadioBtn);
        esamRadioBtn.setSelected(true);
        esamRadioBtn.addActionListener(this);
        samRadioBtn.addActionListener(this);
        GridBagConstraints gbc_lblTitle = new GridBagConstraints();
        gbc_lblTitle.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle.gridx = 0;
        gbc_lblTitle.gridy = 0;
        this.encodeBtn.addActionListener(this);
        
        JPanel bgJ = new JPanel();
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[] {1, 1};
        gridBagLayout.rowHeights = new int[] {0};
        gridBagLayout.columnWeights = new double[] {1.0, 1.0};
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
			if (esamInstalled == null)
				esamInstalled = installer.checkEfficientSAMPackageInstalled() && installer.checkEfficientSAMSmallWeightsDownloaded();
			if (esamInstalled) {
				installBtn.setText(INSTALLED_ESAM_STR);
				installBtn.setEnabled(false);
			} else {
				installBtn.setText(INSTALL_ESAM_STR);
				installBtn.setEnabled(true);
			}
		} else if (e.getSource() == samRadioBtn) {
			samRadioBtn.setSelected(true);
			esamRadioBtn.setSelected(false);
			if (samInstalled == null)
				samInstalled = installer.checkSAMPackageInstalled() && installer.checkSAMWeightsDownloaded();
			if (samInstalled) {
				installBtn.setText(INSTALLED_SAM_STR);
				installBtn.setEnabled(false);
			} else {
				installBtn.setText(INSTALL_SAM_STR);
				installBtn.setEnabled(true);
			}
		} else if (e.getSource() == installBtn && installBtn.getText().equals(INSTALL_SAM_STR)) {
			try {
				installer.installSAM();
			} catch (IOException | InterruptedException | ArchiveException | URISyntaxException e1) {
				e1.printStackTrace();
				return;
			}
			samInstalled = true;
		} else if (e.getSource() == installBtn && installBtn.getText().equals(INSTALL_ESAM_STR)) {
			try {
				installer.installEfficientSAMSmall();
			} catch (IOException | InterruptedException | ArchiveException | URISyntaxException e1) {
				e1.printStackTrace();
				return;
			}
			esamInstalled = true;
		}
		
	}
}
