package com.paperweed.inference;

import android.content.Context;
import org.tensorflow.lite.Interpreter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Optional weed-outline (segmentation) model: one weed-probability map per crop.
 * Input  [1, S, S, 3] float32 RGB 0..1; output [1, S, S, 1] float32 probability 0..1.
 * {@link #openIfBundled} returns null when no model file is bundled, so callers keep the colour rule.
 */
public final class MaskModel implements AutoCloseable {
    public static final String ASSET = "models/weed_seg.tflite";

    private final Interpreter interpreter;
    private final ByteBuffer modelBuffer;
    private final int size;

    private MaskModel(ByteBuffer modelBuffer) {
        this.modelBuffer = modelBuffer;
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(2);
        interpreter = new Interpreter(modelBuffer, options);
        int[] in = interpreter.getInputTensor(0).shape();
        int[] out = interpreter.getOutputTensor(0).shape();
        if (in.length != 4 || in[0] != 1 || in[1] != in[2] || in[3] != 3 ||
            out.length != 4 || out[1] != in[1] || out[2] != in[2] || out[3] != 1) {
            interpreter.close();
            throw new IllegalArgumentException("Unexpected weed_seg model shape");
        }
        size = in[1];
    }

    /** The bundled model, or null when none is bundled or it cannot be opened. */
    public static MaskModel openIfBundled(Context context) {
        try (InputStream source = context.getAssets().open(ASSET)) {
            return open(source);
        } catch (IOException | RuntimeException | LinkageError error) {
            return null;
        }
    }

    /** Opens a model from any stream (used by device tests with a test model). */
    public static MaskModel open(InputStream source) throws IOException {
        {
            ByteArrayOutputStream stream = new ByteArrayOutputStream(Math.max(8192, source.available()));
            byte[] chunk = new byte[65536];
            int count;
            while ((count = source.read(chunk)) != -1) stream.write(chunk, 0, count);
            byte[] bytes = stream.toByteArray();
            ByteBuffer buffer = ByteBuffer.allocateDirect(bytes.length).order(ByteOrder.nativeOrder());
            buffer.put(bytes);
            ((Buffer) buffer).rewind();
            return new MaskModel(buffer);
        }
    }

    /** Model input side length S (pixels). */
    public int size() { return size; }

    /** rgb: S*S*3 floats 0..1, row-major. Returns S*S probabilities. */
    public float[] run(float[] rgb) {
        if (rgb.length != size * size * 3) throw new IllegalArgumentException("Expected " + (size * size * 3) + " values");
        ByteBuffer input = ByteBuffer.allocateDirect(rgb.length * 4).order(ByteOrder.nativeOrder());
        input.asFloatBuffer().put(rgb);
        float[][][][] output = new float[1][size][size][1];
        interpreter.run(input, output);
        float[] flat = new float[size * size];
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) flat[y * size + x] = output[0][y][x][0];
        return flat;
    }

    @Override public void close() { interpreter.close(); }
}
