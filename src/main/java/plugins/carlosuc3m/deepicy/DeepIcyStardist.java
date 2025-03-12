package plugins.carlosuc3m.deepicy;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.SwingUtilities;

import org.bioimageanalysis.icy.deepicy.engines.Runner;
import org.bioimageanalysis.icy.deepicy.gui.GuiUtils;
import org.bioimageanalysis.icy.deepicy.gui.consumers.StardistAdapter;
import org.bioimageanalysis.icy.deepicy.tensor.SequenceRaiManager;
import org.bioimageanalysis.icy.deepicy.utils.IcyGui;

import icy.gui.frame.IcyFrame;
import icy.gui.frame.IcyFrameEvent;
import icy.gui.frame.IcyFrameListener;
import icy.main.Icy;
import icy.plugin.PluginLauncher;
import icy.plugin.PluginLoader;
import icy.plugin.abstract_.PluginActionable;
import icy.sequence.Sequence;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptor;
import io.bioimage.modelrunner.bioimageio.description.ModelDescriptorFactory;
import io.bioimage.modelrunner.exceptions.LoadModelException;
import io.bioimage.modelrunner.exceptions.RunModelException;
import io.bioimage.modelrunner.gui.custom.StardistGUI;
import io.bioimage.modelrunner.tensor.Tensor;
import io.bioimage.modelrunner.utils.Constants;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import plugins.adufour.blocks.lang.Block;
import plugins.adufour.blocks.util.VarList;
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
    		this.runProtocolBlock();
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
				new String[] {"2D_versatile_fluo (1 channel)", "2D_versatile_he (3 channel)", "your custom model (write the path to it)"}, 0, true);
		isProtocolBlock = true;
		inputMap.add("inputImage", selectImage);
		inputMap.add("stardistModel", selectModelFolder.getVariable());
	}

	@Override
	public void declareOutput(VarList outputMap) {
		outputImage = new VarSequence("Output image", null);
		outputMap.add("outputImageSelector", outputImage);
	}
    
    private void runProtocolBlock() {
    	try {
    		if (selectModelFolder.getValue() != null)
    			runProtocolBlockModelLocally(null);
    		else {
    			ModelDescriptor md = ModelDescriptorFactory.readFromLocalFile(selectModelFolder.getValue() + File.separator + Constants.RDF_FNAME);
    			runProtocolBlockModelLocally(md);
    		}
    	} catch(Exception ex) {
    		//MessageDialog.showDialog(MODEL_EXECUTION_HEADER, Types.stackTrace(ex), MessageDialog.ERROR_MESSAGE);
    	}
    }
    
    /**
     * MEthod executed when the Protocol specifies that the model has to be run on locally
     * @param model
     * 	specs of the model
     * @throws Exception if any error happens during the execution of the model locally
     */
    private <T extends RealType<T> & NativeType<T>>
    void runProtocolBlockModelLocally(ModelDescriptor model) throws Exception {
    	if (Thread.interrupted())
            throw new InterruptedException("Interrupted before model loading");
		Runner runner = Runner.create(model);
		try {
			runner.load();
			Map<String, Object> map = new HashMap<String, Object>();
			map.put(runner.getDescriptor().getInputTensors().get(0).getName(), selectImage.getValue());
			List<Tensor<T>> list = new IcyGui().convertToInputTensors(map, runner.getDescriptor());
			List<Tensor<T>> outs = runner.run(list);
			for (Tensor<T> tt : outs) {
				if (!GuiUtils.isEDTAlive())
        			return;
				Sequence im = SequenceRaiManager.convert(tt.getData(), tt.getAxesOrderString());
				this.outputImage.setValue(im);
			}
		} catch (LoadModelException | RunModelException | IOException e) {
			e.printStackTrace();
		}
    }
}
