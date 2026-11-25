# Image Formats

YOLO, StarDist, UNet and Cross-GOOSE training support numeric NumPy `.npy`
images and label masks alongside their existing image formats. This is handled
directly by JDLL and the corresponding Python backend and does not
require an Icy NumPy importer. Original images and masks are never rewritten;
normalization and source-referenced crops are evaluated in RAM during loading.

See the [JDLL image and NumPy conventions](https://github.com/bioimage-io/JDLL/blob/main/docs/image-formats.md)
for supported datatypes, XY/C/Z/T ordering, mask requirements and float intensity
normalization. Unsupported masks stop preparation at the first offending file.

Inference opening still uses Icy's image loader. If your Icy installation cannot
open `.npy`, convert the array to TIFF or use an appropriate Icy importer first.
Adding NumPy training support does not install or replace Icy importers.

YOLO training saves float intensity statistics in the model's `config.json`;
retain that file alongside its weights so inference can use the same scaling.
Dense segmentation keeps each backend's existing normalization and precision.

## Segmentation inference outputs

In Cellpose, StarDist, U-Net and Cross-GOOSE, click **Generate labels + ROIs**
to produce both outputs. Use the chevrons on that button to switch to
**Generate labels** or **Generate ROIs**. The taller of the three bars marks
the selected action. DeepIcy remembers separate choices for open images and files.
Cellpose's intermediate-output checkbox controls its flow and restoration images
independently of this choice.

For an open image, predicted ROIs are added to the selected sequence. Save the
sequence in Icy to persist them. For file inference, the log gives the results
directory. Label output produces `<image>_labels.tif`. ROI output produces
`<image>.geojson` and an Icy ROI XML sidecar in that directory. The XML can be
imported into the source sequence using Icy's ROI tools. Existing source files
and annotations are preserved.

Instance predictions retain their original label IDs, including disconnected
parts. Semantic predictions produce one ROI per connected region of each
non-background class. Connectivity uses shared edges in 2D and shared faces
in 3D. A native 3D prediction produces one Icy volume ROI per object per frame.
GeoJSON stores one feature per occupied slice with a shared `object_id`. Its
polygon vertices use pixel edges with the origin at the top left. The `z` and
`t` properties are zero-based.

UNet and Cross-GOOSE require NumPy-capable Python backend revisions. Their
source changes must be published and JDLL's environment pins updated before
newly installed environments include this support.
