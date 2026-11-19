"""Offline tests for the research wrapper; no model downloads or vineyard accuracy claims."""

import argparse
import hashlib
import json
import pathlib
import tempfile
import unittest
from unittest import mock

import numpy as np

import depth_research as research


class DepthResearchTest(unittest.TestCase):
    def test_device_auto_selection_and_explicit_unavailable_device(self):
        self.assertEqual("cuda", research.choose_device("auto", True, True))
        self.assertEqual("mps", research.choose_device("auto", False, True))
        self.assertEqual("cpu", research.choose_device("auto", False, False))
        self.assertEqual("cpu", research.choose_device("cpu", True, True))
        with self.assertRaises(ValueError):
            research.choose_device("cuda", False, True)

    def test_depth_statistics_exclude_invalid_values_without_inventing_zero(self):
        result = research.summarize_depth(np.array([[1, 2, np.nan], [3, 0, -1]], dtype="float32"))
        self.assertEqual(2.0, result["medianMeters"])
        self.assertEqual(3, result["validPixelCount"])
        self.assertEqual(3, result["invalidPixelCount"])
        with self.assertRaises(ValueError):
            research.summarize_depth(np.array([0, np.nan, np.inf, -1]))

    def test_box_coordinates_are_clipped_not_rescaled(self):
        self.assertEqual((0, 1, 4, 5), research.box_bounds({"x": 1, "y": 3, "width": 6, "height": 4}, 10, 10))
        for box in ({"x": 50, "y": 3, "width": 2, "height": 2},
                    {"x": 2, "y": 3, "width": -1, "height": 2},
                    {"x": float("nan"), "y": 3, "width": 2, "height": 2}):
            with self.assertRaises(ValueError):
                research.box_bounds(box, 10, 10)

    def test_audit_inputs_keep_original_coordinates_without_exporting_gps(self):
        with tempfile.TemporaryDirectory() as directory:
            root = pathlib.Path(directory)
            image = root / "frame.jpg"
            image.write_bytes(b"test fixture, not decoded")
            audit = root / "audit.json"
            audit.write_text(json.dumps({"sourceVideo": "test.mp4", "gpsLatitude": "private",
                                        "frames": [{"frame": 7, "image": image.name, "width": 10, "height": 20,
                                                    "timeUs": 123, "measurements": []}]}))
            args = argparse.Namespace(audit_report=audit, image_dir=root, frames=[7], images=None)
            inputs = research.load_inputs(args)
            self.assertEqual((20, 10), inputs[0]["expectedShape"])
            self.assertEqual(123, inputs[0]["timeUs"])
            self.assertNotIn("gpsLatitude", inputs[0])
            args.frames = [8]
            with self.assertRaises(ValueError):
                research.load_inputs(args)
            args.frames = None
            data = json.loads(audit.read_text())
            data["frames"][0]["image"] = "../frame.jpg"
            audit.write_text(json.dumps(data))
            with self.assertRaises(ValueError):
                research.load_inputs(args)

    def test_checksum_and_modified_upstream_are_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            checkpoint = pathlib.Path(directory) / "weights.pth"
            checkpoint.write_bytes(b"not model weights")
            self.assertEqual(hashlib.sha256(b"not model weights").hexdigest(), research.sha256_file(checkpoint))
            with mock.patch.object(research, "git", side_effect=[research.SOURCE_COMMIT, ""]):
                with self.assertRaisesRegex(ValueError, "SHA-256"):
                    research.verify_assets(pathlib.Path(directory), checkpoint)
            with mock.patch.object(research, "git", side_effect=[research.SOURCE_COMMIT, " M metric_depth/file.py"]):
                with self.assertRaisesRegex(ValueError, "local edits"):
                    research.verify_assets(pathlib.Path(directory), checkpoint)
            with mock.patch.object(research, "git", return_value="another commit"):
                with self.assertRaisesRegex(ValueError, "pinned commit"):
                    research.verify_assets(pathlib.Path(directory), checkpoint)

    def test_predict_preserves_source_dimensions_and_rgb_order(self):
        import torch

        class DummyModel:
            def __call__(self, tensor):
                self.tensor = tensor
                return torch.full((1, 2, 3), 2.5)

        model = DummyModel()
        image = np.zeros((8, 4, 3), dtype="uint8")
        image[:, :, 2] = 255
        transform = lambda data: {"image": np.ascontiguousarray(data["image"].transpose(2, 0, 1), dtype="float32")}
        depth, shape = research.predict(model, transform, image, "cpu")
        self.assertEqual((8, 4), depth.shape)
        self.assertEqual([1, 3, 8, 4], shape)
        self.assertEqual(1.0, model.tensor[0, 0, 0, 0].item())
        self.assertEqual(0.0, model.tensor[0, 2, 0, 0].item())
        np.testing.assert_allclose(depth, np.full((8, 4), 2.5, dtype="float32"), rtol=1e-6, atol=1e-6)

    def test_previews_use_fixed_scale_and_do_not_change_raw_depth(self):
        import cv2

        with tempfile.TemporaryDirectory() as directory:
            destination = pathlib.Path(directory) / "preview.png"
            image = np.zeros((960, 540, 3), dtype="uint8")
            depth = np.full((960, 540), 2.5, dtype="float32")
            before = depth.copy()
            research.save_preview(image, depth, [], destination, 5)
            np.testing.assert_array_equal(before, depth)
            decoded = cv2.imread(str(destination))
            self.assertEqual((1055, 1080, 3), decoded.shape)
            self.assertGreater(decoded.std(), 0)


if __name__ == "__main__":
    unittest.main()
