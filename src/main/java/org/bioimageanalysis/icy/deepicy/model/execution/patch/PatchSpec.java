/**
 * 
 */
package org.bioimageanalysis.icy.deepicy.model.execution.patch;

import java.util.Arrays;

/**
 * Patch specification providing information about the patch size and patch grid size.
 * 
 * @author Daniel Felipe Gonzalez Obando and Carlos Garcia Lopez de Haro
 */
public class PatchSpec
{
	/**
	 * Size of the input patch. Following "xyczb" axes order
	 */
    private int[] patchInputSize;
    /**
     * Size of the number of patches per axis. Following "xyczb" axes order
     */
    private int[] patchGridSize;
    /**
     * Size of the padding for the tensor. The first row represents the padding
     * the left or upper side, and the second on the bottom or right. 
     * Following "xyczb" axes order on each row
     */
    private int[][] patchPaddingSize;
    /**
     * Name of the tensor to whom these specs correspond
     */
    private String tensorName;

    /**
     * Creates a patch size specification.
     * 
      * @param tensorName
     *        Name of the tensor .
     * @param patchInputSize
     *        Input patch size. The patch taken from the input sequence including the halo.
     * @param patchGridSize
     *        The patch grid size. The number of patches in each axis used to cover the entire sequence. It should be computed from the output patch and input
     *        sequence sizes.
     * @param patchPaddingSize
     *        The padding size used on each patch.
    * @return The create patch specification.
     */
    public static PatchSpec create(String tensorName, int[] patchInputSize, int[] patchGridSize, 
    		int[][] patchPaddingSize)
    {
        PatchSpec ps = new PatchSpec();
        ps.patchInputSize = patchInputSize;
        ps.patchGridSize = patchGridSize;
        ps.patchPaddingSize = patchPaddingSize;
        ps.tensorName = tensorName;
        return ps;
    }

    private PatchSpec()
    {
    }
    
    /**
     * GEt the name of the tensor
     * @return the name of the tensor
     */
    public String getTensorName() {
    	return tensorName;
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
    public int[][] getPatchPaddingSize()
    {
        return patchPaddingSize;
    }

    @Override
    public String toString()
    {
    	String[] paddingStrArr = new String[patchPaddingSize[0].length];
    	for (int i = 0; i < paddingStrArr.length; i ++)
    		paddingStrArr[i] = patchPaddingSize[0][i] + "," + patchPaddingSize[1][i];
        StringBuilder builder = new StringBuilder();
        builder.append("PatchSpec of '" + tensorName + "'"
        		+ "[patchInputSize=").append(Arrays.toString(patchInputSize))
                .append(", patchGridSize=").append(Arrays.toString(patchGridSize))
                .append(", patchPaddingSize=").append(Arrays.toString(paddingStrArr))
                .append("]");
        return builder.toString();
    }

}
