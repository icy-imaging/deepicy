package plugins.carlosuc3m.deepicy;

import java.awt.Dimension;
import java.nio.file.Path;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanel;
import org.bioimageanalysis.icy.deepicy.ui.DeepIcyPanelController;
import org.bioimageanalysis.icy.deepicy.ui.model_selection.ModelSelectionPanelController;

import icy.gui.frame.IcyFrame;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.system.thread.ThreadUtil;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarBoolean;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.gui.model.ValueSelectionModel;
import plugins.adufour.vars.lang.Var;
import plugins.adufour.vars.util.VarListener;

/**
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando
 */
public class DeepIcy extends PluginActionable implements Block
{

	private String[] modelList;
    private EzVarText selectModelFolder;
    private EzVarText selectModelName;
    private EzVarText selectEngine;
    
    VarListener<String> listener = new VarListener<String>()
		{

			@Override
			public void valueChanged(Var<String> source, String oldValue, String newValue) {
				if (!oldValue.equals(newValue) && !newValue.equals(SELECT_MODEL_STR)) {
					Entry<Path, ModelDescriptor> model = availableLocalModels.stream()
							.filter(i -> i.getKey().getFileName().toString().equals(newValue))
							.collect(Collectors.toList()).get(0);
					selectModelName.getVariable().setValue(model.getValue().getName());
					selectEngine.getVariable().setValue(SELECT_ENGINE_STR);
				} else if (!oldValue.equals(newValue) && newValue.equals(SELECT_MODEL_STR)) {
					selectModelName.getVariable().setValue("");
					selectEngine.getVariable().setValue(SELECT_ENGINE_STR);
				}
			}
	
			@Override
			public void referenceChanged(Var<String> source, Var<? extends String> oldReference,
					Var<? extends String> newReference) {
			}
		};
	
	EzVarBoolean automaticSizeSelection;
	EzVarText inputSizeSelection;
	EzVarText dimensionsInfo;

	final private static String LOADING_MODELS_STR = "Loading models...";
	final private static String SELECT_MODEL_STR = "Please select a model";
	final private static String SELECT_ENGINE_STR = "Please select an engine";
	
	private List<Entry<Path, ModelDescriptor>> availableLocalModels;
	
	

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
		initializeBlockVars();
		selectModelFolder.getVariable().addListener(listener);
		inputMap.add("modelFolderSelector", selectModelFolder.getVariable());
		inputMap.add("modelNameSelector", selectModelName.getVariable());
		inputMap.add("engineSelector", selectEngine.getVariable());
		inputMap.add("defaultDimensions", dimensionsInfo.getVariable());
		inputMap.add("inputSizeSelector", inputSizeSelection.getVariable());
		dimensionsInfo.getVariable().setEnabled(false);
		selectModelName.getVariable().setEnabled(false);
	}
	
	
	private void initializeBlockVars() {
		selectModelFolder = new EzVarText("Model folder", new String[] {LOADING_MODELS_STR}, 0, false);
		selectEngine = new EzVarText("Engine", new String[] {"Please select an engine", 
				"tensorflow_saved_model_bundle", "torchscript", "onnx"}, 0, false);
		
		Runnable findModelsRunnable = new Runnable() {
			@Override
			public void run() {
				Path modelsPath = ModelSelectionPanelController.getLocalModelsPath();
				availableLocalModels = ModelSelectionPanelController.retrieveLocalModelsAndInfo(modelsPath);
			}
		};
		Thread t1 = new Thread(findModelsRunnable);
		t1.start();
		try {
			t1.join();
		} catch (InterruptedException e) {
		}
		String[] auxModelList = new String[availableLocalModels.size()];
		modelList = new String[availableLocalModels.size() + 1];
		availableLocalModels.stream().map(i -> i.getKey().getFileName().toString())
				.collect(Collectors.toList()).toArray(auxModelList);
		modelList[0] = SELECT_MODEL_STR;
		IntStream.range(1, modelList.length).forEach(i -> modelList[i] = auxModelList[i - 1]);
		selectModelFolder.setDefaultValues(modelList, 0, false);

		inputSizeSelection = new EzVarText("Tile size", "", 1);
		dimensionsInfo = new EzVarText("Input axes", "", 1);
		selectModelName = new EzVarText("Model name", "", 1);
	}

	@Override
	public void declareOutput(VarList outputMap) {
		//outputMap.add("", null);
	}
}
