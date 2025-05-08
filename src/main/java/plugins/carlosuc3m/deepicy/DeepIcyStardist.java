package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.apache.commons.compress.archivers.ArchiveException;
import org.bioimageanalysis.icy.Icy;
import org.bioimageanalysis.icy.deepicy.gui.consumers.StardistAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import io.bioimage.modelrunner.apposed.appose.MambaInstallException;
import io.bioimage.modelrunner.apposed.appose.Types;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.gui.custom.StardistGUI;
import io.bioimage.modelrunner.model.special.stardist.Stardist2D;
import io.bioimage.modelrunner.model.special.stardist.StardistAbstract;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.util.Cast;
import net.imglib2.view.Views;
import org.bioimageanalysis.icy.extension.plugin.PluginLauncher;
import org.bioimageanalysis.icy.extension.plugin.PluginLoader;
import org.bioimageanalysis.icy.extension.plugin.abstract_.PluginActionable;
import org.bioimageanalysis.icy.gui.frame.IcyFrame;
import org.bioimageanalysis.icy.gui.frame.IcyFrameEvent;
import org.bioimageanalysis.icy.gui.frame.IcyFrameListener;
import org.bioimageanalysis.icy.model.sequence.Sequence;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
import plugins.adufour.ezplug.EzVarFloat;
import plugins.adufour.ezplug.EzVarText;
import plugins.adufour.vars.lang.VarSequence;

/**
 * 
 * Class that launches the interface of DeepIcy and manages the Protocol Block
 * 
 * @author Carlos Garcia Lopez de Haro
 */
public class DeepIcyStardist extends PluginActionable implements Block
{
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
    private EzVarFloat maxPercentile;
	/**
	 * Protocol Block GUI component that allows the user selecting the wanted model
	 */
    private EzVarFloat minPercentile;
    /**
     * Protocol Block GUI component that allows the user select the input image to which the model is applied
     */
    private VarSequence selectImage;
    /**
     * Protocol Block GUI component that returns the output image
     */
    private VarSequence outputImage;
    
    private static final String ONE_CHANNEL = "2D_versatile_fluo (1 channel)";
    
    private static final String THREE_CHANNEL = "2D_versatile_he (3 channel)";
    
    private static final String CUSTOM_STR = "your custom model (write the path to it)";

    @Override
    public void run()
    {
    	if (this.isProtocolBlock)
			try {
				this.runStardist();
			} catch (IOException | RunModelException | LoadModelException | InterruptedException | RuntimeException | MambaInstallException | ArchiveException | URISyntaxException e) {
				e.printStackTrace();
			}
		else
    		display();
    }

    public void display()
    {
		File modelsDir = new File("models");
		if (!modelsDir.isDirectory() && !modelsDir.mkdir())
			throw new RuntimeException("Unable to create 'models' folder inside Icy directory. Please create it yourself.");
		StardistAdapter adapter = new StardistAdapter();
	    SwingUtilities.invokeLater(() -> {
	    	StardistGUI gui = new StardistGUI(adapter);
	    	IcyFrame frame = new IcyFrame("deepIcy StarDist");
	    	frame.addFrameListener(new IcyFrameListener() {

				@Override
				public void icyFrameClosed(IcyFrameEvent e) {
					gui.close();
				}

				@Override
				public void icyFrameOpened(IcyFrameEvent e) {}
				@Override
				public void icyFrameClosing(IcyFrameEvent e) {}
				@Override
				public void icyFrameIconified(IcyFrameEvent e) {}
				@Override
				public void icyFrameDeiconified(IcyFrameEvent e) {}
				@Override
				public void icyFrameActivated(IcyFrameEvent e) {}
				@Override
				public void icyFrameDeactivated(IcyFrameEvent e) {}
				@Override
				public void icyFrameInternalized(IcyFrameEvent e) {}
				@Override
				public void icyFrameExternalized(IcyFrameEvent e) {}
				
	    	});
	    	gui.setCancelCallback(() -> frame.dispose());
            frame.add(gui);
            frame.pack();
            frame.setVisible(true);
	        addIcyFrame(frame);
	    });
    }
    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcyStardist.class.getName()));
    }

	@Override
	public void declareInput(VarList inputMap) {
		selectImage = new VarSequence("Input image", null);
		selectModelFolder = new EzVarText("StarDist model", 
				new String[] {ONE_CHANNEL, THREE_CHANNEL, CUSTOM_STR}, 0, true);
		minPercentile = new EzVarFloat("Min Percentile (normalization)", 1, 0, 100, 0.1f);
		maxPercentile = new EzVarFloat("Max Percentile (normalization)", 99.8f, 0, 100, 0.1f);
		isProtocolBlock = true;
		inputMap.add("inputImage", selectImage);
		inputMap.add("stardistModel", selectModelFolder.getVariable());
		inputMap.add("minPercentile", minPercentile.getVariable());
		inputMap.add("maxPercentile", maxPercentile.getVariable());
	}

	@Override
	public void declareOutput(VarList outputMap) {
		outputImage = new VarSequence("Output image", null);
		outputMap.add("outputImageSelector", outputImage);
	}
    
    private < T extends RealType< T > & NativeType< T > > void runStardist() throws IOException, RunModelException, LoadModelException, InterruptedException, RuntimeException, MambaInstallException, ArchiveException, URISyntaxException {
    	installStardist(weightsInstalled(), StardistAbstract.isInstalled());
    	if (selectImage.getValue() == null) {
    		throw new IOException("No image open");
    	}
    	RandomAccessibleInterval<T> rai = SequenceRaiManager.convert(selectImage.getValue(), "xycz");
    	String selectedModel = this.selectModelFolder.getValue();
    	StardistAbstract model = null;
    	if (selectedModel.equals(ONE_CHANNEL) || selectedModel.equals(THREE_CHANNEL)) {
			model = Stardist2D.fromPretained(selectedModel, new File("models").getAbsolutePath(), false);
    	} else {
        	model = StardistAbstract.init(selectedModel);
    	}
    	model.scaleRangeMaxPercentile = this.maxPercentile.getValue();
    	model.scaleRangeMinPercentile = this.minPercentile.getValue();
    	try {
        	runStardistOnFramesStack(rai, model);
    		model.close();
    	} catch (Exception ex) {
    		model.close();
    		throw new RunModelException(Types.stackTrace(ex));
    	}
    }
    
    private void installStardist(boolean weightsInstalled, boolean envInstalled) throws IOException, InterruptedException, RuntimeException, MambaInstallException, ArchiveException, URISyntaxException {
    	if (!envInstalled)
    		StardistAbstract.installRequirements((str) -> System.out.println(str));
    	if (!weightsInstalled) {
    		Consumer<Double> cons = (dd) -> {
    			dd = Math.round(dd * 1000) / 10.0;
    			System.out.println("Downloading " + selectModelFolder.getValue() + ": " + dd + "%");
    		};
    		Stardist2D.donwloadPretrained(this.selectModelFolder.getValue(), new File("models").getAbsolutePath(), cons);
    	}
    		
    }
    
    private <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>>
    void runStardistOnFramesStack(RandomAccessibleInterval<R> rai, StardistAbstract model) throws RunModelException {
    	long[] dims = rai.dimensionsAsLongArray();
		RandomAccessibleInterval<T> outMaskRai = Cast.unchecked(ArrayImgs.floats(new long[] {dims[0], dims[1], dims[3]}));
		for (int i = 0; i < rai.dimensionsAsLongArray()[3]; i ++) {
	    	List<Tensor<R>> inList = new ArrayList<Tensor<R>>();
	    	Tensor<R> inIm = Tensor.build("input", "xyc", Views.hyperSlice(rai, 3, i));
	    	inList.add(inIm);
	    	
	    	List<Tensor<T>> outputList = new ArrayList<Tensor<T>>();
	    	Tensor<T> outMask = Tensor.build("mask", "xy", Views.hyperSlice(outMaskRai, 2, i));
	    	outputList.add(outMask);
	    	
	    	model.run(inList, outputList);
		}
		Sequence im = SequenceRaiManager.convert(outMaskRai, "xyz");
		this.outputImage.setValue(im);
    }
    
    private boolean weightsInstalled() {
    	String model = this.selectModelFolder.getValue();
    	if (model.equals(CUSTOM_STR)) {
    		return true;
    	}
    	try {
			Stardist2D pretrained = Stardist2D.fromPretained(model, new File("models").getAbsolutePath(), false);
			if (pretrained == null)
				return false;
		} catch (Exception e) {
			return false;
		}
    	return true;
    }
}
