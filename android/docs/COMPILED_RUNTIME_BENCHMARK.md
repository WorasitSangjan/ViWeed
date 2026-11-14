# Isolated LiteRT GPU benchmark

Historical experiment. The subsequent integration passed continuous-frame
regression checks and is now enabled; see `GPU_RUNTIME_INTEGRATION.md` for the
implementation, measured end-to-end speed and remaining device-test limits.

Tested 2026-10-13 on Samsung SM-S928U1, Android SDK 36. The installed ViWeed
production runtime, model asset, sampling, tracking and area calculation were
not changed. Temporary applications and fixtures were used for this experiment.

## Inputs and validation

- Original YOLO26s 960 FP32 model and the previously generated same-weights
  NHWC batch-one attention export. No retraining or resolution reduction.
- Original SHA-256: `16c0d7c72b165fd870745b357ca6bb224ecd65fdd210ec50f04520fa7606778a`.
- Candidate SHA-256: `5c8c317a8e7a0810add13f9108ac84971fdafbd0a3ccdf2adc829a69b9e7d150`.
- Five prepared frames from the existing 97.289-second real video: 0.972,
  9.728, 24.322, 48.644 and 72.966 seconds. Identical normalized pixels,
  with NCHW-to-NHWC reordering for the candidate.
- Two warmups and two timed rounds per setting. GPU precision explicitly FP32.
- LiteRT timings include host-to-device writes, execution, completion and output
  reads. Decoding, preprocessing, NHWC reordering and Kotlin postprocessing are
  excluded. These are not complete video-processing timings.
- Outputs were decoded by the **existing production Kotlin decoder** in
  `InferenceBenchmarkTest.compareCompiledRuntimeOutputs`. Every successful
  configuration matched all ten comparisons: same detection counts and classes,
  matched box IoU >= 0.99 and confidence difference <= 0.005.
- Detection counts per prepared frame: 2, 2, 2, 7, 3.
- Android thermal status was 0 before and after each successful run.

## Results

| Runtime / model / requested backend | Mean per-frame time | Detection mismatches |
| --- | ---: | ---: |
| Existing TFLite 2.17 / original / CPU | 1209.77 ms (median 1164.09) | 0 / 10 |
| LiteRT 2.3 / original / CPU | 1151.13 ms | 0 / 10 |
| LiteRT 2.3 / original / GPU automatic | Compilation failed | Not run |
| LiteRT 2.3 / candidate / CPU | 1146.04 ms | 0 / 10 |
| LiteRT 2.3 / candidate / GPU automatic | **58.60 ms** | **0 / 10** |
| LiteRT 2.3 / candidate / GPU OpenGL | 110.50 ms | 0 / 10 |

The automatic GPU run loaded OpenCL and delegated all 486 candidate nodes into
one LITERT_CL partition. The original export still contained GPU-incompatible
operations. CPU runtime changes alone provided no compelling speed improvement.
The automatic candidate GPU run was approximately 19.6x faster than the newer
runtime's candidate CPU run. This does **not** establish a 19.6x full-video gain.

Detailed measurements and canonical output checks:
`compiled_runtime_benchmark_20261013.json`.

## Integration Gate

Do not enable this experiment in production yet. Five non-contiguous frames are
insufficient to validate tracking, accumulated counts or area estimates.

Before shipping:

1. Integrate the new runtime behind a Java boundary or a compatible Kotlin
   toolchain. LiteRT 2.3 Kotlin metadata is 2.4; the current Kotlin compiler is
   2.2. The test module uses Java and does not upgrade the main app's toolchain.
   The documented LiteRT 2.2 GPU Maven artifact was not available in the checked
   Google/Maven Central repositories; do not silently combine mismatched versions.
2. Keep the original model as a CPU fallback; avoid packaging old and new
   TensorFlow Lite classes/native libraries together.
3. Run representative continuous videos at Fast, Standard and High. Compare
   boxes, track IDs, new/continuing flags, accumulated counts and area results.
4. Measure full-video elapsed time, memory, initialization overhead, temperature,
   cancellation and CPU fallback on unsupported/failing GPU devices.

No whole-video tracking equivalence or other-phone compatibility claim has been
made from this test. User videos and saved analyses were not modified.

## Reproduction

Build the opt-in module with `-PincludeRuntimeBenchmark=true`; normal builds do
not include it. The default benchmark runtime version is 2.3.0.

- `InferenceBenchmarkTest.compareSameRealVideoFrames`, with `profileOnly=true`
  and `exportInputs=true`, prepares the baseline fixture on the phone.
- `tools/run_compiled_runtime_benchmark.py` installs the isolated test app,
  transfers fixtures into app-private files, runs the comparisons and collects
  binary outputs into `build/compiled_runtime_benchmark/`.
- `tools/compare_compiled_runtime_outputs.py` checks those outputs using the
  main app's test APK and saves the JSON report above.

Official API reference: https://developers.google.com/edge/litert/android
