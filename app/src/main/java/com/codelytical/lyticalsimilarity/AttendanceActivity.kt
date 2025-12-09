package com.codelytical.lyticalsimilarity

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.codelytical.lyticalrecognition.FaceRecognitionManager
import com.codelytical.lyticalrecognition.mobilefacenet.MobileFaceNetArcFace
import com.codelytical.lyticalsimilarity.databinding.ActivityAttendanceBinding

class AttendanceActivity : AppCompatActivity() {

	private val binding by lazy { ActivityAttendanceBinding.inflate(layoutInflater) }
	private lateinit var faceManager: FaceRecognitionManager
	private lateinit var faceRepo: FaceRepository
	private var imageCapture: ImageCapture? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(binding.root)

		faceManager = FaceRecognitionManager(this)
		faceRepo = FaceRepository(this)

		if (allPermissionsGranted()) startCamera()

		binding.btnBack.setOnClickListener { finish() }

		binding.btnClockIn.setOnClickListener {
			performClockIn()
		}
	}

	private fun performClockIn() {
		val imageCapture = imageCapture ?: return

		binding.tvStatus.text = "Scanning..."

		imageCapture.takePicture(ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageCapturedCallback() {
			override fun onCaptureSuccess(image: ImageProxy) {
				val bmp = image.toBitmap(image.imageInfo.rotationDegrees)
				image.close()

				// 1. Generate Live Template
				val liveTemplate = faceManager.generateFaceTemplate(bmp)

				if (liveTemplate == null) {
					binding.tvStatus.text = "No face detected. Try again."
					return
				}

				// 2. Search in Repository
				val users = faceRepo.getAllUsers()
				var bestMatch: String? = null
				var bestScore = 0f

				for (user in users) {
					val score = faceManager.compareTemplates(user.template, liveTemplate)
					if (score > bestScore) {
						bestScore = score
						bestMatch = user.name
					}
				}

				// 3. Result
				if (bestScore > MobileFaceNetArcFace.THRESHOLD) {
					binding.tvStatus.text = "Welcome, $bestMatch!"
					binding.tvStatus.setTextColor(getColor(android.R.color.holo_green_dark))
					// TODO: Send API request here
				} else {
					binding.tvStatus.text = "Unknown Face ($bestScore)"
					binding.tvStatus.setTextColor(getColor(android.R.color.holo_red_dark))
				}
			}
			override fun onError(e: ImageCaptureException) {}
		})
	}

	// ... [Include all boilerplate Camera functions and toBitmap/rotate helpers here] ...
	private fun startCamera() {
		val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
		cameraProviderFuture.addListener({
			val provider = cameraProviderFuture.get()
			val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.viewFinder.surfaceProvider) }
			imageCapture = ImageCapture.Builder().build()
			try { provider.unbindAll(); provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture) } catch(e: Exception){}
		}, ContextCompat.getMainExecutor(this))
	}
	private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all { ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED }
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
	companion object { private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA) }
}