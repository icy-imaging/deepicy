package org.bioimageanalysis.icy.deepicy.tools;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.ReadableByteChannel;

/**
 * Class to download a file from the Internet. Copies a readable byte channel from
 * the Internet into a local stream
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class FileDownloader {
	private ReadableByteChannel rbc;
	private FileOutputStream fos;
	
	/**
	 * Sets the {@link ReadableByteChannel} corresponding to the remote file
	 * and the {@link FileOutputStream} corresponding to the local stream
	 * @param rbc
	 * @param fos
	 */
	public FileDownloader(ReadableByteChannel rbc, FileOutputStream fos) {
		this.rbc = rbc;
		this.fos = fos;
	}
	
	/**
	 * Copy bytes from the internet into local stream
	 * @throws IOException
	 */
	public void call() throws IOException, InterruptedException  {
		fos.getChannel().transferFrom(rbc, 0, Long.MAX_VALUE);
	}

}
