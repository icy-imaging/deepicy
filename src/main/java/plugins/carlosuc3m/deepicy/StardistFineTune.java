package plugins.carlosuc3m.deepicy;

import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.sequence.Sequence;
import plugins.adufour.ezplug.EzPlug;
import plugins.adufour.ezplug.EzVarBoolean;
import plugins.adufour.ezplug.EzVarEnum;
import plugins.adufour.ezplug.EzVarSequence;
import plugins.adufour.ezplug.EzVarText;

/**
 * Plugin that allows sparse finetuning for Stardist
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class StardistFineTune //extends EzPlug
{
	/*
	Sequence trainImage;
	Sequence targetImage;
	enum Choice
	{
	SelectModel, Stardist_2D_1Channel, Stardist_2D_3Channel
	}
	EzVarEnum<Choice> choice = new EzVarEnum<Choice>(
	"Model to finetune",
	Choice.values(),
	Choice.SelectModel);
	EzVarText modelDir = new EzVarText("Model dir");
	EzVarBoolean isSparse = new EzVarBoolean("Sparse segmentation", true);
	EzVarSequence selectSeq = new EzVarSequence("Select image");
	
	@Override
	public void clean() {
		// TODO Auto-generated method stub
		
	}

	@Override
	protected void execute() {
		// TODO Auto-generated method stub
		
	}

	@Override
	protected void initialize() {
		this.addEzComponent(choice);
		this.addEzComponent(isSparse);
		this.addEzComponent(selectSeq);
		this.addEzComponent(modelDir);
		
	}

    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(StardistFineTune.class.getName()));
    }
    */
}
