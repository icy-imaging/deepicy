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
import icy.sequence.Sequence;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarBoolean;
import plugins.adufour.ezplug.EzVarSequence;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.Var;
import plugins.adufour.vars.util.VarListener;

/**
 * TODO ADAPT PROTOCOL BLOCK FOR SEVERAL INPUTS
 * 
 * 
 * @author Carlos Garcia Lopez de Haro and Daniel Felipe Gonzalez Obando
 */
public class DeepIcy extends PluginActionable implements Block
{

	private String[] modelList;
    private EzVarText selectModelFolder;
    private EzVarText selectModelName;
    private EzVarText selectEngine;
    private EzVarSequence selectImage;
    
    VarListener<String> modelListener = new VarListener<String>()
		{

			@Override
			public void valueChanged(Var<String> source, String oldValue, String newValue) {
				if (!oldValue.equals(newValue) && !newValue.equals(SELECT_MODEL_STR)) {
					ModelDescriptor model = availableLocalModels.stream()
							.filter(i -> i.getKey().getFileName().toString().equals(newValue))
							.collect(Collectors.toList()).get(0).getValue();
					updateBlockForModel(model);
				} else if (!oldValue.equals(newValue) && newValue.equals(SELECT_MODEL_STR)) {
					setDefaultBlock();
				}
			}
	
			@Override
			public void referenceChanged(Var<String> source, Var<? extends String> oldReference,
					Var<? extends String> newReference) {
			}
		};
	    
	    VarListener<Sequence> imageListener = new VarListener<Sequence>()
			{

				@Override
				public void valueChanged(Var<Sequence> source, Sequence oldValue, Sequence newValue) {
					if (newValue != null && !oldValue.equals(newValue)) {
						updateBlockForImage();
					} else if (newValue == null && oldValue != null) {
						setDefaultBlock();
					}
				}
		
				@Override
				public void referenceChanged(Var<Sequence> source, Var<? extends Sequence> oldReference,
						Var<? extends Sequence> newReference) {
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
		selectImage.getVariable().addListener(imageListener);
		selectModelFolder.getVariable().addListener(modelListener);
		inputMap.add("inputImageSelector", selectImage.getVariable());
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
		selectImage = new EzVarSequence("Input image");
	}

	@Override
	public void declareOutput(VarList outputMap) {
		//outputMap.add("", null);
	}
	
	/**
	 * Update the Protocol Block interface with info from the newly selected model
	 * @param model
	 * 	newly selected model
	 */
	private void updateBlockForModel(ModelDescriptor model) {
		selectModelName.getVariable().setValue(model.getName());
		selectEngine.getVariable().setValue(SELECT_ENGINE_STR);
		// TODO adapt for several inputs
		dimensionsInfo.getVariable().setValue(model.getInputTensors().get(0).getDisplayableAxesOrder());
		if (selectImage.getValue() != null)
			inputSizeSelection.setValue(model.getInputTensors().get(0)
					.getDisplayableOptimalPatch(selectImage.getValue()));
	}
	
	/**
	 * Update the Protocol Block interface to default when there is no model selected
	 */
	private void setDefaultBlock() {
		selectModelName.getVariable().setValue("");
		selectEngine.getVariable().setValue(SELECT_ENGINE_STR);
		dimensionsInfo.getVariable().setValue("");
		inputSizeSelection.setValue("");
	}
	
	/**
	 * Update the Protocol Block interface when a new image is selected
	 */
	private void updateBlockForImage() {

		ModelDescriptor model = availableLocalModels.stream()
				.filter(i -> i.getKey().getFileName().toString().equals(selectModelFolder.getValue()))
				.collect(Collectors.toList()).get(0).getValue();
		inputSizeSelection
		.setValue(model.getInputTensors().get(0).getDisplayableOptimalPatch(selectImage.getValue()));
	}
	
	/**
	 * Check if the introduced inputs to the block are correct
	 * @return true if they are or false otherwise
	 */
	private boolean checkBlockInputs() {
		
	}
	
	/**
	 * Check if the option selected for the engine is compatible with the model engines
	 * @return true if compatible, false otherwise
	 */
	private boolean checkEngineBlockInput() {
		
	}
	
	/**
	 * Check if the dimensions selected are compatible with the model specs
	 * @return true if compatible, false otherwise
	 */
	private boolean checkDimsBlockInput() {
		
	}
}
