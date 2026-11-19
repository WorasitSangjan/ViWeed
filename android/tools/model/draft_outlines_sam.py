"""Make better starting outlines for weed-outline labelling with Segment Anything (SAM 2.1), guided by each detector box.

The crops from tools/model/export_weed_crops.py start with colour-rule drafts (drafts/), which keep vine leaves and miss
pale or dry weed parts. This tool writes a second set, drafts_sam/<crop_id>.png (255 = weed, 0 = not weed, same size
as the crop): SAM outlines the object inside the detector box, and only the part inside the box (plus a small margin)
is kept. The labeller then corrects whichever draft is closer and saves it in labels/ as before.

Nothing existing is changed: --out must not exist; crops/, drafts/ and labels/ are only read. A review sheet
(review_sam.jpg) shows crop, colour draft and SAM draft side by side for the first crops.

Example (from android/):
  .model-export-venv/bin/python tools/model/draft_outlines_sam.py \
      --data ~/Desktop/Paper_ViWeed/data/segmentation_data/crops_20261112 \
      --weights ~/Desktop/Paper_ViWeed/data/models/sam2.1_b.pt
"""
import argparse
import csv
from pathlib import Path

import cv2
import numpy as np

BOX_MARGIN = 0.05  # share of box size kept around the box; SAM may follow leaves slightly past the detector box


def box_in_crop(row):
    cx1, cy1 = int(row["crop_x1"]), int(row["crop_y1"])
    return (float(row["box_x1"]) - cx1, float(row["box_y1"]) - cy1,
            float(row["box_x2"]) - cx1, float(row["box_y2"]) - cy1)


def sam_mask(model, crop_bgr, box, device):
    result = model.predict(crop_bgr, bboxes=[list(box)], device=device, verbose=False)[0]
    if result.masks is None or len(result.masks.data) == 0:
        return np.zeros(crop_bgr.shape[:2], np.uint8)
    mask = result.masks.data[0].cpu().numpy() > 0.5
    if mask.shape != crop_bgr.shape[:2]:
        mask = cv2.resize(mask.astype(np.uint8), (crop_bgr.shape[1], crop_bgr.shape[0]), interpolation=cv2.INTER_NEAREST) > 0
    x1, y1, x2, y2 = box
    mx, my = (x2 - x1) * BOX_MARGIN, (y2 - y1) * BOX_MARGIN
    keep = np.zeros_like(mask)
    keep[max(0, int(y1 - my)):int(np.ceil(y2 + my)), max(0, int(x1 - mx)):int(np.ceil(x2 + mx))] = True
    return ((mask & keep) * 255).astype(np.uint8)


def overlay(crop_bgr, mask, colour):
    out = crop_bgr.copy()
    tint = np.zeros_like(out)
    tint[:] = colour
    sel = mask > 0
    out[sel] = (0.55 * out[sel] + 0.45 * tint[sel]).astype(np.uint8)
    contours, _ = cv2.findContours((mask > 0).astype(np.uint8), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    cv2.drawContours(out, contours, -1, colour, 1)
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--data", required=True, help="crop export folder (crops/, drafts/, manifest.csv)")
    ap.add_argument("--weights", required=True, help="SAM weights file, e.g. sam2.1_b.pt (downloaded on first use)")
    ap.add_argument("--out", default=None, help="output folder name inside --data (default drafts_sam; must not exist)")
    ap.add_argument("--review", type=int, default=24, help="crops shown on the review sheet")
    ap.add_argument("--device", default="mps")
    args = ap.parse_args(argv)

    from ultralytics import SAM

    data = Path(args.data).expanduser()
    out = data / (args.out or "drafts_sam")
    if out.exists():
        raise SystemExit(f"{out} already exists; choose another --out")
    weights = Path(args.weights).expanduser()
    weights.parent.mkdir(parents=True, exist_ok=True)
    model = SAM(str(weights))
    with open(data / "manifest.csv") as f:
        rows = list(csv.DictReader(f))
    out.mkdir()
    tiles, empty = [], 0
    for i, row in enumerate(rows):
        crop = cv2.imread(str(data / "crops" / f"{row['crop_id']}.jpg"))
        mask = sam_mask(model, crop, box_in_crop(row), args.device)
        empty += int(not mask.any())
        cv2.imwrite(str(out / f"{row['crop_id']}.png"), mask)
        if i < args.review:
            colour_draft = cv2.imread(str(data / "drafts" / f"{row['crop_id']}.png"), cv2.IMREAD_GRAYSCALE)
            tile = np.hstack([crop, overlay(crop, colour_draft, (0, 0, 255)), overlay(crop, mask, (255, 160, 0))])
            tiles.append(cv2.resize(tile, (int(tile.shape[1] * 200 / tile.shape[0]), 200)))
    if tiles:
        width = max(t.shape[1] for t in tiles)
        sheet = np.vstack([cv2.copyMakeBorder(t, 2, 2, 0, width - t.shape[1], cv2.BORDER_CONSTANT, value=(255, 255, 255))
                           for t in tiles])
        cv2.imwrite(str(out.parent / f"review_{out.name}.jpg"), sheet, [cv2.IMWRITE_JPEG_QUALITY, 85])
    (out / "README.txt").write_text(
        "SAM 2.1 outlines guided by the detector box (tools/model/draft_outlines_sam.py). 255 = weed.\n"
        "Starting points only: correct them and save the result in labels/ (see LABELLING.md).\n")
    print(f"{len(rows)} drafts written to {out} ({empty} empty); review sheet: review_{out.name}.jpg "
          "(left: crop, middle: colour-rule draft in red, right: SAM draft in blue)")


if __name__ == "__main__":
    main()
