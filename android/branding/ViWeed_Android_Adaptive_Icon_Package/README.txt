ViWeed Android Adaptive Icon Package

RECOMMENDED: use the ready-made Android resources.

A) COPY RESOURCES
Copy the CONTENTS of:
  android_res/
into your project:
  app/src/main/res/

This provides:
- legacy launcher icons for older Android versions
- adaptive foreground/background layers for Android 8+
- round launcher icons
- adaptive icon XML files

B) CHECK AndroidManifest.xml
Your <application> should reference:
  android:icon="@mipmap/ic_launcher"
  android:roundIcon="@mipmap/ic_launcher_round"

C) IF USING ANDROID STUDIO IMAGE ASSET
Use:
  ViWeed_foreground_master_1024.png  = Foreground Layer
  ViWeed_background_master_1024.png  = Background Layer

WHY THIS VERSION
- Artwork is reduced by 14% INSIDE the 1024x1024 canvas.
- Extra safe margin protects the final 'd' in ViWeed.
- Background extends to every edge; no right/bottom border is intended.
- Android controls the final physical icon size on each phone.
- Adaptive icons let launchers apply circle/squircle/rounded-square masks safely.

Do NOT manually resize based on one phone model. Use the adaptive resources.
