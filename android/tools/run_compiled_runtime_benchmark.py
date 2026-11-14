"""Run the isolated runtime experiment; never modify production app data."""

import json
import pathlib
import shutil
import subprocess
import sys
import io
import tarfile


ROOT = pathlib.Path(__file__).resolve().parents[1]
ADB = "/Users/ws/Library/Android/sdk/platform-tools/adb"
SERIAL = "R5CX2176EJY"
PHONE_ROOT = "/storage/emulated/0/Android/data/com.paperweed.runtimebenchmark/files/benchmark"
TEST_COMPONENT = "com.paperweed.runtimebenchmark.test/androidx.test.runner.AndroidJUnitRunner"
INPUTS = ROOT / "build" / "compiled_runtime_inputs"
RESULTS = ROOT / "build" / "compiled_runtime_benchmark"


def adb(*args, timeout=180):
    result = subprocess.run([ADB, "-s", SERIAL, *args], capture_output=True, text=True, timeout=timeout)
    if result.returncode:
        raise RuntimeError(result.stderr + result.stdout)
    return result.stdout


def main():
    RESULTS.mkdir(parents=True, exist_ok=True)
    INPUTS.mkdir(parents=True, exist_ok=True)
    adb("pull", "/storage/emulated/0/Android/data/com.paperweed.weedscanner/files/runtime_benchmark_inputs/.", str(INPUTS))
    shutil.copyfile(ROOT / "app/src/main/assets/models/weed_yolo26s_960.tflite", INPUTS / "original.tflite")
    shutil.copyfile(ROOT / "build/model_candidates/weed_yolo26s_960_batch_one.tflite", INPUTS / "batch_one.tflite")
    for apk in [
        "runtime-benchmark/build/outputs/apk/debug/runtime-benchmark-debug.apk",
        "runtime-benchmark/build/outputs/apk/androidTest/debug/runtime-benchmark-debug-androidTest.apk",
    ]:
        print(adb("install", "-r", str(ROOT / apk)), flush=True)
    adb("shell", "mkdir", "-p", PHONE_ROOT)
    for path in sorted(INPUTS.iterdir()):
        if path.is_file():
            adb("push", str(path), f"{PHONE_ROOT}/{path.name}")
    print(adb("shell", "ls", "-l", f"{PHONE_ROOT}/original.tflite", f"{PHONE_ROOT}/batch_one.tflite"), flush=True)
    adb("shell", "run-as", "com.paperweed.runtimebenchmark", "mkdir", "-p", "files/benchmark")
    for path in sorted(INPUTS.iterdir()):
        if path.is_file():
            adb("shell", "run-as", "com.paperweed.runtimebenchmark", "cp",
                f"{PHONE_ROOT}/{path.name}", f"files/benchmark/{path.name}")
    for model, backend in [
        ("original", "CPU"), ("original", "AUTOMATIC"),
        ("batch_one", "CPU"), ("batch_one", "AUTOMATIC"),
        ("batch_one", "OPENGL"),
    ]:
        name = f"{model}_{backend}"
        print(f"Running {name}...", flush=True)
        try:
            output = adb("shell", "am", "instrument", "-w", "-e", "class",
                         "com.paperweed.runtimebenchmark.CompiledRuntimeTest", "-e", "modelName", model,
                         "-e", "backend", backend, "-e", "nhwc", str(model != "original").lower(),
                         TEST_COMPONENT)
        except subprocess.TimeoutExpired:
            adb("shell", "am", "force-stop", "com.paperweed.runtimebenchmark")
            output = "Benchmark exceeded 180 seconds; benchmark app stopped."
        (RESULTS / f"{name}_instrumentation.txt").write_text(output)
        logs = adb("logcat", "-d", "-t", "3000", "AndroidRuntime:E", "LiteRT:V",
                   "LiteRt:V", "litert:V", "tflite:V", "libc:F", "*:S")
        (RESULTS / f"{name}_logcat.txt").write_text(logs)
        try:
            archive = subprocess.run([ADB, "-s", SERIAL, "exec-out", "run-as",
                                      "com.paperweed.runtimebenchmark", "tar", "-cf", "-",
                                      f"files/benchmark/{name}"], capture_output=True, check=True).stdout
            target = RESULTS / name
            target.mkdir(exist_ok=True)
            with tarfile.open(fileobj=io.BytesIO(archive)) as bundle:
                for member in bundle.getmembers():
                    if not member.isfile():
                        continue
                    filename = pathlib.PurePosixPath(member.name).name
                    if filename != "report.json" and not filename.startswith("output_"):
                        raise RuntimeError("Unexpected benchmark archive member")
                    (target / filename).write_bytes(bundle.extractfile(member).read())
            report = json.loads((RESULTS / name / "report.json").read_text())
            print(json.dumps(report, indent=2), flush=True)
        except (RuntimeError, FileNotFoundError):
            raise RuntimeError(f"Benchmark harness did not produce a report: {output}")
    print(f"Results: {RESULTS}", flush=True)


if __name__ == "__main__":
    main()
