"""Check reviewed identities twice, older real-video fixtures and the GPU default."""

import json
from pathlib import PurePosixPath

from run_compiled_runtime_benchmark import ROOT, adb
from run_user_counting_review import PACKAGE, SOURCE


def instrument(test_class, source, expected_tests, *extra):
    output = adb("shell", "am", "instrument", "-w", "-e", "class", test_class,
                 "-e", "sourceVideoPath", source, *extra,
                 f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=300)
    print(output, flush=True)
    if f"OK ({expected_tests} test" not in output:
        raise RuntimeError(f"Phone regression failed: {test_class}")


def read_report(path):
    return json.loads(adb("shell", "run-as", PACKAGE, "cat", path))


def main():
    reviewed_runs = []
    for _ in range(2):
        instrument("com.paperweed.weedscanner.ml.UserCountingReviewTest#replayReviewedIdentities",
                   SOURCE, 1, "-e", "enforceReview", "true")
        report = read_report("files/counting_user_review.json")
        assert len(report["reviews"]) == 7 and all(review["passed"] for review in report["reviews"])
        reviewed_runs.append(report)
    (ROOT / "docs/counting_user_review_revised_20261013.json").write_text(
        json.dumps(reviewed_runs[-1], indent=2) + "\n")
    source = f"/data/user/0/{PACKAGE}/files/counting_regression_source.mp4"
    instrument("com.paperweed.weedscanner.ml.CameraMotionReplayTest", source, 4)
    external = f"/storage/emulated/0/Android/data/{PACKAGE}/files"
    regression = {"reviewedRuns": [{"reviews": run["reviews"], "elapsedMs": run["elapsedMs"]}
                                  for run in reviewed_runs]}
    for name in ["tracking_speed_result", "tracking_replay_result", "tracking_pipeline_result"]:
        regression[name] = read_report(f"{external}/{name}.json")
    # These three outputs were created by the just-completed test, not saved user analyses.
    for case in regression["tracking_pipeline_result"]:
        video = PurePosixPath(case["video"])
        assert str(video.parent) == f"{external}/scan_videos" and video.name.startswith("scan_")
        adb("shell", "run-as", PACKAGE, "rm", "-f", str(video),
            str(video.with_name(video.stem + "_tracking.jsonl")))
    instrument("com.paperweed.weedscanner.ml.RuntimePipelineTest#defaultPipelineUsesGpu",
               f"{external}/row_videos/import_20261011_170713.mp4", 1)
    regression["defaultGpuAndPooledSmokePassed"] = True
    path = ROOT / "docs/counting_regression_20261013.json"
    path.write_text(json.dumps(regression, indent=2) + "\n")
    print("Saved", path.relative_to(ROOT), flush=True)
    for case in regression["tracking_pipeline_result"]:
        print(case["quality"], case["frames"], "frames,", round(case["elapsedMs"] / 1000, 2), "seconds", flush=True)


if __name__ == "__main__":
    main()
