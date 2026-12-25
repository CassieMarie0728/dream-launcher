package com.example.core.data.repository

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import com.example.core.data.preferences.SettingsDataStore
import com.example.core.icons.IconCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PackageSyncObserver(
    private val context: Context,
    private val repository: AppsSyncRepository,
    private val iconCache: IconCache,
    private val settingsDataStore: SettingsDataStore? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var registered = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            scope.launch {
                iconCache.invalidatePackage(packageName)
                iconCache.invalidateIconPack(packageName)
                repository.removeUninstalledPackage(packageName, user)
                settingsDataStore?.clearAppAlert(packageName)
            }
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            scope.launch {
                iconCache.invalidatePackage(packageName)
                iconCache.invalidateIconPack(packageName)
                repository.syncSinglePackage(packageName, user)
                settingsDataStore?.incrementAppAlert(packageName)
            }
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            scope.launch {
                iconCache.invalidatePackage(packageName)
                iconCache.invalidateIconPack(packageName)
                repository.syncSinglePackage(packageName, user)
                settingsDataStore?.incrementAppAlert(packageName)
            }
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            scope.launch {
                for (pkg in packageNames) {
                    iconCache.invalidatePackage(pkg)
                    iconCache.invalidateIconPack(pkg)
                    repository.syncSinglePackage(pkg, user)
                }
            }
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            if (replacing) return
            scope.launch {
                for (pkg in packageNames) {
                    iconCache.invalidatePackage(pkg)
                    repository.removeUninstalledPackage(pkg, user)
                }
            }
        }

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle
        ) {
            scope.launch {
                repository.syncSinglePackage(packageName, user)
            }
        }
    }

    fun register() {
        if (registered) return
        try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            launcherApps?.registerCallback(callback, Handler(Looper.getMainLooper()))
            registered = true
        } catch (_: Exception) {
        }
    }

    fun unregister() {
        if (!registered) return
        try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            launcherApps?.unregisterCallback(callback)
            registered = false
        } catch (_: Exception) {
        }
    }
}
