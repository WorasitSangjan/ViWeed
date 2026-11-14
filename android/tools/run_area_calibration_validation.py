"""Validate area geometry integration, persistence and error display on the phone."""

import json
import subprocess

from run_compiled_runtime_benchmark import ROOT, ADB, SERIAL, adb


PACKAGE = "com.paperweed.weedscanner"
SOURCE = f"/storage/emulated/0/Android/data/{PACKAGE}/files/row_videos/import_20261011_170713.mp4"


def main():
    checks = [
        ("com.paperweed.weedscanner.AreaCalibrationPersistenceTest", 3, SOURCE, []),
        ("com.paperweed.weedscanner.AreaStatusDisplayTest#missingAreaIsRedWithVisibleReason", 1, SOURCE, []),
        ("com.paperweed.weedscanner.AreaStatusDisplayTest#zeroAreaIsGreenNotUnavailable", 1, SOURCE, []),
        ("com.paperweed.weedscanner.AreaStatusDisplayTest#allMissingInputsFitAtLargerTextSize", 1, SOURCE, []),
        ("com.paperweed.weedscanner.AreaStatusDisplayTest#reasonsRoundTripAndOldHistoryStillLoads", 1, SOURCE, []),
        ("com.paperweed.weedscanner.ml.VegetationAreaTest", 1, SOURCE, []),
        ("com.paperweed.weedscanner.ml.AreaPipelineValidationTest", 1, SOURCE, []),
        ("com.paperweed.weedscanner.ml.UserCountingReviewTest#replayReviewedIdentities", 1,
         f"/storage/emulated/0/Android/data/{PACKAGE}/files/row_videos/import_20260831_231130.mp4",
         ["-e", "enforceReview", "true"]),
    ]
    passed = []
    for name, count, source, extra in checks:
        output = adb("shell", "am", "instrument", "-w", "-e", "class", name,
                     "-e", "sourceVideoPath", source, *extra,
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=240)
        print(output, flush=True)
        if f"OK ({count} test" not in output:
            raise RuntimeError(f"Area validation failed: {name}")
        passed.append({"test": name, "tests": count, "passed": True})
    pipeline = json.loads(adb("shell", "run-as", PACKAGE, "cat", "files/area_pipeline_validation.json"))
    review = json.loads(adb("shell", "run-as", PACKAGE, "cat", "files/counting_user_review.json"))
    report = {"date": "2026-10-14", "checks": passed, "pipeline": pipeline,
              "retained_counting_review": review["reviews"],
              "note": "One Samsung device; synthetic area calibration, not physical field accuracy."}
    (ROOT / "docs/area_calibration_validation_20261014.json").write_text(json.dumps(report, indent=2) + "\n")
    destination = ROOT / "build/area_calibration_validation_20261014"
    destination.mkdir(parents=True, exist_ok=True)
    for name in ["area_reason_review.png", "area_reason_large_text.png"]:
        content = subprocess.run([ADB, "-s", SERIAL, "exec-out", "run-as", PACKAGE,
                                  "cat", f"cache/{name}"], check=True, capture_output=True).stdout
        (destination / name).write_bytes(content)
    print("Area phone checks passed; reports and screenshots saved.", flush=True)
    for case in pipeline["cases"]:
        print(case["name"], case["areaM2"], case["failures"], round(case["elapsedMs"] / 1000, 2), "seconds", flush=True)


if __name__ == "__main__":
    main()
