"""Validate themed controls and camera-data selection for saved video setup."""

import json
import subprocess

from run_compiled_runtime_benchmark import ROOT, ADB, SERIAL, adb

PACKAGE = "com.paperweed.weedscanner"


def main():
    names = [
        "CameraEditThemeTest#phoneModelExplainsWhyFieldOfViewIsNeededBeforeSelection",
        "CameraEditThemeTest#compactUnitsAreInlineAndGreenAtLargeFontSize",
        "CameraEditThemeTest#unitsControlUsesRoomOnWideScreensAndFitsSmallScreens",
        "CameraEditThemeTest#savedVideoAutoCheckRequiresConfirmationAndSavesOnlyItsSetup",
        "CameraEditThemeTest#originalPhonePresetFillsFovAndDropdownUsesGreenSelection",
        "CameraCheckIsolationTest#actualCameraCheckUpdatesCallbackNotGlobalCaptureMetadata",
        "SetupUnitsTest#switchingUnitsDoesNotRewriteMeasurementsOrLoseDecimalInput",
        "SetupUnitsTest#editVideoSavesItsFieldOfViewWithoutChangingOtherMetadata",
        "RowLengthSetupTest#oneFieldUpdatesOnlySelectedVideoAndDetectionUsesSavedLength",
        "RowLengthSetupTest#backDiscardsUnsavedVideoChangesAtLargeTextSize",
    ]
    checks = []
    for name in names:
        output = adb("shell", "am", "instrument", "-w", "-e", "class",
                     f"{PACKAGE}.{name}", f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=180)
        print(output, flush=True)
        if "OK (1 test)" not in output:
            raise RuntimeError(f"Camera edit/theme validation failed: {name}")
        checks.append({"test": name, "passed": True})
    report = {"date": "2026-10-14", "device": "Samsung SM-S928U1", "checks": checks,
              "note": "Real camera query plus isolated UI/history fixtures; not measured video FOV accuracy."}
    (ROOT / "docs/camera_edit_theme_validation_20261014.json").write_text(json.dumps(report, indent=2) + "\n")
    destination = ROOT / "build/camera_edit_theme_validation_20261014"
    destination.mkdir(parents=True, exist_ok=True)
    for name in ["units_inline_green.png", "units_wider_review.png", "units_small_screen_review.png",
                 "phone_dropdown_green.png", "edit_phone_preset.png", "row_length_large_text.png"]:
        content = subprocess.run([ADB, "-s", SERIAL, "exec-out", "run-as", PACKAGE,
                                  "cat", f"cache/{name}"], check=True, capture_output=True).stdout
        (destination / name).write_bytes(content)
    print("Camera edit/theme checks passed; report and screenshots saved.", flush=True)


if __name__ == "__main__":
    main()
