"""Compare the installed GPU pipeline with the captured pre-integration baseline."""

import json
import sys
from run_compiled_runtime_benchmark import ROOT, adb


PACKAGE = "com.paperweed.weedscanner"
SOURCE = "/storage/emulated/0/Android/data/com.paperweed.weedscanner/files/row_videos/import_20261011_170713.mp4"


def read_report(filename):
    return json.loads(adb("exec-out", "run-as", PACKAGE, "cat", f"files/{filename}"))


def main():
    if "--status" in sys.argv:
        report = read_report("runtime_pipeline_progress.json")
        for case in report["cases"]:
            print(case["name"], case["frames"], "frames", case["weedCount"], "weeds",
                  round(case["elapsedMs"] / 1000, 2), "seconds", "area:", case["areaM2"], flush=True)
        return
    baseline = read_report("runtime_pipeline_baseline.json")
    (ROOT / "docs/gpu_pipeline_baseline_20261013.json").write_text(json.dumps(baseline, indent=2) + "\n")
    print("Original CPU baseline backed up.", flush=True)
    for apk in ["app/build/outputs/apk/debug/app-debug.apk",
                "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"]:
        print(adb("install", "-r", str(ROOT / apk)), flush=True)
    for method in ["validateGpuAgainstOriginalPipeline", "missingGpuAssetFallsBackToOriginalCpu"]:
        print(f"Running {method}...", flush=True)
        output = adb("shell", "am", "instrument", "-w", "-e", "class",
                     f"com.paperweed.weedscanner.ml.RuntimePipelineTest#{method}",
                     "-e", "sourceVideoPath", SOURCE,
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=650)
        print(output, flush=True)
        if "OK (1 test)" not in output:
            try:
                report = read_report("runtime_pipeline_comparison.json")
                (ROOT / "build/gpu_pipeline_failed.json").write_text(json.dumps(report, indent=2) + "\n")
            except RuntimeError:
                pass
            raise RuntimeError(f"Pipeline validation did not pass: {method}")
    report = read_report("runtime_pipeline_comparison.json")
    assert report["parityPassed"]
    (ROOT / "docs/gpu_pipeline_validation_20261013.json").write_text(json.dumps(report, indent=2) + "\n")
    for original, gpu in zip(report["baseline"]["cases"], report["gpu"]["cases"]):
        print(original["name"], "CPU:", round(original["elapsedMs"] / 1000, 2),
              "GPU:", round(gpu["elapsedMs"] / 1000, 2), "seconds",
              "weeds:", gpu["weedCount"], "area:", gpu["areaM2"], flush=True)


if __name__ == "__main__":
    main()
