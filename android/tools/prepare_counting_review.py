"""Extract annotated review frames and a detector-box fixture, without inference."""

import argparse
import json
from pathlib import Path

import cv2


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("video", type=Path)
    parser.add_argument("--images-only", action="store_true")
    args = parser.parse_args()
    diagnostics = args.video.with_name(args.video.stem + "_tracking.jsonl")
    records = [json.loads(line) for line in diagnostics.read_text().splitlines()]
    groups = [[156, 158], [207, 209], [218, 220], [221, 222, 223, 224]]
    reader = cv2.VideoCapture(str(args.video))
    try:
        assert reader.isOpened()
        for group in groups:
            tiles = []
            for number in group:
                reader.set(cv2.CAP_PROP_POS_FRAMES, number - 1)
                ok, frame = reader.read()
                assert ok, number
                frame = cv2.resize(frame, (270, 480))
                seconds = records[number - 1]["timeUs"] / 1_000_000
                cv2.rectangle(frame, (0, 0), (270, 34), (255, 255, 255), -1)
                cv2.putText(frame, f"Frame {number}, {seconds:.3f}s", (5, 23),
                            cv2.FONT_HERSHEY_SIMPLEX, .47, (0, 0, 0), 1, cv2.LINE_AA)
                tiles.append(frame)
            destination = args.video.parent / (args.video.stem + "_review_" + "_".join(map(str, group)) + ".jpg")
            assert cv2.imwrite(str(destination), cv2.hconcat(tiles))
            print(destination)
    finally:
        reader.release()
    if args.images_only:
        return
    selected = [record for record in records if 152 <= record["frame"] <= 160 or
                203 <= record["frame"] <= 211 or 216 <= record["frame"] <= 226]
    fixture = {"annotatedVideo": args.video.name, "frames": [
        {key: record[key] for key in ["frame", "timeUs", "detections"]} for record in selected
    ], "userReviewed": [
        {"previousFrame": 156, "previousId": 46, "currentFrame": 158, "currentId": 46, "sameWeed": False},
        {"previousFrame": 207, "previousId": 64, "currentFrame": 209, "currentId": 64, "sameWeed": False},
        {"previousFrame": 218, "previousId": 72, "currentFrame": 220, "currentId": 72, "sameWeed": False},
        {"previousFrame": 221, "previousId": 73, "currentFrame": 222, "currentId": 74, "sameWeed": True},
        {"previousFrame": 221, "previousId": 73, "currentFrame": 223, "currentId": 73, "sameWeed": False},
        {"previousFrame": 222, "previousId": 74, "currentFrame": 223, "currentId": 73, "sameWeed": False},
        {"previousFrame": 223, "previousId": 73, "currentFrame": 224, "currentId": 73, "sameWeed": True},
    ]}
    destination = args.video.parent / "review_fixture.json"
    destination.write_text(json.dumps(fixture, indent=2) + "\n")
    print(destination)


if __name__ == "__main__":
    main()
