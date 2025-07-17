package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.apache.commons.compress.archivers.ArchiveException;
import org.bioimageanalysis.icy.deepicy.gui.consumers.StardistAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import icy.gui.frame.IcyFrame;
import icy.gui.frame.IcyFrameEvent;
import icy.gui.frame.IcyFrameListener;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.apposed.appose.MambaInstallException;
import io.bioimage.modelrunner.apposed.appose.Types;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.gui.custom.StarDistPluginUI;
import io.bioimage.modelrunner.model.special.stardist.Stardist2D;
import io.bioimage.modelrunner.model.special.stardist.StardistAbstract;
import io.bioimage.modelrunner.tensor.Tensor;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.util.Cast;
import net.imglib2.view.Views;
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
	    	StarDistPluginUI gui = new StarDistPluginUI(adapter);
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
            frame.setSize(500, 300);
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
		String[] modelFolderArr = new String[] {ONE_CHANNEL, THREE_CHANNEL, CUSTOM_STR};
		selectModelFolder = new EzVarText("StarDist model", modelFolderArr, 0, true);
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
    	RandomAccessibleInterval<T> rai = SequenceRaiManager.convert(selectImage.getValue(), "xyczb");
    	String selectedModel = this.selectModelFolder.getValue();
    	StardistAbstract model = null;
    	try {
	    	if (selectedModel.equals(ONE_CHANNEL)) {
				model = Stardist2D.fromPretained(StarDistPluginUI.DEFAULT_1_CHANNEL_MODEL, new File("models").getAbsolutePath(), false);
	    	} else if (selectedModel.equals(StarDistPluginUI.DEFAULT_3_CHANNEL_MODEL)) {
				model = Stardist2D.fromPretained(selectedModel, new File("models").getAbsolutePath(), false);
	    	} else {
	        	model = StardistAbstract.init(selectedModel);
	    	}
	    	model.scaleRangeMaxPercentile = this.maxPercentile.getValue();
	    	model.scaleRangeMinPercentile = this.minPercentile.getValue();
	    	RandomAccessibleInterval<T> out = runStardistOnFramesStack(model, rai);
	    	Sequence im;
	    	if (model.is2D())
	    		im = SequenceRaiManager.convert(out, "xycb");
	    	else
	    		im = SequenceRaiManager.convert(out, "xyczb");
			this.outputImage.setValue(im);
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
    		Stardist2D.downloadPretrained(this.selectModelFolder.getValue(), new File("models").getAbsolutePath(), cons);
    	}
    		
    }
	
    private static <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>>
    RandomAccessibleInterval<T> runStardistOnFramesStack(StardistAbstract model, RandomAccessibleInterval<R> rai) throws RunModelException {
    	rai = addDimsToInput(rai, model);
    	long[] inDims = rai.dimensionsAsLongArray();
    	long[] outDims;
    	if (model.is2D())
    		outDims = new long[] {inDims[0], inDims[1], 1, inDims[3]};
    	else
    		outDims = new long[] {inDims[0], inDims[1], 1, inDims[3], inDims[4]};
		RandomAccessibleInterval<T> outMaskRai = Cast.unchecked(ArrayImgs.floats(outDims));
		for (int i = 0; i < inDims[inDims.length - 1]; i ++) {
			System.out.println("Processing " + (i + 1) + "/" + inDims[inDims.length - 1]);
	    	List<Tensor<R>> inList = new ArrayList<Tensor<R>>();
	    	Tensor<R> inIm = Tensor.build("input", model.is2D() ? "xyc" : "xycz", Views.hyperSlice(rai, inDims.length - 1, i));
	    	inList.add(inIm);
	    	
	    	List<Tensor<T>> outputList = new ArrayList<Tensor<T>>();
	    	Tensor<T> outMask = Tensor.build("mask", model.is2D() ? "xyc" : "xycz", Views.hyperSlice(outMaskRai, outDims.length - 1, i));
	    	outputList.add(outMask);
	    	
	    	model.run(inList, outputList);
		}
    	return outMaskRai;
    }
    
    private static <R extends RealType<R> & NativeType<R>>
    RandomAccessibleInterval<R> addDimsToInput(RandomAccessibleInterval<R> rai, StardistAbstract model) {
    	int nChannels = model.getNChannels();
    	boolean is2d = model.is2D();
    	long[] dims = rai.dimensionsAsLongArray();
    	if (dims.length == 2 && nChannels == 1 && is2d)
    		return Views.addDimension(Views.addDimension(rai, 0, 0), 0, 0);
    	else if (dims.length == 3 && dims[2] == nChannels && is2d)
    		return Views.addDimension(rai, 0, 0);
    	else if (dims.length == 4 && dims[2] == nChannels && is2d)
    		return rai;
    	else if (dims.length == 5 && dims[2] == nChannels && is2d && dims[4] > 1)
    		return Views.hyperSlice(rai, 3, 0);
    	else if (dims.length == 5 && dims[2] == nChannels && is2d && dims[4] == 1)
    		return Views.hyperSlice(rai, 4, 0);
    	else if (dims.length == 3 && dims[2] != nChannels && nChannels == 1 && !is2d) {
    		rai = Views.permute(Views.addDimension(rai, 0, 0), 2, 3);
    		return Views.addDimension(rai, 0, 0);
    	} else if (dims.length == 4 && dims[2] != nChannels && nChannels == 1 && !is2d)
    		return Views.permute(Views.permute(Views.addDimension(rai, 0, 0), 3, 4), 2, 3);
    	else if (dims.length == 4 && dims[2] == nChannels && !is2d)
    		return Views.addDimension(rai, 0, 0);
    	else if (dims.length == 5 && dims[2] == nChannels && !is2d)
    		return rai;
    	else if (dims.length == 3 && dims[2] != nChannels && is2d)
    		throw new IllegalArgumentException(String.format("Number of channels required for this model is: %s."
    				+ " The number of channels (third dimension) in the image provided: %s.", nChannels, dims[2]));
    	else if (dims.length == 3 && dims[2] != nChannels && is2d)
    		throw new IllegalArgumentException(String.format("Number of channels required for this model is: %s."
    				+ " The number of channels (third dimension) in the image provided: %s.", nChannels, dims[2]));
    	else if (dims.length == 2 && nChannels > 1)
    		throw new IllegalArgumentException(String.format("Model requires %s channels", nChannels));
    	else if (dims.length == 2 && !is2d)
    		throw new IllegalArgumentException("Model is 3d, 2d image provided");
    	else
    		throw new IllegalArgumentException(
    				String.format("Unsupported dimensions for %s model with %s channels. Dimension order should be (X, Y, C, Z, B or T)"
    						, is2d ? "2D" : "3D", nChannels));
    }
    
    private boolean weightsInstalled() {
    	String model = this.selectModelFolder.getValue();
    	if (model.equals(CUSTOM_STR)) {
    		return true;
    	} else if (model.equals(ONE_CHANNEL))
    		model = StarDistPluginUI.DEFAULT_1_CHANNEL_MODEL;
    	else if (model.equals(THREE_CHANNEL))
    		model = StarDistPluginUI.DEFAULT_3_CHANNEL_MODEL;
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
