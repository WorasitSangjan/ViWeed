"""Retrain the weed detector with extra labelled frames and check it honestly against the current model.

Inputs
  --original   the ORIGINAL training data.yaml (from the Windows PC: C:/Users/worasit.sangjan/Desktop/images)
  --extra      one or more corrected hard-frame folders from tools/model/find_hard_frames.py (images/ + labels/)
  --check-videos  videos whose extra frames are kept OUT of training and used only for the field check
               (default: about 20% of the extra-frame videos, chosen with --seed)

What it does (nothing existing is changed; --out must not exist)
  1. Builds a merged dataset in --out/dataset (links to the image files, copies of the label files):
       train = original train + extra frames from the other videos
       val   = original val (used by YOLO during training, as before)
       field_check = extra frames from the check videos only (never trained on; the "test" split)
  2. Trains a new model from the current weights (same main settings as weed_yolo26s_960).
  3. Scores the CURRENT and the NEW model on field_check AND on the original val, at the app's minimum
     score (0.10), and writes report.json: precision, recall, mAP50 per class.
Copy the new model into the app only after the report shows it is better on field_check; export it with
tools/model/export_mobile_candidate.py.

Example (from android/):
  .model-export-venv/bin/python tools/model/retrain_detector.py --original /path/to/images/data.yaml \
      --extra ../data/detector_data/hard_frames_20261112 --out ../data/detector_data/retrain_01
"""
import argparse
import csv
import json
import os
import random
import shutil
import sys
import time
from pathlib import Path

import yaml

IMAGE_SUFFIXES = {".jpg", ".jpeg", ".png", ".bmp"}
APP_MIN_SCORE = 0.10


def listed_images(entry, root: Path):
    """Image files named by one data.yaml split entry (folder, .txt list, or a list of those)."""
    entries = entry if isinstance(entry, list) else [entry]
    files = []
    for e in entries:
        p = Path(e)
        p = p if p.is_absolute() else root / p
        if p.is_dir():
            files += sorted(f for f in p.rglob("*") if f.suffix.lower() in IMAGE_SUFFIXES)
        elif p.suffix == ".txt":
            files += [Path(line.strip()) if Path(line.strip()).is_absolute() else root / line.strip()
                      for line in p.read_text().splitlines() if line.strip()]
        else:
            sys.exit(f"Cannot read split entry {e} in the original data.yaml")
    return files


def label_for(image: Path) -> Path:
    """YOLO convention: .../images/x.jpg -> .../labels/x.txt"""
    parts = list(image.parts)
    for i in range(len(parts) - 1, -1, -1):
        if parts[i] == "images":
            parts[i] = "labels"
            break
    return Path(*parts).with_suffix(".txt")


def add(images, split_dir: Path, prefix: str):
    (split_dir / "images").mkdir(parents=True, exist_ok=True)
    (split_dir / "labels").mkdir(parents=True, exist_ok=True)
    missing = 0
    for img in images:
        name = f"{prefix}_{img.stem}"
        os.symlink(img.resolve(), split_dir / "images" / f"{name}{img.suffix.lower()}")
        label = label_for(img)
        if label.exists():
            shutil.copyfile(label, split_dir / "labels" / f"{name}.txt")
        else:
            missing += 1  # no label file = no weeds in this image (YOLO convention)
    return missing


def evaluate(weights, data_yaml, split, args):
    from ultralytics import YOLO
    m = YOLO(weights).val(data=str(data_yaml), split=split, imgsz=args.imgsz, conf=APP_MIN_SCORE,
                          device=args.device, plots=False, verbose=False,
                          # keep YOLO's scoring files inside the run folder (default is ./runs/detect)
                          project=str(Path(args.out).resolve() / "scoring"), name=split)
    names = m.names
    per_class = {}
    for i, c in enumerate(m.box.ap_class_index):
        p, r, ap50, _ = m.box.class_result(i)
        per_class[names[int(c)]] = {"precision": round(float(p), 3), "recall": round(float(r), 3),
                                    "mAP50": round(float(ap50), 3)}
    return {"precision": round(float(m.box.mp), 3), "recall": round(float(m.box.mr), 3),
            "mAP50": round(float(m.box.map50), 3), "mAP50_95": round(float(m.box.map), 3), "per_class": per_class}


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--original", required=True, help="original training data.yaml")
    ap.add_argument("--extra", nargs="+", required=True, help="corrected hard-frame folders")
    ap.add_argument("--out", required=True, help="new output folder (must not exist)")
    ap.add_argument("--current", default="../shared/model/weed_yolo26s_960.pt")
    ap.add_argument("--check-videos", nargs="*", default=None, help="video names (stems) kept for the field check")
    ap.add_argument("--check-fraction", type=float, default=0.2)
    ap.add_argument("--epochs", type=int, default=150)
    ap.add_argument("--patience", type=int, default=30)
    ap.add_argument("--batch", type=int, default=4)
    ap.add_argument("--imgsz", type=int, default=960)
    ap.add_argument("--seed", type=int, default=20261112)
    ap.add_argument("--device", default="mps")
    ap.add_argument("--prepare-only", action="store_true", help="build the dataset and stop (no training)")
    args = ap.parse_args(argv)

    out = Path(args.out)
    if out.exists():
        sys.exit(f"Output folder already exists, not overwriting: {out}")
    original_yaml = Path(args.original)
    spec = yaml.safe_load(original_yaml.read_text())
    root = Path(spec.get("path") or original_yaml.parent)
    root = root if root.is_absolute() else original_yaml.parent / root
    if not root.exists():
        root = original_yaml.parent  # data.yaml copied from Windows: its "path" points to C:\...
    names = spec["names"]
    names = {i: n for i, n in enumerate(names)} if isinstance(names, list) else {int(k): v for k, v in names.items()}
    from ultralytics import YOLO
    current_names = {int(k): v for k, v in YOLO(args.current).names.items()}
    if names != current_names:
        sys.exit(f"Class names differ: data.yaml {names} vs current model {current_names}")

    extra = []  # (video stem, image path)
    for folder in map(Path, args.extra):
        with open(folder / "manifest.csv") as f:
            for row in csv.DictReader(f):
                img = folder / "images" / f"{row['frame_id']}.jpg"
                if not (folder / "labels" / f"{row['frame_id']}.txt").exists():
                    sys.exit(f"Missing label file for {img.name}; an image with no weeds needs an EMPTY .txt")
                extra.append((Path(row["video"]).stem, img))
    stems = sorted({s for s, _ in extra})
    if args.check_videos is None:
        rng = random.Random(args.seed)
        shuffled = stems[:]
        rng.shuffle(shuffled)
        check = set(shuffled[: max(1, round(len(stems) * args.check_fraction))])
    else:
        check = set(args.check_videos)

    dataset = out / "dataset"
    original_train = listed_images(spec["train"], root)
    original_val = listed_images(spec["val"], root)
    missing = {
        "train_original": add(original_train, dataset / "train", "orig"),
        "train_extra": add([i for s, i in extra if s not in check], dataset / "train", "hard"),
        "val": add(original_val, dataset / "val", "orig"),
        "field_check": add([i for s, i in extra if s in check], dataset / "field_check", "hard"),
    }
    data_yaml = dataset / "data.yaml"
    data_yaml.write_text(yaml.safe_dump({"path": str(dataset.resolve()), "train": "train/images", "val": "val/images",
                                         "test": "field_check/images", "names": names}, sort_keys=False))
    counts = {"train_original": len(original_train), "train_extra": sum(1 for s, _ in extra if s not in check),
              "val": len(original_val), "field_check": sum(1 for s, _ in extra if s in check)}
    print(f"Dataset: {counts}; images without a label file (treated as no weeds): {missing}")
    report = {"settings": vars(args), "counts": counts, "images_without_label_file": missing,
              "check_videos": sorted(check)}
    if args.prepare_only:
        (out / "report.json").write_text(json.dumps(report, indent=2))
        return

    started = time.time()
    YOLO(args.current).train(data=str(data_yaml), epochs=args.epochs, patience=args.patience, batch=args.batch,
                             imgsz=args.imgsz, device=args.device, project=str(out.resolve()), name="train",
                             seed=args.seed, degrees=0.0, scale=0.5, fliplr=0.5, mosaic=1.0, close_mosaic=10)
    new_weights = out / "train" / "weights" / "best.pt"
    report["training_minutes"] = round((time.time() - started) / 60, 1)
    report["new_weights"] = str(new_weights)
    report["field_check"] = {"current": evaluate(args.current, data_yaml, "test", args),
                             "new": evaluate(new_weights, data_yaml, "test", args)}
    report["original_val"] = {"current": evaluate(args.current, data_yaml, "val", args),
                              "new": evaluate(new_weights, data_yaml, "val", args)}
    (out / "report.json").write_text(json.dumps(report, indent=2))
    print(json.dumps({k: report[k] for k in ("field_check", "original_val")}, indent=2))


if __name__ == "__main__":
    main()
