package org.bioimageanalysis.icy.deepicy.model.description.execution;

import java.util.Collections;
import java.util.Map;

/**
 * Execution configuration Information for DeepImageJ.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class DeepImageJExecutionConfig
{

    /**
     * Creates an execution configuration information instance from the element map.
     * 
     * @param yamlMap
     *        The element map.
     * @return The execution configuration instance.
     */
    public static DeepImageJExecutionConfig build(Map<String, Object> yamlMap)
    {
        DeepImageJExecutionConfig config = new DeepImageJExecutionConfig();

        config.pyramidalModel = yamlMap.containsKey("pyramidal_model")
            ? (boolean) yamlMap.get("pyramidal_model")
            : false;
        config.allowTiling = yamlMap.containsKey("allow_tiling") ? (boolean) yamlMap.get("allow_tiling") : false;

        @SuppressWarnings({"unchecked", "unused"})
        Map<String, Object> testInformationMap = yamlMap.containsKey("test_information")
            ? ((Map<String, Object>) yamlMap.get("test_information"))
            : Collections.EMPTY_MAP;

        @SuppressWarnings({"unchecked", "unused"})
        Map<String, Object> predictionMap = yamlMap.containsKey("prediction")
            ? ((Map<String, Object>) yamlMap.get("prediction"))
            : Collections.EMPTY_MAP;

        return config;
    }

    private boolean pyramidalModel = false;
    /**
     * Tiling is always allowed unless the contrary is specified
     */
    private boolean allowTiling = true;
    private String tensorFlowModelTag;
    private String tensorFlowSignatureDef;

    private DeepImageJExecutionConfig()
    {
    }

    /**
     * @return True if this model is pyramidal.
     */
    public boolean isPyramidalModel()
    {
        return pyramidalModel;
    }

    /**
     * @return True if this model allows tensor tiling.
     */
    public boolean isAllowTiling()
    {
        return allowTiling;
    }

    /**
     * @return The tag used to load the model in memory.
     */
    public String getTensorFlowModelTag()
    {
        return tensorFlowModelTag;
    }

    /**
     * @return The name of the signature in the loaded TensorFlow model for this specific model.
     */
    public String getTensorFlowSignatureDef()
    {
        return tensorFlowSignatureDef;
    }
}
