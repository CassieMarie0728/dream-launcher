package com.example.receivers

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.LauncherApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ShareToShelfActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
            val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()

            if (sharedText.isNotEmpty()) {
                val urlRegex = Regex("""https?://\S+""")
                val foundUrl = urlRegex.find(sharedText)?.value
                val title = when {
                    sharedSubject.isNotEmpty() -> sharedSubject
                    foundUrl != null -> foundUrl.removePrefix("https://").removePrefix("http://").substringBefore("/")
                    else -> sharedText.take(40)
                }

                val app = application as? LauncherApp
                if (app != null) {
                    val repo = app.container.appsSyncRepository
                    val settings = app.container.settingsDataStore
                    val gitHubSync = app.container.gitHubVaultSync
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        val saved = repo.addShelfItem(
                            title = title,
                            content = sharedText,
                            url = foundUrl,
                            pinned = false
                        )
                        val shelfCfg = runCatching { settings.shelfRepoConfigFlow.first() }.getOrNull()
                        if (shelfCfg != null && shelfCfg.isConnected && shelfCfg.autoSync) {
                            val allItems = runCatching { repo.getAllShelfItems() }.getOrNull()
                            runCatching { gitHubSync.pushShelfItem(shelfCfg, saved, allItems) }
                        }
                    }
                    Toast.makeText(this, "Saved to Blackout Shelf", Toast.LENGTH_SHORT).show()
                }
            }
        }
        finish()
    }
}
