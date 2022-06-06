package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;


import icy.sequence.Sequence;
import ij.measure.ResultsTable;

/**
 * Class that manages the shape of nd4j arrays
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class Nd4jShapeUtils
{

    /**
     * Creates a tensor shape using the size of the provided sequence and the dimension order of the tensors.
     * 
     * @param sequence
     *        Sequence used to create shape sizes.
     * @param tensorDimOrder
     *        Array of size 2 to 5 with the dimension position on the tensor of the sequence dimensions (X=0, Y=1, C=2, Z=3, T=4).
     *        E.g. tensor order: T, X, Y, C, then tensorDimOrder = [4, 0, 1, 2], in this case only images at z=0 will be used.
     * @return Shape with the image dimensions in the desired order.
     */
    public static long[] fromSequence(Sequence sequence, int[] tensorDimOrder)
    {
        long[] dimensionSizes = new long[tensorDimOrder.length];
        for (int i = 0; i < dimensionSizes.length; i++)
        {
            int dim = tensorDimOrder[i];
            if (dim == 0)
            {
                dimensionSizes[i] = sequence.getSizeX();
            }
            else if (dim == 1)
            {
                dimensionSizes[i] = sequence.getSizeY();
            }
            else if (dim == 2)
            {
                dimensionSizes[i] = sequence.getSizeC();
            }
            else if (dim == 3)
            {
                dimensionSizes[i] = sequence.getSizeZ();
            }
            else if (dim == 4)
            {
                dimensionSizes[i] = sequence.getSizeT();
            }
        }
        return dimensionSizes;
    }

    /**
     * Creates a tensor shape from an int array
     * 
     * @param shapeArr
     * 	int array with the size of each dimension
     * @return Shape with the image dimensions in the desired order.
     */
    public static long[] fromArray(int[] shapeArr)
    {
        long[] dimensionSizes = new long[shapeArr.length];
        for (int i = 0; i < dimensionSizes.length; i++)
        {
        	dimensionSizes[i] = (long) shapeArr[i];
        }
        return dimensionSizes;
    }

    /**
     * Creates a tensor shape using the size of the provided Table and the dimension order of the tensors.
     * 
     * @param table
     *        ResultsTable used to create shape sizes.
     * @param tensorDimOrder
     *        Array of size 2 to 5 with the dimension position on the tensor of the sequence dimensions (X=0, Y=1, C=2, Z=3, T=4).
     *        E.g. tensor order: T, X, Y, C, then tensorDimOrder = [4, 0, 1, 2], in this case only images at z=0 will be used.
     * @return Shape with the ResultsTable dimensions in the desired order.
     */
    public static long[] fromResultsTable(ResultsTable table, int[] tensorDimOrder)
    {
        long[] dimensionSizes = new long[tensorDimOrder.length];
        for (int i = 0; i < dimensionSizes.length; i++)
        {
            int dim = tensorDimOrder[i];
            if (dim == 0)
            {
                dimensionSizes[i] = table.getSizeX();
            }
            else if (dim == 1)
            {
                dimensionSizes[i] = table.getSizeY();
            }
            else if (dim == 2)
            {
                dimensionSizes[i] = table.getSizeC();
            }
            else if (dim == 3)
            {
                dimensionSizes[i] = table.getSizeZ();
            }
            else if (dim == 4)
            {
                dimensionSizes[i] = table.getSizeT();
            }
        }
        return dimensionSizes;
    }

}
