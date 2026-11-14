# ViWeed processing improvement history

Recorded 2026-10-13 (project date, America/Los_Angeles). This is the master
project record for later manuscripts and presentations. Preserve the linked
raw reports; append future experiments instead of replacing historical results.
The history distinguishes implemented changes, unsuccessful experiments and
pending validation. It is not a claim that every stage improved accuracy.

## Main finding

For one 97.289-second, 1080x1920 video on a Samsung SM-S928U1 (Android SDK 36),
Fast-quality processing took **431.80 seconds on the CPU reference**, **122.05
seconds after GPU integration**, and **80.95 seconds after reusable input
preparation**. The final recorded run was approximately **5.33x faster** than
the CPU reference, an **81.25% reduction in elapsed time**.

These are historical runs, not a repeated randomized comparison. Thermal state,
runtime warmup and device load can affect timings. The CPU reference already
included sequential tracking and shared decoding; it is not the earliest
unoptimized app. Do not multiply component speedups together.

## Development chronology

### Earlier counting/decoder work: recorded before the current GPU integration

We introduced feature-motion tracking between detector samples to connect
stationary weeds seen by a moving camera. Intermediate motion samples were no
more than 100 ms apart on frames downscaled to a 480-pixel longest side. Source
frames were then decoded sequentially with MediaExtractor/MediaCodec instead
of repeatedly seeking compressed video sections for motion estimation.

For 31 motion samples over source seconds 29-32, tracking plus decoding took
9,714.8 ms with random extraction versus 1,591.3 ms with sequential decoding
(approximately 6.1x faster for that component). This used a different reviewed
source, `Weed_VDO_5/20250801_083355.mp4`; it is not a cumulative timing stage
of the later full-video benchmark. The precise experiment date is not recorded
in the available counting note. v18 later handled partial/full plant box-size
changes while keeping the sequential reader from v17.

Evidence and limits: [counting validation](COUNTING_VALIDATION.md). The tracking
timing is retained there as a historical summary; a standalone raw timing
report is not in the current `docs/` evidence collection. Treat it as supporting
development history, not a separately verified publication result yet.

### 2026-10-12: profile the CPU bottleneck

Five real-video frames were decoded and prepared once, then reused for timed
model invocation: two warmups followed by two rounds over the five frames.
CPU thread counts and explicit XNNPACK settings produced approximately
1,156-1,160 ms per prepared frame, with no useful improvement (under 1%).
The default runtime already delegated much of the network to XNNPACK.

The original TensorFlow Lite 2.17 GPU delegate could not initialize this model,
despite the device passing its compatibility check. Operator/tensor-layout
support, not simply the presence of GPU hardware, blocked that approach.
We did not ship that failed delegate configuration.

Three FP32 same-weights mobile export experiments retained the trained
one-to-one head and moved its selection outside the graph. CPU detection
comparisons passed, but the older GPU path still failed. The best measured CPU
change was approximately 1.2%, insufficient to replace the production model.

Evidence: [CPU and export investigation](INFERENCE_BENCHMARK.md),
[CPU measurements](inference_benchmark_20261012.json),
[mobile candidate measurements](inference_mobile_candidate_20261012.json).

### 2026-10-12: share detection and tracking video decoding

The sequential decoder was reused for tracking luminance and selected RGB
detection frames. Pooled OpenCV conversion buffers avoided repeated colour
allocations. Conversion accounted for rotation, crop/strides and colour range.
An earlier floating-point conversion was rejected because rounding changed
detections; the final integer conversion matched the platform pixels on the
tested frames. Unsupported formats and a first-frame pixel mismatch retain
the original RGB reader as a fallback.

| Quality, same short clip | Original decode (s) | Shared decode (s) | Original total (s) | Shared total (s) |
| --- | ---: | ---: | ---: | ---: |
| Fast | 2.198 | 0.776 | 15.765 | 15.172 |
| Standard | 4.243 | 1.207 | 28.260 | 28.297 |
| High | 7.731 | 1.915 | 52.617 | 46.347 |

Decode reductions were approximately 65-75%, but overall gains were smaller
and Standard was essentially unchanged. This was one paired run per quality;
thermal status was not recorded. Forty-four sampled frames had identical
boxes, confidences, classes, track IDs and running counts in the comparison.

Evidence: [shared decoder validation](SHARED_DECODER_VALIDATION.md),
[frame comparisons](shared_decoder_frames_20261012.json),
[pipeline comparisons](shared_decoder_pipeline_20261012.json).

### 2026-10-13: isolate and validate a newer GPU runtime

An isolated Java test module evaluated Google LiteRT 2.3 CompiledModel without
changing the installed production pipeline. The GPU-compatible batch-one,
NHWC FP32 export retained the original trained YOLO26s weights, 960-pixel input
and one-to-one detection head. No retraining, quantization or smaller model was
used. Kotlin retained the original two-stage top-k and suppression semantics.

| Prepared-frame setting | Mean invocation time (ms) |
| --- | ---: |
| LiteRT 2.3, candidate CPU | 1,146.04 |
| LiteRT 2.3, candidate GPU automatic/OpenCL | 58.60 |
| LiteRT 2.3, candidate GPU OpenGL | 110.50 |

Automatic GPU processing was approximately 19.6x faster than candidate CPU
invocation for these prepared frames. It delegated all 486 candidate nodes to
one OpenCL partition. The original export still failed GPU compilation.
All ten successful frame comparisons per configuration matched classes/counts,
box IoU >= 0.99 and confidence difference <= 0.005.

This timing includes tensor writes, execution/completion and output reads. It
excludes video decoding, preparation, layout reordering and postprocessing.
**It must not be described as a 20x whole-video speedup.**

Evidence: [isolated GPU experiment](COMPILED_RUNTIME_BENCHMARK.md),
[raw runtime comparisons](compiled_runtime_benchmark_20261013.json).

### 2026-10-13: integrate GPU execution with same-frame CPU fallback

The Java `inference-runtime` library isolated LiteRT's newer Kotlin metadata
from the application's existing Kotlin compiler. Production now prefers GPU
FP32; the original export remains the CPU fallback. A reported GPU execution
failure releases GPU resources and retries the same frame on CPU, without
skipping it or resetting the tracker. Native process crashes/OS kills cannot
be recovered by this Java fallback.

Old TFLite 2.17 runtime dependencies were replaced with LiteRT 2.3 to avoid
duplicate runtime classes. Model resolution, confidence (0.10), detection
sampling, tracking rules and area/volume equations were retained. No cloud
service was added. An API 26 extraction fallback was also added.

Continuous pipeline validation included two four-second source sections at
Fast/Standard/High and the complete source at Fast: 285 sampled frames per
pipeline. The full Fast run improved from 431.80 to 122.05 seconds (3.54x).

Evidence: [GPU integration](GPU_RUNTIME_INTEGRATION.md),
[CPU reference](gpu_pipeline_baseline_20261013.json),
[GPU comparison](gpu_pipeline_validation_20261013.json).

### 2026-10-13: reuse model input buffers

A video-scoped preprocessor now reuses letterbox bitmap, pixel array,
normalized FloatArray and direct tensor buffer. A bulk FloatBuffer write
replaces millions of individual float writes; RGB division by 255, resize
filtering and coordinate mapping remain unchanged. The cache closes after
processing, with a best-effort one-shot preparation fallback on allocation
failure. Decoder-owned source bitmaps are not recycled by preparation.

Twenty interleaved real-frame comparisons after warmup measured 110.81 ms
original versus 11.79 ms reusable preparation (9.40x for this component).
Input tensor bytes and mapping metadata were identical. Tests also covered
both tensor layouts and five changing image sizes per layout.

The same 285-frame pipeline comparison passed again. The full Fast video took
80.95 seconds. Its 33.67% lower elapsed time than the earlier GPU run is a
historical observation, not an isolated attribution solely to preparation.

Evidence: [input preparation validation](INPUT_PREPARATION_OPTIMIZATION.md),
[interleaved preparation timings](input_preprocessor_benchmark_20261013.json),
[final pipeline comparison](pooled_input_pipeline_validation_20261013.json).

## Comparable end-to-end results

Subsequent counting work is a separate v19 correction based on user-reviewed
identities in a different 83-second video; see
[counting correction history](COUNTING_USER_REVIEW_20261013.md). It intentionally
changes some counts/IDs. The speed comparisons below used v18 and remain
historical evidence, not current v19 accuracy or performance guarantees. Future
GPU parity comparisons need a corresponding current CPU reference.

Source: `import_20261011_170713.mp4`, 97.289 seconds, 1080x1920. Device:
Samsung SM-S928U1, SDK 36. The two short sections start at 24 and 48 seconds.
Fast/Standard/High target approximately 2/3/5 detector samples per second;
endpoint and remuxed-section duration affect the exact counts below.
Current caps are 300/900/1,500 detector samples for Fast/Standard/High;
none bound the full Fast fixture's 195 samples. Longer videos can have a lower
effective sampling rate when a cap is reached.

| Case | Frames | CPU reference (s) | GPU (s) | GPU + pooled input (s) |
| --- | ---: | ---: | ---: | ---: |
| 24 s section, Fast | 9 | 14.83 | 8.31 | 6.17 |
| 24 s section, Standard | 13 | 22.05 | 8.81 | 5.84 |
| 24 s section, High | 22 | 40.42 | 12.35 | 7.60 |
| 48 s section, Fast | 9 | 19.42 | 8.14 | 6.19 |
| 48 s section, Standard | 14 | 30.93 | 9.93 | 7.18 |
| 48 s section, High | 23 | 49.10 | 12.95 | 8.68 |
| Full video, Fast | 195 | **431.80** | **122.05** | **80.95** |

Elapsed timers cover the analysis call and a small amount of output/diagnostic
inspection before the timestamp is recorded. They exclude UI navigation, user
input and source-video remux preparation. They are pipeline benchmark timings,
not stopwatch measurements of the complete user interaction.

All three recorded full-video outputs contained 224 counted tracks (107 monocot,
117 dicot), estimated area 8.8995382612 m2 and estimated volume 1,215,519 cm3.
These values demonstrate preserved output, **not known true weed counts, area
or volume**. Different detection qualities can produce different counts; no
cross-quality accuracy equivalence was established.

Synthetic shared calibration exercised the geometry: camera height 1.2 m,
downward tilt from horizontal 55 degrees, row length 30 m, HFOV 53 degrees,
VFOV 41 degrees. It was a regression fixture, not measured field calibration.

## Remaining bottleneck

| Final full Fast run component | Seconds |
| --- | ---: |
| Selected-frame decoding | 15.67 |
| Intermediate motion decoding/tracking | 37.51 |
| Input preparation | 3.26 |
| Model execution | 14.44 |
| Postprocessing / box mapping | 1.47 |
| Counting, including green-area estimation | 4.58 |
| Annotated video export | 1.14 |
| Setup/teardown and other unassigned time | 2.88 |

The original `inference` diagnostic aggregates preparation, model execution
and postprocessing; never add it to those three subfields. Tracking includes
intermediate decoder work, and the counting timer includes other work beyond
area estimation. There is no isolated area-only timing for this full run.
Motion tracking is now the largest measured component. Separating area into
another pass was not implemented and would not address that main bottleneck.

## Validation and reporting limits

- Detector comparisons: equal detection counts/classes, matched box IoU >= 0.99
  and confidence difference <= 0.005. Track-ID correspondence and new/continuing
  flags, timestamps and running counts were checked across sampled frames.
- Final area and volume matched exactly in saved cases, although automated
  numeric assertions allowed a tolerance. Raw reports preserve actual values.
- First/last annotated frames were readable. Default GPU + pooled preparation,
  initialization fallback and safe Java execution-failure CPU retry passed.
- 93 unit tests and app/runtime-library lint passed; lint had existing warnings.
- Thermal status is recorded for the whole validation suite, not each full-video
  run: CPU 0 -> 0, GPU 0 -> 2, final GPU + pooled 0 -> 1. Battery/power state and
  detailed temperature, peak RAM and energy consumption were not controlled.
- The available memory report is an isolated active-model snapshot, not final
  pooled-pipeline peak memory or evidence of reduced RAM consumption.
- Native driver failures, memory-exhaustion recovery, cancellation and other
  phone models were not comprehensively validated. Full Standard/High long-video
  timings and counting ground truth remain pending.
- Area is approximate ground-projected green cover, affected by track errors,
  camera geometry and green non-weed material. Volume uses assumed plant height.
  Acceleration does not solve these measurement limitations.

## Reusable manuscript wording

### Methods draft

"The Android pipeline was optimized without retraining the detector or reducing
the 960-pixel input resolution. Optimizations included sequential/shared video
decoding, a GPU-compatible FP32 export of the same trained YOLO26s weights using
LiteRT 2.3, and reusable model-input buffers. The original model was retained for
CPU fallback. Confidence threshold (0.10), detection schedules and counting and
area-estimation rules were preserved during the GPU and input-buffer comparisons.
Regression validation compared detections and track continuity against the CPU
reference on two short clips at three sampling qualities and one complete video
at Fast quality. These comparisons assessed output preservation rather than
ground-truth detection, counting or area accuracy."

### Results draft

"On a Samsung SM-S928U1, the recorded processing time for one 97.289-second
1080x1920 video at Fast quality decreased from 431.80 s with the CPU reference
to 122.05 s after GPU integration and 80.95 s after reusable input preparation.
The final observed speedup relative to the CPU reference was 5.33-fold (81.25%
lower elapsed time). Counts and estimated area/volume matched the reference in
the evaluated cases. Measurements were descriptive single-device historical
runs, with differing thermal conditions; repeated multi-device experiments are
needed to establish generalizable performance."

Do not describe this as full-frame-rate real-time detection, a 20x overall
speedup, improved counting accuracy, measured plant volume, or all-phone support.

## Presentation outline

1. Problem: a 97-second video required about 7 min 12 s on the CPU reference.
2. Investigation: thread tuning did not help; the original GPU export failed.
3. Changes: shared decoding, compatible FP32 GPU execution and reusable buffers.
4. Result: full Fast processing 431.80 -> 122.05 -> 80.95 s; same tested outputs.
5. Boundary: one phone/fixture, historical timings; counting accuracy still needs
   labeled validation, and area depends on calibration/green contamination.
6. Next: benchmark budget/different-brand phones; label counting-error clips;
   keep speed and accuracy evaluations separate.

Suggested figure: three bars for the full Fast timings above, with phone, video
duration/resolution, quality and "descriptive historical runs" in the caption.
Keep component-only improvements in a separate figure or clearly labeled inset.

## Evidence, identity and reproduction

Original model SHA-256:
`16c0d7c72b165fd870745b357ca6bb224ecd65fdd210ec50f04520fa7606778a`.
GPU-compatible export SHA-256:
`5c8c317a8e7a0810add13f9108ac84971fdafbd0a3ccdf2adc829a69b9e7d150`.
The source-video hash and historical Git commit IDs are not in these reports;
recover/preserve the source and archive versioned code before publication.

Implementation: `VideoFrameAnalyzer.kt`, `TrackingFrameReader.kt`,
`VideoColorConverter.kt`, `YuvColorTransform.kt`, `ModelInputPreprocessor.kt`,
`WeedModel.kt` and `inference-runtime/.../InferenceBackend.java`.
Validation: `SharedDecoderTest`, `InferenceBenchmarkTest`,
`RuntimePipelineTest`, `ModelInputPreprocessorTest` and counting replay tests.
Runners: `tools/run_compiled_runtime_benchmark.py`,
`tools/run_gpu_pipeline_validation.py`, `tools/run_input_preparation_validation.py`
and `tools/run_gpu_final_smoke.py`. On-phone tests need the original source and
test APKs; they run on the connected phone and can take several minutes.

For manuscript tables, first regenerate and validate the existing metrics
without running the phone or modifying any raw reports:

```sh
python3 tools/summarize_processing_history.py
```

Output: [derived metrics and raw-report checksums](processing_improvement_metrics_20261013.json).
Future work should repeat runs after warmup, control power/thermal conditions,
report variation and test multiple devices and longer videos. Maintain this
record as project memory; it does not imply automatic recall in unrelated chats.

## Area calibration validation: 2026-10-14

After provisional acceptance of counting v19, area geometry and calibration
validation were tightened without changing model execution, GPU/input-buffer
settings, detection schedules or the counting algorithm. See
[area calibration validation](AREA_CALIBRATION_VALIDATION_20261014.md) and
[raw device checks](area_calibration_validation_20261014.json).

This is a separate measurement-correctness update, not another demonstrated
processing speedup. Exact ideal-ground pixel-row integration, normalized
near-horizon guards and original-camera FOV ownership are now covered by tests.
The six short calibration cases preserve detections and counts, and the seven
accepted counting relationships still pass. Historical timing/parity reports
above remain evidence for their original versions; do not overwrite or relabel
them as area-v2 results. Physical field-area accuracy remains unvalidated.

## Denser sampling and selectable units: later 2026-10-14

At the user's request, new Fast/Standard/High sampling targets became 3/5/8 fps,
with 900/1500/2400-frame caps. Confidence 0.10, model/backend/buffer settings
and counting v19 are unchanged. This increases model observations/work, not
another model-speed optimization. Historical speed/parity reports retain their
original sampling schedules and cannot predict the denser settings' latency.

Saved-video Edit setup gained effective horizontal/vertical FOV inputs. US
units are the default, with a persisted metric alternative and canonical metric
storage. See [setup/units/rates](SETUP_UNITS_QUALITY_20261014.md) and
[raw device checks](quality_units_validation_20261014.json).
All 120 unit tests and seven Android tests passed. The positive short fixture
produced 9/11/7 reported weeds at Fast/Standard/High, respectively: differences
need ground-truth review, not an assumption that the denser option is always
more accurate. The seven historically reviewed counting relationships still
pass in their fixed-timestamp replay. Physical accuracy and multi-device/high-rate
long-video benchmarking remain pending.

## Camera editing and control theme: later 2026-10-14

The units selector became compact/inline with explicit green styling, and
camera/phone dropdowns now use the same palette. Saved-video setup offers a
confirmed current-phone camera query or original-phone presets, preserving
video mounting/GPS data and unrelated capture setup. See
[camera edit/theme validation](CAMERA_EDIT_THEME_20261014.md).
The detection schedules, confidence, GPU execution, counting v19 and area math
were not changed in this refinement. Fast-first guidance for slower phones is
now in Detection Setup; actual lower-spec performance/accuracy still needs tests.

## Area representative selection: 2026-10-17

At the user's request, area v3 replaces latest-five sampling with a median of
up to five higher-confidence, edge-safe measurements for each existing track.
Clipped observations cannot overwrite eligible measurements. Edge-only tracks
now explain incomplete area rather than contributing an unverified partial
plant footprint to a complete total. No detector, counting v19, geometry,
green-threshold, sampling schedule or original calibration change was made.

Read-only replay of 275 saved observations reproduced the original 0.6328374 m2
exactly under v2 selection. Seventeen of 97 tracks lack eligible edge-safe views
under v3. For the same 80 eligible tracks, old/new diagnostic subtotals were
0.4637192 / 0.4773545 m2; neither is a whole-video result. This is a measurement
selection/uncertainty update, NOT demonstrated physical accuracy improvement
or another inference speedup. Confidence is not a sharpness/completeness test.

See [selection rules, limitations and tests](AREA_SAMPLE_SELECTION_20261017.md),
[raw replay](area_selection_replay_20261017.json) and
[calibration pipeline checks](area_selection_pipeline_20261017.json).
All 168 unit tests, builds and lint passed. No extra decoding/model execution
was added to normal detection. Historical performance evidence above retains
its original area rules; do not relabel old reports as area-v3 measurements.
Seven selected Android tests also passed, including six calibration cases,
positive synthetic selected area, red incomplete-view status/persistence and
all seven previously reviewed identity relationships. Installation preserved
saved analyses; physical field-area validation remains pending.

## Local depth investigation: later 2026-10-17

User approved using Depth Anything for a separate depth/height investigation.
Pinned the authors' V2 Small outdoor metric implementation and checkpoint;
ran three original 1080x1920 source frames on this Mac's MPS backend and one on
CPU. The wrapper matched official inference exactly on the checked MPS frame.
Seven offline wrapper tests passed. Code, SHA-256, image hashes, software versions,
timings and caveats are recorded in
[depth experiment](DEPTH_ANYTHING_EXPERIMENT_20261017.md) and
[raw desktop trial](depth_anything_trial_20261017.json).

Observed warmed prediction times were 0.047-0.051 s per tested frame on the Mac,
not Android inference, full-video latency, an end-to-end speedup or a controlled
hardware benchmark. Predicted scene medians were about 5-6 m, a scale concern
under working close-ground assumptions. No field depth accuracy is established.
The experiment does not change YOLO, accepted counting, area-v3 selection, camera
metadata, recommendations or production volume. No field images were uploaded.
Keep this exploratory model evidence separate from mobile performance claims;
physical validation and mobile export/benchmarking remain future work.
