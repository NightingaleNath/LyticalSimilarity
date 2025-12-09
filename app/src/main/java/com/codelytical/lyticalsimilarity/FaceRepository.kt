package com.codelytical.lyticalsimilarity

import android.content.Context
import android.content.SharedPreferences

data class UserTemplate(val name: String, val template: FloatArray)

class FaceRepository(context: Context) {
	private val PREFS_NAME = "FaceDB"
	private val KEY_USERS = "saved_users"
	private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

	fun saveUser(name: String, template: FloatArray) {
		val existingUsers = getAllUsers().toMutableList()
		existingUsers.add(UserTemplate(name, template))
		saveList(existingUsers)
	}

	// NEW: Delete a user by name
	fun deleteUser(userToDelete: UserTemplate) {
		val existingUsers = getAllUsers().toMutableList()
		// Remove the first matching user
		val iterator = existingUsers.iterator()
		while (iterator.hasNext()) {
			val user = iterator.next()
			if (user.name == userToDelete.name) { // In real app, use Unique ID
				iterator.remove()
				break
			}
		}
		saveList(existingUsers)
	}

	fun getAllUsers(): List<UserTemplate> {
		val json = prefs.getString(KEY_USERS, null) ?: return emptyList()
		return deserializeList(json)
	}

	private fun saveList(list: List<UserTemplate>) {
		val sb = StringBuilder()
		for (user in list) {
			sb.append(user.name).append("|")
			sb.append(user.template.joinToString(",")).append("#")
		}
		prefs.edit().putString(KEY_USERS, sb.toString()).apply()
	}

	private fun deserializeList(data: String): List<UserTemplate> {
		val list = mutableListOf<UserTemplate>()
		if (data.isEmpty()) return list

		val users = data.split("#")
		for (u in users) {
			if (u.contains("|")) {
				val parts = u.split("|")
				val name = parts[0]
				val vectorStr = parts[1]
				if (vectorStr.isNotEmpty()) {
					val vector = vectorStr.split(",").map { it.toFloat() }.toFloatArray()
					list.add(UserTemplate(name, vector))
				}
			}
		}
		return list
	}
}