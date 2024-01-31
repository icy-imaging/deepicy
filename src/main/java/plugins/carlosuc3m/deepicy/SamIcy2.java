package plugins.carlosuc3m.deepicy;

import org.bioimageanalysis.icy.deepicy.ui.SamIcyPanel;

import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.system.PlatformDetection;
import plugins.adufour.ezplug.EzButton;
import plugins.adufour.ezplug.EzVarSequence;

import java.io.File;

/**
 * Plugin that applies SAM to a ROI
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class SamIcy2 extends PluginActionable
{

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(SamIcy2.class.getName()));
    }

	Sequence image;
	EzVarSequence selectSeq;
	EzButton encodeBtn;

	private IcyFrame samIcyFrame;
	private SamIcyPanel samIcyPanel;
	
	@Override
	public void run() {

        samIcyFrame = new IcyFrame("SamIcy", true, true);
        samIcyPanel = new SamIcyPanel(new File("appose_" + PlatformDetection.getArch()).getAbsolutePath());
        samIcyFrame.add(samIcyPanel);
        samIcyFrame.pack();
        samIcyFrame.center();
        samIcyFrame.setVisible(true);
        
        this.addIcyFrame(samIcyFrame);
	}
    
}
