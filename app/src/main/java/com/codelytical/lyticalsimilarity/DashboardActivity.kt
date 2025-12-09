package com.codelytical.lyticalsimilarity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.codelytical.lyticalsimilarity.databinding.ActivityDashboardBinding

class DashboardActivity : AppCompatActivity() {
	private val binding by lazy { ActivityDashboardBinding.inflate(layoutInflater) }

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(binding.root)

		// 1. Manage Staff (List/Add/Remove)
		binding.cardManageStaff.setOnClickListener {
			startActivity(Intent(this, StaffListActivity::class.java))
		}

		// 2. Start Attendance (The Clock-In Screen)
		binding.cardAttendance.setOnClickListener {
			startActivity(Intent(this, AttendanceActivity::class.java))
		}

		// 3. Old Verification
		binding.cardOldVerify.setOnClickListener {
			startActivity(Intent(this, MainActivity::class.java))
		}
	}
}