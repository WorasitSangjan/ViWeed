"""Remove only integration test JSON fixtures and the test APK, then open ViWeed."""

from run_gpu_pipeline_validation import PACKAGE
from run_compiled_runtime_benchmark import adb


def main():
    for filename in ["runtime_pipeline_baseline.json", "runtime_pipeline_progress.json",
                     "runtime_pipeline_comparison.json", "runtime_gpu_memory.json",
                     "preprocessor_benchmark.json"]:
        adb("shell", "run-as", PACKAGE, "rm", "-f", f"files/{filename}")
    adb("shell", "rm", "-f", "/data/local/tmp/viweed_pool_baseline.json")
    print(adb("uninstall", f"{PACKAGE}.test"), flush=True)
    print(adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity"), flush=True)


if __name__ == "__main__":
    main()
