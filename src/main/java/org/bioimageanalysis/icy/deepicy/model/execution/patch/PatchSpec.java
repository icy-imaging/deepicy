/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.execution.patch;

import java.util.Arrays;

/**
 * Patch specification providing information about the patch size and patch grid size.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class PatchSpec
{
    private int[] patchInputSize;
    private int[] patchGridSize;
    private int[] patchPaddingSize;
    private int[] patchOutputSize;

    /**
     * Creates a patch size specification.
     * 
     * @param patchInputSize
     *        Input patch size. The patch taken from the input sequence including the halo.
     * @param patchGridSize
     *        The patch grid size. The number of patches in each axis used to cover the entire sequence. It should be computed from the output patch and input
     *        sequence sizes.
     * @param patchPaddingSize
     *        The padding size used on each patch.
     * @param patchOutputSize
     *        The output patch size. The patch size taken from the output tensor and put into the result sequence. It does not include the halo.
     * @return The create patch specification.
     */
    public static PatchSpec create(int[] patchInputSize, int[] patchGridSize, int[] patchPaddingSize,
            int[] patchOutputSize)
    {
        PatchSpec ps = new PatchSpec();
        ps.patchInputSize = patchInputSize;
        ps.patchGridSize = patchGridSize;
        ps.patchPaddingSize = patchPaddingSize;
        ps.patchOutputSize = patchOutputSize;
        return ps;
    }

    private PatchSpec()
    {
    }

    /**
     * @return Input patch size. The patch taken from the input sequence including the halo.
     */
    public int[] getPatchInputSize()
    {
        return patchInputSize;
    }

    /**
     * @return The patch grid size. The number of patches in each axis used to cover the entire sequence. It should be computed from the output patch and input
     *         sequence sizes.
     */
    public int[] getPatchGridSize()
    {
        return patchGridSize;
    }

    /**
     * @return The padding size used on each patch.
     */
    public int[] getPatchPaddingSize()
    {
        return patchPaddingSize;
    }

    /**
     * @return The output patch size. The patch size taken from the output tensor and put into the result sequence. It does not include the halo.
     */
    public int[] getPatchOutputSize()
    {
        return patchOutputSize;
    }

    @Override
    public String toString()
    {
        StringBuilder builder = new StringBuilder();
        builder.append("PatchSpec [patchInputSize=").append(Arrays.toString(patchInputSize))
                .append(", patchGridSize=").append(Arrays.toString(patchGridSize))
                .append(", patchPaddingSize=").append(Arrays.toString(patchPaddingSize))
                .append(", patchOutputSize=").append(Arrays.toString(patchOutputSize))
                .append("]");
        return builder.toString();
    }

}
