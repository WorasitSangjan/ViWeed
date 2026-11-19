"""Export the existing one-to-one YOLO head without its in-graph top-k selection."""

import argparse
import json
from pathlib import Path

import litert_torch
import torch
from ai_edge_litert.interpreter import Interpreter
from ultralytics import YOLO
from ultralytics.nn.modules.block import Attention


class HeadWiseAttention(torch.nn.Module):
    def __init__(self, original):
        super().__init__()
        self.qkv, self.proj, self.pe = original.qkv, original.proj, original.pe
        self.num_heads = original.num_heads
        self.key_dim, self.head_dim, self.scale = original.key_dim, original.head_dim, original.scale

    def forward(self, image):
        batch, channels, height, width = image.shape
        packed = self.qkv(image)
        outputs, values = [], []
        # Separate the independent heads instead of folding heads into the batch dimension.
        for part in packed.chunk(self.num_heads, dim=1):
            query, key, value = part.reshape(batch, -1, height * width).split(
                [self.key_dim, self.key_dim, self.head_dim], dim=1
            )
            attention = torch.bmm((query * self.scale).transpose(1, 2), key).softmax(dim=-1)
            outputs.append(torch.bmm(value, attention.transpose(1, 2)))
            values.append(value)
        attended = torch.cat(outputs, dim=1).reshape(batch, channels, height, width)
        value_image = torch.cat(values, dim=1).reshape(batch, channels, height, width)
        return self.proj(attended + self.pe(value_image))


class MobileOneToOne(torch.nn.Module):
    def __init__(self, model):
        super().__init__()
        self.model = model

    def forward(self, image):
        return self.model(image.permute(0, 3, 1, 2).contiguous())


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--weights", required=True)
    parser.add_argument("--output", required=True)
    parser.add_argument("--split-attention-heads", action="store_true")
    args = parser.parse_args()
    torch.set_num_threads(4)
    model = YOLO(args.weights).model.float().eval().fuse()
    head = model.model[-1]
    assert head.end2end and head.nc == 2
    head.export = True
    head.format = "litert"
    head.dynamic = False
    head.max_det = 300
    head.agnostic_nms = False
    # Keep the trained one-to-one head. Only move top-k selection out of the graph.
    head.postprocess = lambda predictions: predictions
    wrapper = MobileOneToOne(model).eval()
    image = torch.zeros(1, 960, 960, 3, dtype=torch.float32)
    if args.split_attention_heads:
        torch.manual_seed(0)
        check_image = torch.rand_like(image)
        with torch.inference_mode():
            reference = wrapper(check_image)
        for name, module in list(model.named_modules()):
            if isinstance(module, Attention):
                parent_name, child_name = name.rsplit(".", 1)
                setattr(model.get_submodule(parent_name), child_name, HeadWiseAttention(module))
        with torch.inference_mode():
            revised = wrapper(check_image)
        torch.testing.assert_close(reference, revised, rtol=1e-5, atol=1e-4)
        print(f"Attention-layout parity: max absolute difference {(reference - revised).abs().max().item()}", flush=True)
    with torch.inference_mode():
        output = wrapper(image)
    assert tuple(output.shape) == (1, 18900, 6), output.shape
    destination = Path(args.output)
    destination.parent.mkdir(parents=True, exist_ok=True)
    converted = litert_torch.convert(wrapper, (image,))
    converted.export(str(destination))
    interpreter = Interpreter(model_path=str(destination), num_threads=4)
    interpreter.allocate_tensors()
    details = {
        "weights": args.weights,
        "input": interpreter.get_input_details()[0]["shape"].tolist(),
        "output": interpreter.get_output_details()[0]["shape"].tolist(),
        "layout": "NHWC",
        "head": "original one-to-one; raw xyxy and two class probabilities",
        "quantization": "none; FP32",
        "split_attention_heads": args.split_attention_heads,
    }
    destination.with_suffix(".json").write_text(json.dumps(details, indent=2))
    print(json.dumps(details, indent=2), flush=True)


if __name__ == "__main__":
    main()
