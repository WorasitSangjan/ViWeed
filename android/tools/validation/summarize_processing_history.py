"""Derive manuscript/presentation metrics from preserved benchmark reports."""

import hashlib
import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / "docs"
REPORTS = [
    "inference_benchmark_20261012.json",
    "inference_mobile_candidate_20261012.json",
    "shared_decoder_frames_20261012.json",
    "shared_decoder_pipeline_20261012.json",
    "compiled_runtime_benchmark_20261013.json",
    "gpu_pipeline_baseline_20261013.json",
    "gpu_pipeline_validation_20261013.json",
    "input_preprocessor_benchmark_20261013.json",
    "pooled_input_pipeline_validation_20261013.json",
]


def main():
    reports = {name: json.loads((DOCS / name).read_text()) for name in REPORTS}
    baseline = reports["gpu_pipeline_baseline_20261013.json"]
    gpu_report = reports["gpu_pipeline_validation_20261013.json"]
    pooled_report = reports["pooled_input_pipeline_validation_20261013.json"]
    assert gpu_report["parityPassed"] and pooled_report["parityPassed"]
    gpu = gpu_report["gpu"]
    pooled = pooled_report["gpu"]
    assert baseline["source"] == gpu["source"] == pooled["source"]
    assert len(baseline["cases"]) == len(gpu["cases"]) == len(pooled["cases"]) == 7
    cases = []
    for before, accelerated, final in zip(baseline["cases"], gpu["cases"], pooled["cases"]):
        for key in ["name", "frames", "weedCount", "monocotCount", "dicotCount",
                    "areaM2", "volumeCm3", "areaUnavailableCauses"]:
            assert before[key] == accelerated[key] == final[key], (before["name"], key)
        for entry in [before, accelerated, final]:
            assert entry["frames"] == len(entry["records"])
        assert [r["timeUs"] for r in before["records"]] == [r["timeUs"] for r in final["records"]]
        assert all(r["inputPreparation"] == "pooled" for r in final["records"])
        assert all(r["inferenceBackend"] == "LiteRT GPU FP32" for r in final["records"])
        cases.append({
            "name": before["name"],
            "sampled_frames": before["frames"],
            "cpu_seconds": before["elapsedMs"] / 1000,
            "gpu_seconds": accelerated["elapsedMs"] / 1000,
            "gpu_pooled_seconds": final["elapsedMs"] / 1000,
            "matching_outputs": {key: final[key] for key in
                                 ["weedCount", "monocotCount", "dicotCount", "areaM2", "volumeCm3"]},
        })
    full = next(case for case in cases if case["name"] == "-1/Fast")
    input_report = reports["input_preprocessor_benchmark_20261013.json"]
    source = reports["compiled_runtime_benchmark_20261013.json"]["baseline"]
    assert source["sourceVideo"].endswith("/" + baseline["source"])
    # Aggregate inference overlaps its three subfields; count the subfields only.
    stages = pooled["cases"][-1]["stageMs"]
    stage_keys = ["decode", "tracking", "preprocess", "modelExecution", "postprocess", "counting", "export"]
    output = {
        "recorded_project_date": "2026-10-13",
        "device": source["device"],
        "android_sdk": source["sdk"],
        "source_video": baseline["source"],
        "source_duration_seconds": source["sourceDurationMs"] / 1000,
        "source_dimensions": [source["sourceFrameWidth"], source["sourceFrameHeight"]],
        "source_video_sha256": None,
        "source_hash_note": "Not recorded in these reports; preserve and hash the source before publication.",
        "confidence_threshold": source["confidenceThreshold"],
        "sampled_frames_per_pipeline_validation": sum(case["sampled_frames"] for case in cases),
        "cases": cases,
        "full_fast_comparisons": {
            "cpu_to_gpu_speedup": full["cpu_seconds"] / full["gpu_seconds"],
            "cpu_to_final_speedup": full["cpu_seconds"] / full["gpu_pooled_seconds"],
            "cpu_to_final_elapsed_reduction_percent": 100 * (1 - full["gpu_pooled_seconds"] / full["cpu_seconds"]),
            "previous_gpu_to_final_elapsed_reduction_percent": 100 * (1 - full["gpu_pooled_seconds"] / full["gpu_seconds"]),
            "final_processing_seconds_per_source_second": full["gpu_pooled_seconds"] / (source["sourceDurationMs"] / 1000),
        },
        "input_preparation": {
            "original_mean_ms": input_report["originalMeanMs"],
            "pooled_mean_ms": input_report["pooledMeanMs"],
            "speedup": input_report["originalMeanMs"] / input_report["pooledMeanMs"],
            "exact_byte_comparisons": input_report["exactByteComparisons"],
        },
        "final_full_fast_stage_seconds": {key: stages[key] / 1000 for key in stage_keys},
        "final_full_fast_unattributed_seconds": full["gpu_pooled_seconds"] - sum(stages[key] / 1000 for key in stage_keys),
        "thermal_status_by_validation_suite": {
            "cpu": [baseline["thermalBefore"], baseline["thermalAfter"]],
            "gpu": [gpu["thermalBefore"], gpu["thermalAfter"]],
            "gpu_pooled": [pooled["thermalBefore"], pooled["thermalAfter"]],
        },
        "scope": "Historical single-device descriptive timings; parity is not ground-truth accuracy.",
        "raw_report_sha256": {name: hashlib.sha256((DOCS / name).read_bytes()).hexdigest() for name in REPORTS},
    }
    destination = DOCS / "processing_improvement_metrics_20261013.json"
    destination.write_text(json.dumps(output, indent=2) + "\n")
    print(f"Saved {destination.relative_to(ROOT)}")
    print(f"Validated {output['sampled_frames_per_pipeline_validation']} frames per pipeline comparison.")
    print(f"Full Fast: {full['cpu_seconds']:.2f} -> {full['gpu_seconds']:.2f} -> {full['gpu_pooled_seconds']:.2f} seconds")
    print(f"Historical overall speedup: {output['full_fast_comparisons']['cpu_to_final_speedup']:.2f}x")


if __name__ == "__main__":
    main()
