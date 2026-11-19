"""Check saved-video FOV editing, US/metric inputs, and 3/5/8 fps on the phone."""

import json
import subprocess

from run_compiled_runtime_benchmark import ROOT, ADB, SERIAL, adb

PACKAGE = "com.paperweed.weedscanner"
SOURCE = f"/storage/emulated/0/Android/data/{PACKAGE}/files/row_videos/import_20260831_231130.mp4"


def main():
    checks = [
        ("com.paperweed.weedscanner.SetupUnitsTest#editVideoSavesItsFieldOfViewWithoutChangingOtherMetadata", SOURCE, []),
        ("com.paperweed.weedscanner.SetupUnitsTest#switchingUnitsDoesNotRewriteMeasurementsOrLoseDecimalInput", SOURCE, []),
        ("com.paperweed.weedscanner.SetupUnitsTest#unitPreferenceDefaultsToUsAndPersists", SOURCE, []),
        ("com.paperweed.weedscanner.SetupUnitsTest#qualitySelectorUsesCurrentRatesAndSelectsHigh", SOURCE, []),
        ("com.paperweed.weedscanner.SetupUnitsTest#fieldOfViewShowsInvalidValueAndUsResultsFit", SOURCE, []),
        ("com.paperweed.weedscanner.ml.DetectionQualityValidationTest", SOURCE, []),
        ("com.paperweed.weedscanner.ml.UserCountingReviewTest#replayReviewedIdentities",
         f"/storage/emulated/0/Android/data/{PACKAGE}/files/row_videos/import_20260831_231130.mp4",
         ["-e", "enforceReview", "true"]),
    ]
    passed = []
    for name, source, extra in checks:
        output = adb("shell", "am", "instrument", "-w", "-e", "class", name,
                     "-e", "sourceVideoPath", source, *extra,
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=240)
        print(output, flush=True)
        if "OK (1 test)" not in output:
            raise RuntimeError(f"Quality/units validation failed: {name}")
        passed.append({"test": name, "passed": True})
    pipeline = json.loads(adb("shell", "run-as", PACKAGE, "cat", "files/quality_units_validation.json"))
    review = json.loads(adb("shell", "run-as", PACKAGE, "cat", "files/counting_user_review.json"))
    report = {"date": "2026-10-14", "checks": passed, "pipeline": pipeline,
              "retained_counting_review": review["reviews"],
              "note": "Short Samsung smoke checks, not ground-truth counting or area accuracy."}
    (ROOT / "docs/quality_units_validation_20261014.json").write_text(json.dumps(report, indent=2) + "\n")
    destination = ROOT / "build/quality_units_validation_20261014"
    destination.mkdir(parents=True, exist_ok=True)
    for name in ["quality_rates_review.png", "fov_units_review.png"]:
        content = subprocess.run([ADB, "-s", SERIAL, "exec-out", "run-as", PACKAGE,
                                  "cat", f"cache/{name}"], check=True, capture_output=True).stdout
        (destination / name).write_bytes(content)
    print("Quality/units phone checks passed; report and screenshots saved.", flush=True)
    for case in pipeline["cases"]:
        print(case["quality"], case["fps"], "fps", case["frames"], "frames",
              case["count"], "weeds", round(case["elapsedMs"] / 1000, 2), "seconds", flush=True)


if __name__ == "__main__":
    main()
