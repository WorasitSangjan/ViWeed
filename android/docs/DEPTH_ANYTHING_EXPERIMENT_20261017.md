# Depth Anything local experiment (2026-10-17)

## Decision and implementation

User approved using the Depth Anything project to investigate depth for future
weed height/volume estimation. The supplied website is the original project:
https://depth-anything.github.io/. Its official repository links to the authors'
V2 implementation. We use that implementation's **Small outdoor metric model**,
not the relative-depth demo, for a first bounded local experiment.

This is a computer-side research runner, not an Android feature or a replacement
for the current area estimator. It does not change YOLO, tracking, calibration,
green extraction, saved results, chemical guidance or volume. No vineyard data
was uploaded; network access was used only to obtain public code and weights.

Files:

- `tools/depth_research.py`: prepare pinned assets, run selected original images,
  export aligned raw float32 predictions, previews and a structured report.
- `tools/research/depth_research_requirements.txt`: tested Python dependencies, separate
  from Android/Gradle. Python 3.11 was used for the actual runs.
- `tools/test_depth_research.py`: seven offline wrapper tests.

The upstream code and 99,221,808-byte checkpoint are cached under
`build/depth_anything_research/`. Nothing was added to Android assets or the APK.
No dependencies were installed into the existing model-export environment; its
already-installed PyTorch/OpenCV packages were sufficient for the local trial.

## Pinned provenance

- Repository: https://github.com/DepthAnything/Depth-Anything-V2
- Commit: `a561b849ebae10a6f5ef49e26c83cbbcd36c71bf`.
- Implementation: `metric_depth/depth_anything_v2/dpt.py`.
- Model: `depth-anything/Depth-Anything-V2-Metric-VKITTI-Small`.
- Model revision: `c725b8589bdf6ab04072cab74c0467830db80d6d`.
- Checkpoint SHA-256:
  `9203e538d35255c90dda4b7fedb47ff33fe725497bcca3b1e53b3a65ee63f0cb`.
- Model card license: Apache-2.0 (Small model only; do not generalize to all
  larger Depth Anything checkpoints).
- Encoder vits, features 64, output channels 48/96/192/384, max depth 80 m.
- Official metric documentation:
  https://github.com/DepthAnything/Depth-Anything-V2/tree/main/metric_depth
- Model metadata/checksum source:
  https://huggingface.co/api/models/depth-anything/Depth-Anything-V2-Metric-VKITTI-Small/revision/c725b8589bdf6ab04072cab74c0467830db80d6d?blobs=true

`prepare` verifies the source commit, tracked-file cleanliness and exact weight
checksum. Existing mismatched weights are rejected, not overwritten. `run`
also verifies assets and rejects an existing output directory. Torch loads the
trusted pinned checkpoint with `weights_only=True` and strict key matching.

The wrapper uses upstream resize/normalization functions and interpolation.
It explicitly honors CPU/MPS/CUDA selection instead of using upstream's
automatic input-device choice when a different device was requested. No model
architecture, preprocessing constants, weights or depth rescaling were changed.

## Actual trial and evidence

Input: original source-frame extracts 1, 104 and 312 from the previously audited
`import_20260831_231130.mp4`, each 1080 x 1920. Saved boxes/IDs are used only for
visualization and predicted box-depth summaries, not new detection/tracking.
The runner does not read/export GPS or use the disputed height/tilt/FOV as
calibration. Inputs are full source frames, NOT cropped/annotated mask images.

The model input was 1 x 3 x 924 x 518. Raw predictions are interpolated back to
1080 x 1920. Every output pixel was finite and positive in the tested frames.
Seven offline wrapper tests passed; a floating-point interpolation assertion
uses a numerical tolerance, not bit equality or a physical-accuracy claim.

The wrapper exactly matched the official `infer_image` output on frame 1 on
MPS (maximum absolute difference 0). CPU execution also passed on that frame;
CPU/MPS max absolute difference was 0.00002956 m. These are implementation
comparisons, NOT evidence of micrometre-level real depth accuracy.

Results on this Mac's MPS backend after warmup:

| Frame | Prediction time | Median predicted scene depth |
| --- | --- | --- |
| 1 | 0.0505 s | 5.398 m |
| 104 | 0.0477 s | 5.305 m |
| 312 | 0.0467 s | 5.747 m |

Timing includes preprocessing, transfers, inference and output interpolation,
but excludes model loading, warmup, file IO and preview rendering. A single CPU
frame took 0.227 s after warmup. These are descriptive desktop trials, not a
controlled GPU speedup study, full-video latency or Android throughput promise.

The predicted 5-6 m scene medians are a warning against trusting metric scale
under our current close-ground mounting assumptions. The original recording's
geometry is still unconfirmed, so this is NOT a measured error or ground truth.
The outdoor model was trained for Virtual KITTI scenes, not validated for this
under-vine close-range/leaf-height application. Do not multiply depths to force
a preferred weed-area result or call box-depth medians plant heights.

The first preview run used a fixed 0-5 m display range and saturated much of the
scene. A second run uses fixed 0-20 m colours to reveal structure. Raw predictions
were not rescaled or corrected. Preview colour is only a visualization; use the
float32 `.npy` files for analysis, never recover metres from PNG colours.

Evidence retained in docs:

- `depth_anything_trial_20261017.json`: three-frame MPS trial, 0-20 m display.
- `depth_anything_wrapper_parity_20261017.json`: official-function comparison.
- `depth_anything_cpu_smoke_20261017.json`: one-frame CPU smoke test.

Raw arrays and previews:
`build/depth_anything_research/runs/vineyard_20261017_display20/`.
Original 0-5 m previews are retained in the adjacent `vineyard_20261017/` run.
Build-cache assets can be removed by Gradle clean; archive raw research outputs
outside build before manuscript submission. Pinned docs/reports remain in docs.

## Reproduce

From the Android project root, using the already available environment:

```sh
.model-export-venv/bin/python tools/depth_research.py prepare
.model-export-venv/bin/python tools/depth_research.py run \
  --audit-report docs/area_mask_audit_1792045015240_20261015.json \
  --image-dir build/area_audit_20261015 --frames 1 104 312 \
  --device auto --display-max-meters 20
.model-export-venv/bin/python -m unittest discover -s tools -p test_depth_research.py -v
```

Without these audit extracts, provide original images with `--images image1.jpg
image2.jpg` instead of `--audit-report`. A fresh output directory is chosen by
default. CPU can be selected explicitly; unsupported GPU failures are reported,
not silently relabeled as a successful GPU run. Raw sources/results are not
overwritten. The bounded tool accepts at most 50 frames, not a full long video.

For a clean machine, create a Python 3.11 virtual environment under build and
install `tools/research/depth_research_requirements.txt` there. Do not install the full
upstream Gradio/UI dependencies just to run this wrapper. After preparing assets,
inference itself is local and does not need a network connection.

## Next validation, not implemented

1. Collect a short controlled vineyard recording with the real mounting
   height/settings and ruler measurements for identified weeds. These are
   development references, not a new requirement to measure every weed per row.
2. Compare predicted depth against measured references; distinguish camera-axis
   depth from radial range and vertical height. The upstream point-cloud example
   treats depth as camera Z and still requires focal lengths/intrinsics.
3. Investigate weed-only masks/points and a local ground plane with verified
   effective video intrinsics before estimating height above ground. A box
   contains soil, grapes and gaps; depth does not provide semantic segmentation.
4. Assess thin leaves, shadows, grapes, occlusion and frame-to-frame consistency.
   If needed, compare a separately pinned close-range/indoor model or calibrate/
   fine-tune with real field data; do not claim the outdoor model is already best.
5. Validate height/area before any canopy-volume proxy. Visible depth alone
   cannot recover hidden foliage or true material volume/biomass/chemical dose.
6. Only after accuracy checks, evaluate an Android-compatible export, model
   licensing, memory and speed alongside YOLO on real low/high-spec phones.

AI account connections, user-owned Colab and second-stage guidance remain their
separate preserved roadmap items. This experiment implements none of them.
