package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.gui.consumers.StardistAdapter;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.extension.plugin.PluginLauncher;
import fr.icy.extension.plugin.abstract_.PluginActionable;
import fr.icy.gui.frame.IcyFrame;
import fr.icy.gui.frame.IcyFrameEvent;
import fr.icy.gui.frame.IcyFrameListener;
import io.bioimage.modelrunner.gui.custom.CrossGoosePluginUI;

/** Launches the Cross-GOOSE inference and training interface in Icy. */
public class DeepIcyCrossGoose extends PluginActionable {

    @Override
    public void run() {
        File models = new File("models");
        if (!models.isDirectory() && !models.mkdir()) {
            throw new RuntimeException(
                    "Unable to create 'models' folder inside Icy directory. Please create it yourself.");
        }
        StardistAdapter adapter = new StardistAdapter();
        SwingUtilities.invokeLater(() -> {
            CrossGoosePluginUI gui = new CrossGoosePluginUI(adapter, new IcyGui());
            IcyFrame frame = new IcyFrame("deepIcy Cross-GOOSE");
            frame.addFrameListener(closeListener(gui, adapter));
            frame.add(gui);
            frame.pack();
            frame.setVisible(true);
            frame.setResizable(true);
            frame.setSize(550, 700);
            addIcyFrame(frame);
        });
    }

    private static IcyFrameListener closeListener(CrossGoosePluginUI gui, StardistAdapter adapter) {
        return new IcyFrameListener() {
            @Override public void icyFrameClosed(IcyFrameEvent event) { adapter.close(); gui.close(); }
            @Override public void icyFrameOpened(IcyFrameEvent event) { }
            @Override public void icyFrameClosing(IcyFrameEvent event) { }
            @Override public void icyFrameIconified(IcyFrameEvent event) { }
            @Override public void icyFrameDeiconified(IcyFrameEvent event) { }
            @Override public void icyFrameActivated(IcyFrameEvent event) { }
            @Override public void icyFrameDeactivated(IcyFrameEvent event) { }
            @Override public void icyFrameInternalized(IcyFrameEvent event) { }
            @Override public void icyFrameExternalized(IcyFrameEvent event) { }
        };
    }

    public static void main(String[] args) throws IOException {
        Icy.main(args);
        PluginLauncher.start(ExtensionLoader.getPlugin(DeepIcyCrossGoose.class.getName()));
    }
}
