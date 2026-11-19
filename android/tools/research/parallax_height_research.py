"""Research: weed height from the ATV's own motion (plane + parallax), no depth model.

As the camera moves along the row, a point above the ground moves farther in the image than the ground
behind it. Between two frames a short time apart:
  1. dense optical flow (OpenCV DIS) for every pixel;
  2. a ground-plane homography fitted with RANSAC on non-green pixels around the weed; only RANSAC inliers
     count as soil (vine trunks, posts and drip tubes are not on the ground plane and are dropped);
  3. for each weed pixel, r = (its flow along the plane-flow direction) / (the plane's flow at that pixel);
     with a lateral camera move, r = ground depth / point depth, so height h = H * (1 - 1/r).
Soil inliers' own heights should be ~0; their 10-90% spread is reported as the noise check.

Weed pixels: the app's green-colour rule (stand-in until the outline model exists).
Inputs: the source video, a tracking JSONL from the app (frame boxes and times), the camera height.
NOT validated: needs ruler-measured weed heights (field day) before any use in the app.
"""
import argparse
import json
import sys
from pathlib import Path

import cv2
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "model"))
from export_weed_crops import is_green  # noqa: E402

MIN_GROUND_SHIFT_PX = 20.0  # ATV nearly stopped: no usable parallax


MAX_FB_ERROR_PX = 1.0       # forward-backward flow must return within this distance
MIN_INLIER_SHARE = 0.2      # less ground-like surroundings than this: trunk/post nearby, not measured (0.5 rejected open ground: straw/mounds score 30-47%)
MIN_AGREEING_PAIRS = 3


def dense_flow(a, b):
    return cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_MEDIUM).calc(a, b, None)


def weed_height(frame_a, frame_b, box, camera_height, ring=0.4):
    """One frame pair: soil-plane fit, forward-backward checked weed pixels, heights in cm."""
    ga, gb = cv2.cvtColor(frame_a, cv2.COLOR_BGR2GRAY), cv2.cvtColor(frame_b, cv2.COLOR_BGR2GRAY)
    flow = dense_flow(ga, gb)
    back = dense_flow(gb, ga)
    h, w = ga.shape
    x1, y1, x2, y2 = max(0, box[0]), max(0, box[1]), min(w, box[2]), min(h, box[3])
    bw, bh = x2 - x1, y2 - y1
    rx1, ry1 = max(0, int(x1 - ring * bw)), max(0, int(y1 - ring * bh))
    rx2, ry2 = min(w, int(x2 + ring * bw)), min(h, int(y2 + ring * bh))
    green = is_green(cv2.cvtColor(frame_a, cv2.COLOR_BGR2RGB))
    region = np.zeros((h, w), bool); region[ry1:ry2, rx1:rx2] = True
    inside = np.zeros((h, w), bool); inside[y1:y2, x1:x2] = True
    # Forward-backward consistency: follow the flow forward, then back; keep pixels that return home.
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    bx = cv2.remap(back[..., 0], xx + flow[..., 0], yy + flow[..., 1], cv2.INTER_LINEAR)
    by = cv2.remap(back[..., 1], xx + flow[..., 0], yy + flow[..., 1], cv2.INTER_LINEAR)
    consistent = np.hypot(flow[..., 0] + bx, flow[..., 1] + by) <= MAX_FB_ERROR_PX
    candidates = region & ~inside & ~green & consistent
    weed = inside & green & consistent
    if weed.sum() < 50 or candidates.sum() < 500:
        return {"note": "too few consistent green weed or soil pixels"}
    ys, xs = np.nonzero(candidates)
    pick = np.random.default_rng(0).choice(len(xs), min(4000, len(xs)), replace=False)
    src = np.stack([xs[pick], ys[pick]], 1).astype(np.float32)
    homography, inliers = cv2.findHomography(src, src + flow[ys[pick], xs[pick]], cv2.RANSAC, 1.0)
    if homography is None:
        return {"note": "no ground plane fit"}
    inlier_share = float(inliers.mean())
    soil_pts = src[inliers.ravel() == 1].astype(int)

    def ratios(px, py):
        p = np.stack([px, py, np.ones_like(px)], 0).astype(float)
        q = homography @ p
        plane = (q[:2] / q[2] - p[:2]).T
        norm = np.linalg.norm(plane, axis=1)
        return (flow[py, px] * (plane / norm[:, None])).sum(1) / norm, norm

    soil_r, shift = ratios(soil_pts[:, 0], soil_pts[:, 1])
    if np.median(shift) < MIN_GROUND_SHIFT_PX:
        return {"note": f"ground moved only {np.median(shift):.1f} px (ATV nearly stopped)"}
    if inlier_share < MIN_INLIER_SHARE:
        return {"note": f"only {inlier_share:.0%} of the surroundings move like flat ground (trunk or post nearby)"}
    wy, wx = np.nonzero(weed)
    weed_r, _ = ratios(wx, wy)
    to_cm = lambda r: camera_height * (1 - 1 / r) * 100  # noqa: E731
    soil_cm, weed_cm = to_cm(soil_r), to_cm(weed_r[weed_r > 0.2])
    return {"groundShiftPx": float(np.median(shift)), "inlierShare": inlier_share,
            "weedPixelsChecked": int(weed.sum()),
            "soilCm": {q: float(np.percentile(soil_cm, q)) for q in (10, 50, 90)},
            "weedCm": {q: float(np.percentile(weed_cm, q)) for q in (10, 50, 90, 95)}}


def combine(pairs):
    """Height only when at least 3 pairs agree closely with their median (one stray pair may be dropped)."""
    good = [p for p in pairs if "weedCm" in p and p["weedCm"][50] > -2.0]
    if len(good) < MIN_AGREEING_PAIRS:
        reasons = sorted({p.get("note", "negative height") for p in pairs if p not in good})
        return {"measured": False, "reason": "; ".join(reasons) or "too few pairs"}
    tops = np.array([p["weedCm"][95] for p in good])
    middle = float(np.median(tops))
    band = max(1.5, 0.125 * middle)
    keep = [p for p, t in zip(good, tops) if abs(t - middle) <= band]
    if len(keep) < MIN_AGREEING_PAIRS:
        return {"measured": False, "reason": f"pairs disagree ({tops.min():.1f}-{tops.max():.1f} cm)"}
    kept_tops = np.array([p["weedCm"][95] for p in keep])
    return {"measured": True, "pairs": len(keep), "droppedPairs": len(good) - len(keep),
            "topCm": float(np.median(kept_tops)), "medianCm": float(np.median([p["weedCm"][50] for p in keep])),
            "topSpreadCm": float(kept_tops.max() - kept_tops.min())}


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--video", required=True)
    ap.add_argument("--tracking-log", required=True, help="the app's *_tracking.jsonl for this video")
    ap.add_argument("--camera-height", type=float, required=True, help="metres")
    ap.add_argument("--weeds", nargs="+", required=True, help="frame:trackId pairs, e.g. 259:59 338:83")
    ap.add_argument("--gaps", nargs="+", type=float, default=[0.033, 0.05, 0.067, 0.083], help="seconds between the two frames")
    ap.add_argument("--out", required=True, help="output JSON (must not exist)")
    args = ap.parse_args(argv)
    out = Path(args.out)
    if out.exists():
        sys.exit(f"Not overwriting {out}")
    log = {r["frame"]: r for r in map(json.loads, open(args.tracking_log))}
    cases = []
    for spec in args.weeds:
        frame, track = map(int, spec.split(":"))
        d = next(x for x in log[frame]["detections"] if x["id"] == track)
        box = (int(d["x"] - d["width"] / 2), int(d["y"] - d["height"] / 2), int(d["x"] + d["width"] / 2), int(d["y"] + d["height"] / 2))
        cases.append((frame, track, box, (log[frame].get("decodedTimeUs") or log[frame]["timeUs"]) / 1e6))
    cap = cv2.VideoCapture(args.video)
    cap.set(cv2.CAP_PROP_ORIENTATION_AUTO, 1)
    fps = cap.get(cv2.CAP_PROP_FPS)
    wanted = {round(t * fps) for *_, t in cases} | {round((t + g) * fps) for *_, t in cases for g in args.gaps}
    frames, i = {}, 0
    while i <= max(wanted) and cap.grab():
        if i in wanted:
            frames[i] = cap.retrieve()[1]
        i += 1
    results = []
    for frame, track, box, t in cases:
        pairs = []
        for gap in args.gaps:
            r = weed_height(frames[round(t * fps)], frames[round((t + gap) * fps)], box, args.camera_height)
            pairs.append({"gapSeconds": gap, **r})
        summary = combine(pairs)
        results.append({"frame": frame, "trackId": track, "box": box, "summary": summary, "pairs": pairs})
        detail = ", ".join(f"{p['weedCm'][95]:.1f}" if "weedCm" in p else "-" for p in pairs)
        soil = [p["soilCm"] for p in pairs if "soilCm" in p]
        soil_text = f"soil 10-90% {min(s[10] for s in soil):+.1f}..{max(s[90] for s in soil):+.1f} cm" if soil else "soil -"
        if summary["measured"]:
            print(f"#{track} f{frame}: top {summary['topCm']:.1f} cm, median {summary['medianCm']:.1f} cm "
                  f"(pairs {detail}; spread {summary['topSpreadCm']:.1f}) | {soil_text}")
        else:
            print(f"#{track} f{frame}: NOT MEASURED - {summary['reason']} (pairs {detail}) | {soil_text}")
    out.write_text(json.dumps({"video": args.video, "cameraHeightM": args.camera_height, "validated": False,
                               "weedPixels": "green-colour rule stand-in", "results": results}, indent=2))


if __name__ == "__main__":
    main()
