"""Confirm the shipped defaults use GPU and collect one active-model memory snapshot."""

import json
from run_gpu_pipeline_validation import PACKAGE, SOURCE, read_report
from run_compiled_runtime_benchmark import ROOT, adb


def main():
    for method in ["defaultPipelineUsesGpu", "runtimeFailureRetriesSameFrameOnCpu",
                   "missingGpuAssetFallsBackToOriginalCpu", "recordActiveGpuMemory"]:
        output = adb("shell", "am", "instrument", "-w", "-e", "class",
                     f"com.paperweed.weedscanner.ml.RuntimePipelineTest#{method}",
                     "-e", "sourceVideoPath", SOURCE,
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner")
        print(output, flush=True)
        if "OK (1 test)" not in output:
            raise RuntimeError(f"Final smoke test did not pass: {method}")
    memory = read_report("runtime_gpu_memory.json")
    (ROOT / "docs/gpu_runtime_memory_20261013.json").write_text(json.dumps(memory, indent=2) + "\n")
    print(json.dumps(memory, indent=2), flush=True)


if __name__ == "__main__":
    main()
