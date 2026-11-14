# Read-only audit of the 97-weed area result

User reported that 97 weeds yielding approximately 0.63 m2 seemed too small.
Inspected saved analysis 1792045015240 on Samsung SM-S928U1. No production
algorithm, calibration, source video or analysis history was changed.

## Saved result

- Source: import_20260831_231130.mp4.
- Output: scan_20261014_231522.mp4.
- 97 counted tracks: 95 dicots, 2 monocots; 416 Standard frames.
- Estimated green ground-projected area: 0.6328374157164093 m2.
- Saved camera height 0.82 m, downward optical tilt 72 degrees,
  FOV 60.47 x 47.22 degrees, Strong/Super Steady.
- FOV source says Auto checked from this phone, despite imported-video source.
  This is a calibration-provenance concern, NOT proof of mismatched geometry:
  ask whether the original recording used this phone/mount/camera settings.

The average is about 65.2 cm2 of estimated green cover per counted track
(roughly the area of an 8.1-cm square), not the full bounding-box footprint,
plant spread or leaf-surface area. Count alone cannot establish expected area.

## What the code does

VegetationCoverage uses a fixed RGB green rule and assigns overlapping green
pixels to the higher-confidence box in each frame. WeedSizeEstimator projects
them using the stored recording geometry. WeedTrackCounter totals per-track
representative areas, not all frame areas. The current representative is the
median of the latest five valid samples. Exit/partial observations can lower
that estimate; no quality-aware complete-plant observation selection exists.
This potential weakness is not established as the main cause of this result.

The diagnostic log has 275 box observations across 97 IDs, including 48 IDs
seen once and 73 seen at most twice. These are detector/track observations, NOT
ground-truth weed counts or proof that single-frame tracks are false positives.
For four IDs the latest-five median pixel box size is less than half their
largest size; median ratio over all IDs is about 0.9874. Pixel box size alone
does not establish area error: camera motion, distance and green ownership vary.

## Sampled source-frame check

Added AreaResultAuditTest, a read-only instrumentation helper requiring a saved
analysis ID and owned output prefix. It extracts frames 1,104,208,312,416 and
reuses the existing green-pixel and projection code; it does not run YOLO,
tracking, full accumulation, or modify saved results. Frame-extraction decoding
can differ from the production shared decoder; this is not a bit-exact replay.

Frames were upright 1080 x 1920. Four sampled detections had assigned green
fractions 13.7%, 31.4%, 7.6% and 27.3%. Their projected sample areas were about
0.00537, 0.00534, 0.000608 and 0.000734 m2. Two selected frames had no detections.
No projection failure occurred in those four sampled boxes. A fixed colour rule
can exclude pale/yellow/shaded weeds and include fallen grapes/vine leaves; the
planned weed-specific segmentation work is still relevant.

Raw sampled report: area_result_audit_1792045015240_20261014.json.
Source-frame extracts retained locally under build/area_audit_20261014/.
No GPS coordinates were exported. Instrumentation assembly and the one selected
read-only Android audit passed. This does not validate true ground-cover area.

## Next steps

1. Confirm original recording phone, effective video FOV, mounting height and
   downward tilt. Do not use today's setup for an unrelated old video or tune
   metadata just to obtain a more plausible total.
2. Compare green masks against weed-only annotations, including pale/shaded
   leaves and non-weed grapes. Retain mask/projection evidence separately.
3. Test per-track sample quality (complete plant, border truncation, overlap)
   against existing accumulation; do not blindly take the maximum or add frames.
4. Validate with a known physical area/weed-footprint reference before treating
   the total as reliable or using it to support the experimental volume path.

The user initially answered Not sure about the saved recording setup, then
confirmed the original phone was Samsung and visually expected more than
3-4 m2. Samsung brand is confirmed; exact original model, effective video FOV,
mounting height and optical tilt remain unconfirmed. The visual expectation is
not a measured ground-truth area. Do not infer the original mount from the
current handset or tune the saved values to fit expectations.
Original recording notes or a physical reference with appropriate geometry would
be needed to validate this old video. Otherwise use a new controlled recording
and known-area reference, including validation of the effective stabilized FOV.
No metadata, saved result or corrective multiplier was changed/applied.

## Full-box comparison after Samsung clarification

Extended the read-only Android audit to project all recorded box pixels, instead
of only green pixels, using the same stored calibration, per-frame overlap
ownership and latest-five per-track median rule. Existing IDs were reused;
there was no inference, new association or full green-mask accumulation replay.

- 97 track IDs had valid box projections; no projection failures were reported.
- Sum of representative box projections: 2.562201407918642 m2.
- Saved representative green-pixel estimate: 0.6328374157164093 m2.
- The box comparison is about 4.05 times the green estimate. This is a diagnostic
  difference between metrics, NOT a correction factor for this or other videos.

Boxes include soil, gaps and non-weed material. Their summed projections are
not corrected weed area, a physical upper bound or independent calibration
validation. Different per-frame ownership and representative observations also
mean the ratio is not a direct whole-video green-pixel fraction. Neither number
establishes the user's expected 3-4 m2 as true or false. Do not feed this diagnostic
box total into recommendations or experimental volume.

Raw evidence: area_box_comparison_1792045015240_20261014.json. The earlier sampled
report is preserved separately. Test APK assembly, lint and one selected Android
audit passed. No production algorithm, history, result or calibration changed.

## Green-mask inspection (2026-10-15)

User disputes the physical area result and clarified that 30 degrees was read
from an angle app. This is not confirmation that the original imported clip used
that same mounting setup. Current phone-back entry converts 30 to internal
60-degree downward optical tilt; do not overwrite the saved 72-degree value
without confirming the original recording geometry.

Added optional exportGreenMasks=true to the read-only audit. It exports five
binary PNG masks and source overlays. White mask pixels / magenta overlay pixels
are the measured green union inside detected boxes; cyan outlines identify
recorded boxes/IDs. Black mask pixels are excluded. Both the per-row sample
objects and the union pixel counts are checked against the production sampler.
No threshold changes, inference or saved-record writes are performed.

The selected Android audit passed. All 22 focused vegetation / weed-area /
surveyed-ground geometry unit tests and lint passed. These checks establish
implementation consistency on tested inputs, NOT field accuracy, weed-only
segmentation quality, correct calibration or a correct whole-video total.

Inspected overlays for frames 1 and 104. The mask selects portions of foliage
inside the boxes; unselected pixels include gaps/background and potentially
weak-green foliage. Without weed-only annotations, these images do not quantify
false exclusions or false inclusions. Four detections across the five selected
frames remain too small a sample to establish the dominant total-area error.
Latest-five representative sampling still admits incomplete observations.

Evidence: area_mask_audit_1792045015240_20261015.json and local PNG/JPEG files in
build/area_audit_20261015/. No GPS was exported. Production extraction,
accumulation, camera calibration, saved results and volume remain unchanged.
Treat the physical estimate as unvalidated. Compare these masks with weed-only
labels, then independently validate the effective camera scale; do not use a
visual 3-4 m2 expectation as a correction multiplier or substitute box area.
