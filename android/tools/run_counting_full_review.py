"""Validate all reviewed relationships in a fresh full Standard detection run."""

import json
from pathlib import PurePosixPath

from run_compiled_runtime_benchmark import ROOT, adb
from run_user_counting_review import PACKAGE, SOURCE


def main():
    output = adb("shell", "am", "instrument", "-w", "-e", "class",
                 "com.paperweed.weedscanner.ml.UserCountingReviewTest#fullSourceMatchesReviewedIdentities",
                 "-e", "sourceVideoPath", SOURCE,
                 f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=400)
    print(output, flush=True)
    report = json.loads(adb("shell", "run-as", PACKAGE, "cat", "files/counting_full_review.json"))
    (ROOT / "docs/counting_full_review_20261013.json").write_text(json.dumps(report, indent=2) + "\n")
    video = PurePosixPath(report["video"])
    expected = f"/storage/emulated/0/Android/data/{PACKAGE}/files/scan_videos"
    assert str(video.parent) == expected and video.name.startswith("scan_")
    destination = ROOT / "build/counting_review_20261013"
    destination.mkdir(parents=True, exist_ok=True)
    for path in [video, video.with_name(video.stem + "_tracking.jsonl")]:
        adb("pull", str(path), str(destination / path.name))
        adb("shell", "run-as", PACKAGE, "rm", "-f", str(path))
    for review in report["reviews"]:
        print(review, flush=True)
    print("Full Standard:", report["frames"], "frames,", round(report["elapsedMs"] / 1000, 2),
          "seconds,", report["weedCount"], "counted tracks", flush=True)
    if "OK (1 test)" not in output or not all(review["passed"] for review in report["reviews"]):
        raise RuntimeError("Full-video review failed; local video and report retained")


if __name__ == "__main__":
    main()
