/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.ui.model_parameters;

import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.swing.JComboBox;

import org.bioimageanalysis.icy.deepicy.model.description.ModelDescriptor;
import org.bioimageanalysis.icy.deepicy.model.description.TensorSpec;
import org.bioimageanalysis.icy.deepicy.tools.CollectionUtils;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.Selector;
import org.bioimageanalysis.icy.deepicy.ui.common.selector.SequenceSelector;

import icy.gui.component.sequence.SequenceChooser;
import icy.gui.dialog.MessageDialog;
import icy.sequence.Sequence;

/**
 * Controller class for {@link ModelParameterSelectionPanel} instances.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class ModelParameterSelectionPanelController
{

    /**
     * Builder class for {@link ModelParameterSelectionPanelController} instances.
     * 
     * @author Daniel Felipe Gonzalez Obando
     */
    public static class Builder
    {
        private ModelParameterSelectionPanel panel;

        /**
         * Creates a builder instance with the target controlled panel.
         * 
         * @param panel
         *        Target panel.
         */
        public Builder(ModelParameterSelectionPanel panel)
        {
            Objects.requireNonNull(panel, "Model parameter selection panel is null");
            this.panel = panel;
        }

        /**
         * Builds the controller instance for the target panel.
         * 
         * @return The controller instance.
         */
        public ModelParameterSelectionPanelController build()
        {
            ModelParameterSelectionPanelController controller = new ModelParameterSelectionPanelController();
            controller.panel = this.panel;
            return controller;
        }
    }

    public ModelParameterSelectionPanel panel;

    private ModelParameterSelectionPanelController()
    {
    }

    public void addBackActionListener(ActionListener listener)
    {
        panel.addBackButtonListener(listener);
    }

    public void removeBackActionListener(ActionListener listener)
    {
        panel.removeBackButtonListener(listener);
    }

    public void addNextActionListener(ActionListener listener)
    {
        panel.addNextButtonListener(listener);
    }

    public void removeNextActionListener(ActionListener listener)
    {
        panel.removeNextButtonListener(listener);
    }

    private Path modelBasePath;
    private ModelDescriptor modelDescriptor;

    public void setModel(Path modelBasePath, ModelDescriptor modelDescriptor)
    {
        resetUI();
        this.modelBasePath = modelBasePath;
        this.modelDescriptor = modelDescriptor;
        setInputParameters();
    }

    private void resetUI()
    {
        panel.clearInputParameterSelectors();
        panel.setPreprocessingProtocolPath(null);
        panel.setPostprocessingProtocolPath(null);
    }

    private void setInputParameters()
    {
        setInputs();
        setPreProcessingProtocol();
        setPostProcessingProtocol();
    }

    private void setInputs()
    {
        modelDescriptor.getInputTensors().forEach(tensor -> {
            try {
				addInput(tensor);
			} catch (Exception e) {
				e.printStackTrace();
			}
        });
    }

    /**
     * Create a selector for each of the input tensors
     * @param tensor
     * 	the input tensor
     * @throws Exception if the input tensor name is not found or it is doubled
     */
    private void addInput(TensorSpec tensor) throws Exception
    {
        panel.addInputSequenceSelector(tensor);
        // If the active sequence is selected, fill automatically the optimal patch of the last 
        // selector (the selector we just added will be the last in the list)
        SequenceSelector selector = (SequenceSelector) panel.getInputParameterSelectors().get(panel.getInputParameterSelectors().size() - 1);
        setOptimalPatch(selector.getSequenceChooser().getSelectedSequence(), tensor.getName());
        panel.addSequenceChangeListener(this::onSequenceChange, tensor.getName());
    }

    private void setPreProcessingProtocol()
    {
        List<Map<String, Object>> preprocessingList = new ArrayList<Map<String, Object>>();
        if (!preprocessingList.isEmpty())
        {
            String preprocessProtocol = (String) preprocessingList.get(0).get("name");
            Path preProtocolPath = this.modelBasePath.resolve(preprocessProtocol);
            panel.setPreprocessingProtocolPath(preProtocolPath);
        }
    }

    private void setPostProcessingProtocol()
    {
        List<Map<String, Object>> postprocessingList = new ArrayList<Map<String, Object>>();
        if (!postprocessingList.isEmpty())
        {
            String postprocessProtocol = (String) postprocessingList.get(0).get("name");
            Path postProtocolPath = this.modelBasePath.resolve(postprocessProtocol);
            panel.setPostprocessingProtocolPath(postProtocolPath);
        }
    }

    /**
     * Checks for invalid parameters for the current selected model.
     * 
     * @return True if no invalid parameters are found.
     */

    public boolean validateParameters()
    {
        Optional<?> foundInvalidParameters = modelDescriptor.getInputTensors().stream().filter(tensor -> {
            boolean parameterInvalid = true;
            parameterInvalid = !validateInput(tensor);
            return parameterInvalid;
        }).findAny();

        if (foundInvalidParameters.isPresent())
            return false;

        Path preprocessingPath = panel.getPreprocessingProtocolPath();
        // TODO if (preprocessingPath == null || Files.notExists(preprocessingPath))
        if (preprocessingPath != null && Files.notExists(preprocessingPath))
        {
            notifyInvalidParameter("Preprocessing protocol path is null or does not exist.");
            return false;
        }

        Path postprocessingPath = panel.getPostprocessingProtocolPath();
        if (postprocessingPath != null && Files.notExists(postprocessingPath))
        {
            notifyInvalidParameter("Postprocessing protocol path is null or does not exist.");
            return false;
        }

        return true;
    }
    
    private boolean validateInput(TensorSpec tensor)
    {
        Selector selector;
        boolean valid = true;
        String errMsg = "";
		try {
			selector = panel.getSelectorList().getSelectorByName(tensor.getName());
	        Sequence sequence = ((SequenceSelector) selector).getSequenceChooser().getSelectedSequence();
            if (sequence == null)
                throw new Exception("Please select a valid image.");
            // Now check that the patch has been defined correctly
            String patch = ((SequenceSelector) selector).getAxesSizeTextBox().getText();
            if (patch == null || patch.trim().equals(""))
            	throw new Exception("Please introduce a valid numeric axes size.");
            int[] patchArr = tensor.getPatchArrFromStr(patch);
            // Check if the patch is fine, if it is the method sets it for the tensor
            tensor.validate(patchArr, new int[]{sequence.getWidth(), sequence.getHeight(),
            							sequence.getSizeZ(), sequence.getSizeT(),
            							sequence.getSizeC()});
		} catch (Exception e) {
			valid = false;
			errMsg += e.getMessage();
		}

        if (!valid)
        {
            notifyInvalidParameter("Parameters corresponding to tensor '" + tensor.getName()
            					+ "' are invalid.\n" + errMsg);
        }
        return valid;
    }

    private void notifyInvalidParameter(String message)
    {
        MessageDialog.showDialog("Invalid Parameter", message, MessageDialog.ERROR_MESSAGE);
    }

    public Map<String, Map.Entry<String, Object>> getModelParameters()
    {
    	// TODO arreglar esto
        Map<String, Selector> selectorMap = panel.getInputParameterSelectors().stream()
                .collect(Collectors.toMap(selector -> selector.getTitle(), Function.identity()));
        return modelDescriptor.getInputTensors().stream()
                .collect(Collectors.toMap(tensor -> tensor.getName(),
                        tensor -> getSelectorValue(tensor, selectorMap.get(tensor.getName()))));
    }

    private Map.Entry<String, Object> getSelectorValue(TensorSpec tensor, Selector selector)
    {
        String type = "sequence";
        Object value;
        if (selector != null)
        {
            switch (type)
            {
                case "sequence":
                    value = ((SequenceSelector) selector).getSequenceChooser().getSelectedSequence();
                    break;

                default:
                    value = null;
                    break;
            }
        }
        else
        {
            value = null;
        }

        return CollectionUtils
                .createEntry(type, value);
    }

    public Path getPreProcessingProtocolPath()
    {
        return panel.getPreprocessingProtocolPath();
    }

    public Path getPostProcessingProtocolPath()
    {
        return panel.getPostprocessingProtocolPath();
    }
    
    /**
     * Sets the optimal patch in the corresponding SequenceSelector axes size
     * @param seq
     * 	the image for which the optimal patch is calculated
     * @param tensorName
     * 	the name of the tensor that the sequence represents
     */
    private void setOptimalPatch(Sequence seq, String tensorName) {
        if (seq == null)
        	return;
        TensorSpec tensorSpecs = modelDescriptor.findInputTensor(tensorName);
        try {
        	// Set the SequenceSelector axes size to the optimal patch size
			((SequenceSelector) panel.getSelectorList().getSelectorByName(tensorName))
														.getAxesSizeTextBox()
														.setText(tensorSpecs.getDisplayableOptimalPatch(seq));
		} catch (Exception e1) {
			// If the tensor selected by name is not present do not update anything
		}
    }

    /**
     * Listener method called when a sequence is chosen in the sequence selector
     * 
     * @param e
     *        The item event.
     */
    private void onSequenceChange(ItemEvent e)
    {
    	if (e.getStateChange() == ItemEvent.SELECTED)
        {
            @SuppressWarnings("rawtypes")
            SequenceChooser seqChooser = (SequenceChooser) e.getSource();
            Sequence seq = seqChooser.getSelectedSequence();
        	String tensorName = seqChooser.getName();
            setOptimalPatch(seq, tensorName);
        }
        else if (e.getStateChange() == ItemEvent.DESELECTED)
        {
        }
    }
}
