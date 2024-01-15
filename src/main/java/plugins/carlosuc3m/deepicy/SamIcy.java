package plugins.carlosuc3m.deepicy;

import java.awt.AWTEvent;
import java.awt.Dimension;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;
import org.bioimageanalysis.icy.deepicy.ui.SamIcyPanel;

import icy.gui.dialog.MessageDialog;
import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.roi.ROI2D;
import icy.sequence.Sequence;
import icy.sequence.SequenceAdapter;
import icy.sequence.SequenceEvent;
import icy.sequence.SequenceEvent.SequenceEventSourceType;
import icy.sequence.SequenceEvent.SequenceEventType;
import io.bioimage.samj.EfficientSamJ;
import io.bioimage.samj.SamJ;
import net.imglib2.util.Cast;
import plugins.adufour.ezplug.EzButton;
import plugins.adufour.ezplug.EzPlug;
import plugins.adufour.ezplug.EzVarSequence;
import plugins.kernel.roi.roi2d.ROI2DPolygon;
import plugins.kernel.roi.roi2d.ROI2DRectangle;

/**
 * Plugin that applies SAM to a ROI
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class SamIcy extends PluginActionable
{
	
	private static final String ENV_PATH = "/home/carlos/micromamba/envs/sam";
	private EfficientSamJ sam;
	
	private List<ROI2D> currentRois;
	
	private boolean already = false;
	
	private AWTEventListener mouseReleaseLstn = new AWTEventListener() {
        @Override
        public void eventDispatched(AWTEvent event) {
            if (event instanceof MouseEvent) {
                MouseEvent me = (MouseEvent) event;
                // Check if the event is a mouse released event
                if (me.getID() == MouseEvent.MOUSE_RELEASED) {
            		Toolkit.getDefaultToolkit().removeAWTEventListener(mouseReleaseLstn);
            		already = false;
            		SamIcy.this.getVerticesAndRunSam();
                }
            }
        }
    };
	
	private SequenceAdapter sequenceListener = new SequenceAdapter()
    {
        @Override
        public void sequenceChanged(SequenceEvent event)
        {
        	SamIcy.this.sequenceChanged(event);
        }
    };
	
	private ActionListener action = new ActionListener() {
		@Override
		public void actionPerformed(ActionEvent e) {
			image = selectSeq.getValue();
			if (selectSeq.getValue() == null) {
				MessageDialog.showDialog("Select an image", "Please select an image open in Icy", MessageDialog.ERROR_MESSAGE);
				return;
			}
			currentRois = image.getROI2Ds();
			image.addListener(sequenceListener);
			setInterfaceEnabled(false);
			new Thread(new Runnable() {
			     @Override
			     public void run() {
			    	 try {
			    		 if (false) throw new IOException();
			    		 if (false) throw new InterruptedException();
			    		 //addRois();
			    		 if (sam != null) sam.close();
			    		 sam = EfficientSamJ.initializeSam(ENV_PATH, Cast.unchecked(SequenceToImgLib2.build(image, "yxc")));
			    	 } catch (IOException | RuntimeException | InterruptedException e) {
						e.printStackTrace();
			    	 }
			    	 SwingUtilities.invokeLater(() -> setInterfaceEnabled(true));
			     }
			}).start();
		}
	};

	private void addRois() {
		// TODO currentRois = new ArrayList<ROI2DRectangle>();
		for (ROI2D roi : image.getROI2Ds()) {
			if (roi instanceof ROI2DRectangle)
				currentRois.add((ROI2DRectangle) roi);
		}
	}

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(SamIcy.class.getName()));
    }
    
    private void getVerticesAndRunSam() {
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
		 			Polygon pol = sam.processBox(new int[] {bounds.x, bounds.y, 
		 					bounds.x + bounds.width, bounds.y + bounds.height});
		 			image.addROI(new ROI2DPolygon(new icy.type.geom.Polygon2D(pol)));
		 		} catch (IOException | RuntimeException | InterruptedException e) {
		 			// TODO Auto-generated catch block
		 			e.printStackTrace();
		 		}
		     }
		}).start();
    }
    
    private void setInterfaceEnabled(boolean enabled) {
		selectSeq.setEnabled(enabled);
		encodeBtn.setEnabled(enabled);
    }
    
    private 

    /**
     * called when a sequence changed
     */
    void sequenceChanged(SequenceEvent event)
    { 
        if (image != event.getSequence())
        	return;

        // handle event for active sequence only
        if (Icy.getMainInterface().isOpened(image) 
        		&& event.getSourceType() == SequenceEventSourceType.SEQUENCE_ROI) {
        	if (event.getType() == SequenceEventType.ADDED 
        			&& event.getSource() instanceof ROI2DRectangle
        			&& !already) {
        		already = true;
        		Toolkit.getDefaultToolkit().addAWTEventListener(mouseReleaseLstn, AWTEvent.MOUSE_EVENT_MASK);
        		System.out.println(true);
        	} else if (event.getType() == SequenceEventType.REMOVED 
        			&& event.getSource() instanceof ROI2DRectangle) {
        		System.out.println(false);
            }
        }
    }

	Sequence image;
	EzVarSequence selectSeq;
	EzButton encodeBtn;
	
	private IcyFrame samIcyFrame;
	
	@Override
	public void run() {

		/*
		selectSeq = new EzVarSequence("Select image");
		encodeBtn = new EzButton("Encode the image", action);
		this.addEzComponent(selectSeq);
		this.addEzComponent(encodeBtn);
		*/

        samIcyFrame = new IcyFrame("DeepIcy", true, false);
        deepIcyPanel = new SamIcyPanel();
        deepIcyPanelController = new DeepIcyPanelController.Builder(deepIcyPanel).build();
        
        // Add event listeners on main panel
        deepIcyPanelController.addCancelEventListener((e) -> pluginIcyFrame.close());

        Dimension prefSize = deepIcyPanel.getPreferredSize();
        pluginIcyFrame.add(deepIcyPanel);
        pluginIcyFrame.setPreferredSize(prefSize);
        pluginIcyFrame.setMinimumSize(new Dimension(prefSize.width - 50, prefSize.height / 2));
	}
    
}
