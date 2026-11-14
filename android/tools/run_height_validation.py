"""Evaluate annotated weed-height observations with the Android Kotlin prototype."""

import argparse
import json
import os
import pathlib
import subprocess
import uuid

ROOT = pathlib.Path(__file__).resolve().parents[1]
PACKAGE = "com.paperweed.weedscanner"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("input", type=pathlib.Path, help="One-video JSON observations and ruler measurements")
    parser.add_argument("--serial", required=True, help="ADB device serial")
    parser.add_argument("--adb", default=os.environ.get("ADB", "adb"))
    parser.add_argument("--output-dir", type=pathlib.Path, default=ROOT / "build/height_validation")
    args = parser.parse_args()
    manifest = args.input.resolve(strict=True)
    data = json.loads(manifest.read_text())
    if data.get("schemaVersion") != 1 or data.get("dataKind") not in {"synthetic", "field"}:
        parser.error("Expected schemaVersion=1 and explicit dataKind=synthetic or field")
    if not data.get("measurements") or not data.get("observations"):
        parser.error("Provide observations and ruler measurements; do not invent field measurements")

    def adb(*parts):
        return subprocess.run([args.adb, "-s", args.serial, *parts], check=True, text=True,
                              capture_output=True, timeout=180).stdout

    name = f"height_validation_{uuid.uuid4().hex}.json"
    phone_input = f"/data/local/tmp/{name}"
    args.output_dir.mkdir(parents=True, exist_ok=True)
    try:
        adb("push", str(manifest), phone_input)
        adb("shell", "run-as", PACKAGE, "cp", phone_input, f"cache/{name}")
        output = adb("shell", "am", "instrument", "-w", "-e", "class",
                     f"{PACKAGE}.ml.ExperimentalWeedHeightValidationTest#evaluateProvidedObservations",
                     "-e", "heightInputPath", f"/data/user/0/{PACKAGE}/cache/{name}",
                     "-e", "heightReportName", name,
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner")
        (args.output_dir / f"{name}.log").write_text(output)
        if "OK (1 test)" not in output:
            raise RuntimeError(f"Height validation failed; see {args.output_dir / (name + '.log')}")
        report = json.loads(adb("exec-out", "run-as", PACKAGE, "cat", f"cache/{name}"))
        if report["dataKind"] != data["dataKind"] or report["videoId"] != data["videoId"]:
            raise RuntimeError("Report identity does not match the input")
        destination = args.output_dir / name
        destination.write_text(json.dumps(report, indent=2, allow_nan=False) + "\n")
        print(f"Saved {report['dataKind']} report: {destination}")
        print("Experimental only; this does not enable automatic height in ViWeed.")
    finally:
        adb("shell", "rm", "-f", phone_input)
        adb("shell", "run-as", PACKAGE, "rm", "-f", f"cache/{name}")


if __name__ == "__main__":
    main()
