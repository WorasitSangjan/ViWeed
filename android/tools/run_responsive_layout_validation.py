"""Audit real Compose surfaces at simulated phone widths without changing device settings."""

import json
import subprocess

from run_compiled_runtime_benchmark import ROOT, ADB, SERIAL, adb

PACKAGE = "com.paperweed.weedscanner"


def export(path, destination):
    content = subprocess.run([ADB, "-s", SERIAL, "exec-out", "run-as", PACKAGE, "cat", path],
                             check=True, capture_output=True).stdout
    destination.write_bytes(content)


def main():
    destination = ROOT / "build/responsive_review_20261014"
    destination.mkdir(parents=True, exist_ok=True)
    configurations = [(width, 640, font) for width in (320, 360, 414) for font in (1.0, 1.3, 1.5)]
    reports = []
    failed = []
    for width, height, font in configurations:
        key = f"{width}_{height}_{int(font * 100)}"
        print(f"Checking {key}...", flush=True)
        output = adb("shell", "am", "instrument", "-w", "-e", "class",
                     f"{PACKAGE}.ResponsiveAppLayoutTest", "-e", "widthDp", str(width),
                     "-e", "heightDp", str(height), "-e", "fontScale", str(font), "-e", "enforce", "true",
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", timeout=120)
        (destination / f"{key}_instrumentation.txt").write_text(output)
        export(f"files/responsive_{key}.json", destination / f"{key}.json")
        report = json.loads((destination / f"{key}.json").read_text())
        reports.append(report)
        if "OK (1 test)" not in output or report["issues"]:
            failed.append(key)
            print(output, flush=True)
        if (width, font) in ((320, 1.5), (360, 1.0), (414, 1.5)):
            export(f"cache/responsive_{key}_contact.png", destination / f"{key}_contact.png")
    result = {"date": "2026-10-14", "device": "Samsung SM-S928U1", "configurations": reports,
              "scope": "Production composables under simulated native width and font constraints, not separate physical phones.",
              "failed": failed}
    (ROOT / "docs/responsive_layout_validation_20261014.json").write_text(json.dumps(result, indent=2) + "\n")
    if failed:
        raise RuntimeError(f"Responsive configurations failed: {failed}")
    print("All nine responsive configurations passed.", flush=True)


if __name__ == "__main__":
    main()
