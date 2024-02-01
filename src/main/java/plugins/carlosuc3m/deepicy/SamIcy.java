package plugins.carlosuc3m.deepicy;

import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import plugins.kernel.roi.roi2d.plugin.ROI2DRectanglePlugin;
import sc.fiji.samj.communication.model.SAMModels;
import sc.fiji.samj.gui.SAMJDialog;

import org.bioimageanalysis.icy.deepicy.ui.IcyPromptsProvider;
import sc.fiji.samj.ui.PromptsResultsDisplay;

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
		PluginLauncher.start(PluginLoader.getPlugin(ROI2DRectanglePlugin.class.getName()));
        //PluginLauncher.start(PluginLoader.getPlugin(SamIcy.class.getName()));
    }
	
	@Override
	public void run() {
		final SAMModels availableModels = new SAMModels();

		//create the GUI adapter between the user inputs/prompts and SAMJ outputs
		final PromptsResultsDisplay display = new IcyPromptsProvider(null);

		new SAMJDialog(display, availableModels);
	}
    
}
