package com.example.core.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class WorkspaceProfileMeta(
    val id: String,
    val name: String,
    val createdAt: Long,
    val themeId: String,
    val folderCount: Int,
    val pageCount: Int
)

object ProfileSnapshotsManager {

    private const val DIR_NAME = "workspace_profiles"
    private const val INDEX_FILE = "profiles_index.json"

    private fun profilesDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun indexFile(context: Context): File = File(profilesDir(context), INDEX_FILE)

    fun listProfiles(context: Context): List<WorkspaceProfileMeta> {
        val idxFile = indexFile(context)
        if (!idxFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(idxFile.readText())
            val out = mutableListOf<WorkspaceProfileMeta>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id")
                if (id.isBlank()) continue
                // Only list entries whose snapshot JSON file still exists
                if (!File(profilesDir(context), "$id.json").exists()) continue
                out.add(
                    WorkspaceProfileMeta(
                        id = id,
                        name = obj.optString("name", "Profile").ifBlank { "Profile" },
                        createdAt = obj.optLong("createdAt", 0L),
                        themeId = obj.optString("themeId", "void_black"),
                        folderCount = obj.optInt("folderCount", 0),
                        pageCount = obj.optInt("pageCount", 1)
                    )
                )
            }
            out.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProfile(
        context: Context,
        name: String,
        backupJson: String,
        themeId: String,
        folderCount: Int,
        pageCount: Int
    ): WorkspaceProfileMeta {
        val dir = profilesDir(context)
        val cleanName = name.trim().ifBlank { "Chaos Setup" }
        val id = "prof_${UUID.randomUUID().toString().take(8)}"
        File(dir, "$id.json").writeText(backupJson)

        val meta = WorkspaceProfileMeta(
            id = id,
            name = cleanName,
            createdAt = System.currentTimeMillis(),
            themeId = themeId,
            folderCount = folderCount,
            pageCount = pageCount
        )
        val updated = (listProfiles(context) + meta).sortedByDescending { it.createdAt }
        writeIndex(context, updated)
        return meta
    }

    fun loadProfileJson(context: Context, profileId: String): String? {
        if (profileId.isBlank()) return null
        val file = File(profilesDir(context), "$profileId.json")
        if (!file.exists()) return null
        return runCatching { file.readText() }.getOrNull()
    }

    fun renameProfile(context: Context, profileId: String, newName: String): Boolean {
        val clean = newName.trim()
        if (clean.isBlank()) return false
        val current = listProfiles(context)
        var changed = false
        val updated = current.map {
            if (it.id == profileId) {
                changed = true
                it.copy(name = clean)
            } else it
        }
        if (changed) writeIndex(context, updated)
        return changed
    }

    fun deleteProfile(context: Context, profileId: String): Boolean {
        val file = File(profilesDir(context), "$profileId.json")
        if (file.exists()) file.delete()
        val current = listProfiles(context)
        val updated = current.filterNot { it.id == profileId }
        val removed = updated.size != current.size
        if (removed) writeIndex(context, updated)
        return removed
    }

    private fun writeIndex(context: Context, profiles: List<WorkspaceProfileMeta>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("createdAt", p.createdAt)
                    put("themeId", p.themeId)
                    put("folderCount", p.folderCount)
                    put("pageCount", p.pageCount)
                }
            )
        }
        indexFile(context).writeText(arr.toString(2))
    }
}
