package org.bioimageanalysis.icy.deepicy.ui;

import net.imglib2.FinalInterval;
import net.imglib2.Interval;
import net.imglib2.Localizable;
import net.imglib2.Point;
import net.imglib2.RandomAccessibleInterval;
import plugins.kernel.roi.roi2d.ROI2DPolygon;
import plugins.kernel.roi.roi2d.ROI2DRectangle;
import sc.fiji.samj.communication.PromptsToNetAdapter;
import sc.fiji.samj.ui.PromptsResultsDisplay;
import sc.fiji.samj.ui.SAMJLogger;

import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import icy.roi.ROI;
import icy.sequence.Sequence;
import io.bioimage.samj.AbstractSamJ.DebugTextPrinter;

public class IcyPromptsProvider implements PromptsResultsDisplay, MouseListener, KeyListener, WindowListener {

	//remember provided arguments
	private final Sequence activeImage;
	private PromptsToNetAdapter promptsToNet; //NB: user may want to use different networks along the way
	private final RoiManager roiManager;
	private boolean isAddingToRoiManager = true;
	private int promptsCreatedCnt = 0;

	//shortcuts...
	private final ImageCanvas activeCanvas;
	private final ImageWindow activeWindow;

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
		this.roiManager = startRoiManager();
		this.activeImage = imagePlus;
		this.log = debugPrinter;

		activeCanvas = activeImage.getCanvas();
		activeWindow = activeImage.getWindow();

		//make sure we start with no ROIs at all
		activeImage.killRoi();
		registerListeners();
	}

	private RoiManager startRoiManager() {
		RoiManager roiManager = RoiManager.getInstance();
		if (roiManager == null) {
			roiManager = new RoiManager();
		}
		roiManager.setVisible(true);
		roiManager.setTitle("SAM Roi Manager");
		Prefs.useNamesAsLabels = true;
		roiManager.setEditMode(activeImage, true);
		return roiManager;
	}

	@Override
	public void switchToThisImg(final RandomAccessibleInterval<?> newImage) {
		log.info("Sorry, switching to new image is not yet implemented.");
	}

	@Override
	public RandomAccessibleInterval<?> giveProcessedSubImage() {
		//the IJ1 image operates always on the full image
		return ImageJFunctions.wrap(activeImage);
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
		activeCanvas.addMouseListener(this);
		activeCanvas.addKeyListener(this);
		activeWindow.addWindowListener(this);
	}

	private void deRegisterListeners() {
		activeCanvas.removeMouseListener(this);
		activeCanvas.removeKeyListener(this);
		activeWindow.removeWindowListener(this);
	}

	@Override
	public void mouseReleased(MouseEvent e) {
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
			final Rectangle rectBounds = roi.getBounds();
			final Interval rectInterval = new FinalInterval(
					new long[] { rectBounds.x, rectBounds.y },
					new long[] { rectBounds.x+rectBounds.width-1, rectBounds.y+rectBounds.height-1 } );
			addToRoiManager(promptsToNet.fetch2dSegmentation(rectInterval), "rect");
		} else if (roi instanceof plugins.kernel.roi.roi2d.ROI2DLine) {
			Iterator<java.awt.Point> it = roi.iterator();
			java.awt.Point pit = it.next(); //NB: since Roi != null, the point for sure exists...
			Point p1 = new Point(pit.x, pit.y);
			while (it.hasNext()) pit = it.next(); //find the last point on the line
			Point p2 = new Point(pit.x, pit.y);
			log.info("Image window: line... from "+p1+" to "+p2);
			//
			addToRoiManager(promptsToNet.fetch2dSegmentation(p1,p2), "line");
		} else if (roi instanceof plugins.kernel.roi.roi2d.ROI2DPoint) {
			if (e.isShiftDown()) {
				//add point to the list only
				isCollectingPoints = true;
				java.awt.Point p = roi.iterator().next();  //NB: since Roi != null, the point for sure exists...
				collectedPoints.add( new Point(p.x,p.y) ); //NB: add ImgLib2 Point
				log.info("Image window: collecting points..., already we have: "+collectedPoints.size());
			} else {
				isCollectingPoints = false;
				//collect this last one
				java.awt.Point p = roi.iterator().next(); //NB: since Roi != null, the point for sure exists...
				collectedPoints.add( new Point(p.x,p.y) );
				submitAndClearPoints();
			}
		} else {
			log.info("Image window: unsupported ROI type");
		}
		
		if (!isCollectingPoints) activeImage.removeROI(roi);
	}

	void addToRoiManager(final List<Polygon> polys, final String promptShape) {
		promptsCreatedCnt++;
		int resNo = 1;
		for (Polygon p : polys) this.addToRoiManager(p, resNo++, promptShape);
	}

	void addToRoiManager(final Polygon p, final int resultNumber, final String promptShape) {
		final ROI2DPolygon pRoi = new ROI2DPolygon(new icy.type.geom.Polygon2D(p));
		pRoi.setName(promptsCreatedCnt+"."+resultNumber+"-"+promptShape+"-"+promptsToNet.getNetName());
		if (isAddingToRoiManager) roiManager.addRoi(pRoi);
	}

	private boolean isCollectingPoints = false;
	private final List<Localizable> collectedPoints = new ArrayList<>(100);

	private void submitAndClearPoints() {
		if (promptsToNet == null) return;
		if (collectedPoints.size() == 0) return;

		log.info("Image window: Processing now points, this count: "+collectedPoints.size());
		isCollectingPoints = false;
		activeImage.deleteRoi();
		addToRoiManager(promptsToNet.fetch2dSegmentation(collectedPoints),
				(collectedPoints.size() > 1 ? "points" : "point"));
		collectedPoints.clear();
	}

	@Override
	public void keyReleased(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_SHIFT) {
			submitAndClearPoints();
		}
	}

	@Override
	public void windowClosed(WindowEvent e) {
		roiManager.close();
		notifyNetToClose();
	}

	@Override
	public void switchToUsingRectangles() {
		IJ.setTool(Toolbar.RECT_ROI);
	}
	@Override
	public void switchToUsingLines() {
		IJ.setTool(Toolbar.LINE);
	}
	@Override
	public void switchToUsingPoints() {
		IJ.setTool(Toolbar.POINT);
	}

	// ===== unused events =====
	@Override
	public void mouseEntered(MouseEvent e) {}
	@Override
	public void mouseClicked(MouseEvent e) {}
	@Override
	public void mousePressed(MouseEvent e) {}
	@Override
	public void mouseExited(MouseEvent e) {}
	@Override
	public void windowOpened(WindowEvent e) {}
	@Override
	public void windowClosing(WindowEvent e) {}
	@Override
	public void windowIconified(WindowEvent e) {}
	@Override
	public void windowDeiconified(WindowEvent e) {}
	@Override
	public void windowActivated(WindowEvent e) {}
	@Override
	public void windowDeactivated(WindowEvent e) {}
	@Override
	public void keyTyped(KeyEvent e) {
	}
	@Override
	public void keyPressed(KeyEvent e) {
	}
}