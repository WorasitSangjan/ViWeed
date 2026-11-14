"""Remove only this review's test fixtures/reports and test APK; reopen ViWeed."""

from run_compiled_runtime_benchmark import adb
from run_user_counting_review import PACKAGE


def main():
    for filename in ["counting_regression_source.mp4", "counting_user_review.json", "counting_full_review.json"]:
        adb("shell", "run-as", PACKAGE, "rm", "-f", f"files/{filename}")
    external = f"/storage/emulated/0/Android/data/{PACKAGE}/files"
    for filename in ["tracking_speed_result.json", "tracking_pipeline_result.json", "tracking_replay_result.json"]:
        adb("shell", "run-as", PACKAGE, "rm", "-f", f"{external}/{filename}")
    adb("shell", "rm", "-f", "/data/local/tmp/viweed_counting_regression_source.mp4")
    print(adb("uninstall", f"{PACKAGE}.test"), flush=True)
    print(adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity"), flush=True)


if __name__ == "__main__":
    main()
