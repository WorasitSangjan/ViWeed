"""Remove only this experiment's phone applications and temporary fixtures."""

from run_compiled_runtime_benchmark import adb


def main():
    for package in ["com.paperweed.runtimebenchmark.test", "com.paperweed.runtimebenchmark"]:
        print(adb("uninstall", package), flush=True)
    adb("shell", "run-as", "com.paperweed.weedscanner", "rm", "-rf", "files/runtime_benchmark_inputs")
    adb("shell", "rm", "-rf", "/data/local/tmp/viweed_runtime_compare")
    adb("shell", "rm", "-rf",
        "/storage/emulated/0/Android/data/com.paperweed.weedscanner/files/runtime_benchmark_inputs")
    print(adb("uninstall", "com.paperweed.weedscanner.test"), flush=True)
    print(adb("shell", "am", "start", "-n",
              "com.paperweed.weedscanner/.MainActivity"), flush=True)


if __name__ == "__main__":
    main()
