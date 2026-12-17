package com.example.receivers

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.HomeItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class PinShortcutActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val launcherApps = getSystemService(LauncherApps::class.java)
            val pinItemRequest = launcherApps?.getPinItemRequest(intent)

            if (pinItemRequest != null && pinItemRequest.isValid) {
                val shortcutInfo = pinItemRequest.shortcutInfo
                if (shortcutInfo != null) {
                    val label = shortcutInfo.shortLabel?.toString() ?: "Web Shortcut"
                    val pkg = shortcutInfo.`package`
                    val id = shortcutInfo.id
                    val componentKey = "$pkg/$id/shortcut"

                    val app = application as? LauncherApp
                    if (app != null) {
                        CoroutineScope(Dispatchers.IO).launch {
                            val entry = AppEntry(
                                componentKey = componentKey,
                                packageName = pkg,
                                activityName = id,
                                userSerial = 0L,
                                label = label,
                                labelLower = label.lowercase(),
                                isPwaOrShortcut = true,
                                shortcutId = id,
                                lastInstalledAt = System.currentTimeMillis()
                            )
                            app.container.database.appDao().upsert(entry)

                            // Add to first home page
                            val pages = app.container.database.homeDao().observeAllPages().first()
                            val page0 = pages.firstOrNull()
                            if (page0 != null) {
                                val item = HomeItemEntity(
                                    itemId = UUID.randomUUID().toString(),
                                    pageId = page0.pageId,
                                    itemType = "SHORTCUT",
                                    refId = componentKey,
                                    gridRow = 3,
                                    gridCol = 0
                                )
                                app.container.database.homeDao().upsertItem(item)
                            }
                        }
                    }

                    pinItemRequest.accept()
                    Toast.makeText(this, "Shortcut added: $label", Toast.LENGTH_SHORT).show()
                }
            }
        }

        finish()
    }
}
