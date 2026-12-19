package com.example.core.data.repository

import android.content.Context
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomeItemEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object UndoHistoryManager {

    const val MAX_HISTORY_SIZE = 25
    private const val FILE_NAME = "undo_history.json"

    private fun historyFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun loadStack(context: Context): List<UndoAction> {
        val file = historyFile(context)
        if (!file.exists()) return emptyList()
        return runCatching { deserializeStack(file.readText()) }.getOrDefault(emptyList())
    }

    fun saveStack(context: Context, stack: List<UndoAction>) {
        val trimmed = if (stack.size > MAX_HISTORY_SIZE) {
            stack.takeLast(MAX_HISTORY_SIZE)
        } else {
            stack
        }
        runCatching {
            historyFile(context).writeText(serializeStack(trimmed))
        }
    }

    fun clearStack(context: Context) {
        runCatching {
            val file = historyFile(context)
            if (file.exists()) file.delete()
        }
    }

    fun pushToStack(stack: List<UndoAction>, action: UndoAction, maxSize: Int = MAX_HISTORY_SIZE): List<UndoAction> {
        val updated = stack + action
        return if (updated.size > maxSize) updated.takeLast(maxSize) else updated
    }

    fun serializeStack(stack: List<UndoAction>): String {
        val arr = JSONArray()
        stack.forEach { action ->
            when (action) {
                is UndoAction.AppsMoved -> {
                    val obj = JSONObject()
                    obj.put("type", "APPS_MOVED")
                    obj.put("description", action.description)
                    val statesArr = JSONArray()
                    action.previousStates.forEach { (key, folderId) ->
                        statesArr.put(JSONObject().apply {
                            put("key", key)
                            put("folderId", folderId ?: JSONObject.NULL)
                        })
                    }
                    obj.put("previousStates", statesArr)
                    arr.put(obj)
                }

                is UndoAction.FolderDeleted -> {
                    val obj = JSONObject()
                    obj.put("type", "FOLDER_DELETED")
                    val f = action.folder
                    obj.put("folder", JSONObject().apply {
                        put("folderId", f.folderId)
                        put("name", f.name)
                        put("sortOrder", f.sortOrder)
                        put("shapeStyle", f.shapeStyle)
                        put("coverIconUri", f.coverIconUri ?: JSONObject.NULL)
                        put("badgeStyle", f.badgeStyle)
                        put("accentColorHex", f.accentColorHex)
                        put("backgroundColorHex", f.backgroundColorHex)
                        put("bgOpacity", f.bgOpacity.toDouble())
                        put("blurEnabled", f.blurEnabled)
                        put("innerColumns", f.innerColumns)
                        put("showLabelsInside", f.showLabelsInside)
                        put("coverMode", f.coverMode)
                        put("coverSymbol", f.coverSymbol ?: JSONObject.NULL)
                        put("coverPackIconName", f.coverPackIconName ?: JSONObject.NULL)
                        put("cornerRadiusDp", f.cornerRadiusDp.toDouble())
                        put("openingStyle", f.openingStyle)
                        put("sortMode", f.sortMode)
                        put("manualOrderKeys", f.manualOrderKeys ?: JSONObject.NULL)
                        put("parentFolderId", f.parentFolderId ?: JSONObject.NULL)
                        put("isLocked", f.isLocked)
                    })
                    val keysArr = JSONArray()
                    action.previousAppKeys.forEach { keysArr.put(it) }
                    obj.put("previousAppKeys", keysArr)
                    val itemsArr = JSONArray()
                    action.previousHomeItems.forEach { item ->
                        itemsArr.put(JSONObject().apply {
                            put("itemId", item.itemId)
                            put("pageId", item.pageId)
                            put("itemType", item.itemType)
                            put("refId", item.refId)
                            put("gridRow", item.gridRow)
                            put("gridCol", item.gridCol)
                            put("rowSpan", item.rowSpan)
                            put("colSpan", item.colSpan)
                            put("customLabel", item.customLabel ?: JSONObject.NULL)
                            put("overrideBadgeStyle", item.overrideBadgeStyle ?: JSONObject.NULL)
                            put("swipeUpTargetKey", item.swipeUpTargetKey ?: JSONObject.NULL)
                        })
                    }
                    obj.put("previousHomeItems", itemsArr)
                    arr.put(obj)
                }
            }
        }
        return arr.toString()
    }

    fun deserializeStack(json: String): List<UndoAction> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        val out = mutableListOf<UndoAction>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            when (obj.optString("type")) {
                "APPS_MOVED" -> {
                    val desc = obj.optString("description", "Organization change")
                    val statesArr = obj.optJSONArray("previousStates") ?: JSONArray()
                    val states = mutableListOf<Pair<String, String?>>()
                    for (j in 0 until statesArr.length()) {
                        val s = statesArr.optJSONObject(j) ?: continue
                        val key = s.optString("key")
                        if (key.isBlank()) continue
                        val folderId = if (s.isNull("folderId")) null else s.optString("folderId").takeIf { it.isNotBlank() && it != "null" }
                        states.add(key to folderId)
                    }
                    if (states.isNotEmpty()) {
                        out.add(UndoAction.AppsMoved(previousStates = states, description = desc))
                    }
                }

                "FOLDER_DELETED" -> {
                    val fObj = obj.optJSONObject("folder") ?: continue
                    val folderId = fObj.optString("folderId")
                    if (folderId.isBlank()) continue
                    val folder = FolderEntity(
                        folderId = folderId,
                        name = fObj.optString("name", "Folder"),
                        sortOrder = fObj.optInt("sortOrder", 0),
                        shapeStyle = fObj.optString("shapeStyle", "CUT_CORNER"),
                        coverIconUri = fObj.optNullableString("coverIconUri"),
                        badgeStyle = fObj.optString("badgeStyle", "COUNT"),
                        accentColorHex = fObj.optString("accentColorHex", "#981518"),
                        backgroundColorHex = fObj.optString("backgroundColorHex", "#0B0F0F"),
                        bgOpacity = fObj.optDouble("bgOpacity", 0.92).toFloat(),
                        blurEnabled = fObj.optBoolean("blurEnabled", true),
                        innerColumns = fObj.optInt("innerColumns", 4),
                        showLabelsInside = fObj.optBoolean("showLabelsInside", true),
                        coverMode = fObj.optString("coverMode", "QUAD_PREVIEW"),
                        coverSymbol = fObj.optNullableString("coverSymbol"),
                        coverPackIconName = fObj.optNullableString("coverPackIconName"),
                        cornerRadiusDp = fObj.optDouble("cornerRadiusDp", 12.0).toFloat(),
                        openingStyle = fObj.optString("openingStyle", "MODAL"),
                        sortMode = fObj.optString("sortMode", "ALPHABETICAL"),
                        manualOrderKeys = fObj.optNullableString("manualOrderKeys"),
                        parentFolderId = fObj.optNullableString("parentFolderId"),
                        isLocked = fObj.optBoolean("isLocked", false)
                    )
                    val keysArr = obj.optJSONArray("previousAppKeys") ?: JSONArray()
                    val keys = mutableListOf<String>()
                    for (j in 0 until keysArr.length()) {
                        val k = keysArr.optString(j)
                        if (k.isNotBlank()) keys.add(k)
                    }
                    val itemsArr = obj.optJSONArray("previousHomeItems") ?: JSONArray()
                    val items = mutableListOf<HomeItemEntity>()
                    for (j in 0 until itemsArr.length()) {
                        val itObj = itemsArr.optJSONObject(j) ?: continue
                        val itemId = itObj.optString("itemId")
                        if (itemId.isBlank()) continue
                        items.add(
                            HomeItemEntity(
                                itemId = itemId,
                                pageId = itObj.optString("pageId"),
                                itemType = itObj.optString("itemType"),
                                refId = itObj.optString("refId"),
                                gridRow = itObj.optInt("gridRow", 0),
                                gridCol = itObj.optInt("gridCol", 0),
                                rowSpan = itObj.optInt("rowSpan", 1),
                                colSpan = itObj.optInt("colSpan", 1),
                                customLabel = itObj.optNullableString("customLabel"),
                                overrideBadgeStyle = itObj.optNullableString("overrideBadgeStyle"),
                                swipeUpTargetKey = itObj.optNullableString("swipeUpTargetKey")
                            )
                        )
                    }
                    out.add(
                        UndoAction.FolderDeleted(
                            folder = folder,
                            previousAppKeys = keys,
                            previousHomeItems = items
                        )
                    )
                }
            }
        }
        return if (out.size > MAX_HISTORY_SIZE) out.takeLast(MAX_HISTORY_SIZE) else out
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() && it != "null" }
    }
}
