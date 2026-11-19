"""Research: weed height above the ground from a depth map, scale-corrected on the soil around each weed.

The Depth Anything metric model's scale is wrong at close range (it put this ground 5-6 m away). The camera
height, tilt and field of view tell us where the ground really is at every pixel, so around each weed we fit
one scale factor that brings the model's depth onto the true ground distance using SOIL pixels only, then read
the weed pixels' height above the ground from the corrected depth.

  ground depth at pixel row v:   Zg = H / (sin T + v cos T)       (pinhole model, same as WeedSizeEstimator)
  scale around the weed:         s  = median(Zg / D) over soil pixels in a ring around the box
  height of a pixel:             h  = H * (1 - s * D / Zg)        (0 on the ground, H at the lens)

Soil pixels' own heights should be ~0; their spread is reported as a per-weed noise check. Weed pixels come
from the app's green-colour rule as a stand-in until the outline model exists. No ruler data yet: the output
is a plausibility check, NOT a validated height.
"""
import argparse
import json
import math
import sys
from pathlib import Path

import cv2
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "model"))
from export_weed_crops import is_green  # noqa: E402


def frame_fov(hfov, vfov, w, h):
    """Same as frameFovDegrees in WeedSizeEstimator.kt."""
    aspect = w / h
    supplied = math.tan(math.radians(hfov / 2)) / math.tan(math.radians(vfov / 2))
    if abs(supplied - aspect) / aspect < 0.05:
        return hfov, vfov
    long_axis = max(hfov, vfov)
    if w >= h:
        return long_axis, math.degrees(2 * math.atan(math.tan(math.radians(long_axis / 2)) / aspect))
    return math.degrees(2 * math.atan(math.tan(math.radians(long_axis / 2)) * aspect)), long_axis


def ground_depth(w, h, cam_h, tilt, hfov, vfov):
    """Camera-axis depth of the ground at every pixel (NaN where the ray does not hit the ground)."""
    fh, fv = frame_fov(hfov, vfov, w, h)
    fy = h / 2 / math.tan(math.radians(fv / 2))
    v = ((np.arange(h) + 0.5) - h / 2) / fy
    down = math.sin(math.radians(tilt)) + v * math.cos(math.radians(tilt))
    zg = np.where(down > 0.05, cam_h / np.maximum(down, 1e-6), np.nan)
    return np.repeat(zg[:, None], w, axis=1), (fh, fv)


def weed_heights(image_rgb, depth, boxes, cam_h, tilt, hfov, vfov, ring=0.3):
    h, w = depth.shape
    zg, fovs = ground_depth(w, h, cam_h, tilt, hfov, vfov)
    green = is_green(image_rgb)
    results = []
    for box in boxes:
        x1, y1, x2, y2 = [int(round(v)) for v in box["boundsXYXY"]]
        bw, bh = x2 - x1, y2 - y1
        rx1, ry1 = max(0, int(x1 - ring * bw)), max(0, int(y1 - ring * bh))
        rx2, ry2 = min(w, int(x2 + ring * bw)), min(h, int(y2 + ring * bh))
        region = np.zeros((h, w), bool); region[ry1:ry2, rx1:rx2] = True
        inside = np.zeros((h, w), bool); inside[y1:y2, x1:x2] = True
        valid = np.isfinite(zg) & (depth > 0)
        soil = region & ~green & valid
        weed = inside & green & valid
        item = {"trackId": box.get("trackId"), "box": [x1, y1, x2, y2],
                "soilPixels": int(soil.sum()), "weedPixels": int(weed.sum())}
        if soil.sum() < 200 or weed.sum() < 50:
            item["note"] = "too few soil or weed pixels"
            results.append(item); continue
        scale = float(np.median(zg[soil] / depth[soil]))
        height = cam_h * (1 - scale * depth / zg)
        soil_h = height[soil]
        weed_h = height[weed]
        item.update({
            "scale": scale,
            "soilHeightCm": {"median": float(np.median(soil_h) * 100), "p10": float(np.percentile(soil_h, 10) * 100),
                             "p90": float(np.percentile(soil_h, 90) * 100)},
            "weedHeightCm": {"median": float(np.median(weed_h) * 100), "p90": float(np.percentile(weed_h, 90) * 100)},
        })
        results.append(item)
    return results, fovs


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--run", required=True, help="depth_research.py run folder (report.json + *_depth_m.npy)")
    ap.add_argument("--camera-height", type=float, required=True)
    ap.add_argument("--tilt", type=float, required=True)
    ap.add_argument("--hfov", type=float, required=True)
    ap.add_argument("--vfov", type=float, required=True)
    ap.add_argument("--out", required=True, help="output JSON (must not exist)")
    args = ap.parse_args(argv)
    out = Path(args.out)
    if out.exists():
        sys.exit(f"Not overwriting {out}")
    run = Path(args.run)
    report = json.loads((run / "report.json").read_text())
    frames = []
    for frame in report["frames"]:
        depth = np.load(run / Path(frame["rawDepthFile"]).name)
        image = cv2.cvtColor(cv2.imread(frame["inputImage"]), cv2.COLOR_BGR2RGB)
        results, fovs = weed_heights(image, depth, frame["boxes"], args.camera_height, args.tilt, args.hfov, args.vfov)
        frames.append({"id": frame["id"], "weeds": results})
    out.write_text(json.dumps({"camera": vars(args), "validated": False,
                               "weedPixels": "green-colour rule stand-in", "frames": frames}, indent=2))
    for f in frames:
        for w in f["weeds"]:
            if "scale" in w:
                print(f"{f['id']} track {w['trackId']}: scale {w['scale']:.3f}, soil {w['soilHeightCm']['median']:+.1f} cm "
                      f"(p10 {w['soilHeightCm']['p10']:+.1f}, p90 {w['soilHeightCm']['p90']:+.1f}), "
                      f"weed median {w['weedHeightCm']['median']:.1f} cm, p90 {w['weedHeightCm']['p90']:.1f} cm")
            else:
                print(f"{f['id']} track {w['trackId']}: {w.get('note')}")


if __name__ == "__main__":
    main()
