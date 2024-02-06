package plugins.carlosuc3m.deepicy;

import java.awt.Dimension;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;

import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;
import org.bioimageanalysis.icy.deepicy.ui.sam.IcyPromptsProvider;
import org.bioimageanalysis.icy.deepicy.ui.sam.IcySamMethods;

import ai.nets.samj.communication.model.SAMModels;
import ai.nets.samj.gui.SAMJDialog;
import ai.nets.samj.ui.PromptsResultsDisplay;
import icy.sequence.Sequence;

import icy.gui.frame.IcyFrame;
import icy.gui.main.MainFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.system.thread.ThreadUtil;
import plugins.kernel.roi.roi2d.plugin.ROI2DRectanglePlugin;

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
		//PluginLauncher.start(PluginLoader.getPlugin(ROI2DRectanglePlugin.class.getName()));
        PluginLauncher.start(PluginLoader.getPlugin(SamIcy.class.getName()));
    }
	
    
    
	@Override
	public void run() {
		final SAMModels availableModels = new SAMModels();

		//create the GUI adapter between the user inputs/prompts and SAMJ outputs
		IcySamMethods mm = new IcySamMethods();
		IcyFrame frame = new IcyFrame("SamJ Annotator", true, true);
		SAMJDialog samjDialog = new SAMJDialog(availableModels, mm, null, null);
		samjDialog.setPromptsProvider((obj) -> {return new IcyPromptsProvider((Sequence) obj);});
		frame.add(samjDialog);
		frame.setVisible(true);
		frame.pack();
		frame.center();
		frame.setVisible(true);
        
        addIcyFrame(frame);
		
		/*
		ThreadUtil.invoke(new Runnable()
        {
            @Override
            public void run()
            {
                final JDesktopPane desktop = Icy.getMainInterface().getDesktopPane();

                if (desktop != null)
                    desktop.add(samjDialog, JLayeredPane.DEFAULT_LAYER);
            }
        }, false);
        */
		//frame.add(samjDialog);
	}
    
}
