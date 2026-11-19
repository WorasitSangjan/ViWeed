# Python tools

Not part of the app. Run from `android/` with the venv: `.model-export-venv/bin/python tools/<folder>/<script>.py --help`
(install with `uv pip install --python .model-export-venv/bin/python -r tools/requirements.txt`).
Defaults read the source weights from `../shared/model/` and data from `../data/`.

| Folder | What it is for | Scripts |
|---|---|---|
| `model/` | Training data, retraining and exporting the phone model | `export_weed_crops` (crops for outline labelling), `draft_outlines_sam` (better starting outlines from SAM 2.1), `find_hard_frames` (frames for box correction), `retrain_detector`, `train_weed_segmentation`, `export_mobile_candidate` (to .tflite), `normalize_attention_batches` + `inference_profile.pbtxt` (export fixes) |
| `validation/` | Run phone checks and summarise their reports | `run_*` (each drives one instrumented check on the phone; `run_compiled_runtime_benchmark` holds the shared adb helpers), `compare_compiled_runtime_outputs`, `prepare_counting_review`, `summarize_processing_history`, `cleanup_*` (remove files those checks left on the phone) |
| `research/` | Experiments that are not in the app | `depth_research` + `depth_height_research` (Depth Anything; own `depth_research_requirements.txt`), `parallax_height_research`, `under_vine_zone_follow_research`, `test_depth_research` |

`summarize_processing_history.py` has no `--help`: it runs and rewrites its report in `docs/`.

All app checks in one command: `android/scripts/check-all.sh` (add `--phone` for the phone app tests). The same desktop checks run on GitHub for every push (`.github/workflows/checks.yml`).
