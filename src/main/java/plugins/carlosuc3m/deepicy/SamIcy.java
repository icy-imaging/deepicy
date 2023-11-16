package plugins.carlosuc3m.deepicy;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.SequenceToImgLib2;

import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.sequence.Sequence;
import io.bioimage.samj.SamJ;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.util.Cast;
import plugins.adufour.ezplug.EzButton;
import plugins.adufour.ezplug.EzPlug;
import plugins.adufour.ezplug.EzVarSequence;

/**
 * Plugin that applies SAM to a ROI
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class SamIcy extends EzPlug
{
	private SamJ sam;
	
	private ActionListener action = new ActionListener() {
		@Override
		public void actionPerformed(ActionEvent e) {
			if (selectSeq.getValue() == null)
				return;
			selectSeq.setEnabled(false);
			encodeBtn.setEnabled(false);
			new Thread(new Runnable() {
			     @Override
			     public void run() {
			    	 try {
			    		 sam = SamJ.initializeSam(EZPLUG_MAINTAINERS, Cast.unchecked(SequenceToImgLib2.build(image, "xyc")));
			    	 } catch (IOException | RuntimeException | InterruptedException e) {
						e.printStackTrace();
			    	 }
			    	 SwingUtilities.invokeLater(() -> {
			  			selectSeq.setEnabled(false);
						encodeBtn.setEnabled(false);
			         });
			     }
			}).start();
		}
	};
	Sequence image;
	EzVarSequence selectSeq = new EzVarSequence("Select image");
	EzButton encodeBtn = new EzButton("Encode the image", action);
	
	@Override
	public void clean() {
		// TODO Auto-generated method stub
		
	}

	@Override
	protected void execute() {
		// TODO Auto-generated method stub
		
	}

	@Override
	protected void initialize() {
		this.addEzComponent(selectSeq);
		this.addEzComponent(encodeBtn);
		
	}

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(SamIcy.class.getName()));
    }
}
