package plugins.carlosuc3m.deepicy;

import java.awt.Dimension;

import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;

import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarBoolean;
import plugins.adufour.ezplug.EzVarDoubleArrayNative;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.Var;
import plugins.adufour.vars.util.VarListener;

/**
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando
 */
public class DeepIcy extends PluginActionable implements Block
{

	private String[] modelList;
    private EzVarText selectModel;
    private EzVarText selectEngine;
    
    VarListener<String> listener;
	EzVarBoolean automaticSizeSelection;
	EzVarDoubleArrayNative inputSizeSelection;
	
	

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
        pluginIcyFrame = new IcyFrame("DeepIcy", true, false);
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

	@Override
	public void declareInput(VarList inputMap) {
		listener = new VarListener<String>()
		{

			@Override
			public void valueChanged(Var<String> source, String oldValue, String newValue) {
				selectEngine.getVariable().setValue("sua");
			}

			@Override
			public void referenceChanged(Var<String> source, Var<? extends String> oldReference,
					Var<? extends String> newReference) {
			}
		};
		modelList = getListOfLocalModels();
		selectModel = new EzVarText("Model", modelList, 0, false);
		selectModel.getVariable().addListener(listener);
		selectEngine = new EzVarText("Engine", new String[] {"pytorch", "tensorflow"}, 0, false);
		//selectEngine.getVariable().setReference(selectModel.getVariable());
		inputMap.add("modelSelector", selectModel.getVariable());
		inputMap.add("engineSelector", selectEngine.getVariable());
	}

	@Override
	public void declareOutput(VarList outputMap) {
		//outputMap.add("", null);
	}
	
	private String[] getListOfLocalModels() {
		// TODO
		return new String[]{"model1", "model2", "model3"};
	}
}
