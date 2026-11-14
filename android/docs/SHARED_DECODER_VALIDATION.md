# Shared video decoding

Tested 2026-10-12 on Samsung SM-S928U1 (Android SDK 36), using the existing
97.289-second imported video. User videos and saved analyses were not changed.

## Implementation

- Reuse the existing forward MediaCodec decoder for both detection RGB frames
  and tracking luma frames. Preserve the nearest-frame selection, rotation,
  sampling schedule and every intermediate motion sample.
- Convert YUV planes using pooled native OpenCV buffers, with the integer
  luminance/chroma conversion used by Android's libyuv frame reader. The earlier
  mathematically equivalent floating-point conversion was rejected because
  pixel rounding changed detections and reordered some track labels.
- Respect crop offsets, plane positions, row/pixel strides, BT.601/BT.709 and
  full/limited range. Unsupported layouts, unknown colour metadata and HDR
  fall back to the original reader rather than guessing a conversion.
- Compare the first optimized RGB frame with the platform reader, once per
  analysis. If it differs, use platform RGB extraction for the rest of that
  video. This check is conservative, but does not prove all later frames match
  for every decoder or dynamic stream format.
- Leave YOLO26s 960, confidence 0.10, quality sampling rates, tracking/counting
  rules and area/volume equations unchanged. The model SHA-256 is still
  `16c0d7c72b165fd870745b357ca6bb224ecd65fdd210ec50f04520fa7606778a`.

## Accuracy Regression Checks

Six frames spanning 0 to 72.966 seconds had exactly identical RGB pixels,
tracking pixels and postprocessed model detections. A separate approximately
four-second clip near 24 seconds was processed through both pipelines at Fast,
Standard and High quality, including annotated-video export.

For all 44 detection frames (9 Fast, 13 Standard, 22 High), the saved diagnostics
had exactly identical detection boxes, confidences, class labels, numeric track
IDs, new/continuing flags and running counts. The tests also verify increasing
scheduled times, consistent physical identities and readable annotated output.
This proves a regression comparison against the existing algorithm on this
fixture, not ground-truth counting accuracy or universal phone compatibility.

93 unit tests and both on-phone SharedDecoderTest cases passed. The unit tests
cover colour/range conversion and padded/interleaved plane sampling with odd
crop offsets. The first-frame rejection path was also exercised during the
earlier conversion experiments.

## Timing

One paired run per quality, same clip and unchanged model. All numbers are
seconds; decode includes the one-time compatibility check in the shared path.

| Quality | Original Decode | Shared Decode | Original Total | Shared Total |
| --- | ---: | ---: | ---: | ---: |
| Fast | 2.198 | 0.776 | 15.765 | 15.172 |
| Standard | 4.243 | 1.207 | 28.260 | 28.297 |
| High | 7.731 | 1.915 | 52.617 | 46.347 |

Decode time decreased about 65%, 72% and 75%, respectively. Overall timing
varied: about 4% faster at Fast, essentially unchanged at Standard and 12%
faster at High. The model/preprocessing stage drifted considerably during the
run; thermal state was not recorded in this comparison. Do not extrapolate
these totals to a five-minute video or promise a fixed end-to-end speedup.
The neural network remains the main bottleneck.

The verified shared path is enabled by default. The original path is retained
for automatic fallback and controlled comparisons (`useSharedDecoder = false`).
Raw comparison records: `shared_decoder_frames_20261012.json` and
`shared_decoder_pipeline_20261012.json`.

Conversion reference: [libyuv integer matrices](https://chromium.googlesource.com/libyuv/libyuv/+/refs/heads/main/source/row_common.cc).
Android integration: [ColorConverter](https://android.googlesource.com/platform/frameworks/av/+/master/media/libstagefright/colorconversion/ColorConverter.cpp).
