# Area calibration reference plan (2026-10-19)

User asked to preserve the irrigation-pipe reference idea while they look up
the installation height. No pipe height or other physical reference has been
provided or confirmed. This is a pending validation plan, not a completed
calibration or an accurate area/height claim.

## Confirmed video identity

- Computer: `/Users/ws/Desktop/Paper_Weed/Weed_VDO_5/20250801_083355.mp4`.
- Phone: `row_videos/import_20260831_231130.mp4` in ViWeed's external files.
- Approximately 83 seconds, portrait 1080 x 1920; associated saved analysis
  1792045015240 reported 97 tracks and 0.6328374157164093 m2 under area v2.
- Both containers were 234,312,698 bytes, but whole-file hashes differed.
- Read-only comparison found identical encoded media (`mdat` payload) SHA-256:
  `79468c42cc73612b8e0ea00c39800d706911de13e8f84f97a0169dcf7a714fd1`.
- Computer whole-file SHA-256:
  `7f6f59227d6ab1c751e5631bfa97d3d358f0e63682817337a0c7e68cb6cc2674`.
- Phone whole-file SHA-256:
  `9d0d43c40b4b27abdcd0fa44af76157c7023787a44883bd037e7715eacb055dd`.

This confirms matching video/audio content, NOT identical container metadata,
original camera calibration, GPS, lens or stabilization settings. Do not infer
the recording geometry from the current phone or assume an auto-check proves it.

## Reference approach

A real-world length must be physically known independently of the image. Do
not infer a length from this video and then reuse it as ground truth for the
same video. An approximate installation height may support a labeled exploratory
check, but must not silently become verified calibration.

- **Ground area:** place a measured reference flat on the ground in the camera
  view. A rectangle with known width/length and four visible corners is more
  informative for perspective correction than one line of known length. One
  known line alone does not generally determine a full ground-plane mapping.
- **Weed height:** a vertical ruler beside identified weeds provides direct
  development-validation measurements. It is distinct from ground-area scale.
- **Existing irrigation pipe:** the actual vertical distance from the pipe to
  the local ground can be an additional reference/check if known. Confirm which
  pipe/row segment and measurement points; account for sag and uneven ground.
  Pipe height alone does not automatically establish the full ground-plane
  geometry or validate Depth Anything predictions.

Use the original recording camera/lens, zoom, resolution/orientation and
stabilization mode. Reference and target weed positions experience perspective;
do not apply one universal pixels-per-centimetre factor to the whole tilted
image. A calibration frame may be reusable only while relevant camera/mounting,
effective crop and ground geometry remain suitable; stabilization/mount movement
can invalidate that assumption. A reference need not be placed beside every
weed, but reuse must be validated rather than promised for every recording.

## Current status and next action

The user has no new measured-reference clip yet and asked to continue with the
saved video. Await their pipe height and whether it is measured or estimated.
Do not write guessed pipe height, ATV speed, row length, tilt, FOV or a correction
multiplier into stored video metadata or historical analyses.

Area v3 selection and the separate Depth Anything experiment remain as documented
in AREA_SAMPLE_SELECTION_20261017.md and DEPTH_ANYTHING_EXPERIMENT_20261017.md.
No pipe-based calibration, ground-plane reference workflow or automatic depth
height/volume integration has been implemented.

A further code issue was identified during the 2026-10-18 investigation but is
NOT fixed yet: green-pixel ownership currently includes boxes that area v3 later
rejects near image edges. In the saved log, frame 262 has a potential overlap
between rejected track 60 and eligible track 61 (about 421 box pixels). This is
not proof that those pixels are green or that it explains the whole area error.
Resume with a focused eligibility/ownership regression and read-only replay;
do not claim a v4 installation or alter accepted counting v19 as a side effect.
