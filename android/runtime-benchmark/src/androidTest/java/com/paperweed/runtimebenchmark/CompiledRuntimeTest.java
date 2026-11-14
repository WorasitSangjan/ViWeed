package com.paperweed.runtimebenchmark;

import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.ai.edge.litert.Accelerator;
import com.google.ai.edge.litert.CompiledModel;
import com.google.ai.edge.litert.TensorBuffer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

// Java avoids forcing a production Kotlin upgrade for the experimental runtime's metadata.
public class CompiledRuntimeTest {
    @Test(timeout = 600_000)
    public void comparePreparedFrames() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Bundle args = InstrumentationRegistry.getArguments();
        File root = new File(context.getFilesDir(), "benchmark");
        String modelName = args.getString("modelName", "original");
        String backend = args.getString("backend", "CPU");
        boolean nhwc = "true".equals(args.getString("nhwc"));
        if (!modelName.matches("[a-z_]+")) throw new IllegalArgumentException("Invalid model name");
        File modelFile = new File(root, modelName + ".tflite");
        if (!modelFile.isFile()) throw new IllegalStateException("Missing model: " + modelFile.getAbsolutePath());
        File outputDir = new File(root, modelName + "_" + backend);
        outputDir.mkdirs();
        PowerManager power = context.getSystemService(PowerManager.class);
        JSONObject report = new JSONObject()
            .put("runtime", "LiteRT " + BuildConfig.RUNTIME_VERSION + " CompiledModel")
            .put("device", Build.MANUFACTURER + " " + Build.MODEL)
            .put("requestedBackend", backend).put("precision", "FP32").put("nhwc", nhwc)
            .put("modelSha256", sha256(Files.readAllBytes(modelFile.toPath())))
            .put("thermalBefore", thermal(power));
        save(outputDir, report);
        List<float[]> inputs = new ArrayList<>();
        for (int index = 0; index < 5; index++) {
            byte[] bytes = Files.readAllBytes(new File(root, "frame_" + index + ".bin").toPath());
            float[] floats = new float[bytes.length / 4];
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(floats);
            if (nhwc) {
                float[] reordered = new float[floats.length];
                int pixels = floats.length / 3;
                for (int i = 0; i < reordered.length; i++) reordered[i] = floats[(i % 3) * pixels + i / 3];
                floats = reordered;
            }
            inputs.add(floats);
        }
        CompiledModel.Options options = new CompiledModel.Options(
            backend.equals("CPU") ? Accelerator.CPU : Accelerator.GPU);
        options.setCpuOptions(new CompiledModel.CpuOptions(1, null, null));
        if (!backend.equals("CPU")) {
            options.setGpuOptions(new CompiledModel.GpuOptions(null, null, null,
                CompiledModel.GpuOptions.Precision.FP32, null, null, null, null,
                null, null, null, null, CompiledModel.GpuOptions.Backend.valueOf(backend), null, null));
        }
        long started = System.nanoTime();
        try (CompiledModel model = CompiledModel.create(modelFile.getPath(), options)) {
            List<TensorBuffer> inputBuffers = model.createInputBuffers();
            List<TensorBuffer> outputBuffers = model.createOutputBuffers();
            try {
                report.put("initializationMs", (System.nanoTime() - started) / 1_000_000.0);
                for (int i = 0; i < 2; i++) {
                    inputBuffers.get(0).writeFloat(inputs.get(0));
                    model.run(inputBuffers, outputBuffers);
                    outputBuffers.get(0).readFloat();
                }
                List<Double> times = new ArrayList<>();
                for (int round = 0; round < 2; round++) {
                    for (int index = 0; index < inputs.size(); index++) {
                        // Include transfers and completion, not just asynchronous dispatch.
                        long tick = System.nanoTime();
                        inputBuffers.get(0).writeFloat(inputs.get(index));
                        model.run(inputBuffers, outputBuffers);
                        float[] output = outputBuffers.get(0).readFloat();
                        times.add((System.nanoTime() - tick) / 1_000_000.0);
                        ByteBuffer bytes = ByteBuffer.allocate(output.length * 4).order(ByteOrder.LITTLE_ENDIAN);
                        bytes.asFloatBuffer().put(output);
                        Files.write(new File(outputDir, "output_" + round + "_" + index + ".bin").toPath(), bytes.array());
                        report.put("outputFloatCount", output.length);
                    }
                }
                List<Double> sorted = new ArrayList<>(times);
                Collections.sort(sorted);
                report.put("status", "ok").put("inferenceIncludingTransfersMs", new JSONArray(times))
                    .put("meanMs", times.stream().mapToDouble(Double::doubleValue).average().getAsDouble())
                    .put("medianMs", (sorted.get(4) + sorted.get(5)) / 2);
            } finally {
                for (TensorBuffer buffer : inputBuffers) buffer.close();
                for (TensorBuffer buffer : outputBuffers) buffer.close();
            }
        } catch (Exception error) {
            report.put("status", "failed").put("error", error.getClass().getSimpleName() + ": " + error.getMessage());
        } finally {
            report.put("thermalAfter", thermal(power));
            save(outputDir, report);
        }
    }

    private static Integer thermal(PowerManager power) {
        return Build.VERSION.SDK_INT >= 29 ? power.getCurrentThermalStatus() : null;
    }

    private static void save(File directory, JSONObject report) throws Exception {
        Files.write(new File(directory, "report.json").toPath(), report.toString(2).getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] bytes) throws Exception {
        StringBuilder result = new StringBuilder();
        for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes)) {
            result.append(String.format(Locale.US, "%02x", value & 0xff));
        }
        return result.toString();
    }
}
