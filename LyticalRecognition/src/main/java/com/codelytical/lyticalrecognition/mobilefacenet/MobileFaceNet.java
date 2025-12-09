package com.codelytical.lyticalrecognition.mobilefacenet;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import com.codelytical.lyticalrecognition.utils.MyUtil;
import org.tensorflow.lite.Interpreter;
import java.io.IOException;

public class MobileFaceNet {
	private static final String MODEL_FILE = "MobileFaceNet.tflite";
	public static final int INPUT_IMAGE_SIZE = 112;
	public static final float THRESHOLD = 0.8f;

	private Interpreter interpreter;

	public MobileFaceNet(AssetManager assetManager) throws IOException {
		Interpreter.Options options = new Interpreter.Options();
		options.setNumThreads(4);
		interpreter = new Interpreter(MyUtil.loadModelFile(assetManager, MODEL_FILE), options);
	}

	// --- YOUR ORIGINAL METHOD (KEPT EXACTLY THE SAME) ---
	public float compare(Bitmap bitmap1, Bitmap bitmap2) {
		//Resize the face to 112X112
		Bitmap bitmapScale1 = Bitmap.createScaledBitmap(bitmap1, INPUT_IMAGE_SIZE, INPUT_IMAGE_SIZE, true);
		Bitmap bitmapScale2 = Bitmap.createScaledBitmap(bitmap2, INPUT_IMAGE_SIZE, INPUT_IMAGE_SIZE, true);

		float[][][][] datasets = getTwoImageDatasets(bitmapScale1, bitmapScale2);
		float[][] embeddings = new float[2][192];
		interpreter.run(datasets, embeddings);
		MyUtil.l2Normalize(embeddings, 1e-10);
		return evaluate(embeddings);
	}

	// --- YOUR ORIGINAL HELPER METHODS ---
	private float evaluate(float[][] embeddings) {
		float[] embeddings1 = embeddings[0];
		float[] embeddings2 = embeddings[1];
		float dist = 0;
		for (int i = 0; i < 192; i++) {
			dist += (float) Math.pow(embeddings1[i] - embeddings2[i], 2);
		}
		float same = 0;
		for (int i = 0; i < 400; i++) {
			float threshold = 0.01f * (i + 1);
			if (dist < threshold) {
				same += 1.0 / 400;
			}
		}
		return same;
	}

	private float[][][][] getTwoImageDatasets(Bitmap bitmap1, Bitmap bitmap2) {
		Bitmap[] bitmaps = {bitmap1, bitmap2};
		int[] ddims = {bitmaps.length, INPUT_IMAGE_SIZE, INPUT_IMAGE_SIZE, 3};
		float[][][][] datasets = new float[ddims[0]][ddims[1]][ddims[2]][ddims[3]];

		for (int i = 0; i < ddims[0]; i++) {
			Bitmap bitmap = bitmaps[i];
			datasets[i] = MyUtil.normalizeImage(bitmap);
		}
		return datasets;
	}

	// =================================================================
	// NEW ADDITION: Trick the model by sending the same image twice
	// =================================================================
	public float[] getFaceFeatureVector(Bitmap bitmap) {
		// 1. Scale
		Bitmap bitmapScale = Bitmap.createScaledBitmap(bitmap, INPUT_IMAGE_SIZE, INPUT_IMAGE_SIZE, true);

		// 2. Trick: Create a Batch of 2 (because the model likely demands it)
		float[][][][] datasets = new float[2][INPUT_IMAGE_SIZE][INPUT_IMAGE_SIZE][3];

		// 3. Normalize
		float[][][] normalizedImage = MyUtil.normalizeImage(bitmapScale);

		// 4. Fill BOTH slots with the SAME image
		datasets[0] = normalizedImage;
		datasets[1] = normalizedImage; // Duplicate to satisfy model shape

		// 5. Output for 2 results
		float[][] embeddings = new float[2][192];

		// 6. Run Inference
		interpreter.run(datasets, embeddings);

		// 7. Normalize
		MyUtil.l2Normalize(embeddings, 1e-10);

		// 8. Return only the first one (they are identical)
		return embeddings[0];
	}

	// Pure math for comparing vectors
	public float compareTwoVectors(float[] embedding1, float[] embedding2) {
		float dist = 0;
		for (int i = 0; i < 192; i++) {
			dist += (float) Math.pow(embedding1[i] - embedding2[i], 2);
		}
		float same = 0;
		for (int i = 0; i < 400; i++) {
			float threshold = 0.01f * (i + 1);
			if (dist < threshold) {
				same += (float) (1.0 / 400);
			}
		}
		return same;
	}
}