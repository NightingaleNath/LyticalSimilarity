package com.codelytical.lyticalsimilarity

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.codelytical.lyticalrecognition.FaceRecognitionManager
import com.codelytical.lyticalsimilarity.databinding.ActivityOnboardingBinding

class OnboardingActivity : AppCompatActivity() {

	private val binding by lazy { ActivityOnboardingBinding.inflate(layoutInflater) }
	private lateinit var faceRecognitionManager: FaceRecognitionManager
	private lateinit var faceRepository: FaceRepository
	private lateinit var imageCapture: ImageCapture

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(binding.root)

		faceRecognitionManager = FaceRecognitionManager(this)
		faceRepository = FaceRepository(this)

		if (allPermissionsGranted()) {
			startCamera()
		} else {
			ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, 10)
		}

		binding.btnSaveFace.setOnClickListener {
			val name = binding.etName.text.toString()
			if (name.isNotEmpty()) {
				takePhotoAndSave(name)
			} else {
				Toast.makeText(this, "Please enter a name first", Toast.LENGTH_SHORT).show()
			}
		}
	}

	private fun takePhotoAndSave(name: String) {
		val imageCapture = imageCapture ?: return

		imageCapture.takePicture(ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageCapturedCallback() {
			@OptIn(ExperimentalGetImage::class)
			override fun onCaptureSuccess(image: ImageProxy) {
				val rotation = image.imageInfo.rotationDegrees
				val bitmap = image.toBitmap(rotation)
				image.close()

				// Generate Template
				val template = faceRecognitionManager.generateFaceTemplate(bitmap)

				if (template != null) {
					// Save to SharedPreferences
					faceRepository.saveUser(name, template)
					Toast.makeText(baseContext, "User $name Onboarded!", Toast.LENGTH_SHORT).show()
					finish() // Go back to main
				} else {
					Toast.makeText(baseContext, "No face detected. Try again.", Toast.LENGTH_SHORT).show()
				}
			}
			override fun onError(exc: ImageCaptureException) {
				Toast.makeText(baseContext, "Capture failed", Toast.LENGTH_SHORT).show()
			}
		})
	}

	// --- Boilerplate Camera Code (Same as Main) ---
	private fun startCamera() {
		val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
		cameraProviderFuture.addListener({
			val cameraProvider = cameraProviderFuture.get()
			val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.viewFinder.surfaceProvider) }
			imageCapture = ImageCapture.Builder().build()
			try {
				cameraProvider.unbindAll()
				cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
			} catch(exc: Exception) {}
		}, ContextCompat.getMainExecutor(this))
	}

	private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
		ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
	}

	fun ImageProxy.toBitmap(rotationDegrees: Int): Bitmap {
		val buffer = planes[0].buffer
		buffer.rewind()
		val bytes = ByteArray(buffer.capacity())
		buffer.get(bytes)
		return BitmapFactory.decodeByteArray(bytes, 0, bytes.size).rotate(rotationDegrees)
	}

	fun Bitmap.rotate(degrees: Int): Bitmap {
		val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
		return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
	}

	companion object {
		private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
	}
}