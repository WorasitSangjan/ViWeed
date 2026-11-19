"""Validate recommendation presentation using read-only bundled database fixtures."""

import json
import subprocess

from run_compiled_runtime_benchmark import ROOT, ADB, SERIAL, adb

PACKAGE = "com.paperweed.weedscanner"


def main():
    destination = ROOT / "build/recommendation_presentation_20261014"
    destination.mkdir(parents=True, exist_ok=True)
    checks = []
    for width, font in [(414, 1.0), (320, 1.5)]:
        output = adb("shell", "am", "instrument", "-w", "-e", "class",
                     f"{PACKAGE}.RecommendationPresentationUiTest", "-e", "widthDp", str(width),
                     "-e", "fontScale", str(font),
                     f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner")
        print(output, flush=True)
        (destination / f"{width}_{font}_instrumentation.txt").write_text(output)
        if "OK (5 tests)" not in output:
            raise RuntimeError(f"Recommendation UI checks failed at {width}/{font}")
        checks.append({"widthDp": width, "fontScale": font, "tests": 5, "passed": True})
        for position in ["preliminary", "preliminary_guidance", "precautions", "collapsed", "sources", "checks", "single"]:
            name = f"recommendation_{width}_{int(font * 100)}_{position}.png"
            content = subprocess.run([ADB, "-s", SERIAL, "exec-out", "run-as", PACKAGE,
                                      "cat", f"cache/{name}"], check=True, capture_output=True).stdout
            (destination / name).write_bytes(content)
    report = {"date": "2026-10-14", "checks": checks,
              "mainRecommendationTypographySp": {"readingText": 18, "categoryHeading": 21},
              "precautionTypographySp": {"readingText": 16, "heading": 21},
              "scope": "Production presentation with read-only bundled database fixtures on Samsung SM-S928U1; no user history or inference changed."}
    (ROOT / "docs/recommendation_presentation_validation_20261014.json").write_text(json.dumps(report, indent=2) + "\n")


if __name__ == "__main__":
    main()
