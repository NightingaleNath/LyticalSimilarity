package com.codelytical.lyticalsimilarity

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.codelytical.lyticalsimilarity.databinding.ItemStaffBinding

class StaffAdapter(
	private var users: List<UserTemplate>,
	private val onDeleteClick: (UserTemplate) -> Unit
) : RecyclerView.Adapter<StaffAdapter.StaffViewHolder>() {

	inner class StaffViewHolder(val binding: ItemStaffBinding) : RecyclerView.ViewHolder(binding.root)

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StaffViewHolder {
		val binding = ItemStaffBinding.inflate(LayoutInflater.from(parent.context), parent, false)
		return StaffViewHolder(binding)
	}

	override fun onBindViewHolder(holder: StaffViewHolder, position: Int) {
		val user = users[position]
		holder.binding.tvStaffName.text = user.name
		holder.binding.btnDelete.setOnClickListener { onDeleteClick(user) }
	}

	override fun getItemCount() = users.size

	fun updateList(newUsers: List<UserTemplate>) {
		users = newUsers
		notifyDataSetChanged()
	}
}