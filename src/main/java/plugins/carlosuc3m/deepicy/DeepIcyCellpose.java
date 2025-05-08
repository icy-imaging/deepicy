package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.apache.commons.compress.archivers.ArchiveException;
import org.bioimageanalysis.icy.Icy;
import org.bioimageanalysis.icy.deepicy.gui.consumers.CellposeAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;

import io.bioimage.modelrunner.apposed.appose.MambaInstallException;
import io.bioimage.modelrunner.apposed.appose.Types;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.gui.custom.CellposeGUI;
import io.bioimage.modelrunner.gui.custom.CellposePluginUI;
import io.bioimage.modelrunner.model.special.cellpose.Cellpose;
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
public class DeepIcyCellpose extends PluginActionable implements Block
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
    public void run()
    {
    	if (this.isProtocolBlock)
			try {
				this.runCellpose();
			} catch (Exception e) {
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
	    	CellposePluginUI gui = new CellposePluginUI(adapter);
	    	IcyFrame frame = new IcyFrame("deepIcy Cellpose");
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
            frame.setResizable(true);
            frame.setSize(400, 200);
	        addIcyFrame(frame);
	    });
    }
    
    public static void main(String[] args)
    {
        Icy.main(args);
        PluginLauncher.start(PluginLoader.getPlugin(DeepIcyCellpose.class.getName()));
    }

	@Override
	public void declareInput(VarList inputMap) {
		selectImage = new VarSequence("Input image", null);
		selectModelFolder = new EzVarText("Cellpose model", 
				new String[] {"cyto3", "cyto2", "cyto", "nuclei", "your custom model (write the path to it)"}, 0, true);
		this.cytoColor = new EzVarText("Cytoplasm Color", new String[] {"gray", "red", "green", "blue"}, 0, false);
		this.nucleiColor = new EzVarText("Nuclei Color", new String[] {"gray", "red", "green", "blue"}, 0, false);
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
    
    /**
     * MEthod executed when the Protocol specifies that the model has to be run on locally
     * 	specs of the model
     * @throws Exception if any error happens during the execution of the model locally
     */
    private <T extends RealType<T> & NativeType<T>>
    void runCellpose() throws Exception {
    	installCellpose(weightsInstalled(), Cellpose.isInstalled());
    	if (selectImage.getValue() == null) {
    		throw new IOException("No image open");
    	}
    	RandomAccessibleInterval<T> rai = SequenceRaiManager.convert(selectImage.getValue(), "xycz");
    	String selectedModel = this.selectModelFolder.getValue();
    	if (selectedModel.equals("cyto3") || selectedModel.equals("cyto2") 
    			|| selectedModel.equals("cyto") || selectedModel.equals("nuclei"))
    		selectedModel = Cellpose.findPretrainedModelInstalled(selectedModel, new File("models").getAbsolutePath());
    	Cellpose cellpose = Cellpose.init(selectedModel);
		cellpose.loadModel();
		cellpose.setChannels(new int[] {CellposeGUI.CHANNEL_MAP.get(this.cytoColor.getValue()), 
    			CellposeGUI.CHANNEL_MAP.get(nucleiColor.getValue())});
		
		if (diameter.getValue() > 0)
			cellpose.setDiameter(this.diameter.getValue());
    	
    	try {
    		runCellposeOnFramesStack(rai, cellpose);
    		cellpose.close();
    	} catch (Exception ex) {
    		cellpose.close();
    		throw new RunModelException(Types.stackTrace(ex));
    	}
    }
    
    private <T extends RealType<T> & NativeType<T>, R extends RealType<R> & NativeType<R>>
    void runCellposeOnFramesStack(RandomAccessibleInterval<R> rai, Cellpose model) throws RunModelException {
    	long[] dims = rai.dimensionsAsLongArray();
		RandomAccessibleInterval<T> outMaskRai = Cast.unchecked(ArrayImgs.unsignedShorts(new long[] {dims[0], dims[1], dims[3]}));
		for (int i = 0; i < rai.dimensionsAsLongArray()[3]; i ++) {
	    	List<Tensor<R>> inList = new ArrayList<Tensor<R>>();
	    	Tensor<R> inIm = Tensor.build("input", "xyc", Views.hyperSlice(rai, 3, i));
	    	inList.add(inIm);
	    	
	    	List<Tensor<T>> outputList = new ArrayList<Tensor<T>>();
	    	Tensor<T> outMask = Tensor.build("labels", "xy", Views.hyperSlice(outMaskRai, 2, i));
	    	outputList.add(outMask);
	    	
	    	model.run(inList, outputList);
		}
		Sequence im = SequenceRaiManager.convert(outMaskRai, "xyz");
		this.outputImage.setValue(im);
    }
    
    private void installCellpose(boolean wwInstalled, boolean envInstalled) throws IOException, InterruptedException, RuntimeException, MambaInstallException, ArchiveException, URISyntaxException {
    	if (wwInstalled && envInstalled)
    		return;
    	if (!wwInstalled)
    		installModelWeights();
    	if (!envInstalled)
    		installEnv();
    }
    
    private boolean weightsInstalled() {
    	String selectedModel = (String) this.selectModelFolder.getValue();
    	if (!selectedModel.equals("cyto3") && !selectedModel.equals("cyto2") 
    			&& !selectedModel.equals("cyto") && !selectedModel.equals("nuclei"))
    		return true;
    	try {
			String path = Cellpose.findPretrainedModelInstalled(selectedModel, new File("models").getAbsolutePath());
			if (path == null)
				return false;
		} catch (Exception e) {
			return false;
		}
    	return true;
    }
    
    private void installModelWeights() {
    	System.out.println("Downloading model weights...");
		try {
    		Consumer<Double> cons = (dd) -> {
    			dd = Math.round(dd * 1000) / 10.0;
    			System.out.println("Downloading " + selectModelFolder.getValue() + ": " + dd + "%");
    		};
			Cellpose.donwloadPretrained(this.selectModelFolder.getValue(), new File("models").getAbsolutePath(), cons);
		} catch (IOException | InterruptedException | ExecutionException e) {
			e.printStackTrace();
		}
    }
    
    private void installEnv() throws IOException, InterruptedException, RuntimeException, MambaInstallException, ArchiveException, URISyntaxException {
		Cellpose.installRequirements((str) -> System.out.println(str));
    }
}
