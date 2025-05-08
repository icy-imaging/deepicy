package org.bioimageanalysis.icy.deepicy.tensor;

import io.bioimage.modelrunner.tensor.Utils;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.img.Img;
import net.imglib2.img.array.ArrayImgFactory;
import net.imglib2.loops.LoopBuilder;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.util.Cast;
import net.imglib2.view.Views;
import org.bioimageanalysis.icy.model.sequence.Sequence;
import plugins.tinevez.imglib2icy.ImgLib2IcyFunctions;

public class SequenceRaiManager {
	
	private static final String ICY_AXES_ORDER = "xyczb";

	public static <T extends RealType<T> & NativeType<T>>
	Sequence convert(RandomAccessibleInterval<T> rai, String axesOrder) {
		String newImAxesOrder = removeExtraDims(rai, ICY_AXES_ORDER, axesOrder);
		rai = transposeToAxesOrder(rai, axesOrder, newImAxesOrder);
		return ImgLib2IcyFunctions.wrap(intervalToImg(rai));
	}

	public static <T extends RealType<T> & NativeType<T>>
	RandomAccessibleInterval<T> convert(Sequence imp, String axesOrder) {
		RandomAccessibleInterval<T> rai = Views.dropSingletonDimensions(Cast.unchecked(ImgLib2IcyFunctions.wrap(imp)));
		String impAxesOrder = "";
		String[] ijAxesOrder = ICY_AXES_ORDER.split("");
		int[] dims = new int[5];
		dims[1] = imp.getHeight();
		dims[0] = imp.getWidth();
		dims[2] = (int) imp.getDimension5D().getSizeC();
		dims[3] = (int) imp.getDimension5D().getSizeZ();
		dims[4] = (int) imp.getDimension5D().getSizeT();
		for (int i = 0; i < dims.length; i ++) {
			if (dims[i] != 1)
				impAxesOrder += ijAxesOrder[i];
		}
		String newImAxesOrder = addExtraDims(rai, impAxesOrder, axesOrder);
		for (int i = 0; i < newImAxesOrder.length() - impAxesOrder.length(); i ++)
			rai = Views.addDimension(rai, 0, 0);
		rai = transposeToAxesOrder(rai, newImAxesOrder, axesOrder);
		return rai;
	}

	public static <T extends RealType<T> & NativeType<T>>
	RandomAccessibleInterval<T> permute(RandomAccessibleInterval<T> rai, String ogAxesOrder, String targetAxesOrder) {
		String newImAxesOrder = addExtraDims(rai, ogAxesOrder, targetAxesOrder);
		for (int i = 0; i < newImAxesOrder.length() - ogAxesOrder.length(); i ++)
			rai = Views.addDimension(rai, 0, 0);
		
		return transposeToAxesOrder(rai, newImAxesOrder, targetAxesOrder);
	}
	
	private static <T extends RealType<T> & NativeType<T>>
	String removeExtraDims(RandomAccessibleInterval<T> rai, String ogAxes, String targetAxes) {
		String nAxes = "";
		for (String ax : ogAxes.split("")) {
			if (!targetAxes.contains(ax))
				continue;
			nAxes += ax;
		}
		return nAxes;
	}
	
	private static <T extends RealType<T> & NativeType<T>>
	String addExtraDims(RandomAccessibleInterval<T> rai, String ogAxes, String targetAxes) {
		for (String ax : targetAxes.split("")) {
			if (ogAxes.contains(ax))
				continue;
			ogAxes += ax;
		}
		return ogAxes;
	}
	
	private static <T extends RealType<T> & NativeType<T>>
	RandomAccessibleInterval<T> transposeToAxesOrder(RandomAccessibleInterval<T> rai, String ogAxes, String targetAxes) {
		int[] transformation = new int[ogAxes.length()];
		int c = 0;
		for (String ss : targetAxes.split("")) {
			transformation[c ++] = ogAxes.indexOf(ss);
		}
		return Utils.rearangeAxes(rai, transformation);
	}
	
	public static <T extends RealType<T> & NativeType<T>> Img<T> intervalToImg(final RandomAccessibleInterval<T> interval)
		{
		    // create an Img of the same dimensions & pixel type:
		    Img<T> img = new ArrayImgFactory<T>(interval.getType()).create( interval );
		    // copy every pixel from the view into the new Img:
		    LoopBuilder.setImages( interval, img )
		               .forEachPixel( (in, out) -> out.set( in ) );
		    return img;
		}
}
