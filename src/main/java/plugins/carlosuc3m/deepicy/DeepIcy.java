package plugins.carlosuc3m.deepicy;

import java.awt.Dimension;

import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;

import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;

/**
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando
 */
public class DeepIcy extends PluginActionable
{

    @Override
    public void run()
    {
        prepareUI();
        openUI();
    }

    private IcyFrame pluginIcyFrame;
    private DeepIcyPanel deepIcyPanel;
    private DeepIcyPanelController deepIcyPanelController;

    private void prepareUI()
    {
        pluginIcyFrame = new IcyFrame("Deep Icy", true, false);
        deepIcyPanel = new DeepIcyPanel();
        deepIcyPanelController = new DeepIcyPanelController.Builder(deepIcyPanel).build();
        
        // Add event listeners on main panel
        deepIcyPanelController.addCancelEventListener((e) -> pluginIcyFrame.close());

        Dimension prefSize = deepIcyPanel.getPreferredSize();
        pluginIcyFrame.add(deepIcyPanel);
        pluginIcyFrame.setPreferredSize(prefSize);
        pluginIcyFrame.setMinimumSize(new Dimension(prefSize.width - 50, prefSize.height / 2));
    }

    private void openUI()
    {
        pluginIcyFrame.pack();
        pluginIcyFrame.center();
        pluginIcyFrame.setVisible(true);
        
        addIcyFrame(pluginIcyFrame);
    }

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcy.class.getName()));
    }
}
