package com.codelytical.lyticalrecognition

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import com.codelytical.lyticalrecognition.mobilefacenet.MobileFaceNetArcFace
import com.codelytical.lyticalrecognition.model.CompareResult

class FaceComparator(private val context: Context) {

	// INSTANCE 1: For your original "Compare Faces" button (Batch Size 2)
	private var mfnDual: MobileFaceNetArcFace? = null

	// INSTANCE 2: For the new "Template" flow (Batch Size 1)
	private var mfnSingle: MobileFaceNetArcFace? = null

	init {
		try {
			// Initialize TWO separate copies of the model
			mfnDual = MobileFaceNetArcFace(context.assets)
			mfnSingle = MobileFaceNetArcFace(context.assets)
		} catch (e: Exception) {
			Toast.makeText(context, "Error loading model", Toast.LENGTH_LONG).show()
		}
	}

	// --- YOUR ORIGINAL FLOW (Uses mfnDual) ---
	fun compareFaces(bitmap1: Bitmap, bitmap2: Bitmap): CompareResult? {
		return try {
			if (mfnDual == null) return null
			val start = System.currentTimeMillis()

			// Calls your original method
			val similarity = mfnDual!!.compare(bitmap1, bitmap2)

			val end = System.currentTimeMillis()
			CompareResult(similarity, similarity > MobileFaceNetArcFace.THRESHOLD, end - start)
		} catch (e: Exception) {
			Toast.makeText(context, "Error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
			null
		}
	}

	// --- NEW FLOW (Uses mfnSingle) ---
	// This uses the separate instance, so it won't crash the other one
	fun getFaceTemplate(bitmap: Bitmap): FloatArray? {
		return try {
			if (mfnSingle == null) return null
			mfnSingle!!.getFaceFeatureVector(bitmap)
		} catch (e: Exception) {
			e.printStackTrace()
			null
		}
	}

	fun compareStoredTemplates(template1: FloatArray, template2: FloatArray): Float {
		// We can use either instance for math, it doesn't use the interpreter
		return if (mfnSingle != null) {
			mfnSingle!!.compareTwoVectors(template1, template2)
		} else 0f
	}
}