package plugins.carlosuc3m.deepicy;

import fr.icy.Icy;
import fr.icy.extension.ExtensionLoader;
import fr.icy.extension.plugin.PluginLauncher;
import fr.icy.gui.frame.IcyFrame;
import fr.icy.gui.frame.IcyFrameEvent;
import fr.icy.gui.frame.IcyFrameListener;
import io.bioimage.modelrunner.gui.custom.CellposePluginUI;
import io.bioimage.modelrunner.tensor.Tensor;
import io.bioimage.modelrunner.gui.custom.cellpose.CellposeChannels;
import io.bioimage.modelrunner.gui.custom.cellpose.CellposeInferenceService;
import io.bioimage.modelrunner.gui.custom.cellpose.CellposeInstaller;
import io.bioimage.modelrunner.model.special.cellpose.CellposeModels;
import net.imglib2.type.numeric.real.FloatType;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import org.bioimageanalysis.icy.deepicy.gui.consumers.CellposeAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarFloat;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.VarSequence;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 *
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 *
 * @author Carlos Garcia Lopez de Haro
 */
public class DeepIcyCellpose extends DeepIcyPlugin implements Block {
    /**
     * Differentiates whether the plugin is being executed in GUI mode or in Protocol Block mode
     */
    private boolean isProtocolBlock = false;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText selectModelFolder;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText cytoColor;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarText nucleiColor;
    /**
     * Protocol Block GUI component that allows the user selecting the wanted model
     */
    private EzVarFloat diameter;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private VarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;

    @Override
    public void run() {
        if (this.isProtocolBlock)
            try {
                this.runCellpose();
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        else
            display();
    }

    private void display() {
        File modelsDir = new File("models");
        if (!modelsDir.isDirectory() && !modelsDir.mkdir())
            throw new RuntimeException("Unable to create 'models' folder inside Icy directory. Please create it yourself.");
        CellposeAdapter adapter = new CellposeAdapter();
        SwingUtilities.invokeLater(() -> {
            CellposePluginUI gui = new CellposePluginUI(adapter, new IcyGui());
            IcyFrame frame = new IcyFrame("deepIcy Cellpose");
            frame.addFrameListener(new IcyFrameListener() {

                @Override
                public void icyFrameClosed(IcyFrameEvent e) {
                    adapter.close();
                    gui.close();
                }

                @Override
                public void icyFrameOpened(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameClosing(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameIconified(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameDeiconified(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameActivated(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameDeactivated(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameInternalized(IcyFrameEvent e) {
                }

                @Override
                public void icyFrameExternalized(IcyFrameEvent e) {
                }

            });
            frame.add(gui);
            frame.pack();
            frame.setVisible(true);
            frame.setResizable(true);
            frame.setSize(550, 700);
            addIcyFrame(frame);
        });
    }

    public static void main(String[] args) throws IOException {
        Icy.main(args);
        PluginLauncher.start(ExtensionLoader.getPlugin(DeepIcyCellpose.class.getName()));
    }

    @Override
    public void declareInput(VarList inputMap) {
        selectImage = new VarSequence("Input image", null);
        selectModelFolder = new EzVarText("Cellpose model",
                CellposeModels.entries("models").values().toArray(new String[0]), 0, true);
        this.cytoColor = new EzVarText("Cytoplasm Color", new String[]{"model default", "gray", "red", "green", "blue"}, 0, true);
        this.nucleiColor = new EzVarText("Nuclei Color", new String[]{"model default", "gray", "red", "green", "blue"}, 0, true);
        this.diameter = new EzVarFloat("Diameter (-1 for auto)", -1, -1, Integer.MAX_VALUE);
        isProtocolBlock = true;
        inputMap.add("inputImage", selectImage);
        inputMap.add("cellposeModel", selectModelFolder.getVariable());
        inputMap.add("cytoColor", cytoColor.getVariable());
        inputMap.add("nucleiColor", nucleiColor.getVariable());
        inputMap.add("diameter", diameter.getVariable());
    }

    @Override
    public void declareOutput(VarList outputMap) {
        outputImage = new VarSequence("Output image", null);
        outputMap.add("outputImageSelector", outputImage);
    }

    private <T extends RealType<T> & NativeType<T>> void runCellpose() throws Exception {
        if (selectImage.getValue() == null) throw new IOException("No input image selected.");
        String selected = selectModelFolder.getValue();
        File path = new File(selected);
        int[] channels = path.exists() ? CellposeModels.channels(path) : new int[] {0, 0};
        if (!"model default".equals(cytoColor.getValue())) channels[0] = CellposeChannels.parse(cytoColor.getValue());
        if (!"model default".equals(nucleiColor.getValue())) channels[1] = CellposeChannels.parse(nucleiColor.getValue());
        Float size = diameter.getValue() > 0 ? diameter.getValue() : null;
        CellposeInferenceService.Run settings = new CellposeInferenceService.Run(selected, channels, size, "cpu", false);
        CellposeInferenceService service = new CellposeInferenceService(new CellposeInstaller("models"));
        try {
            RandomAccessibleInterval<T> image = SequenceRaiManager.convert(selectImage.getValue(), "xyczt");
            List<Tensor<FloatType>> outputs = service.run(settings, image, System.out::println);
            outputImage.setValue(SequenceRaiManager.convert(outputs.get(0).getData(), "xyzt"));
        } finally {
            service.close();
        }
    }
}
