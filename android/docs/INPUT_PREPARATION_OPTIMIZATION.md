# Reusable model input preparation

Research summary and previous experiments:
[processing improvement history](PROCESSING_IMPROVEMENT_HISTORY.md).

Enabled by default on 2026-10-13. The analyzer keeps video-scoped letterbox,
pixel, normalized-float and direct input buffers, instead of allocating them
again for every sampled frame. RGB normalization uses the same division by
255; a bulk FloatBuffer write replaces millions of individual putFloat calls.
Resize filtering, padding, tensor layout and source-coordinate mapping are
unchanged. Inputs are consumed synchronously before the buffer is reused.

The cache closes when video processing ends. If preparation reports an
OutOfMemoryError, the analyzer closes the cache and retries the same frame with
the original one-shot path, which remains available for the rest of the video.
This is a best-effort fallback, not a guarantee of recovery from memory pressure
or an OS process kill. Frame bitmaps owned by the decoder are never recycled by
the preprocessor; temporary scaled bitmaps are released after preparation.

## Samsung validation

Device: SM-S928U1. Source: the same 97.289-second 1080x1920 imported video used
for the GPU integration tests. GPU FP32, YOLO26s 960 and confidence 0.10 remain
unchanged.

- Byte-for-byte tensor and mapping equality passed for NCHW and NHWC inputs,
  five changing source sizes per layout, including an already model-sized image.
- An interleaved real-frame benchmark compared 20 preparations after warmup:
  original mean **110.81 ms**, reusable mean **11.79 ms**, approximately **9.4x**
  faster preparation. All input bytes matched exactly. Thermal status stayed 0.
- Two four-second sections at Fast, Standard and High, plus the complete video
  at Fast, passed the original CPU-reference comparison across **285 frames**.
  Class counts, track correspondence, timestamps and final area/volume matched.
  GPU execution and reusable preparation were asserted on every frame; first
  and last output video frames remained readable.
- The complete Fast run took **80.95 seconds**, compared with **122.05 seconds**
  in the earlier GPU integration run and **431.80 seconds** for original CPU.
  Those are historical end-to-end comparisons, not interleaved experiments:
  thermal state and runtime warmup can affect the difference. The earlier GPU
  run ended at thermal status 2; the reusable run ended at 1.

Complete reusable-run stage totals:

| Stage | Seconds |
| --- | ---: |
| Decode | 15.67 |
| Motion tracking | 37.51 |
| Input preparation | 3.26 |
| Model execution | 14.44 |
| Output decoding / box mapping | 1.47 |
| Counting, including area estimation | 4.58 |
| Export | 1.14 |

Diagnostic `inference` remains the aggregate of input preparation, model
execution and output decoding. Its three new timing subfields must not be added
to that aggregate again. Stage totals exclude some setup/teardown time.

Motion tracking is now the largest measured component. Reducing its work needs
separate counting-accuracy validation; this update does not reduce tracking
frames, detection samples, model resolution or precision. Moving area work to
a separate pass would not address the main remaining bottleneck.

These checks establish implementation parity, not ground-truth counting or
field-calibration accuracy. Longer recordings, full Standard/High videos and
other devices still need testing. Memory-exhaustion fallback was not deliberately
triggered on the phone.

Reports: `input_preprocessor_benchmark_20261013.json` and
`pooled_input_pipeline_validation_20261013.json`.
Tests: `ModelInputPreprocessorTest` and `RuntimePipelineTest`.
Runner: `tools/run_input_preparation_validation.py`.

After enabling the default, 93 unit tests and app/runtime-library lint passed.
The installed build's default GPU + reusable-input smoke test passed, as did
GPU initialization fallback and same-frame CPU retry after an execution failure.
Test-only fixtures and the test APK were removed; user videos/history were kept.
