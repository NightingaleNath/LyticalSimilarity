package com.codelytical.lyticalsimilarity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.codelytical.lyticalrecognition.FaceRecognitionManager
import com.codelytical.lyticalsimilarity.databinding.ActivityAddStaffBinding

class AddStaffActivity : AppCompatActivity() {

	private val binding by lazy { ActivityAddStaffBinding.inflate(layoutInflater) }
	private lateinit var faceManager: FaceRecognitionManager
	private lateinit var faceRepo: FaceRepository
	private var imageCapture: ImageCapture? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(binding.root)

		faceManager = FaceRecognitionManager(this)
		faceRepo = FaceRepository(this)

		if (allPermissionsGranted()) startCamera()
		else ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, 10)

		binding.btnBack.setOnClickListener { finish() }

		// Option A: Take Photo
		binding.btnCapture.setOnClickListener { takePhoto() }

		// Option B: Pick from Gallery
		binding.btnGallery.setOnClickListener { openGallery() }

		// Save Logic (Triggered inside takePhoto/openGallery success)
	}

	// --- LOGIC: Process Bitmap, Generate Template, Save ---
	private fun processAndSave(bitmap: Bitmap) {
		val name = binding.etName.text.toString().trim()
		if (name.isEmpty()) {
			Toast.makeText(this, "Enter name first!", Toast.LENGTH_SHORT).show()
			return
		}

		binding.btnCapture.isEnabled = false // Prevent double click

		// 1. Generate Template
		val template = faceManager.generateFaceTemplate(bitmap)

		if (template != null) {
			// 2. Save
			faceRepo.saveUser(name, template)
			Toast.makeText(this, "Saved $name!", Toast.LENGTH_LONG).show()
			finish()
		} else {
			Toast.makeText(this, "No face detected in image.", Toast.LENGTH_LONG).show()
			binding.btnCapture.isEnabled = true
		}
	}

	// --- CAMERA STUFF ---
	private fun takePhoto() {
		val name = binding.etName.text.toString().trim()
		if (name.isEmpty()) { Toast.makeText(this, "Enter name first!", Toast.LENGTH_SHORT).show(); return }

		val imageCapture = imageCapture ?: return
		imageCapture.takePicture(ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageCapturedCallback() {
			override fun onCaptureSuccess(image: ImageProxy) {
				val rot = image.imageInfo.rotationDegrees
				val bmp = image.toBitmap(rot)
				image.close()
				processAndSave(bmp)
			}
			override fun onError(e: ImageCaptureException) {}
		})
	}

	// --- GALLERY STUFF ---
	private fun openGallery() {
		val name = binding.etName.text.toString().trim()
		if (name.isEmpty()) { Toast.makeText(this, "Enter name first!", Toast.LENGTH_SHORT).show(); return }

		val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
		startActivityForResult(intent, 100)
	}

	override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
		super.onActivityResult(requestCode, resultCode, data)
		if (requestCode == 100 && resultCode == RESULT_OK && data?.data != null) {
			try {
				val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, data.data)
				// Fix rotation if needed (simplified here, assume gallery handles it mostly)
				processAndSave(bitmap)
			} catch (e: Exception) { e.printStackTrace() }
		}
	}

	// --- BOILERPLATE ---
	private fun startCamera() {
		val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
		cameraProviderFuture.addListener({
			val provider = cameraProviderFuture.get()
			val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.viewFinder.surfaceProvider) }
			imageCapture = ImageCapture.Builder().build()
			try { provider.unbindAll(); provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture) } catch(e: Exception){}
		}, ContextCompat.getMainExecutor(this))
	}

	// ... [Include your permission check and ImageProxy.toBitmap helpers here] ...
	private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all { ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED }

	// Copy Image.toBitmap from previous MainActivity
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