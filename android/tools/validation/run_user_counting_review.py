"""Replay the user's reviewed boxes on their source video; no YOLO execution."""

import argparse
import json

from run_compiled_runtime_benchmark import ROOT, adb


PACKAGE = "com.paperweed.weedscanner"
SOURCE = f"/storage/emulated/0/Android/data/{PACKAGE}/files/row_videos/import_20260831_231130.mp4"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--phase", choices=["baseline", "revised"], required=True)
    args = parser.parse_args()
    output = adb("shell", "am", "instrument", "-w", "-e", "class",
                 "com.paperweed.weedscanner.ml.UserCountingReviewTest#replayReviewedIdentities",
                 "-e", "sourceVideoPath", SOURCE, "-e", "enforceReview",
                 "true" if args.phase == "revised" else "false",
                 f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=220)
    print(output, flush=True)
    report = json.loads(adb("shell", "run-as", PACKAGE, "cat", "files/counting_user_review.json"))
    path = ROOT / f"docs/counting_user_review_{args.phase}_20261013.json"
    path.write_text(json.dumps(report, indent=2) + "\n")
    for review in report["reviews"]:
        print(review, flush=True)
    print("Replay seconds:", round(report["elapsedMs"] / 1000, 2), flush=True)
    if "OK (1 test)" not in output:
        raise RuntimeError("Review replay assertions failed; report retained")


if __name__ == "__main__":
    main()
