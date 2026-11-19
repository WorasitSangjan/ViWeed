package com.paperweed.inference;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.util.Log;
import com.google.ai.edge.litert.Accelerator;
import com.google.ai.edge.litert.CompiledModel;
import com.google.ai.edge.litert.TensorBuffer;
import org.tensorflow.lite.Interpreter;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.ByteOrder;
import java.nio.Buffer;
import java.util.Collections;
import java.util.List;

/** Owns both engines; the caller always supplies the original NCHW input layout. */
public final class InferenceBackend implements AutoCloseable {
    private static final String CPU_ASSET = "models/weed_yolo26s_960.tflite";
    private static final String GPU_ASSET = "models/weed_yolo26s_960_gpu.tflite";
    private static final int PIXELS = 960 * 960;
    private final Context context;
    private final Integer numThreads;
    private final Boolean useXnnpack;
    private final File modelFile;
    private Interpreter cpu;
    private ByteBuffer cpuModelBuffer;
    private CompiledModel gpu;
    private List<TensorBuffer> inputs = Collections.emptyList();
    private List<TensorBuffer> outputs = Collections.emptyList();
    private float[] nchw;
    private float[] nhwc;
    private float[][][] gpuOutput;
    private boolean closed;
    private String fallbackReason = "";

    public InferenceBackend(Context context, Integer numThreads, Boolean useXnnpack,
                            File modelFile, boolean preferGpu, String gpuAssetPath) throws Exception {
        this.context = context.getApplicationContext();
        this.numThreads = numThreads;
        this.useXnnpack = useXnnpack;
        this.modelFile = modelFile;
        if (preferGpu && modelFile == null) {
            try {
                CompiledModel.Options options = new CompiledModel.Options(Accelerator.GPU);
                options.setGpuOptions(new CompiledModel.GpuOptions(null, null, null,
                    CompiledModel.GpuOptions.Precision.FP32, null, null, null, null,
                    null, null, null, null, CompiledModel.GpuOptions.Backend.AUTOMATIC, null, null));
                gpu = CompiledModel.create(this.context.getAssets(),
                    gpuAssetPath == null ? GPU_ASSET : gpuAssetPath, options);
                inputs = gpu.createInputBuffers();
                outputs = gpu.createOutputBuffers();
                if (inputs.size() != 1 || outputs.size() != 1) {
                    throw new IllegalStateException("Unexpected GPU model tensors");
                }
                nchw = new float[PIXELS * 3];
                nhwc = new float[PIXELS * 3];
                gpuOutput = new float[1][18900][6];
                Log.i("WeedInference", "Using LiteRT GPU FP32, same-weights YOLO26s 960");
            } catch (Exception | LinkageError | OutOfMemoryError error) {
                fallBack(error);
            }
        }
        if (gpu == null) openCpu();
    }

    private void openCpu() throws Exception {
        if (cpu != null) return;
        Interpreter.Options options = new Interpreter.Options();
        if (numThreads != null) options.setNumThreads(numThreads);
        if (useXnnpack != null) options.setUseXNNPACK(useXnnpack);
        if (modelFile != null) {
            cpu = new Interpreter(modelFile, options);
        } else {
            // Mapped straight from the APK (.tflite is stored uncompressed), so the 38 MB model never sits in the
            // app's memory allowance; copying it ran out of memory on phones with a small allowance (Android 8).
            try (AssetFileDescriptor asset = context.getAssets().openFd(CPU_ASSET);
                 FileInputStream source = new FileInputStream(asset.getFileDescriptor());
                 FileChannel channel = source.getChannel()) {
                cpuModelBuffer = channel.map(FileChannel.MapMode.READ_ONLY, asset.getStartOffset(), asset.getDeclaredLength());
            }
            cpu = new Interpreter(cpuModelBuffer, options);
        }
    }

    public int[] getInputShape() {
        ensureOpen();
        return gpu != null ? new int[] {1, 3, 960, 960} : cpu.getInputTensor(0).shape();
    }

    public int[] getOutputShape() {
        ensureOpen();
        return gpu != null ? new int[] {1, 18900, 6} : cpu.getOutputTensor(0).shape();
    }

    public String getBackendName() { return gpu != null ? "LiteRT GPU FP32" : "LiteRT CPU"; }
    public String getFallbackReason() { return fallbackReason; }

    public float[][][] run(ByteBuffer input) throws Exception {
        ensureOpen();
        if (gpu != null) {
            try {
                if (input.capacity() != PIXELS * 3 * Float.BYTES) {
                    throw new IllegalArgumentException("Unexpected model input size");
                }
                ByteBuffer view = input.duplicate().order(ByteOrder.nativeOrder());
                ((Buffer) view).rewind();
                view.asFloatBuffer().get(nchw);
                for (int i = 0; i < PIXELS; i++) {
                    nhwc[i * 3] = nchw[i];
                    nhwc[i * 3 + 1] = nchw[PIXELS + i];
                    nhwc[i * 3 + 2] = nchw[PIXELS * 2 + i];
                }
                inputs.get(0).writeFloat(nhwc);
                gpu.run(inputs, outputs);
                float[] values = outputs.get(0).readFloat();
                if (values.length != 18900 * 6) throw new IllegalStateException("Unexpected GPU output size");
                for (float value : values) {
                    if (!Float.isFinite(value)) throw new IllegalStateException("Non-finite GPU output");
                }
                for (int row = 0; row < 18900; row++) {
                    System.arraycopy(values, row * 6, gpuOutput[0][row], 0, 6);
                }
                return gpuOutput;
            } catch (Exception | LinkageError | OutOfMemoryError error) {
                // Retry this same frame on the original model; never skip it or restart counting.
                fallBack(error);
                openCpu();
            }
        }
        int[] shape = cpu.getOutputTensor(0).shape();
        float[][][] output = new float[1][shape[1]][shape[2]];
        ((Buffer) input).rewind();
        cpu.run(input, output);
        return output;
    }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("Model is closed");
    }

    private void fallBack(Throwable error) {
        closeGpu();
        fallbackReason = error.getClass().getSimpleName() + ": " + error.getMessage();
        Log.w("WeedInference", "GPU unavailable; using original CPU model", error);
    }

    private void closeGpu() {
        for (TensorBuffer buffer : inputs) closeResource(buffer);
        for (TensorBuffer buffer : outputs) closeResource(buffer);
        if (gpu != null) closeResource(gpu);
        inputs = Collections.emptyList();
        outputs = Collections.emptyList();
        gpu = null;
        nchw = null;
        nhwc = null;
        gpuOutput = null;
    }

    private static void closeResource(AutoCloseable resource) {
        try { resource.close(); }
        catch (Exception error) { Log.w("WeedInference", "Unable to release GPU resource", error); }
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        closeGpu();
        if (cpu != null) cpu.close();
        cpu = null;
        cpuModelBuffer = null;
    }
}
