package org.bioimageanalysis.icy.deepicy.gui;

import java.awt.Dimension;
import java.awt.Image;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public class DefaultImageLoaderWorker extends SwingWorker<ImageIcon, Void> {
	
	private volatile URLConnection connection;
	
	private final URL url;
	
	private final int width;
	
	private final int height;
	
	private boolean cancelled = false;
	
	private final ImageLoadCallback callback;
	
	
	private DefaultImageLoaderWorker(int width, int height, ImageLoadCallback callback) {
		this.url = DefaultIcon.class.getClassLoader().getResource(DefaultIcon.DIJ_ICON_PATH);
		this.height = height;
		this.width = width;
		this.callback = callback;
	}
	
	public static DefaultImageLoaderWorker create(int width, int height, ImageLoadCallback callback) {
		return new DefaultImageLoaderWorker(width, height, callback);
	}
	
    @Override
    protected ImageIcon doInBackground() throws Exception {
        connection = url.openConnection();
        
        if (connection instanceof HttpURLConnection) {
            HttpURLConnection httpConnection = (HttpURLConnection) connection;
            httpConnection.setConnectTimeout(5000);
            httpConnection.setReadTimeout(5000);
        }
        
        try {
            return getDefaultIcon(connection, width, height);
        } finally {
            if (connection instanceof HttpURLConnection) {
                ((HttpURLConnection) connection).disconnect();
            }
        }
    }

    @Override
    protected void done() {
        try {
            if (cancelled)
            	return;
            ImageIcon icon = get();
            if (icon == null) {
            	return;
            }
            SwingUtilities.invokeLater(() -> callback.onImageLoaded(icon));
        } catch (Exception e) {
        	e.printStackTrace();
        }
    }

    @FunctionalInterface
    public interface ImageLoadCallback {
        void onImageLoaded(ImageIcon icon);
        
        default void onImageLoadFailed(Exception e) {
            System.err.println("Failed to load image: " + e.getMessage());
        }
    }

    public void cancelDone() {
    	this.cancelled = true;
        cancel(true);
    }
    
    public boolean isDoneCancelled() {
    	return this.cancelled;
    }
    
    private ImageIcon getDefaultIcon(URLConnection connection, int logoWidth, int logoHeight) throws InterruptedException, ExecutionException {
        if (connection == null) {
            return DefaultIcon.createTransparentIcon(logoWidth, logoHeight);
        }
        Dimension size = new Dimension(logoWidth, logoHeight);
        
        // Check if already cached
        ImageIcon cached = DefaultIcon.ICONS_CACHE.get(size);
        if (cached != null) {
            return cached;
        }
        SwingUtilities.invokeLater(() -> callback.onImageLoaded(DefaultIcon.createTransparentIcon(width, height)));
        CompletableFuture<ImageIcon> pending = DefaultIcon.PENDING_ICONS.get(size);
        if (pending == null) {
            // Start new scaling operation
            pending = CompletableFuture.supplyAsync(() -> {
                Image scaledImage = DefaultIcon.MASTER_IMAGE.getScaledInstance(width, height, Image.SCALE_SMOOTH);
                ImageIcon icon = new ImageIcon(scaledImage);
                DefaultIcon.ICONS_CACHE.put(size, icon);
                DefaultIcon.PENDING_ICONS.remove(size);
                return icon;
            }, DefaultIcon.scaleExecutor);
            DefaultIcon.PENDING_ICONS.put(size, pending);
        }
        return pending.get();
    }
}