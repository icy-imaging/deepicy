package org.bioimageanalysis.icy.deepicy.model.description;

import java.util.Collections;
import java.util.Map;

/**
 * A pre or post processing transformation descriptor applied on a tensor.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class TransformSpec
{
    /**
     * Builds a transformation specification from the provided element map.
     * 
     * @param transformSpecMap
     *        Element map.
     * @return The transformation specification instance.
     */
    public static TransformSpec build(Map<String, Object> transformSpecMap)
    {
        TransformSpec transform = new TransformSpec();
        transform.specMap = transformSpecMap;
        return transform;
    }

    private Map<String, Object> specMap;

    /**
     * @return The specification map describing the transformation and the parameters used.
     */
    public Map<String, Object> getSpecMap()
    {
        return specMap == null ? null : Collections.unmodifiableMap(specMap);
    }

    /**
     * @return The transformation name. Null if the specification map is not specified or if the transformation has no name.
     */
    public String getName()
    {
        return specMap == null ? null : (String) specMap.get("name");
    }

    /**
     * @return The keyword arguments for this transformation. Null if the specification map is not specified or if the transformation has no kwargs element.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getKwargs()
    {
        return specMap == null ? null : (Map<String, Object>) specMap.get("kwargs");
    }

    @Override
    public String toString()
    {
        return "TransformSpec {specMap=" + specMap + "}";
    }
}
