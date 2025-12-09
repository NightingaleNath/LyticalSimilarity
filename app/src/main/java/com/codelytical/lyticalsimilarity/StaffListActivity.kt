package com.codelytical.lyticalsimilarity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.codelytical.lyticalsimilarity.databinding.ActivityStaffListBinding

class StaffListActivity : AppCompatActivity() {
	private val binding by lazy { ActivityStaffListBinding.inflate(layoutInflater) }
	private lateinit var faceRepository: FaceRepository
	private lateinit var adapter: StaffAdapter

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(binding.root)

		faceRepository = FaceRepository(this)

		setupRecyclerView()

		binding.btnBack.setOnClickListener { finish() }

		binding.fabAddStaff.setOnClickListener {
			startActivity(Intent(this, AddStaffActivity::class.java))
		}
	}

	override fun onResume() {
		super.onResume()
		// Refresh list when coming back from "Add Staff"
		loadStaff()
	}

	private fun setupRecyclerView() {
		adapter = StaffAdapter(emptyList()) { userToDelete ->
			faceRepository.deleteUser(userToDelete)
			loadStaff() // Refresh UI
		}
		binding.rvStaff.layoutManager = LinearLayoutManager(this)
		binding.rvStaff.adapter = adapter
	}

	private fun loadStaff() {
		val users = faceRepository.getAllUsers()
		adapter.updateList(users)
		binding.tvEmpty.visibility = if (users.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
	}
}