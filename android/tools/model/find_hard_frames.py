"""Find the video frames the weed detector finds hardest, for labelling and retraining (step 4: model accuracy).

The last training run (weed_yolo26s_960) mixed up dicot/monocot only ~2% of the time, but missed ~28% of
weeds and drew many boxes on background. More labelled examples of exactly those cases help most, so this
tool runs the detector through the field videos and flags frames where it looks unsure:

  flicker      a weed seen in the frame before AND after (after allowing for the ATV's motion) but not
               in this frame: probably a missed weed here (red box on the review picture)
  split        two boxes of one frame on top of each other: probably one plant drawn as two (magenta)
  class flip   the same weed called dicot in one frame and monocot in the next (orange)
  borderline   boxes the app keeps (score >= 0.10) but the model is unsure of (< 0.30): weed or not? (yellow)
  random       a few ordinary frames per video, so the new labels are not only hard cases

Output (the folder must not exist; videos are only read):
  images/<id>.jpg      full upright frame, ready for a labelling tool
  labels/<id>.txt      DRAFT YOLO boxes (score >= --draft-conf) to correct, not ground truth
  review/<id>.jpg      the same frame with coloured hints (see above) and the reasons
  classes.txt          class names in model order (same as the training data)
  manifest.csv, settings.json, LABELLING.md

Example (from android/):
  .model-export-venv/bin/python tools/model/find_hard_frames.py \
      --videos ../data/videos/Weed_VDO_1 ../data/videos/Weed_VDO_5 --out ../data/detector_data/hard_frames_20261112
"""
import argparse
import csv
import json
import random
import sys
from pathlib import Path

import cv2
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from export_weed_crops import list_videos  # noqa: E402

APP_MIN_SCORE = 0.10      # ConfidenceThreshold in VideoFrameAnalyzer.kt
SURE_SCORE = 0.30
MATCH_IOU = 0.30
SPLIT_COVER = 0.30        # after the app's filter: the smaller box still lies this much inside the other
COLOURS = {"draft": (80, 200, 80), "borderline": (0, 220, 255), "flicker": (0, 0, 255),
           "split": (255, 0, 255), "class flip": (0, 140, 255)}


def iou(a, b):
    ix = max(0.0, min(a[2], b[2]) - max(a[0], b[0]))
    iy = max(0.0, min(a[3], b[3]) - max(a[1], b[1]))
    inter = ix * iy
    union = (a[2] - a[0]) * (a[3] - a[1]) + (b[2] - b[0]) * (b[3] - b[1]) - inter
    return inter / union if union > 0 else 0.0


def cover(a, b):
    """Share of the smaller box inside the other."""
    ix = max(0.0, min(a[2], b[2]) - max(a[0], b[0]))
    iy = max(0.0, min(a[3], b[3]) - max(a[1], b[1]))
    small = min((a[2] - a[0]) * (a[3] - a[1]), (b[2] - b[0]) * (b[3] - b[1]))
    return ix * iy / small if small > 0 else 0.0


def app_filter(dets):
    """Same as nonMaxSuppression in WeedModel.kt: drop a box overlapping a better one (IoU > 0.45 or the
    smaller box > 75% inside). Hints are about what the app really keeps."""
    kept = []
    for d in sorted(dets, key=lambda d: d["score"], reverse=True):
        if len(kept) >= 300:
            break
        if all(iou(k["box"], d["box"]) <= 0.45 and cover(k["box"], d["box"]) <= 0.75 for k in kept):
            kept.append(d)
    return kept


def shifted(box, d):
    return (box[0] + d[0], box[1] + d[1], box[2] + d[0], box[3] + d[1])


def ground_shift(prev_grey, grey, scale):
    """Whole-image shift between two frames (phase correlation on small frames), in full-frame pixels."""
    (dx, dy), _ = cv2.phaseCorrelate(prev_grey, grey)
    return dx / scale, dy / scale


def scan_video(video, model, args):
    cap = cv2.VideoCapture(str(video))
    cap.set(cv2.CAP_PROP_ORIENTATION_AUTO, 1)
    fps = cap.get(cv2.CAP_PROP_FPS) or 30.0
    frames, index = [], 0
    while True:
        if not cap.grab():
            break
        if index % args.every_frames == 0:
            ok, bgr = cap.retrieve()
            if ok:
                r = model.predict(bgr, imgsz=args.imgsz, conf=APP_MIN_SCORE, device=args.device, verbose=False)[0]
                dets = app_filter([{"box": tuple(float(v) for v in xyxy), "score": float(s), "cls": int(c)}
                        for xyxy, s, c in zip(r.boxes.xyxy.cpu().numpy(), r.boxes.conf.cpu().numpy(),
                                              r.boxes.cls.cpu().numpy())])
                h, w = bgr.shape[:2]
                scale = 320.0 / max(h, w)
                grey = cv2.cvtColor(cv2.resize(bgr, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA),
                                    cv2.COLOR_BGR2GRAY).astype(np.float32)
                frames.append({"index": index, "time_s": index / fps, "dets": dets, "grey": grey, "scale": scale,
                               "size": (w, h)})
        index += 1
    cap.release()

    for f in frames:
        f["hints"] = []
        sure = [d for d in f["dets"] if d["score"] >= SURE_SCORE]
        for d in f["dets"]:
            if d["score"] < SURE_SCORE:
                f["hints"].append(("borderline", d["box"]))
        for i, a in enumerate(f["dets"]):
            for b in f["dets"][i + 1:]:
                if cover(a["box"], b["box"]) >= SPLIT_COVER and max(a["score"], b["score"]) >= SURE_SCORE:
                    f["hints"].append(("split", a["box"])); f["hints"].append(("split", b["box"]))
        f["sure"] = sure
    for k in range(1, len(frames)):
        prev, cur = frames[k - 1], frames[k]
        cur["shift"] = ground_shift(prev["grey"], cur["grey"], cur["scale"])
    for k in range(1, len(frames) - 1):
        prev, cur, nxt = frames[k - 1], frames[k], frames[k + 1]
        d1, d2 = cur["shift"], nxt["shift"]
        both = (d1[0] + d2[0], d1[1] + d2[1])
        for a in prev["sure"]:
            moved_next = shifted(a["box"], both)
            scores = [iou(moved_next, o["box"]) for o in nxt["sure"]]
            if not scores or max(scores) < MATCH_IOU:
                continue  # not seen again: may have left the view
            here = shifted(a["box"], d1)
            if all(iou(here, o["box"]) < MATCH_IOU * 0.5 for o in cur["dets"]):
                w, h = cur["size"]
                if here[0] > 0 and here[1] > 0 and here[2] < w and here[3] < h:
                    cur["hints"].append(("flicker", here))
        for a in prev["sure"]:
            moved = shifted(a["box"], d1)
            for o in cur["sure"]:
                if iou(moved, o["box"]) >= 0.5 and o["cls"] != a["cls"]:
                    cur["hints"].append(("class flip", o["box"]))
    return frames, fps


def frame_score(f):
    weights = {"flicker": 3.0, "split": 1.5, "class flip": 2.0, "borderline": 0.5}
    return sum(weights[kind] for kind, _ in f["hints"])


def pick_frames(frames, args, rng):
    chosen = []
    for f in sorted(frames, key=frame_score, reverse=True):
        if len(chosen) >= args.max_per_video or frame_score(f) <= 0:
            break
        if all(abs(f["time_s"] - c["time_s"]) >= args.min_gap_seconds for c in chosen):
            chosen.append(f)
    rest = [f for f in frames if all(abs(f["time_s"] - c["time_s"]) >= args.min_gap_seconds for c in chosen)]
    for f in rng.sample(rest, min(args.random_per_video, len(rest))):
        f["random"] = True
        chosen.append(f)
    return sorted(chosen, key=lambda f: f["time_s"])


def read_frame(video, index):
    cap = cv2.VideoCapture(str(video))
    cap.set(cv2.CAP_PROP_ORIENTATION_AUTO, 1)
    cap.set(cv2.CAP_PROP_POS_FRAMES, index)
    ok, bgr = cap.read()
    cap.release()
    return bgr if ok else None


def draw_review(bgr, f, names, draft_conf):
    img = bgr.copy()
    thick = max(2, round(max(img.shape[:2]) / 500))
    for d in f["dets"]:
        if d["score"] >= draft_conf:
            x1, y1, x2, y2 = map(int, d["box"])
            cv2.rectangle(img, (x1, y1), (x2, y2), COLOURS["draft"], thick)
            cv2.putText(img, f"{names[d['cls']]} {d['score']:.2f}", (x1, max(20, y1 - 6)),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.6 * thick / 2, COLOURS["draft"], thick)
    for kind, box in f["hints"]:
        x1, y1, x2, y2 = map(int, box)
        cv2.rectangle(img, (x1, y1), (x2, y2), COLOURS[kind], thick + 1 if kind == "flicker" else thick)
    kinds = sorted({k for k, _ in f["hints"]}) + (["random"] if f.get("random") else [])
    cv2.putText(img, ", ".join(kinds), (12, 40), cv2.FONT_HERSHEY_SIMPLEX, 1.1, (255, 255, 255), 5)
    cv2.putText(img, ", ".join(kinds), (12, 40), cv2.FONT_HERSHEY_SIMPLEX, 1.1, (0, 0, 0), 2)
    return img


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--videos", nargs="+", required=True, help="video files or folders")
    ap.add_argument("--out", required=True, help="new output folder (must not exist)")
    ap.add_argument("--model", default="../shared/model/weed_yolo26s_960.pt")
    ap.add_argument("--imgsz", type=int, default=960)
    ap.add_argument("--every-frames", type=int, default=3, help="run the detector on every Nth frame")
    ap.add_argument("--max-per-video", type=int, default=8, help="hard frames kept per video")
    ap.add_argument("--random-per-video", type=int, default=2)
    ap.add_argument("--min-gap-seconds", type=float, default=1.5, help="kept frames at least this far apart")
    ap.add_argument("--draft-conf", type=float, default=0.25, help="score for draft boxes in labels/")
    ap.add_argument("--seed", type=int, default=20261112)
    ap.add_argument("--device", default="mps")
    args = ap.parse_args(argv)

    out = Path(args.out)
    if out.exists():
        sys.exit(f"Output folder already exists, not overwriting: {out}")
    videos = list_videos(args.videos)
    if not videos:
        sys.exit("No videos found.")
    from ultralytics import YOLO
    model = YOLO(args.model)
    names = {int(k): v for k, v in model.names.items()}
    for sub in ("images", "labels", "review"):
        (out / sub).mkdir(parents=True)
    rng = random.Random(args.seed)
    rows, totals = [], {k: 0 for k in COLOURS if k != "draft"}
    for video in videos:
        frames, fps = scan_video(video, model, args)
        for f in frames:
            for kind, _ in f["hints"]:
                totals[kind] += 1
        chosen = pick_frames(frames, args, rng)
        for f in chosen:
            bgr = read_frame(video, f["index"])
            if bgr is None:
                continue
            fid = f"{video.stem}_f{f['index']:05d}"
            h, w = bgr.shape[:2]
            cv2.imwrite(str(out / "images" / f"{fid}.jpg"), bgr, [cv2.IMWRITE_JPEG_QUALITY, 95])
            with open(out / "labels" / f"{fid}.txt", "w") as lf:
                for d in f["dets"]:
                    if d["score"] >= args.draft_conf:
                        x1, y1, x2, y2 = d["box"]
                        lf.write(f"{d['cls']} {(x1 + x2) / 2 / w:.6f} {(y1 + y2) / 2 / h:.6f} "
                                 f"{(x2 - x1) / w:.6f} {(y2 - y1) / h:.6f}\n")
            cv2.imwrite(str(out / "review" / f"{fid}.jpg"), draw_review(bgr, f, names, args.draft_conf),
                        [cv2.IMWRITE_JPEG_QUALITY, 85])
            count = lambda k: sum(1 for kind, _ in f["hints"] if kind == k)  # noqa: E731
            rows.append({"frame_id": fid, "video": str(video), "frame_index": f["index"], "time_s": f"{f['time_s']:.2f}",
                         "random": int(bool(f.get("random"))), "flicker": count("flicker"), "split": count("split") // 2,
                         "class_flip": count("class flip"), "borderline": count("borderline"),
                         "draft_boxes": sum(1 for d in f["dets"] if d["score"] >= args.draft_conf)})
        print(f"{video.name}: {len(frames)} frames scanned, kept {len(chosen)}", flush=True)
    with open(out / "manifest.csv", "w", newline="") as mf:
        writer = csv.DictWriter(mf, fieldnames=list(rows[0].keys()) if rows else ["frame_id"])
        writer.writeheader(); writer.writerows(rows)
    (out / "classes.txt").write_text("\n".join(names[k] for k in sorted(names)) + "\n")
    (out / "settings.json").write_text(json.dumps({**vars(args), "videos": [str(v) for v in videos],
                                                   "class_names": names, "frames": len(rows),
                                                   "hint_totals_all_scanned_frames": totals}, indent=2))
    (out / "LABELLING.md").write_text(LABELLING)
    print(f"Saved {len(rows)} frames to {out}; hints over all scanned frames: {totals}")


LABELLING = """# Labelling detector boxes (hard frames)

`images/` are full video frames where the detector looked unsure. `labels/` holds DRAFT boxes from the
current model in YOLO format (class x_centre y_centre width height, 0..1), class order as in `classes.txt`
(the same as the original training data). Correct every draft so that each weed has exactly one box:

- Add a box for every weed the model missed. The red box on `review/` marks where a weed seen just before
  and after was missed; yellow boxes are ones the model was unsure about.
- Delete boxes on soil, straw, vine leaves, grapes or trunks.
- One plant = one box: if two boxes cover one plant (magenta on `review/`), keep one covering the whole plant.
- Check the class (orange on `review/` = the model changed its mind between frames).
- A frame with no weeds is still useful: keep it with an empty .txt file.

Use the same labelling tool and box rules as the original training data, then add these frames to it.
Keep frames from a few whole videos aside (not used for training) to check the new model honestly.
"""

if __name__ == "__main__":
    main()
