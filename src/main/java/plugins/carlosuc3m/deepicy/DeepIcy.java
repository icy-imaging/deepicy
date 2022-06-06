package plugins.carlosuc3m.deepicy;

import java.awt.Dimension;

import org.apache.poi.ss.usermodel.Workbook;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.Nd4jToWorkBook;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.deepimagej.Nd4jToResultsTable;
import org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor.deepimagej.ResultsTableToNd4j;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;
import org.bioimageanalysis.icy.deeplearning.tensor.Tensor;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import ij.measure.ResultsTable;
import plugins.adufour.workbooks.Workbooks;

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
        INDArray test = Nd4j.arange(12);
        test = test.reshape(new int[] {1,3,4});
        Tensor t = Tensor.build("example", "bcr", test);
        t.setIsImage(false);
        ResultsTable table = Nd4jToResultsTable.tensorToTable(t);
        table.show("");
        INDArray arr = ResultsTableToNd4j.build(table, "bcr");
        Workbook wb = Nd4jToWorkBook.build(arr, "bcr");
        Workbooks.show(wb, "");
        System.out.println("");
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcy.class.getName()));
    }
}
