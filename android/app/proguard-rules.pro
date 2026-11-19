# R8 rules for the release build (2026-11-18).
# The model runtimes and OpenCV call between Java and native code by name, which R8 cannot see:
# keep them whole. Everything else (app code, Compose, Room, Kotlin) is shrunk normally.
-keep class com.google.ai.edge.litert.** { *; }
-keep class org.tensorflow.lite.** { *; }
-keep class org.opencv.** { *; }
-keep class com.paperweed.inference.** { *; }

# Readable crash reports: keep file names and line numbers (names are restored with the mapping file).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
