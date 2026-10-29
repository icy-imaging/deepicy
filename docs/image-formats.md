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

UNet and Cross-GOOSE require NumPy-capable Python backend revisions. Their
source changes must be published and JDLL's environment pins updated before
newly installed environments include this support.
