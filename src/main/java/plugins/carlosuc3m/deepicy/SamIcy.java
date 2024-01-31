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
import sc.fiji.samj.communication.model.SAMModels;
import sc.fiji.samj.gui.SAMJDialog;

import java.io.File;

/**
 * Plugin that applies SAM to a ROI
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class SamIcy extends PluginActionable
{

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(SamIcy.class.getName()));
    }
	
	@Override
	public void run() {
		final SAMModels availableModels = new SAMModels();

		//create the GUI adapter between the user inputs/prompts and SAMJ outputs
		final PromptsResultsDisplay display = new IJ1PromptsProvider(imagePlus, log.subLogger("PromptsResults window"));

		new SAMJDialog(display, availableModels, log);
	}
    
}
