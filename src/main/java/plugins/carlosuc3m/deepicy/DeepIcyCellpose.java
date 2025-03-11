package plugins.carlosuc3m.deepicy;

import java.io.File;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.gui.consumers.CellposeAdapter;

import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import io.bioimage.modelrunner.gui.custom.CellposeGUI;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;

/**
 * 
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class DeepIcyCellpose extends PluginActionable implements Block
{	

    @Override
    public void run()
    {
		File modelsDir = new File("models");
		if (!modelsDir.isDirectory() && !modelsDir.mkdir())
			throw new RuntimeException("Unable to create 'models' folder inside Icy directory. Please create it yourself.");
		CellposeAdapter adapter = new CellposeAdapter();
	    SwingUtilities.invokeLater(() -> {
	    	CellposeGUI gui = new CellposeGUI(adapter);
	    	IcyFrame frame = new IcyFrame("deepIcy Cellpose");
            frame.add(gui);
            frame.pack();
            frame.setVisible(true);
	        addIcyFrame(frame);
	    });
    }
    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcyCellpose.class.getName()));
    }

	@Override
	public void declareInput(VarList inputMap) {
	}

	@Override
	public void declareOutput(VarList outputMap) {
	}
}
