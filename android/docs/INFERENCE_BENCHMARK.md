# On-device inference benchmark

Historical CPU/runtime investigation. Production now uses the validated
same-weights GPU export with CPU fallback; see `GPU_RUNTIME_INTEGRATION.md`.

Tested 2026-10-12 on Samsung SM-S928U1, Android SDK 36, using the existing
97.289-second imported video. No source videos or saved analyses were changed.

## Method

- Same bundled YOLO26s 960 model; SHA-256:
  `16c0d7c72b165fd870745b357ca6bb224ecd65fdd210ec50f04520fa7606778a`.
- Input `[1, 3, 960, 960]`; output `[1, 300, 6]`; confidence threshold 0.10.
- Five actual frames at 0.972, 9.728, 24.322, 48.644 and 72.966 seconds.
- Frames decoded and preprocessed once, then identical input buffers reused.
- Two warm-up runs per setting, followed by two rounds over the five frames.
- Compared postprocessed detections against current settings: same count and
  classes, matched box IoU at least 0.99, confidence difference at most 0.005.
- Repeated the current settings at the end to check timing drift.
- Reported Android thermal status was 0 before and after each setting.

## Results

| Setting | Mean inference time per frame | Mismatched frame comparisons |
| --- | ---: | ---: |
| Current settings | 1158.51 ms | 0 / 10 |
| CPU, 2 threads | 1157.45 ms | 0 / 10 |
| CPU, 4 threads | 1159.69 ms | 0 / 10 |
| Explicit XNNPACK, 1 thread | 1157.62 ms | 0 / 10 |
| Explicit XNNPACK, 2 threads | 1160.10 ms | 0 / 10 |
| Explicit XNNPACK, 4 threads | 1156.03 ms | 0 / 10 |
| Current settings repeated | 1158.18 ms | 0 / 10 |
| GPU, precision loss disabled | Initialization failed | Not run |

The first benchmark pass also measured about 1161 ms per frame across current,
2-thread and 4-thread settings. Explicit XNNPACK does not provide a meaningful
speedup here; the default runtime already delegates 414 of 461 nodes to XNNPACK
in nine partitions. Differences under 1% are not evidence of a useful improvement.

The phone passed the GPU compatibility check, but this model could not initialize
with the TensorFlow Lite 2.17 GPU delegate. Reported incompatibilities include
ADD version 4, INT64 CAST operations, FLOOR_MOD and some tensor shapes. Do not
enable this delegate in production or interpret the failure as lack of a phone GPU.

Frame extraction plus preprocessing averaged 424.17 ms for the five frames.
Those times are separate from the inference timings above. This is a small
inference comparison, not a full-video speed, counting or accuracy validation.

## Decision

Normal inference settings remain unchanged. GPU dependencies are test-only.
The next useful work is operator-level profiling and testing a compatible runtime
or mobile export of the same trained weights, followed by output and end-to-end
video checks. Separately, repeated decoding needs optimization. Area processing
and its all-or-nothing reporting are unchanged by this benchmark.

Detailed measurements: `inference_benchmark_20261012.json`.

## Same-weights mobile export investigation

Three experimental FP32 exports were tested on the same phone and five frames:

1. NHWC input with the original trained one-to-one head, moving the two-stage
   top-k selection into Kotlin. Output is `[1, 18900, 6]`: xyxy plus dicot and
   monocot probabilities. No retraining, resolution reduction, quantization or
   switch to the one-to-many head.
2. Independent attention heads evaluated separately, retaining the trained
   weights. A seeded local PyTorch check returned maximum output difference 0.
3. Explicit batch-one reshapes for rank-two attention matrix operands. A seeded
   local LiteRT check returned maximum output difference 0.

All three matched the original postprocessed detections in the tested CPU runs
using the same IoU/confidence tolerances above. This limited sample does not prove
whole-video accuracy or tracking equivalence. The first export failed GPU
initialization with batch size 4; the latter two failed with batch size 32.
OpenCL library initialization also failed; OpenGL fallback reached the tensor
batch error. A device compatibility flag alone is not enough to enable the GPU.

Final corrected export measurements:

| Setting | Mean model invocation time |
| --- | ---: |
| Original | 1156.11 ms |
| Experimental export, CPU 1 thread | 1148.38 ms |
| Experimental export, CPU 4 threads | 1142.43 ms |
| Experimental export, GPU | Initialization failed |
| Original repeated | 1156.12 ms |

The roughly 1.2% CPU difference is not sufficient to justify replacing the model.
The original bundled model and production CPU settings remain selected. Candidate
models live only in `build/model_candidates/`; GPU libraries remain test-only.

Operator tracing of twelve baseline invocations measured about 1156 ms per
invocation. The top-k selection operators were each below 0.2 ms on average;
the bulk of time was inside delegated network execution, whose individual
operators are not exposed by this trace. Removing selection alone cannot solve
the latency. The private raw trace is not committed or uploaded.

Reproduction tools: `tools/model/export_mobile_candidate.py`,
`tools/model/normalize_attention_batches.py`, `tools/model/inference_profile.pbtxt`, and
`InferenceBenchmarkTest`. Final measurements, including candidate SHA-256:
`inference_mobile_candidate_20261012.json`.

Next investigation: sequential video decoding, and an isolated newer accelerator
runtime test. Do not promise GPU support or change production runtime/model until
that test passes detection parity and a representative whole-video comparison.
Area calculation and its missing-area reporting still require separate work.

Subsequent shared-decoder work is enabled after pixel/detection/counting
regression checks; see `SHARED_DECODER_VALIDATION.md`. The model and CPU
inference settings above remain unchanged.
