package org.bioimageanalysis.icy.deepicy.ui;

import java.awt.AWTEvent;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import org.apache.commons.compress.archivers.ArchiveException;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;

import io.bioimage.modelrunner.apposed.appose.MambaInstallException;

import icy.gui.dialog.MessageDialog;
import icy.main.Icy;
import icy.roi.ROI2D;
import icy.sequence.Sequence;
import icy.sequence.SequenceAdapter;
import icy.sequence.SequenceEvent;
import icy.sequence.SequenceEvent.SequenceEventSourceType;
import icy.sequence.SequenceEvent.SequenceEventType;
import io.bioimage.samj.EfficientSamJ;
import io.bioimage.samj.SamEnvManager;
import net.imglib2.util.Cast;
import plugins.carlosuc3m.deepicy.SamIcy;
import plugins.kernel.roi.roi2d.ROI2DPolygon;
import plugins.kernel.roi.roi2d.ROI2DRectangle;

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
    
    private static final String SELECT_IMAGE_STR = "Select image";

    private JButton installBtn = new JButton(INSTALL_ESAM_STR);
    private JButton encodeBtn = new JButton("Encode");

    private JRadioButton esamRadioBtn = new JRadioButton("EfficientSAM");
    private JRadioButton samRadioBtn = new JRadioButton("SAM");
    private JComboBox<ComboBoxItem> imageSelector;

    private Boolean esamInstalled = null;
    private Boolean samInstalled = null;
    private SamEnvManager manager;
	
	private boolean already = false;
    
    private EfficientSamJ sam;
    private Integer selectedID;
	private List<ROI2D> currentRois;
    

    /**
     * Create the panel.
     */
    public SamIcyPanel(String path)
    {
		manager = SamEnvManager.create(path);
        createUI();
    }
	
	private SequenceAdapter sequenceListener = new SequenceAdapter()
    {
        @Override
        public void sequenceChanged(SequenceEvent event)
        {
        	SamIcyPanel.this.sequenceChanged(event);
        }
    };
    
    /**
     * called when a sequence changed
     */
    void sequenceChanged(SequenceEvent event)
    { 
    	Sequence image = ((ComboBoxItem) this.imageSelector.getSelectedItem()).getValue();
    	System.out.println("image listener");
        if (image != event.getSequence())
        	return;

    	System.out.println("image same");
        // handle event for active sequence only
        if (Icy.getMainInterface().isOpened(image) 
        		&& event.getSourceType() == SequenceEventSourceType.SEQUENCE_ROI) {
        	System.out.println("first");
        	if (event.getType() == SequenceEventType.ADDED 
        			&& event.getSource() instanceof ROI2DRectangle
        			&& !already) {
            	System.out.println("second");
        		already = true;
        		Toolkit.getDefaultToolkit().addAWTEventListener(mouseReleaseLstn, AWTEvent.MOUSE_EVENT_MASK);
        		System.out.println(true);
        	} else if (event.getType() == SequenceEventType.REMOVED 
        			&& event.getSource() instanceof ROI2DRectangle) {
            	System.out.println("third");
        		System.out.println(false);
            }
        }
    }
	
	private AWTEventListener mouseReleaseLstn = new AWTEventListener() {
        @Override
        public void eventDispatched(AWTEvent event) {
            if (event instanceof MouseEvent) {
                MouseEvent me = (MouseEvent) event;
                // Check if the event is a mouse released event
                if (me.getID() == MouseEvent.MOUSE_RELEASED) {
            		Toolkit.getDefaultToolkit().removeAWTEventListener(mouseReleaseLstn);
            		already = false;
            		SamIcyPanel.this.getVerticesAndRunSam();
                }
            }
        }
    };
    
    private void getVerticesAndRunSam() {
    	Sequence image = ((ComboBoxItem) this.imageSelector.getSelectedItem()).getValue();
    	ArrayList<ROI2D> rois = image.getROI2Ds();
    	for (ROI2D rr : rois) {
    		if (!this.currentRois.contains(rr) && rr instanceof ROI2DRectangle) {
    	        Rectangle bounds = ((ROI2DRectangle) rr).getBounds();
    	    	runSam(bounds);
    	    	image.removeROI(rr);
    	    	break;
    		}
    	}
    	this.currentRois = image.getROI2Ds();
    }
    
    private void runSam(Rectangle bounds) {
    	new Thread(new Runnable() {
		     @Override
		     public void run() {
		    	 try {
	    	    	Sequence image = ((ComboBoxItem) imageSelector.getSelectedItem()).getValue();
		 			List<Polygon> pols = sam.processBox(new int[] {bounds.x, bounds.y, 
		 					bounds.x + bounds.width, bounds.y + bounds.height});
		 			pols.stream().forEach(pp -> image.addROI(new ROI2DPolygon(new icy.type.geom.Polygon2D(pp))));
		 		} catch (IOException | RuntimeException | InterruptedException e) {
		 			// TODO Auto-generated catch block
		 			e.printStackTrace();
		 		}
		     }
		}).start();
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
        this.encodeBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
    			setInterfaceEnabled(false);
    			Thread encodeThread = new Thread(() -> {
    				try {
    					Sequence seq = ((ComboBoxItem) imageSelector.getSelectedItem()).getValue();
    					sam = EfficientSamJ.initializeSam(manager, Cast.unchecked(SequenceToImgLib2.build(seq, "yxc")));
    					SwingUtilities.invokeLater(() -> encodeBtn.setEnabled(false));
    				} catch (IOException | RuntimeException | InterruptedException e1) {
    					e1.printStackTrace();
    					MessageDialog.showDialog("Error encoding the provided image", MessageDialog.ERROR_MESSAGE);
    				}
    				SwingUtilities.invokeLater(() -> setInterfaceEnabled(true));
    	        });
    			encodeThread.start();
            }
        });
        add(this.encodeBtn, gbc_lblTitle);
    }
    
    private void addImageSelector() {
    	imageSelector = new JComboBox<ComboBoxItem>(new ComboBoxItem[] {new ComboBoxItem()});
    	
    	imageSelector.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                ArrayList<Sequence> openSeqs = Icy.getMainInterface().getSequences();
                ComboBoxItem[] objects = new ComboBoxItem[openSeqs.size() + 1];
                objects[0] = new ComboBoxItem();
                for (int i = 1; i < objects.length; i ++) objects[i] = new ComboBoxItem(openSeqs.get(i - 1));
                DefaultComboBoxModel<ComboBoxItem> comboBoxModel = new DefaultComboBoxModel<ComboBoxItem>(objects);
                imageSelector.setModel(comboBoxModel);
            }
        });
    	
    	imageSelector.addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
    			System.out.println("event");
            	ComboBoxItem item = ((ComboBoxItem) ((JComboBox<ComboBoxItem>) e.getSource()).getSelectedItem());
                int newSelectedImageId = item.getId();
    			System.out.println("got id");
                if (newSelectedImageId == -1) {selectedID = newSelectedImageId; encodeBtn.setEnabled(false); return;}
                if (selectedID != null && selectedID == newSelectedImageId) return;
    			currentRois = item.value.getROI2Ds();
    			System.out.println("adding listener");
    			item.getValue().addListener(sequenceListener);
            	selectedID = newSelectedImageId;
            	SamIcyPanel.this.encodeBtn.setEnabled(true);
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
            }
        });
    	
    	imageSelector.addItemListener(new ItemListener() {
            @Override
            public void itemStateChanged(ItemEvent e) {
            }
        });
    	

        GridBagConstraints gbc_lblTitle3 = new GridBagConstraints();
        gbc_lblTitle3.insets = new Insets(0, 0, 5, 0);
        gbc_lblTitle3.gridx = 0;
        gbc_lblTitle3.gridy = 2;
        gbc_lblTitle3.fill = GridBagConstraints.BOTH;
        add(imageSelector, gbc_lblTitle3);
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
				esamInstalled = manager.checkEfficientSAMPackageInstalled() && manager.checkEfficientSAMSmallWeightsDownloaded();
			if (esamInstalled) {
				installBtn.setText(INSTALLED_ESAM_STR);
				installBtn.setEnabled(false);
				encodeBtn.setEnabled(true);
			} else {
				installBtn.setText(INSTALL_ESAM_STR);
				installBtn.setEnabled(true);
				encodeBtn.setEnabled(false);
			}
		} else if (e.getSource() == samRadioBtn) {
			samRadioBtn.setSelected(true);
			esamRadioBtn.setSelected(false);
			if (samInstalled == null)
				samInstalled = manager.checkSAMPackageInstalled() && manager.checkSAMWeightsDownloaded();
			if (samInstalled) {
				installBtn.setText(INSTALLED_SAM_STR);
				installBtn.setEnabled(false);
				encodeBtn.setEnabled(true);
			} else {
				installBtn.setText(INSTALL_SAM_STR);
				installBtn.setEnabled(true);
				encodeBtn.setEnabled(false);
			}
		} else if (e.getSource() == installBtn) {
			Thread installThread = new Thread(() -> {
				try {
					if (installBtn.getText().equals(INSTALL_SAM_STR)) {
						manager.installSAM();
						samInstalled = true;
					} else if (installBtn.getText().equals(INSTALL_ESAM_STR)) {
						manager.installEfficientSAMSmall();
						samInstalled = true;
					} else {
						return;
					}
					SwingUtilities.invokeLater(() -> this.encodeBtn.setEnabled(true));
				} catch (MambaInstallException | IOException | URISyntaxException | InterruptedException | ArchiveException ex) {
					ex.printStackTrace();
					MessageDialog.showDialog("Error installing the model", MessageDialog.ERROR_MESSAGE);
				}
	        });
			installThread.start();
		}
		
	}
    
    private void setInterfaceEnabled(boolean enabled) {
		this.encodeBtn.setEnabled(enabled);
		this.esamRadioBtn.setEnabled(enabled);
		this.samRadioBtn.setEnabled(enabled);
		this.imageSelector.setEnabled(enabled);
    }
	
	private class ComboBoxItem {
	    private int id;
	    private Sequence value;

	    public ComboBoxItem(Sequence seq) {
	        this.id = seq.getId();
	        this.value = seq;
	    }

	    public ComboBoxItem() {
	        this.id = -1;
	        this.value = null;
	    }

	    public int getId() {
	        return id;
	    }

	    public Sequence getValue() {
	        return value;
	    }

	    @Override
	    public String toString() {
	    	if (value == null) return SELECT_IMAGE_STR;
	        return value.getName();
	    }
	}
}
