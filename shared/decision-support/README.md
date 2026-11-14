# Weed Size And Chemical Decision Support

This folder holds Python code for the future estimation and recommendation layer.

The app should not hardcode chemical advice. Instead, it should:

1. Detect weeds and classify them as `monocot` or `dicot`.
2. Estimate area, height, and approximate volume.
3. Query a verified chemical database for the crop, region, weed type, and weed size.
4. Show candidates with label notes and require the user to follow approved product labels.

## Files

- `weed_decision.py`: estimation and database lookup functions.
- `chemical_database_template.csv`: schema for a real chemical database.

## Estimation Inputs Needed

- Detection box or segmentation mask.
- Camera calibration, currently `cm_per_pixel`.
- Optional height scale from field calibration.
- Optional volume shape factor for canopy geometry.

For better height and volume later, use a reference object, fixed camera mount, stereo/depth camera, or known camera height and angle.

## Important Safety Rule

Chemical recommendations are regulated and location-specific. Use a real database built from approved product labels, local extension guidance, crop restrictions, and local law.

