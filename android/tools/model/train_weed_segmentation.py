"""Train the weed-outline (segmentation) model and export it for the app.

Data: an export folder from tools/model/export_weed_crops.py with corrected outlines in labels/<crop_id>.png
(255 = weed). Crops are split into training and checking sets BY VIDEO, so the check uses unseen videos.

Model: torchvision LR-ASPP MobileNetV3-Large, one output (weed probability), S x S input (default 256).
The exported file matches the app's MaskModel contract:
  input  [1, S, S, 3] float32 RGB 0..1 (normalisation is inside the model)
  output [1, S, S, 1] float32 weed probability 0..1

Reports, on the checking videos, per crop: outline IoU and weed-area error (predicted vs labelled weed
pixels inside the detector box), for the model AND for the app's current green-colour rule (baseline).

Example (from android/):
  .model-export-venv/bin/python tools/model/train_weed_segmentation.py \
      --data ../data/segmentation_data/crops_20261112 --out ../data/segmentation_data/model_run_01 --epochs 60
Nothing is written into app assets; copy the exported weed_seg.tflite there only after reviewing the report.
"""
import argparse
import csv
import json
import random
import sys
import time
from pathlib import Path

import cv2
import numpy as np
import torch
import torch.nn as nn
import torch.nn.functional as F
from torch.utils.data import DataLoader, Dataset

sys.path.insert(0, str(Path(__file__).resolve().parent))
from export_weed_crops import is_green  # noqa: E402  same colour rule as the app

MEAN = torch.tensor([0.485, 0.456, 0.406]).view(1, 3, 1, 1)
STD = torch.tensor([0.229, 0.224, 0.225]).view(1, 3, 1, 1)


def load_items(data: Path, label_dir: str):
    with open(data / "manifest.csv") as f:
        rows = list(csv.DictReader(f))
    items = []
    for row in rows:
        label = data / label_dir / f"{row['crop_id']}.png"
        if label.exists():
            items.append((row, data / "crops" / f"{row['crop_id']}.jpg", label))
    return items


def box_in_crop(row):
    cx1, cy1 = int(row["crop_x1"]), int(row["crop_y1"])
    return (int(float(row["box_x1"])) - cx1, int(float(row["box_y1"])) - cy1,
            int(np.ceil(float(row["box_x2"]))) - cx1, int(np.ceil(float(row["box_y2"]))) - cy1)


class Crops(Dataset):
    def __init__(self, items, size, augment):
        self.items, self.size, self.augment = items, size, augment

    def __len__(self):
        return len(self.items)

    def __getitem__(self, i):
        _, crop_path, label_path = self.items[i]
        image = cv2.cvtColor(cv2.imread(str(crop_path)), cv2.COLOR_BGR2RGB)
        mask = (cv2.imread(str(label_path), cv2.IMREAD_GRAYSCALE) > 127).astype(np.float32)
        if self.augment:
            if random.random() < 0.5:
                image, mask = image[:, ::-1], mask[:, ::-1]
            if random.random() < 0.5:
                image, mask = image[::-1], mask[::-1]
            image = np.clip(image.astype(np.float32) * random.uniform(0.75, 1.25) + random.uniform(-20, 20), 0, 255)
        image = cv2.resize(np.ascontiguousarray(image).astype(np.float32), (self.size, self.size), interpolation=cv2.INTER_AREA)
        mask = cv2.resize(np.ascontiguousarray(mask), (self.size, self.size), interpolation=cv2.INTER_NEAREST)
        return torch.from_numpy(image / 255.0).float(), torch.from_numpy(mask)[None]


class PhoneModel(nn.Module):
    """NHWC RGB 0..1 in, NHWC probability out: exactly what MaskModel feeds and reads."""

    def __init__(self, pretrained: bool):
        super().__init__()
        from torchvision.models.segmentation import lraspp_mobilenet_v3_large
        from torchvision.models import MobileNet_V3_Large_Weights
        self.net = lraspp_mobilenet_v3_large(num_classes=1,
                                             weights_backbone=MobileNet_V3_Large_Weights.IMAGENET1K_V1 if pretrained else None)

    def logits(self, nhwc):
        x = (nhwc.permute(0, 3, 1, 2).contiguous() - MEAN.to(nhwc.device)) / STD.to(nhwc.device)
        return self.net(x)["out"]

    def forward(self, nhwc):
        return torch.sigmoid(self.logits(nhwc)).permute(0, 2, 3, 1).contiguous()


def dice_loss(logits, target):
    p = torch.sigmoid(logits)
    inter = (p * target).sum((1, 2, 3))
    return 1 - ((2 * inter + 1) / (p.sum((1, 2, 3)) + target.sum((1, 2, 3)) + 1)).mean()


def evaluate(model, items, size, device):
    """Per crop on full-resolution crops: IoU and weed-area error inside the box, model vs colour rule."""
    model.eval()
    rows = []
    with torch.no_grad():
        for row, crop_path, label_path in items:
            bgr = cv2.imread(str(crop_path))
            rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB)
            truth = cv2.imread(str(label_path), cv2.IMREAD_GRAYSCALE) > 127
            small = cv2.resize(rgb.astype(np.float32), (size, size), interpolation=cv2.INTER_AREA) / 255.0
            prob = model(torch.from_numpy(small)[None].float().to(device))[0, ..., 0].cpu().numpy()
            pred = cv2.resize(prob, (rgb.shape[1], rgb.shape[0]), interpolation=cv2.INTER_NEAREST) >= 0.5
            colour = is_green(rgb)
            x1, y1, x2, y2 = box_in_crop(row)
            t, m, c = truth[y1:y2, x1:x2], pred[y1:y2, x1:x2], colour[y1:y2, x1:x2]
            def iou(a, b):
                u = (a | b).sum()
                return float((a & b).sum() / u) if u else 1.0
            def area_error(a):
                return float((a.sum() - t.sum()) / max(t.sum(), 1))
            rows.append({"crop_id": row["crop_id"], "video": row["video"], "truth_pixels": int(t.sum()),
                         "model_iou": iou(m, t), "colour_iou": iou(c, t),
                         "model_area_error": area_error(m), "colour_area_error": area_error(c)})
    def summary(key):
        values = np.array([r[key] for r in rows])
        return {"median": float(np.median(values)), "mean": float(values.mean()),
                "mean_abs": float(np.abs(values).mean())} if len(values) else None
    total_truth = sum(r["truth_pixels"] for r in rows)
    return {
        "crops": len(rows),
        "model_iou": summary("model_iou"), "colour_rule_iou": summary("colour_iou"),
        "model_area_error": summary("model_area_error"), "colour_rule_area_error": summary("colour_area_error"),
        "model_total_area_error": float(sum(r["model_area_error"] * max(r["truth_pixels"], 1) for r in rows) / max(total_truth, 1)),
        "colour_rule_total_area_error": float(sum(r["colour_area_error"] * max(r["truth_pixels"], 1) for r in rows) / max(total_truth, 1)),
    }, rows


def export_tflite(model, size, path):
    import litert_torch
    from ai_edge_litert.interpreter import Interpreter
    model = model.cpu().eval()
    sample = torch.rand(1, size, size, 3)
    edge = litert_torch.convert(model, (sample,))
    edge.export(str(path))
    interpreter = Interpreter(model_path=str(path))
    interpreter.allocate_tensors()
    inp, out = interpreter.get_input_details()[0], interpreter.get_output_details()[0]
    interpreter.set_tensor(inp["index"], sample.numpy())
    interpreter.invoke()
    phone = interpreter.get_tensor(out["index"])
    with torch.no_grad():
        reference = model(sample).numpy()
    return {"input_shape": [int(v) for v in inp["shape"]], "output_shape": [int(v) for v in out["shape"]],
            "max_abs_difference_vs_pytorch": float(np.abs(phone - reference).max()),
            "bytes": path.stat().st_size}


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--data", required=True)
    ap.add_argument("--labels", default="labels", help="label folder name inside --data")
    ap.add_argument("--out", required=True, help="new output folder (must not exist)")
    ap.add_argument("--size", type=int, default=256)
    ap.add_argument("--epochs", type=int, default=60)
    ap.add_argument("--batch", type=int, default=16)
    ap.add_argument("--lr", type=float, default=1e-3)
    ap.add_argument("--check-fraction", type=float, default=0.2, help="share of VIDEOS held out for checking")
    ap.add_argument("--no-pretrained", action="store_true", help="do not download ImageNet backbone weights")
    ap.add_argument("--seed", type=int, default=20261112)
    ap.add_argument("--device", default="mps" if torch.backends.mps.is_available() else "cpu")
    args = ap.parse_args(argv)

    out = Path(args.out)
    if out.exists():
        sys.exit(f"Output folder already exists, not overwriting: {out}")
    data = Path(args.data)
    items = load_items(data, args.labels)
    if len(items) < 10:
        sys.exit(f"Only {len(items)} labelled crops found in {data / args.labels}; label more first.")
    random.seed(args.seed); np.random.seed(args.seed); torch.manual_seed(args.seed)
    videos = sorted({row["video"] for row, _, _ in items})
    random.shuffle(videos)
    check_videos = set(videos[: max(1, round(len(videos) * args.check_fraction))])
    train = [i for i in items if i[0]["video"] not in check_videos]
    check = [i for i in items if i[0]["video"] in check_videos]
    if not train:
        sys.exit("Every labelled crop is in the checking videos; label crops from more videos.")
    out.mkdir(parents=True)

    device = torch.device(args.device)
    model = PhoneModel(pretrained=not args.no_pretrained).to(device)
    optimiser = torch.optim.AdamW(model.parameters(), lr=args.lr, weight_decay=1e-4)
    schedule = torch.optim.lr_scheduler.CosineAnnealingLR(optimiser, T_max=args.epochs)
    loader = DataLoader(Crops(train, args.size, augment=True), batch_size=args.batch, shuffle=True, num_workers=0)
    started = time.time()
    for epoch in range(args.epochs):
        model.train()
        total = 0.0
        for image, mask in loader:
            image, mask = image.to(device), mask.to(device)
            logits = model.logits(image)
            loss = F.binary_cross_entropy_with_logits(logits, mask) + dice_loss(logits, mask)
            optimiser.zero_grad(); loss.backward(); optimiser.step()
            total += float(loss) * len(image)
        schedule.step()
        print(f"epoch {epoch + 1}/{args.epochs} loss {total / len(train):.4f}", flush=True)

    summary, per_crop = evaluate(model, check, args.size, device)
    torch.save(model.state_dict(), out / "weed_seg.pt")
    export = export_tflite(model, args.size, out / "weed_seg.tflite")
    report = {"settings": {**vars(args)}, "labelled_crops": len(items), "train_crops": len(train),
              "check_crops": len(check), "check_videos": sorted(check_videos),
              "training_minutes": round((time.time() - started) / 60, 1), "check": summary, "export": export}
    (out / "report.json").write_text(json.dumps(report, indent=2))
    with open(out / "check_per_crop.csv", "w", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=list(per_crop[0].keys()))
        writer.writeheader(); writer.writerows(per_crop)
    print(json.dumps({"check": summary, "export": export}, indent=2))


if __name__ == "__main__":
    main()
