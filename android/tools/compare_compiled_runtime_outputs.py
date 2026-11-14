"""Validate prepared outputs using the production Kotlin decoder on the phone."""

import json
import pathlib
import subprocess
from run_compiled_runtime_benchmark import ADB, SERIAL, ROOT, INPUTS, RESULTS, adb


PACKAGE = "com.paperweed.weedscanner"
PRIVATE = "files/runtime_benchmark_inputs"
STAGE = "/data/local/tmp/viweed_runtime_compare"


def copy_file(source, destination):
    staging = f"{STAGE}/{source.name}"
    adb("push", str(source), staging)
    adb("shell", "run-as", PACKAGE, "cp", staging, destination)


def main():
    adb("shell", "mkdir", "-p", STAGE)
    adb("shell", "run-as", PACKAGE, "mkdir", "-p", f"{PRIVATE}/compiled_results")
    copy_file(INPUTS / "baseline.json", f"{PRIVATE}/baseline.json")
    for directory in sorted(RESULTS.iterdir()):
        if not directory.is_dir() or not (directory / "report.json").is_file():
            continue
        destination = f"{PRIVATE}/compiled_results/{directory.name}"
        adb("shell", "run-as", PACKAGE, "mkdir", "-p", destination)
        for path in directory.iterdir():
            if path.is_file():
                copy_file(path, f"{destination}/{path.name}")
    print(adb("shell", "am", "instrument", "-w", "-e", "class",
              "com.paperweed.weedscanner.ml.InferenceBenchmarkTest#compareCompiledRuntimeOutputs",
              f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner"), flush=True)
    report = json.loads(adb("exec-out", "run-as", PACKAGE, "cat", f"{PRIVATE}/compiled_comparison.json"))
    destination = ROOT / "docs/compiled_runtime_benchmark_20261013.json"
    destination.write_text(json.dumps(report, indent=2) + "\n")
    for run in report["runs"]:
        print(run["configuration"], run["status"], "mean ms:", run.get("meanMs"),
              "mismatches:", run.get("mismatchedFrames"), flush=True)


if __name__ == "__main__":
    main()
