"""Local, experimental Depth Anything V2 metric-depth runner. Does not modify ViWeed."""

import argparse
import hashlib
import importlib.metadata
import json
import math
import pathlib
import platform
import subprocess
import sys
import tempfile
import time
from datetime import datetime, timezone

ROOT = pathlib.Path(__file__).resolve().parents[1]
REPOSITORY = "https://github.com/DepthAnything/Depth-Anything-V2.git"
SOURCE_COMMIT = "a561b849ebae10a6f5ef49e26c83cbbcd36c71bf"
MODEL_ID = "depth-anything/Depth-Anything-V2-Metric-VKITTI-Small"
MODEL_REVISION = "c725b8589bdf6ab04072cab74c0467830db80d6d"
WEIGHT_NAME = "depth_anything_v2_metric_vkitti_vits.pth"
WEIGHT_SHA256 = "9203e538d35255c90dda4b7fedb47ff33fe725497bcca3b1e53b3a65ee63f0cb"
WEIGHT_URL = f"https://huggingface.co/{MODEL_ID}/resolve/{MODEL_REVISION}/{WEIGHT_NAME}"
CACHE = ROOT / "build/depth_anything_research"


def sha256_file(path):
    digest = hashlib.sha256()
    with pathlib.Path(path).open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def git(repo, *args):
    return subprocess.check_output(["git", "-C", str(repo), *args], text=True).strip()


def verify_assets(repo, checkpoint):
    if git(repo, "rev-parse", "HEAD") != SOURCE_COMMIT:
        raise ValueError("Upstream source does not match the pinned commit; run prepare in a fresh directory.")
    if git(repo, "status", "--porcelain", "--untracked-files=no"):
        raise ValueError("Upstream tracked files have local edits; refusing to execute modified model code.")
    if sha256_file(checkpoint) != WEIGHT_SHA256:
        raise ValueError("Checkpoint SHA-256 mismatch; it is not the pinned Small outdoor metric model.")


def prepare(args):
    if not args.repo_dir.exists():
        args.repo_dir.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run(["git", "clone", "--depth", "1", "--no-checkout", REPOSITORY, str(args.repo_dir)], check=True)
        if git(args.repo_dir, "rev-parse", "HEAD") != SOURCE_COMMIT:
            subprocess.run(["git", "-C", str(args.repo_dir), "fetch", "--depth", "1", "origin", SOURCE_COMMIT], check=True)
        subprocess.run(["git", "-C", str(args.repo_dir), "checkout", "--detach", SOURCE_COMMIT], check=True)
    if not args.checkpoint.exists():
        args.checkpoint.parent.mkdir(parents=True, exist_ok=True)
        with tempfile.TemporaryDirectory(dir=args.checkpoint.parent) as temporary:
            download = pathlib.Path(temporary) / WEIGHT_NAME
            subprocess.run(["curl", "--fail", "--location", "--retry", "2", "--max-time", "300",
                            "--output", str(download), WEIGHT_URL], check=True)
            if sha256_file(download) != WEIGHT_SHA256:
                raise ValueError("Downloaded checkpoint failed checksum verification.")
            download.rename(args.checkpoint)
    verify_assets(args.repo_dir, args.checkpoint)
    print(f"Pinned source: {SOURCE_COMMIT}\nVerified metric checkpoint: {args.checkpoint}")
    print("Preparation downloads public code/weights only; no vineyard images are uploaded.")


def choose_device(requested, cuda_available, mps_available):
    available = {"cpu": True, "cuda": cuda_available, "mps": mps_available}
    if requested == "auto":
        return "cuda" if cuda_available else "mps" if mps_available else "cpu"
    if requested not in available or not available[requested]:
        raise ValueError(f"Requested device is unavailable: {requested}")
    return requested


def summarize_depth(depth):
    import numpy as np

    valid = depth[np.isfinite(depth) & (depth > 0)]
    if not valid.size:
        raise ValueError("No finite positive depth predictions.")
    values = np.percentile(valid, [0, 25, 50, 75, 100])
    return dict(zip(("minMeters", "q25Meters", "medianMeters", "q75Meters", "maxMeters"), map(float, values)),
                validPixelCount=int(valid.size), invalidPixelCount=int(depth.size - valid.size))


def box_bounds(box, width, height):
    values = [float(box[key]) for key in ("x", "y", "width", "height")]
    x, y, w, h = values
    if not all(math.isfinite(v) for v in values) or w <= 0 or h <= 0:
        raise ValueError("Invalid recorded detection box.")
    left, top = max(0, math.floor(x - w / 2)), max(0, math.floor(y - h / 2))
    right, bottom = min(width, math.ceil(x + w / 2)), min(height, math.ceil(y + h / 2))
    if right <= left or bottom <= top:
        raise ValueError("Detection box does not intersect the source frame.")
    return left, top, right, bottom


def load_inputs(args):
    if args.audit_report:
        if not args.image_dir:
            raise ValueError("--audit-report requires --image-dir containing the original frame extracts.")
        audit = json.loads(args.audit_report.read_text())
        frames = audit["frames"]
        if args.frames:
            requested = set(args.frames)
            frames = [frame for frame in frames if frame["frame"] in requested]
            if {frame["frame"] for frame in frames} != requested:
                raise ValueError("A requested frame is missing from the audit report.")
        inputs = []
        for frame in frames:
            name = frame["image"]
            if pathlib.Path(name).name != name:
                raise ValueError("Audit image must be a filename, not a directory traversal.")
            inputs.append({"id": f"frame_{int(frame['frame'])}", "path": args.image_dir / name,
                           "sourceVideo": audit["sourceVideo"], "timeUs": frame["timeUs"],
                           "expectedShape": (frame["height"], frame["width"]),
                           "boxes": [item["box"] for item in frame["measurements"]]})
    else:
        if args.frames:
            raise ValueError("--frames is only used with an audit report.")
        inputs = [{"id": f"image_{index + 1}", "path": path, "boxes": []}
                  for index, path in enumerate(args.images)]
    if not inputs or len(inputs) > 50:
        raise ValueError("Supply 1 to 50 frames for this bounded research experiment.")
    if len({item["id"] for item in inputs}) != len(inputs):
        raise ValueError("Duplicate frame IDs in input.")
    for item in inputs:
        item["path"] = item["path"].resolve(strict=True)
    return inputs


def model_and_transform(repo, checkpoint, device):
    import torch
    from torchvision.transforms import Compose

    # The relative and metric implementations share a package name; import only the metric tree.
    metric_root = (repo / "metric_depth").resolve()
    sys.path.insert(0, str(metric_root))
    from depth_anything_v2.dpt import DepthAnythingV2
    from depth_anything_v2.util.transform import NormalizeImage, PrepareForNet, Resize

    module_path = pathlib.Path(sys.modules[DepthAnythingV2.__module__].__file__).resolve()
    if not module_path.is_relative_to(metric_root):
        raise ValueError("Wrong Depth Anything module loaded; run this tool in a fresh Python process.")
    model = DepthAnythingV2(encoder="vits", features=64, out_channels=[48, 96, 192, 384], max_depth=80)
    model.load_state_dict(torch.load(checkpoint, map_location="cpu", weights_only=True), strict=True)
    model = model.to(device).eval()
    import cv2

    transform = Compose([
        Resize(width=518, height=518, resize_target=False, keep_aspect_ratio=True,
               ensure_multiple_of=14, resize_method="lower_bound", image_interpolation_method=cv2.INTER_CUBIC),
        NormalizeImage(mean=[0.485, 0.456, 0.406], std=[0.229, 0.224, 0.225]), PrepareForNet(),
    ])
    return model, transform


def predict(model, transform, image, device):
    import cv2
    import torch
    import torch.nn.functional as functional

    # Same upstream preprocessing/interpolation, but honor the explicitly selected device.
    prepared = transform({"image": cv2.cvtColor(image, cv2.COLOR_BGR2RGB) / 255.0})["image"]
    tensor = torch.from_numpy(prepared).unsqueeze(0).to(device)
    with torch.inference_mode():
        depth = model(tensor)
        depth = functional.interpolate(depth[:, None], image.shape[:2], mode="bilinear", align_corners=True)[0, 0]
    return depth.cpu().numpy().astype("float32", copy=False), list(tensor.shape)


def sync(torch, device):
    if device == "cuda":
        torch.cuda.synchronize()
    elif device == "mps":
        torch.mps.synchronize()


def save_preview(image, depth, boxes, output, display_max):
    import cv2
    import numpy as np

    display = np.nan_to_num(depth, nan=0.0, posinf=display_max, neginf=0.0)
    color = cv2.applyColorMap((np.clip(display / display_max, 0, 1) * 255).astype("uint8"), cv2.COLORMAP_TURBO)
    color[~np.isfinite(depth) | (depth <= 0)] = 0
    source = image.copy()
    for box in boxes:
        left, top, right, bottom = box_bounds(box, image.shape[1], image.shape[0])
        for panel in (source, color):
            cv2.rectangle(panel, (left, top), (right - 1, bottom - 1), (0, 255, 255), 3)
            cv2.putText(panel, f"#{box['id']}", (left, max(32, top - 8)), cv2.FONT_HERSHEY_SIMPLEX, 1, (0, 255, 255), 2)
    height = min(960, image.shape[0])
    width = round(image.shape[1] * height / image.shape[0])
    preview = np.full((height + 95, width * 2, 3), 255, dtype="uint8")
    preview[45:45 + height, :width] = cv2.resize(source, (width, height))
    preview[45:45 + height, width:] = cv2.resize(color, (width, height))
    font = cv2.FONT_HERSHEY_SIMPLEX
    cv2.putText(preview, "Source / saved boxes", (12, 28), font, 0.55, (0, 0, 0), 1)
    cv2.putText(preview, "Predicted depth, NOT weed height", (width + 12, 28), font, 0.5, (0, 0, 0), 1)
    cv2.putText(preview, f"Fixed color scale: 0 to {display_max:g} m; values above this saturate. UNVALIDATED.",
                (12, height + 78), font, 0.48, (0, 0, 0), 1)
    if not cv2.imwrite(str(output), preview):
        raise ValueError(f"Cannot write preview: {output}")


def run(args):
    import cv2
    import numpy as np
    import torch

    verify_assets(args.repo_dir, args.checkpoint)
    inputs = load_inputs(args)
    device = choose_device(args.device, torch.cuda.is_available(), torch.backends.mps.is_available())
    args.output_dir.mkdir(parents=True, exist_ok=False)
    started = time.perf_counter()
    model, transform = model_and_transform(args.repo_dir, args.checkpoint, device)
    sync(torch, device)
    load_seconds = time.perf_counter() - started
    results = []
    warmup_seconds = 0.0
    for index, item in enumerate(inputs):
        image = cv2.imread(str(item["path"]), cv2.IMREAD_COLOR)
        if image is None:
            raise ValueError(f"Cannot decode image: {item['path']}")
        if "expectedShape" in item and image.shape[:2] != item["expectedShape"]:
            raise ValueError("Image dimensions differ from saved box coordinates; do not rotate/crop audit frames.")
        if index == 0:
            started = time.perf_counter()
            predict(model, transform, image, device)
            sync(torch, device)
            warmup_seconds = time.perf_counter() - started
        sync(torch, device)
        started = time.perf_counter()
        depth, shape = predict(model, transform, image, device)
        sync(torch, device)
        seconds = time.perf_counter() - started
        if depth.shape != image.shape[:2]:
            raise ValueError("Depth output is not aligned to the original image.")
        stats = summarize_depth(depth)
        raw_name, preview_name = item["id"] + "_depth_m.npy", item["id"] + "_preview.png"
        np.save(args.output_dir / raw_name, depth, allow_pickle=False)
        save_preview(image, depth, item["boxes"], args.output_dir / preview_name, args.display_max_meters)
        box_results = []
        for box in item["boxes"]:
            left, top, right, bottom = box_bounds(box, image.shape[1], image.shape[0])
            box_results.append({"trackId": box["id"], "boundsXYXY": [left, top, right, bottom],
                                "predictedBoxDepth": summarize_depth(depth[top:bottom, left:right]),
                                "weedHeightMeters": None,
                                "note": "All box pixels, including soil/gaps. Depth is not vertical weed height."})
        results.append({"id": item["id"], "inputImage": str(item["path"]), "inputSha256": sha256_file(item["path"]),
                        "sourceVideo": item.get("sourceVideo"), "sourceTimestampUs": item.get("timeUs"),
                        "width": image.shape[1], "height": image.shape[0], "modelInputShape": shape,
                        "predictionSeconds": seconds, "predictedDepth": stats, "rawDepthFile": raw_name,
                        "previewFile": preview_name, "boxes": box_results})
        print(f"{item['id']}: {seconds:.3f}s; median predicted depth {stats['medianMeters']:.3f} m (UNVALIDATED)", flush=True)
    report = {"schemaVersion": 1, "createdAt": datetime.now(timezone.utc).isoformat(),
              "experiment": "Depth Anything V2 Small outdoor metric depth", "validatedForProduction": False,
              "originalProject": "https://depth-anything.github.io/", "upstreamRepository": REPOSITORY,
              "sourceCommit": SOURCE_COMMIT, "modelId": MODEL_ID, "modelRevision": MODEL_REVISION,
              "checkpointSha256": WEIGHT_SHA256, "modelLicense": "Apache-2.0", "maxDepthMeters": 80,
              "device": device, "platform": platform.platform(), "python": sys.version,
              "packages": {name: importlib.metadata.version(name) for name in ("torch", "torchvision", "numpy", "opencv-python")},
              "modelLoadSeconds": load_seconds, "warmupSeconds": warmup_seconds,
              "predictionTimingScope": "Preprocessing, device transfer, model, output interpolation and CPU transfer; excludes file IO and warmup.",
              "displayScaleMeters": [0, args.display_max_meters], "frames": results,
              "limitations": ["Predictions are not measured distances or validated vineyard calibration.",
                              "No weed height, 3D volume, weed segmentation or tracking is inferred here.",
                              "Pixel-aligned camera depth is not vertical height above the local ground.",
                              "No temporal video consistency or Android inference speed was tested.",
                              "Nothing is written into Android metadata, video history, area or recommendations."]}
    (args.output_dir / "report.json").write_text(json.dumps(report, indent=2, allow_nan=False) + "\n")
    print(f"Research outputs: {args.output_dir}\nLocal only; no ViWeed results were changed.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=("prepare", "run"))
    parser.add_argument("--repo-dir", type=pathlib.Path, default=CACHE / "vendor/Depth-Anything-V2")
    parser.add_argument("--checkpoint", type=pathlib.Path, default=CACHE / "weights" / WEIGHT_NAME)
    source = parser.add_mutually_exclusive_group()
    source.add_argument("--images", nargs="+", type=pathlib.Path)
    source.add_argument("--audit-report", type=pathlib.Path)
    parser.add_argument("--image-dir", type=pathlib.Path)
    parser.add_argument("--frames", nargs="+", type=int)
    parser.add_argument("--device", choices=("auto", "cpu", "mps", "cuda"), default="auto")
    parser.add_argument("--display-max-meters", type=float, default=5.0)
    parser.add_argument("--output-dir", type=pathlib.Path,
                        default=CACHE / "runs" / datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%S_%fZ"))
    args = parser.parse_args()
    if args.command == "run" and not (args.images or args.audit_report):
        parser.error("run requires --images or --audit-report")
    if not math.isfinite(args.display_max_meters) or args.display_max_meters <= 0:
        parser.error("--display-max-meters must be finite and positive")
    try:
        prepare(args) if args.command == "prepare" else run(args)
    except (ValueError, OSError, ImportError, RuntimeError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"Depth research failed: {error}\nFor an unsupported GPU operation, retry --device cpu with a new output directory.\n")


if __name__ == "__main__":
    main()
