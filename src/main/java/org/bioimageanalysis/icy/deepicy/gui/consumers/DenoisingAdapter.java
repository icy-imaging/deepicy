/*
 * Copyright (c) 2010-2026. Institut Pasteur.
 *
 * This file is part of Icy.
 * Icy is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Icy is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Icy. If not, see <https://www.gnu.org/licenses/>.
 */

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
