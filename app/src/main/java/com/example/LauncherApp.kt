package com.example

import android.app.Application
import com.example.core.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LauncherApp : Application() {
    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Register live install/uninstall/update package callback
        container.packageSyncObserver.register()

        // Perform initial package scanning off UI thread
        applicationScope.launch {
            try {
                container.appsSyncRepository.syncInstalledApps()
            } catch (_: Exception) {
            }
        }
    }
}
