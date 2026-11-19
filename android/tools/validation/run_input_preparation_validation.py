"""Validate exact input bytes and the full pooled-input pipeline using existing fixtures."""

import json
from run_compiled_runtime_benchmark import ROOT, adb
from run_gpu_pipeline_validation import PACKAGE, SOURCE, read_report


def main():
    output = adb("shell", "am", "instrument", "-w", "-e", "class",
                 "com.paperweed.weedscanner.ml.ModelInputPreprocessorTest", "-e", "sourceVideoPath", SOURCE,
                 f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=220)
    print(output, flush=True)
    if "OK (2 tests)" not in output:
        raise RuntimeError("Input-byte validation did not pass")
    benchmark = read_report("preprocessor_benchmark.json")
    (ROOT / "docs/input_preprocessor_benchmark_20261013.json").write_text(json.dumps(benchmark, indent=2) + "\n")
    print("Preparation means (ms):", benchmark["originalMeanMs"], benchmark["pooledMeanMs"], flush=True)
    fixture = ROOT / "docs/gpu_pipeline_baseline_20261013.json"
    stage = "/data/local/tmp/viweed_pool_baseline.json"
    adb("push", str(fixture), stage)
    adb("shell", "run-as", PACKAGE, "cp", stage, "files/runtime_pipeline_baseline.json")
    output = adb("shell", "am", "instrument", "-w", "-e", "class",
                 "com.paperweed.weedscanner.ml.RuntimePipelineTest#validateGpuAgainstOriginalPipeline",
                 "-e", "sourceVideoPath", SOURCE, "-e", "pooledInput", "true",
                 f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=650)
    print(output, flush=True)
    report = read_report("runtime_pipeline_comparison.json")
    (ROOT / "docs/pooled_input_pipeline_validation_20261013.json").write_text(json.dumps(report, indent=2) + "\n")
    if "OK (1 test)" not in output or not report.get("parityPassed"):
        raise RuntimeError("Pooled-input pipeline parity did not pass")
    previous = json.loads((ROOT / "docs/gpu_pipeline_validation_20261013.json").read_text())
    for old, pooled in zip(previous["gpu"]["cases"], report["gpu"]["cases"]):
        print(pooled["name"], "previous GPU:", round(old["elapsedMs"] / 1000, 2),
              "pooled:", round(pooled["elapsedMs"] / 1000, 2), "seconds", "weeds:", pooled["weedCount"], flush=True)


if __name__ == "__main__":
    main()
