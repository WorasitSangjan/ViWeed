from __future__ import annotations

import csv
import math
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable


@dataclass(frozen=True)
class Calibration:
    """Camera/field calibration used to convert image pixels into real units."""

    cm_per_pixel: float
    height_scale: float = 1.0
    volume_shape_factor: float = 0.45

    def __post_init__(self) -> None:
        if self.cm_per_pixel <= 0:
            raise ValueError("cm_per_pixel must be positive")
        if self.height_scale <= 0:
            raise ValueError("height_scale must be positive")
        if not 0 < self.volume_shape_factor <= 1:
            raise ValueError("volume_shape_factor must be between 0 and 1")


@dataclass(frozen=True)
class Detection:
    class_name: str
    confidence: float
    x_min: float
    y_min: float
    x_max: float
    y_max: float
    mask_pixel_count: int | None = None

    @property
    def width_px(self) -> float:
        return max(0.0, self.x_max - self.x_min)

    @property
    def height_px(self) -> float:
        return max(0.0, self.y_max - self.y_min)

    @property
    def bbox_area_px(self) -> float:
        return self.width_px * self.height_px

    @property
    def weed_group(self) -> str:
        normalized = self.class_name.strip().lower()
        if "mono" in normalized:
            return "monocot"
        if "dicot" in normalized:
            return "dicot"
        return normalized


@dataclass(frozen=True)
class WeedEstimate:
    weed_group: str
    confidence: float
    canopy_area_cm2: float
    height_cm: float
    volume_cm3: float


@dataclass(frozen=True)
class ChemicalCandidate:
    product_name: str
    active_ingredient: str
    weed_group: str
    crop: str
    region: str
    rate_per_area: str
    min_volume_cm3: float
    max_volume_cm3: float
    label_notes: str


def estimate_weed_size(detection: Detection, calibration: Calibration) -> WeedEstimate:
    """Estimate canopy area, height, and volume from one model detection."""

    pixel_area = detection.mask_pixel_count or detection.bbox_area_px
    canopy_area_cm2 = pixel_area * calibration.cm_per_pixel**2
    height_cm = detection.height_px * calibration.cm_per_pixel * calibration.height_scale
    volume_cm3 = canopy_area_cm2 * height_cm * calibration.volume_shape_factor

    return WeedEstimate(
        weed_group=detection.weed_group,
        confidence=detection.confidence,
        canopy_area_cm2=canopy_area_cm2,
        height_cm=height_cm,
        volume_cm3=volume_cm3,
    )


def summarize_estimates(estimates: Iterable[WeedEstimate]) -> dict[str, float]:
    """Summarize estimated weed load for an image or field patch."""

    estimates = list(estimates)
    total_area = sum(item.canopy_area_cm2 for item in estimates)
    total_volume = sum(item.volume_cm3 for item in estimates)

    monocot_volume = sum(item.volume_cm3 for item in estimates if item.weed_group == "monocot")
    dicot_volume = sum(item.volume_cm3 for item in estimates if item.weed_group == "dicot")

    return {
        "detection_count": float(len(estimates)),
        "total_canopy_area_cm2": total_area,
        "total_volume_cm3": total_volume,
        "monocot_volume_cm3": monocot_volume,
        "dicot_volume_cm3": dicot_volume,
        "average_height_cm": _safe_average(item.height_cm for item in estimates),
    }


def load_chemical_database(csv_path: str | Path) -> list[ChemicalCandidate]:
    """Load a label-controlled chemical recommendation table."""

    candidates: list[ChemicalCandidate] = []
    with Path(csv_path).open(newline="", encoding="utf-8") as file:
        reader = csv.DictReader(file)
        for row in reader:
            candidates.append(
                ChemicalCandidate(
                    product_name=row["product_name"].strip(),
                    active_ingredient=row["active_ingredient"].strip(),
                    weed_group=row["weed_group"].strip().lower(),
                    crop=row["crop"].strip().lower(),
                    region=row["region"].strip().lower(),
                    rate_per_area=row["rate_per_area"].strip(),
                    min_volume_cm3=float(row["min_volume_cm3"]),
                    max_volume_cm3=float(row["max_volume_cm3"]),
                    label_notes=row["label_notes"].strip(),
                )
            )
    return candidates


def recommend_chemical_candidates(
    estimate: WeedEstimate,
    candidates: Iterable[ChemicalCandidate],
    *,
    crop: str,
    region: str,
) -> list[ChemicalCandidate]:
    """Return matching database entries; final use must follow verified labels."""

    crop = crop.strip().lower()
    region = region.strip().lower()
    matches: list[ChemicalCandidate] = []

    for candidate in candidates:
        if candidate.weed_group != estimate.weed_group:
            continue
        if candidate.crop not in {crop, "any"}:
            continue
        if candidate.region not in {region, "any"}:
            continue
        if not candidate.min_volume_cm3 <= estimate.volume_cm3 <= candidate.max_volume_cm3:
            continue
        matches.append(candidate)

    return matches


def estimate_spray_volume_ml(
    canopy_area_cm2: float,
    *,
    ml_per_m2: float,
) -> float:
    """Convert detected canopy area into carrier spray volume."""

    if canopy_area_cm2 < 0:
        raise ValueError("canopy_area_cm2 cannot be negative")
    if ml_per_m2 <= 0:
        raise ValueError("ml_per_m2 must be positive")

    area_m2 = canopy_area_cm2 / 10_000
    return area_m2 * ml_per_m2


def _safe_average(values: Iterable[float]) -> float:
    values = list(values)
    if not values:
        return math.nan
    return sum(values) / len(values)


if __name__ == "__main__":
    calibration = Calibration(cm_per_pixel=0.12)
    detections = [
        Detection("monocot", 0.91, 120, 340, 230, 450),
        Detection("dicot", 0.83, 280, 260, 390, 390, mask_pixel_count=8_500),
    ]
    estimates = [estimate_weed_size(item, calibration) for item in detections]
    print(summarize_estimates(estimates))

