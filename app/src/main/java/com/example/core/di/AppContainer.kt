package com.example.core.di

import android.content.Context
import com.example.core.data.local.LauncherDatabase
import com.example.core.data.preferences.SettingsDataStore
import com.example.core.data.repository.AppsSyncRepository
import com.example.core.icons.IconCache
import com.example.core.icons.IconPackManager
import com.example.core.widgets.BlackoutWidgetHostManager

class AppContainer(private val context: Context) {
    val database: LauncherDatabase by lazy {
        LauncherDatabase.getInstance(context)
    }

    val iconPackManager: IconPackManager by lazy {
        IconPackManager(context)
    }

    val iconCache: IconCache by lazy {
        IconCache(context, iconPackManager)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(context)
    }

    val widgetHostManager: BlackoutWidgetHostManager by lazy {
        BlackoutWidgetHostManager(context)
    }

    val appsSyncRepository: AppsSyncRepository by lazy {
        AppsSyncRepository(
            context = context,
            appDao = database.appDao(),
            folderDao = database.folderDao(),
            folderMemberDao = database.folderMemberDao(),
            homeDao = database.homeDao(),
            shelfDao = database.shelfDao()
        )
    }

    val rssFeedRepository: com.example.core.rss.RssFeedRepository by lazy {
        com.example.core.rss.RssFeedRepository()
    }

    val gitHubVaultSync: com.example.core.vault.GitHubVaultSync by lazy {
        com.example.core.vault.GitHubVaultSync()
    }

    val packageSyncObserver: com.example.core.data.repository.PackageSyncObserver by lazy {
        com.example.core.data.repository.PackageSyncObserver(
            context = context,
            repository = appsSyncRepository,
            iconCache = iconCache,
            settingsDataStore = settingsDataStore
        )
    }
}
