# GPU runtime integration

Integrated and installed on Samsung SM-S928U1 on 2026-10-13. Detection now
prefers LiteRT 2.3 CompiledModel GPU execution in FP32, with the original model
retained as a CPU fallback. No cloud service or Internet connection is required.

Follow-up: reusable input preparation is now enabled by default. The subsequent
full Fast run took 80.95 seconds, with matching counting and area results. See
[input preparation validation](INPUT_PREPARATION_OPTIMIZATION.md) for exact-byte
checks, timing breakdown and comparison limits. The table below records the
earlier GPU integration run, before that follow-up optimization.

Pending user instructions for different phone models, iOS planning and counting
accuracy work are recorded in [project follow-ups](PROJECT_FOLLOW_UPS.md).
For research outputs, use the consolidated
[processing history](PROCESSING_IMPROVEMENT_HISTORY.md).

## Architecture

- `inference-runtime` is a Java Android library. Its LiteRT dependencies are
  implementation-only, so their Kotlin 2.4 metadata does not enter the existing
  application's Kotlin 2.2 compile classpath. No Kotlin toolchain upgrade or
  metadata-check suppression was necessary.
- The old TensorFlow Lite 2.17 runtime/GPU dependencies are no longer packaged.
  CPU fallback uses the original model through LiteRT 2.3's Interpreter API.
- Original CPU asset SHA-256:
  `16c0d7c72b165fd870745b357ca6bb224ecd65fdd210ec50f04520fa7606778a`.
- GPU-compatible same-weights asset SHA-256:
  `5c8c317a8e7a0810add13f9108ac84971fdafbd0a3ccdf2adc829a69b9e7d150`.
- Both retain YOLO26s 960, dicot class 0, monocot class 1 and confidence 0.10.
  The logical input remains NCHW; the GPU adapter reorders identical values to
  NHWC. The GPU emits the original one-to-one head's raw predictions, decoded
  by the existing Kotlin two-stage top-k and suppression logic.
- Frame sampling, motion tracking, counting, vegetation masking, area/volume
  equations, calibration metadata and recommendation rules are unchanged.
- Initialization and reported execution failures release GPU resources and
  switch to CPU. An execution failure retries the **same input frame**, with no
  tracker reset or skipped frame. Allocation failures also attempt this fallback.
- Diagnostics identify the actual backend and any fallback reason per frame.
  Buffers are reused within a video and closed with the model afterward.
- Android API 26 now has a full-frame/resize fallback for the API 27 scaled
  frame extraction method; newer devices retain the previous code path.

## End-to-End Validation

Reference results were captured from the installed original TFLite 2.17 app
before the integration build was installed. Two distinct four-second sections
were processed at all three qualities, plus the complete 97.289-second video
at Fast quality. This covered **285 sampled frames**.

| Case | Original CPU | GPU integration |
| --- | ---: | ---: |
| Section at 24 s, Fast | 14.83 s | 8.31 s |
| Section at 24 s, Standard | 22.05 s | 8.81 s |
| Section at 24 s, High | 40.42 s | 12.35 s |
| Section at 48 s, Fast | 19.42 s | 8.14 s |
| Section at 48 s, Standard | 30.93 s | 9.93 s |
| Section at 48 s, High | 49.10 s | 12.95 s |
| Complete video, Fast | **431.80 s** | **122.05 s** |

The complete-video improvement is approximately **3.54x end to end**, not 20x.
The earlier approximately 20x figure was model execution on prepared buffers.
Video decoding, motion tracking, input preparation and export still take time.

All cases passed per-frame timestamp, detection count/class, running count,
new/continuing flag and track-identity correspondence checks. Box IoU was at
least 0.99 and confidence difference at most 0.005. Final class counts matched;
area and volume results matched exactly in the recorded comparisons. First and
last annotated video frames remained readable. GPU execution was explicitly
asserted for every sampled frame, with no silent CPU fallback in the comparison.

Synthetic fixed calibration was used to exercise numeric area calculation.
These tests establish implementation parity, **not real-world area calibration
or ground-truth counting accuracy**. Existing counting limitations and green
non-weed contamination are not fixed by acceleration.

Reports: `gpu_pipeline_baseline_20261013.json` and
`gpu_pipeline_validation_20261013.json`.

## Additional Checks and Limits

- Missing GPU asset: initialization falls back to CPU with matching detections.
- Safe Java staging-buffer fault after a successful GPU frame: the failing
  frame is retried on CPU, with matching detections; subsequent frames remain
  on CPU. No unsafe native-driver fault was injected.
- Default application path explicitly selected GPU and produced readable video.
- Active-model process memory was sampled separately; see
  `gpu_runtime_memory_20261013.json`. It is not a peak or complete device-GPU
  memory measurement.
- Android thermal status was 0 before and after the CPU reference; the GPU
  comparison started at 0 and ended at 2. Sustained workloads can warm/throttle
  the phone; the measured elapsed time already includes that run's behavior.
- 93 unit tests pass; app and runtime-library lint pass with existing warnings.
- Full Standard/High videos, longer recordings, API 26 devices and other brands
  still need device testing. Native driver process crashes/OS memory kills cannot
  be recovered by a Java fallback. Cancellation behavior was not expanded.
- User videos, metadata, saved analyses and phone camera settings were untouched.

Tests: `RuntimePipelineTest`; orchestration:
`tools/run_gpu_pipeline_validation.py` and `tools/run_gpu_final_smoke.py`.
