package org.bioimageanalysis.icy.deepicy.model.deeplearning.tensor;


import ai.djl.ndarray.types.Shape;
import icy.image.IcyBufferedImage;
import icy.sequence.Sequence;

/**
 * Class that manages the shape of DJL NDArrays
 * @author Carlos Garcia Lopez de Haro
 *
 */
public class ShapeUtils
{
    /**
     * Creates a tensor shape based on the provided {@link IcyBufferedImage} size and the target tensor dimension order.
     * 
     * @param image
     *        Target image.
     * @param tensorDimOrder
     *        order of image dimensions in the tensor. E.g. [2,0,1] = c is in rank 0, x is in rank 1 and y is in rank 2
     * @return The shape of the tensor holding the data on the image in the desired dimension order.
     */
    public static Shape fromIcyBufferedImage(IcyBufferedImage image, int[] tensorDimOrder)
    {
        if (tensorDimOrder.length == 0 || tensorDimOrder.length > 3)
        {
            throw new IllegalArgumentException(
                    "Tensor dimension order has invalid size (expected 1 - 3): " + tensorDimOrder.length);
        }

        long[] dimensionSizes = new long[tensorDimOrder.length];
        for (int i = 0; i < tensorDimOrder.length; i++)
        {
            if (tensorDimOrder[i] == 0)
                dimensionSizes[i] = image.getSizeX();
            else if (tensorDimOrder[i] == 1)
                dimensionSizes[i] = image.getSizeY();
            else if (tensorDimOrder[i] == 2)
                dimensionSizes[i] = image.getSizeC();
        }
        return new Shape(dimensionSizes);
    }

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
    public static Shape fromSequence(Sequence sequence, int[] tensorDimOrder)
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
        return new Shape(dimensionSizes);
    }

    /**
     * Creates a tensor shape from an int array
     * 
     * @param shapeArr
     * 	int array with the size of each dimension
     * @return Shape with the image dimensions in the desired order.
     */
    public static Shape fromArray(int[] shapeArr)
    {
        long[] dimensionSizes = new long[shapeArr.length];
        for (int i = 0; i < dimensionSizes.length; i++)
        {
        	dimensionSizes[i] = (long) shapeArr[i];
        }
        return new Shape(dimensionSizes);
    }

}
