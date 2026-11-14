# Estimated green area

The area pipeline uses the original source frame before drawing detections:

1. Classify every pixel inside accepted weed boxes using the existing green
   colour rule. Dry soil and non-green pixels are excluded. The old 48x48
   sampling grid is no longer used.
2. Give overlapping green pixels to the highest-confidence box in that frame.
   A frame-level pixel union is not added repeatedly across the video.
3. Project each green pixel's area onto a flat ground plane using camera height,
   downward tilt measured from horizontal, effective field of view, and frame
   dimensions. Pixels higher in a tilted image represent more ground area.
   Version 2 integrates each pixel row exactly in the ideal pinhole model,
   instead of approximating its area at the row midpoint. The near-horizon
   check uses normalized rays at the actual green pixel edges, including their
   horizontal position; rays within 5 degrees of horizontal remain excluded.
4. Keep up to five valid observations for each existing weed track and use
   their median. Refining a track replaces its previous contribution; it does
   not add that weed's area again. Sum the track contributions in square metres,
   with separate monocot/dicot totals. Valid observations are no longer limited
   to a fixed image band.

## Units and validation

For a camera 1 m above level ground, looking directly down, with 90-degree
horizontal and vertical field of view on a square image, the visible footprint
is 2 m by 2 m. A fully green image therefore projects to 4 m2; 25% green cover
projects to 1 m2. Unit tests verify pixel counts, overlapping-box union, this
conversion, height-squared scaling, perspective, invalid mounting data, and
one contribution per track across repeated frames.

The 2026-10-14 validation additionally compares row integration against an
independent four-corner ground intersection and polygon-area calculation at
multiple tilts and resolutions. See
[calibration validation](AREA_CALIBRATION_VALIDATION_20261014.md) and its raw
phone report. Mathematical agreement does not establish physical field accuracy.

An Android test exercises real Bitmap pixel extraction at 1080x1920 and logs
its runtime. No segmentation model or additional model inference is introduced.
On the connected Samsung SM-S928U1, two large overlapping boxes covering a
fully green 1080x1920 image took 141.5 ms to classify and assign pixels. Their
combined projected area was 2.25 m2, matching the test's aspect-adjusted camera
geometry. This measures the mask stage, not the full video detection pipeline.

## Limits

- This is estimated green ground-projected cover, not a measured leaf surface
  area. Leaves above the ground, sloping terrain, lens distortion, occlusion,
  and uncertain video crop/FOV can change the estimate.
- A colour rule cannot distinguish green weeds from green fallen grapes,
  vine leaves, or other greenery inside a box. The deferred lightweight
  segmentation dataset is still needed for weed-specific separation.
- Tracker splits can duplicate temporal contributions; false merges can lose
  them. Frame overlap ownership does not fix tracking or overlapping plants,
  and confidence changes can redistribute visible area between tracks.
- Missing/invalid height, tilt, or FOV produces unavailable area. A weed never
  observed with valid geometry prevents reporting a complete total. Zero green
  pixels with valid geometry is a real zero, not missing data.
- Stabilized recordings need the effective video field of view, not an
  unverified full-sensor specification. Imported video needs the recording
  camera's mounting and lens data, not the current phone's unrelated data.

Volume remains area multiplied by the existing assumed weed height. This
change does not measure plant height or establish a true volume.

## Unavailable results

New detections preserve area failure reasons through tracking and saved analysis
history. Analysis shows `Unavailable` and its explanation in red. Reasons include
invalid saved height/tilt/FOV, unreliable near-horizon projection, unusable
frames/pixels, and tracks without an area measurement. A later valid observation
can clear a track's failure, but retired unmeasured weeds still prevent reporting
a complete row total. Valid zero area stays green.

Setup is saved with each video. Correcting Setup does not change an existing
video's metadata. For an existing video, use Video > Detect > Edit setup to
correct its original height, tilt and effective horizontal/vertical field of
view, save, then detect again. Editing FOV marks its source as manual; it is
not re-cropped a second time. Use the recording video's view, not another
phone's full-sensor specification.
Edit setup also offers confirmed Auto check for this recording phone, or the
existing phone presets for recordings from another phone. These fill FOV as
estimates and preserve unrelated capture data; see CAMERA_EDIT_THEME_20261014.md.
Older results lack failure reasons and explicitly request a new detection instead
of guessing. No additional model inference or frame pass is added.

New metadata has no invented height, tilt or field of view. History loading
preserves missing FOV instead of replacing it with 70/55 degrees. Signed legacy
tilt remains stored unchanged, but negative values are rejected rather than
silently converted using an absolute value. Generic/unconfirmed FOV sources
cannot enable area estimation merely because they contain positive numbers.
Named phone presets are still approximate unless the actual recording view was
measured; accepting one does not certify its stabilization crop.

Changing camera or zoom clears the old FOV. Changing stabilization recalculates
from the selected original phone preset, or from auto-check data only when its
owner matches this phone. Manual effective FOV must be entered again when the
mode changes. Rear-camera presets are not applied to an unknown camera or a
different zoom. Unsupported camera/zoom requires explicit manual FOV. These
changes affect current setup only, not stored video/analysis snapshots.

## Measurement units and detection rates

The app defaults to US units and saves the US/Metric preference. Setup and
saved-video Edit setup both expose the selector. Height/row length accept feet
or metres; canonical metadata stays in metres, so switching units alone never
rewrites historical values. Results display square feet/cubic feet in US mode,
with US gallons for liquid spray volume, or the existing metric area/volume
formats. GPS accuracy follows the selected length unit. Angles stay in degrees.
Source guidance documents retain their original published units.

As of the later 2026-10-14 update, new detections sample approximately 3/5/8 fps
at Fast/Standard/High, capped at 900/1500/2400 frames respectively. The limits
support a five-minute pass; longer videos distribute the capped samples over
the video at a lower rate. Confidence remains 0.10. More samples may change
counts/area and take longer; they are not a guarantee of greater accuracy.
Existing analysis records retain their original sampling labels and results.
See SETUP_UNITS_QUALITY_20261014.md.

## Measuring tilt

Mounting setup groups two underlined bullet actions under "Measure camera tilt (theta)"
before Row details: an expandable guide and the Android Angle Meter store link.
The Android Angle Meter link stays visible beneath the guide toggle even when
the instructions are collapsed. It links to Smart Tool Factory on Google Play. Readings are
entered manually; ViWeed does not import sensor readings from Angle Meter. The Back-angle
input accepts 0 to 90 degrees and automatically stores camera tilt as 90 minus the reading.
Existing video/analysis metadata remains camera tilt, with no migration or double conversion.
Invalid or cleared input clears the current tilt instead of retaining a stale usable value.
The expanded guide uses four numbered steps (park, optional prior calibration, mount/measure,
enter the Back reading), with a direct store link on "Angle Meter". Do not reset zero while
mounted; use the normal level reference with a downward-facing rear camera and no sideways lean.
The approved sketch is bundled
as the third mounting-carousel image and is also accessible from the guide.
It opens full-screen with pinch zoom, pan, and reset. Zero degrees means a level
optical axis and 90 degrees means straight down. For a phone's flat back angle
measured from horizontal, with no sideways roll and a downward-facing camera,
the optical tilt is its complement (90 degrees minus the back-plane angle).
Do not substitute a roll reading or an arbitrary relative-zero measurement.
