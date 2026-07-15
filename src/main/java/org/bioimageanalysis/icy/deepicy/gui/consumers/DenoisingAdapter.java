package org.bioimageanalysis.icy.deepicy.gui.consumers;

import fr.icy.model.sequence.Sequence;
import fr.icy.gui.viewer.Viewer;

/** Icy host adapter for the JDLL denoising interface. */
public final class DenoisingAdapter extends YOLOAdapter {

    @Override
    public int getImageChannelPosition(Object image) {
        Viewer viewer = viewer(image);
        return viewer == null ? 0 : viewer.getPositionC();
    }

    @Override
    public int getImageZPosition(Object image) {
        Viewer viewer = viewer(image);
        return viewer == null ? 0 : viewer.getPositionZ();
    }

    @Override
    public int getImageTimePosition(Object image) {
        Viewer viewer = viewer(image);
        return viewer == null ? 0 : viewer.getPositionT();
    }

    private static Viewer viewer(Object image) {
        return image instanceof Sequence ? ((Sequence) image).getFirstViewer() : null;
    }
}
