package org.bioimageanalysis.icy.deepicy.ui;

import net.imglib2.FinalInterval;
import net.imglib2.Interval;
import net.imglib2.Localizable;
import net.imglib2.Point;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.util.Cast;
import plugins.carlosuc3m.deepicy.SamIcy;
import plugins.kernel.roi.roi2d.ROI2DLine;
import plugins.kernel.roi.roi2d.ROI2DPoint;
import plugins.kernel.roi.roi2d.ROI2DPolygon;
import plugins.kernel.roi.roi2d.ROI2DRectangle;
import plugins.kernel.roi.roi2d.plugin.ROI2DLinePlugin;
import plugins.kernel.roi.roi2d.plugin.ROI2DRectanglePlugin;
import sc.fiji.samj.communication.PromptsToNetAdapter;
import sc.fiji.samj.ui.PromptsResultsDisplay;
import sc.fiji.samj.ui.SAMJLogger;

import java.awt.AWTEvent;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;

import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.roi.ROI;
import icy.sequence.Sequence;
import icy.sequence.SequenceEvent;
import icy.sequence.SequenceListener;
import icy.sequence.SequenceEvent.SequenceEventSourceType;
import icy.sequence.SequenceEvent.SequenceEventType;

public class IcyPromptsProvider implements PromptsResultsDisplay, SequenceListener {

	//remember provided arguments
	private final Sequence activeImage;
	private PromptsToNetAdapter promptsToNet; //NB: user may want to use different networks along the way
	private boolean isAddingToRoiManager = true;
	private int promptsCreatedCnt = 0;
	private ROI auxROI;

	private final SAMJLogger log;

	public IcyPromptsProvider(final Sequence imagePlus) {
		this(imagePlus, new SAMJLogger () {
			@Override
			public void info(String text) {}
			@Override
			public void warn(String text) {}
			@Override
			public void error(String text) {}
		});
	}

	public IcyPromptsProvider(final Sequence imagePlus,
	                          final SAMJLogger debugPrinter) {
		this.promptsToNet = null;
		this.activeImage = imagePlus;
		this.log = debugPrinter;

		//make sure we start with no ROIs at all
		// TODO remove, activeImage.killRoi();
		registerListeners();
	}

	@Override
	public void switchToThisImg(final RandomAccessibleInterval<?> newImage) {
		log.info("Sorry, switching to new image is not yet implemented.");
	}

	@Override
	public RandomAccessibleInterval<?> giveProcessedSubImage() {
		return Cast.unchecked(SequenceToImgLib2.build(this.activeImage, "yxc"));
	}

	@Override
	public void switchToThisNet(final PromptsToNetAdapter promptsToNetAdapter) {
		this.promptsToNet = promptsToNetAdapter;
	}
	@Override
	public void notifyNetToClose() {
		log.info("Image window: Stopping service, stopping network");
		deRegisterListeners();
		if (promptsToNet != null) promptsToNet.notifyUiHasBeenClosed();
		this.promptsToNet = null;
	}

	@Override
	public List<Polygon> getPolygonsFromRoiManager() {
		log.error("Sorry, retrieving collected Polygons is not yet implemented.");
		//TODO: we would use the TODO infrastructure for this, as this infrastructure
		//      is probably going to memorize both inputs and their outputs... and outpus
		//      is what this method is after
		return Collections.emptyList();
	}

	@Override
	public void enableAddingToRoiManager(boolean shouldBeAdding) {
		this.isAddingToRoiManager = shouldBeAdding;
	}
	@Override
	public boolean isAddingToRoiManager() {
		return this.isAddingToRoiManager;
	}

	private void registerListeners() {
		activeImage.addListener(this);
	}

	private void deRegisterListeners() {
		activeImage.removeListener(this);
	}
	
	private AWTEventListener mouseReleaseLstn = new AWTEventListener() {
        @Override
        public void eventDispatched(AWTEvent e) {
            if (e instanceof MouseEvent) {
                MouseEvent me = (MouseEvent) e;
                // Check if the event is a mouse released event
                if (me.getID() == MouseEvent.MOUSE_RELEASED) {
            		Toolkit.getDefaultToolkit().removeAWTEventListener(mouseReleaseLstn);
            		final ROI roi = activeImage.getFocusedROI();
            		if (roi == null) {
            			log.info("Image window: There's no ROI...");
            			return;
            		}

            		if (promptsToNet == null) {
            			log.warn("Please, choose some SAM implementation first before we can be sending prompts to it.");
            			activeImage.removeROI(roi);
            			return;
            		}
            		if (roi instanceof ROI2DRectangle) {
            			log.info("Image window: rectangle...");
            			//
            			Rectangle rectBounds = ((ROI2DRectangle) roi).getBounds();
            			final Interval rectInterval = new FinalInterval(
            					new long[] { rectBounds.x, rectBounds.y },
            					new long[] { rectBounds.x+rectBounds.width-1, rectBounds.y+rectBounds.height-1 } );
            			addToRoiManager(promptsToNet.fetch2dSegmentation(rectInterval), "rect");
            		} else if (roi instanceof ROI2DLine) {
            			Iterator<java.awt.Point> it = ((ROI2DLine) roi).getPoints().stream()
            					.map(pp -> new java.awt.Point((int) pp.getX(), (int) pp.getY())).iterator();
            			java.awt.Point pit = it.next(); //NB: since Roi != null, the point for sure exists...
            			Point p1 = new Point(pit.x, pit.y);
            			while (it.hasNext()) pit = it.next(); //find the last point on the line
            			Point p2 = new Point(pit.x, pit.y);
            			log.info("Image window: line... from "+p1+" to "+p2);
            			//
            			addToRoiManager(promptsToNet.fetch2dSegmentation(p1,p2), "line");
            		} else if (roi instanceof ROI2DPoint) {
            			if (me.isShiftDown() && !isCollectingPoints)
            				KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(shiftListener);
            			if (me.isShiftDown()) {
            				//add point to the list only
            				isCollectingPoints = true;
            				Point2D p = ((ROI2DPoint) roi).getPoint();  //NB: since Roi != null, the point for sure exists...
            				collectedPoints.add( new Point((int) p.getX(), (int) p.getY()) ); //NB: add ImgLib2 Point
            				log.info("Image window: collecting points..., already we have: "+collectedPoints.size());
            			} else {
            				//collect this last one
            				Point2D p = ((ROI2DPoint) roi).getPoint(); //NB: since Roi != null, the point for sure exists...
            				collectedPoints.add( new Point((int) p.getX(), (int) p.getY()) );
            				submitAndClearPoints();
            				isCollectingPoints = false;
            			}
            		} else {
            			log.info("Image window: unsupported ROI type");
            		}
            		
            		if (!isCollectingPoints) activeImage.removeROI(roi);
                }
            }
        }
    };

	void addToRoiManager(final List<Polygon> polys, final String promptShape) {
		promptsCreatedCnt++;
		int resNo = 1;
		for (Polygon p : polys) this.addToRoiManager(p, resNo++, promptShape);
	}

	void addToRoiManager(final Polygon p, final int resultNumber, final String promptShape) {
		final ROI2DPolygon pRoi = new ROI2DPolygon(new icy.type.geom.Polygon2D(p));
		pRoi.setName(promptsCreatedCnt+"."+resultNumber+"-"+promptShape+"-"+promptsToNet.getNetName());
		if (isAddingToRoiManager) this.activeImage.addROI(pRoi);
	}

	private boolean isCollectingPoints = false;
	private final List<Localizable> collectedPoints = new ArrayList<>(100);

	private void submitAndClearPoints() {
		if (promptsToNet == null) return;
		if (collectedPoints.size() == 0) return;
		if (isCollectingPoints)
			KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(shiftListener);

		log.info("Image window: Processing now points, this count: "+collectedPoints.size());
		isCollectingPoints = false;
		activeImage.removeROI(auxROI);
		auxROI = null;
		addToRoiManager(promptsToNet.fetch2dSegmentation(collectedPoints),
				(collectedPoints.size() > 1 ? "points" : "point"));
		collectedPoints.clear();
	}
	
	private KeyEventDispatcher shiftListener = new KeyEventDispatcher() {
	    @Override
	    public boolean dispatchKeyEvent(KeyEvent e) {
			if (e.getID() == KeyEvent.KEY_RELEASED && e.getKeyCode() == KeyEvent.VK_SHIFT) {
				submitAndClearPoints();
			}
			return true;
	    }
	};

	@Override
	public void sequenceChanged(SequenceEvent event) {
		if (event.getSourceType() == SequenceEventSourceType.SEQUENCE_ROI
				&& ((event.getSource() instanceof ROI2DRectangle)
						|| (event.getSource() instanceof ROI2DLine)
						|| (event.getSource() instanceof ROI2DPoint))) {
        		Toolkit.getDefaultToolkit().addAWTEventListener(mouseReleaseLstn, AWTEvent.MOUSE_EVENT_MASK);
        		System.out.println(true);
        } else if (event.getType() == SequenceEventType.REMOVED 
        			&& event.getSource() instanceof ROI2DRectangle) {
        }
	}

	@Override
	public void sequenceClosed(Sequence sequence) {
		// TODO remove, roiManager.close();
		notifyNetToClose();
	}

	@Override
	public void switchToUsingRectangles() {
		PluginLauncher.start(PluginLoader.getPlugin(ROI2DRectanglePlugin.class.getName()));
	}
	@Override
	public void switchToUsingLines() {
		PluginLauncher.start(PluginLoader.getPlugin(ROI2DLinePlugin.class.getName()));
	}
	@Override
	public void switchToUsingPoints() {
		PluginLauncher.start(PluginLoader.getPlugin(ROI2DPoint.class.getName()));
	}
}