package com.codelytical.lyticalrecognition.mobilefacenet;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import com.codelytical.lyticalrecognition.utils.MyUtil;
import org.tensorflow.lite.Interpreter;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class MobileFaceNetArcFace {
    // Ensure this matches the [1, 512] model filename
    private static final String MODEL_FILE = "mobilefacenet_arcface.tflite";

    public static final int INPUT_IMAGE_SIZE = 112;
    public static final int EMBEDDING_SIZE = 512;

    // WITH BGR FIX + COSINE SIMILARITY:
    // 0.70+ -> Strong Match (Same Person)
    // 0.40 - 0.60 -> Unsure / Lookalike
    // < 0.40 -> Different Person
    public static final float THRESHOLD = 0.50f;

    private Interpreter interpreter;

    public MobileFaceNetArcFace(AssetManager assetManager) throws IOException {
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);
        interpreter = new Interpreter(MyUtil.loadModelFile(assetManager, MODEL_FILE), options);
    }

    /**
     * Compare two bitmaps. Returns a score between -1.0 and 1.0.
     * Higher is better.
     */
    public float compare(Bitmap bitmap1, Bitmap bitmap2) {
        float[] vector1 = getFaceFeatureVector(bitmap1);
        float[] vector2 = getFaceFeatureVector(bitmap2);
        return compareTwoVectors(vector1, vector2);
    }

    public float[] getFaceFeatureVector(Bitmap bitmap) {
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_IMAGE_SIZE, INPUT_IMAGE_SIZE, true);
        ByteBuffer inputBuffer = convertBitmapToByteBuffer(scaledBitmap);

        float[][] output = new float[1][EMBEDDING_SIZE];
        interpreter.run(inputBuffer, output);

        float[] embedding = output[0];
        l2Normalize(embedding);
        return embedding;
    }

    // --- Math: Cosine Similarity (Dot Product) ---
    // Higher Score = Better Match (e.g. 0.85 is a match, 0.20 is not)
    public float compareTwoVectors(float[] v1, float[] v2) {
        float dot = 0;
        for (int i = 0; i < EMBEDDING_SIZE; i++) {
            dot += v1[i] * v2[i];
        }
        return dot;
    }

    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        ByteBuffer imgData = ByteBuffer.allocateDirect(1 * INPUT_IMAGE_SIZE * INPUT_IMAGE_SIZE * 3 * 4);
        imgData.order(ByteOrder.nativeOrder());
        imgData.rewind();

        int[] intValues = new int[INPUT_IMAGE_SIZE * INPUT_IMAGE_SIZE];
        bitmap.getPixels(intValues, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());

        for (int pixelValue : intValues) {
            float r = ((pixelValue >> 16) & 0xFF);
            float g = ((pixelValue >> 8) & 0xFF);
            float b = (pixelValue & 0xFF);

            // FIX: FEED BGR (Blue, Green, Red)
            // This matches the JuheonYi training logic.

            // 1. Blue (First)
            imgData.putFloat((b - 127.5f) / 128.0f);

            // 2. Green (Second)
            imgData.putFloat((g - 127.5f) / 128.0f);

            // 3. Red (Third)
            imgData.putFloat((r - 127.5f) / 128.0f);
        }
        return imgData;
    }

    private void l2Normalize(float[] embedding) {
        float sum = 0;
        for (float v : embedding) {
            sum += v * v;
        }
        float norm = (float) Math.sqrt(sum);
        if (norm == 0) norm = 1.0f;
        for (int i = 0; i < embedding.length; i++) {
            embedding[i] /= norm;
        }
    }
}