"""Export weed crops and draft outlines for labelling a weed segmentation model.

For each video: sample frames, run the trained YOLO26 detector, and for each weed box that is
clear of the image edges save
  crops/<id>.jpg        the box plus a margin, from the original upright frame
  drafts/<id>.png       a draft weed outline from the app's green-colour rule (255 = weed, 0 = not),
                        for the labeller to correct (erase grapes/vine leaves, add pale weed parts)
  manifest.csv          where each crop came from (video, time, box, class, confidence)

Read-only on the videos. The output folder must not exist yet (nothing is overwritten).

Example (from android/):
  .model-export-venv/bin/python tools/model/export_weed_crops.py \
      --videos ../data/videos/Weed_VDO_1 ../data/videos/Weed_VDO_5 --out ../data/segmentation_data/crops_20261112 \
      --every-seconds 2 --max-per-video 15
"""
import argparse
import csv
import json
import random
import sys
from pathlib import Path

import cv2
import numpy as np

VIDEO_SUFFIXES = {".mp4", ".mov", ".m4v"}
EDGE_MARGIN_FRACTION = 0.01  # same edge guard as the app's area selection (1% of the shorter side)


def is_green(rgb: np.ndarray) -> np.ndarray:
    """Exact copy of the app's isLikelyGreenVegetation (VegetationCoverage.kt), vectorised."""
    r = rgb[..., 0].astype(np.int32)
    g = rgb[..., 1].astype(np.int32)
    b = rgb[..., 2].astype(np.int32)
    return (g >= 30) & (g - r >= 10) & (g * 100 >= r * 110) & (g * 100 >= b * 108)


def list_videos(paths):
    videos = []
    for p in map(Path, paths):
        if p.is_dir():
            videos += sorted(f for f in p.iterdir() if f.suffix.lower() in VIDEO_SUFFIXES and not f.name.startswith("."))
        elif p.suffix.lower() in VIDEO_SUFFIXES:
            videos.append(p)
    return videos


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--videos", nargs="+", required=True, help="video files or folders")
    ap.add_argument("--out", required=True, help="new output folder (must not exist)")
    ap.add_argument("--model", default="../shared/model/weed_yolo26s_960.pt")
    ap.add_argument("--imgsz", type=int, default=960)
    ap.add_argument("--conf", type=float, default=0.25, help="minimum detector confidence for a crop")
    ap.add_argument("--every-seconds", type=float, default=2.0)
    ap.add_argument("--max-per-video", type=int, default=15)
    ap.add_argument("--margin", type=float, default=0.15, help="extra border around each box, fraction of box size")
    ap.add_argument("--seed", type=int, default=20261112)
    ap.add_argument("--device", default="mps")
    args = ap.parse_args(argv)

    out = Path(args.out)
    if out.exists():
        sys.exit(f"Output folder already exists, not overwriting: {out}")
    videos = list_videos(args.videos)
    if not videos:
        sys.exit("No videos found.")

    from ultralytics import YOLO  # imported late so --help works without the model environment
    model = YOLO(args.model)
    names = {int(k): v for k, v in model.names.items()}

    (out / "crops").mkdir(parents=True)
    (out / "drafts").mkdir()
    rng = random.Random(args.seed)
    rows = []
    for video in videos:
        cap = cv2.VideoCapture(str(video))
        cap.set(cv2.CAP_PROP_ORIENTATION_AUTO, 1)  # upright, as the phone shows it
        fps = cap.get(cv2.CAP_PROP_FPS) or 30.0
        step = max(1, round(fps * args.every_seconds))
        candidates = []
        index = 0
        while True:
            ok = cap.grab()
            if not ok:
                break
            if index % step == 0:
                ok, frame = cap.retrieve()
                if ok:
                    candidates.extend(detect(model, frame, index / fps, args, names))
            index += 1
        cap.release()
        rng.shuffle(candidates)
        for item in candidates[: args.max_per_video]:
            crop_id = f"{video.stem}_{item['time_s']:07.2f}s_{item['box_index']}".replace(".", "p")
            cv2.imwrite(str(out / "crops" / f"{crop_id}.jpg"), item["crop_bgr"], [cv2.IMWRITE_JPEG_QUALITY, 95])
            cv2.imwrite(str(out / "drafts" / f"{crop_id}.png"), item["draft"])
            rows.append({
                "crop_id": crop_id, "video": str(video), "time_s": f"{item['time_s']:.3f}",
                "frame_width": item["frame_w"], "frame_height": item["frame_h"],
                "box_x1": item["box"][0], "box_y1": item["box"][1], "box_x2": item["box"][2], "box_y2": item["box"][3],
                "crop_x1": item["crop"][0], "crop_y1": item["crop"][1], "crop_x2": item["crop"][2], "crop_y2": item["crop"][3],
                "class": item["class"], "confidence": f"{item['confidence']:.3f}",
                "draft_green_fraction_in_box": f"{item['green_fraction']:.3f}",
            })
        print(f"{video.name}: {min(len(candidates), args.max_per_video)} crops (of {len(candidates)} eligible boxes)")

    with open(out / "manifest.csv", "w", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=list(rows[0].keys()) if rows else ["crop_id"])
        writer.writeheader()
        writer.writerows(rows)
    (out / "export_settings.json").write_text(json.dumps({**vars(args), "videos": [str(v) for v in videos],
                                                         "class_names": names, "crops": len(rows)}, indent=2))
    (out / "LABELLING.md").write_text(LABELLING)
    print(f"Saved {len(rows)} crops to {out}")


def detect(model, frame_bgr, time_s, args, names):
    h, w = frame_bgr.shape[:2]
    edge = max(1.0, EDGE_MARGIN_FRACTION * min(w, h))
    result = model.predict(frame_bgr, imgsz=args.imgsz, conf=args.conf, device=args.device, verbose=False)[0]
    items = []
    rgb = cv2.cvtColor(frame_bgr, cv2.COLOR_BGR2RGB)
    for i, (xyxy, conf, cls) in enumerate(zip(result.boxes.xyxy.cpu().numpy(), result.boxes.conf.cpu().numpy(),
                                              result.boxes.cls.cpu().numpy())):
        x1, y1, x2, y2 = (float(v) for v in xyxy)
        if x1 < edge or y1 < edge or x2 > w - edge or y2 > h - edge:
            continue  # partial plant at the edge: not useful for outlining a whole weed
        mx, my = (x2 - x1) * args.margin, (y2 - y1) * args.margin
        cx1, cy1 = max(0, int(x1 - mx)), max(0, int(y1 - my))
        cx2, cy2 = min(w, int(np.ceil(x2 + mx))), min(h, int(np.ceil(y2 + my)))
        crop_rgb = rgb[cy1:cy2, cx1:cx2]
        draft = (is_green(crop_rgb) * 255).astype(np.uint8)
        bx1, by1, bx2, by2 = int(x1) - cx1, int(y1) - cy1, int(np.ceil(x2)) - cx1, int(np.ceil(y2)) - cy1
        in_box = draft[by1:by2, bx1:bx2]
        items.append({
            "time_s": time_s, "box_index": i, "frame_w": w, "frame_h": h,
            "box": (round(x1, 1), round(y1, 1), round(x2, 1), round(y2, 1)), "crop": (cx1, cy1, cx2, cy2),
            "class": names.get(int(cls), str(int(cls))), "confidence": float(conf),
            "crop_bgr": frame_bgr[cy1:cy2, cx1:cx2], "draft": draft,
            "green_fraction": float(in_box.mean() / 255.0) if in_box.size else 0.0,
        })
    return items


LABELLING = """# Labelling weed outlines

Each crop in `crops/` has a draft outline in `drafts/` (white = weed) made by the app's
current green-colour rule. Correct it so that white covers exactly the weed plant:

- Erase grapes, vine leaves, vine bark and any green that is not the weed.
- Add weed parts the colour rule missed (pale, yellow, shaded or dry leaves of the weed).
- Weed only: soil, straw, mulch, stones and other plants' leaves stay black.
- Keep the same file name. Save the corrected outline as a PNG of the same size in a
  `labels/` folder next to `crops/` (white 255 = weed, black 0 = not weed).

Tools that work well: CVAT or Label Studio (polygon or brush, with SAM click-to-outline),
or any image editor that can paint black and white on a layer over the crop.
`manifest.csv` records where every crop came from; do not edit it.
"""

if __name__ == "__main__":
    main()
