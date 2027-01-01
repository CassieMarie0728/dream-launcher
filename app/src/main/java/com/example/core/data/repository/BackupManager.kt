package com.example.core.data.repository

import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.FolderMemberEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.theme.AllThemePresets
import com.example.core.theme.GridConfig
import com.example.core.theme.ThemePreset
import com.example.ui.theme.normalizeHexColor
import org.json.JSONArray
import org.json.JSONObject

data class BackupPreviewReport(
    val version: Int,
    val exportedAt: Long,
    val folderCount: Int,
    val appAssignmentsCount: Int,
    val webLinksCount: Int,
    val pageCount: Int,
    val homeItemCount: Int,
    val shelfItemCount: Int,
    val missingAppsCount: Int,
    val rawJson: String
)

object BackupManager {

    private const val BACKUP_VERSION = 2

    fun exportToJson(
        apps: List<AppEntry>,
        folders: List<FolderEntity>,
        pages: List<HomePageEntity>,
        homeItems: List<HomeItemEntity>,
        shelfItems: List<ShelfItemEntity>,
        gridConfig: GridConfig,
        themePresetId: String,
        folderMembers: List<FolderMemberEntity> = emptyList(),
        themePreset: ThemePreset? = null,
        includeSecrets: Boolean = false
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("app", "BlackoutHome")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("themePresetId", themePresetId)
        if (themePreset != null) {
            root.put("settingsLayoutStyle", themePreset.settingsLayoutStyle)
            root.put("textureOverlay", themePreset.textureOverlay)
            val base = AllThemePresets.find { it.id == themePresetId }
            val paletteJson = JSONObject().apply {
                if (base == null || !themePreset.bgHex.equals(base.bgHex, true)) put("bgHex", themePreset.bgHex)
                if (base == null || !themePreset.surfaceHex.equals(base.surfaceHex, true)) put("surfaceHex", themePreset.surfaceHex)
                if (base == null || !themePreset.accentHex.equals(base.accentHex, true)) put("accentHex", themePreset.accentHex)
                if (base == null || !themePreset.textPrimaryHex.equals(base.textPrimaryHex, true)) put("textPrimaryHex", themePreset.textPrimaryHex)
                if (base == null || !themePreset.textMutedHex.equals(base.textMutedHex, true)) put("textMutedHex", themePreset.textMutedHex)
            }
            if (paletteJson.length() > 0) {
                root.put("customPalette", paletteJson)
            }
        }

        // Grid config
        val gridJson = JSONObject().apply {
            put("columns", gridConfig.columns)
            put("rows", gridConfig.rows)
            put("horizontalPaddingDp", gridConfig.horizontalPaddingDp.toDouble())
            put("verticalPaddingDp", gridConfig.verticalPaddingDp.toDouble())
            put("cellGapDp", gridConfig.cellGapDp.toDouble())
            put("iconSizeDp", gridConfig.iconSizeDp.toDouble())
            put("labelSizeSp", gridConfig.labelSizeSp.toDouble())
            put("showHomeLabels", gridConfig.showHomeLabels)
            put("showDock", gridConfig.showDock)
            put("clockWidgetStyle", gridConfig.clockWidgetStyle)
            put("drawerViewMode", gridConfig.drawerViewMode)
            put("drawerColumns", gridConfig.drawerColumns)
            put("showDrawerLabels", gridConfig.showDrawerLabels)
            put("showAlphaJumpRail", gridConfig.showAlphaJumpRail)
            put("isLayoutLocked", gridConfig.isLayoutLocked)
            put("reducedMotion", gridConfig.reducedMotion)
            put("wallpaperDimAlpha", gridConfig.wallpaperDimAlpha.toDouble())
            put("swipeUpGesture", gridConfig.swipeUpGesture)
            put("swipeDownGesture", gridConfig.swipeDownGesture)
            put("doubleTapGesture", gridConfig.doubleTapGesture)
            put("fontPreset", gridConfig.fontPreset)
            put("iconPackPackage", gridConfig.iconPackPackage ?: JSONObject.NULL)
            put("iconTreatment", gridConfig.iconTreatment)
            put("iconShapeMask", gridConfig.iconShapeMask)
            put("wallpaperMode", gridConfig.wallpaperMode)
            put("wallpaperBlurDp", gridConfig.wallpaperBlurDp.toDouble())
            put("wallpaperGrayscale", gridConfig.wallpaperGrayscale)
            put("wallpaperVignette", gridConfig.wallpaperVignette.toDouble())
            put("badgeMode", gridConfig.badgeMode)
            put("showDockInboxBadge", gridConfig.showDockInboxBadge)
            put("drawerSortMode", gridConfig.drawerSortMode)
            put("showProfileBadges", gridConfig.showProfileBadges)
            put("badgePlacement", gridConfig.badgePlacement)
            put("badgeColorHex", gridConfig.badgeColorHex)
            put("titleFontPreset", gridConfig.titleFontPreset)
            put("labelShadowEnabled", gridConfig.labelShadowEnabled)
            put("labelColorHex", gridConfig.labelColorHex ?: JSONObject.NULL)
            put("dockSlotsPerPage", gridConfig.dockSlotsPerPage)
            put("showDockLabels", gridConfig.showDockLabels)
            put("showDockSearchBar", gridConfig.showDockSearchBar)
            put("dockSearchPosition", gridConfig.dockSearchPosition)
            put("dockHeightDp", gridConfig.dockHeightDp.toDouble())
            put("dockBgAlpha", gridConfig.dockBgAlpha.toDouble())
            put("dockBgColorHex", gridConfig.dockBgColorHex ?: JSONObject.NULL)
            put("showDockActionButtons", gridConfig.showDockActionButtons)
            put("rssFeedsRaw", gridConfig.rssFeedsRaw)
            put("enableFreeformActions", gridConfig.enableFreeformActions)
            put("swipeUpAppKey", gridConfig.swipeUpAppKey ?: JSONObject.NULL)
            put("swipeDownAppKey", gridConfig.swipeDownAppKey ?: JSONObject.NULL)
            put("doubleTapAppKey", gridConfig.doubleTapAppKey ?: JSONObject.NULL)
            put("use12HourClock", gridConfig.use12HourClock)
            put("pageTransitionStyle", gridConfig.pageTransitionStyle)
            put("autoFocusSearchKeyboard", gridConfig.autoFocusSearchKeyboard)
            put("weatherCityLabel", gridConfig.weatherCityLabel ?: JSONObject.NULL)
            put("weatherLat", gridConfig.weatherLat ?: JSONObject.NULL)
            put("weatherLon", gridConfig.weatherLon ?: JSONObject.NULL)
            put("weatherUseFahrenheit", gridConfig.weatherUseFahrenheit)
            put("pageMoodsJson", gridConfig.pageMoodsJson)
            put("showDrawerFolderTabs", gridConfig.showDrawerFolderTabs)
            put("enableEdgePanels", gridConfig.enableEdgePanels)
            put("enableAiFeatures", gridConfig.enableAiFeatures)
            put("aiProviderMode", gridConfig.aiProviderMode)
            if (includeSecrets && gridConfig.openRouterApiKey.isNotBlank()) {
                put("openRouterApiKey", gridConfig.openRouterApiKey)
            }
            put("openRouterModelId", gridConfig.openRouterModelId)
            put("aiPersonalityPreset", gridConfig.aiPersonalityPreset)
            put("aiCustomPersonality", gridConfig.aiCustomPersonality)
            put("labsQuickNoteCaptureEnabled", gridConfig.labsQuickNoteCaptureEnabled)
            put("labsExtraSearchToolsEnabled", gridConfig.labsExtraSearchToolsEnabled)
            put("labsDustRadarEnabled", gridConfig.labsDustRadarEnabled)
            put("labsDustRadarDaysThreshold", gridConfig.labsDustRadarDaysThreshold)
            put("labsDustRadarAiEnabled", gridConfig.labsDustRadarAiEnabled)
        }
        root.put("gridConfig", gridJson)

        // Folders
        val foldersArr = JSONArray()
        folders.forEach { f ->
            foldersArr.put(JSONObject().apply {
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
        }
        root.put("folders", foldersArr)

        val membersArr = JSONArray()
        folderMembers.forEach { m ->
            membersArr.put(JSONObject().apply {
                put("folderId", m.folderId)
                put("componentKey", m.componentKey)
                put("sortOrder", m.sortOrder)
            })
        }
        root.put("folderMembers", membersArr)

        // Customized / Assigned Apps & Web Links
        val appsArr = JSONArray()
        apps.filter {
            it.folderId != null ||
                it.isEvictedFromMainDrawer ||
                it.isPwaOrShortcut ||
                !it.webUrl.isNullOrBlank() ||
                !it.customLabel.isNullOrBlank() ||
                !it.notes.isNullOrBlank() ||
                !it.searchAliases.isNullOrBlank() ||
                !it.customIconUri.isNullOrBlank() ||
                !it.customPackIconSpec.isNullOrBlank() ||
                it.isFavorite ||
                !it.customTags.isNullOrBlank() ||
                !it.customBadgeColorHex.isNullOrBlank() ||
                it.pinnedToDock ||
                it.isHidden ||
                it.isLocked ||
                it.preferFreeform ||
                !it.customIconShape.isNullOrBlank()
        }.forEach { a ->
            appsArr.put(JSONObject().apply {
                put("componentKey", a.componentKey)
                put("packageName", a.packageName)
                put("activityName", a.activityName)
                put("userSerial", a.userSerial)
                put("label", a.label)
                put("isPwaOrShortcut", a.isPwaOrShortcut)
                put("shortcutId", a.shortcutId ?: JSONObject.NULL)
                put("webUrl", a.webUrl ?: JSONObject.NULL)
                put("customLabel", a.customLabel ?: JSONObject.NULL)
                put("customIconUri", a.customIconUri ?: JSONObject.NULL)
                put("notes", a.notes ?: JSONObject.NULL)
                put("searchAliases", a.searchAliases ?: JSONObject.NULL)
                put("folderId", a.folderId ?: JSONObject.NULL)
                put("isEvictedFromMainDrawer", a.isEvictedFromMainDrawer)
                put("isHidden", a.isHidden)
                put("pinnedToDock", a.pinnedToDock)
                put("dockOrder", a.dockOrder)
                put("customPackIconSpec", a.customPackIconSpec ?: JSONObject.NULL)
                put("isFavorite", a.isFavorite)
                put("customTags", a.customTags ?: JSONObject.NULL)
                put("customBadgeColorHex", a.customBadgeColorHex ?: JSONObject.NULL)
                put("isLocked", a.isLocked)
                put("preferFreeform", a.preferFreeform)
                put("lastLaunchedAt", a.lastLaunchedAt)
                put("customIconShape", a.customIconShape ?: JSONObject.NULL)
            })
        }
        root.put("appRecords", appsArr)

        // Pages
        val pagesArr = JSONArray()
        pages.forEach { p ->
            pagesArr.put(JSONObject().apply {
                put("pageId", p.pageId)
                put("pageOrder", p.pageOrder)
                put("isDefaultLanding", p.isDefaultLanding)
                put("label", p.label ?: JSONObject.NULL)
            })
        }
        root.put("pages", pagesArr)

        // Home Items
        val itemsArr = JSONArray()
        homeItems.forEach { i ->
            itemsArr.put(JSONObject().apply {
                put("itemId", i.itemId)
                put("pageId", i.pageId)
                put("itemType", i.itemType)
                put("refId", i.refId)
                put("gridRow", i.gridRow)
                put("gridCol", i.gridCol)
                put("rowSpan", i.rowSpan)
                put("colSpan", i.colSpan)
                put("customLabel", i.customLabel ?: JSONObject.NULL)
                put("overrideBadgeStyle", i.overrideBadgeStyle ?: JSONObject.NULL)
                put("swipeUpTargetKey", i.swipeUpTargetKey ?: JSONObject.NULL)
            })
        }
        root.put("homeItems", itemsArr)

        // Shelf Items
        val shelfArr = JSONArray()
        shelfItems.forEach { s ->
            shelfArr.put(JSONObject().apply {
                put("shelfId", s.shelfId)
                put("title", s.title)
                put("content", s.content)
                put("url", s.url ?: JSONObject.NULL)
                put("isPinned", s.isPinned)
                put("isArchived", s.isArchived)
                put("createdAt", s.createdAt)
            })
        }
        root.put("shelfItems", shelfArr)

        return root.toString(2)
    }

    fun inspectBackup(jsonString: String, currentlyInstalledKeys: Set<String>): BackupPreviewReport {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 1)
        val exportedAt = root.optLong("exportedAt", 0L)
        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        val appsArr = root.optJSONArray("appRecords") ?: JSONArray()
        val pagesArr = root.optJSONArray("pages") ?: JSONArray()
        val itemsArr = root.optJSONArray("homeItems") ?: JSONArray()
        val shelfArr = root.optJSONArray("shelfItems") ?: JSONArray()

        var webLinksCount = 0
        var missingAppsCount = 0
        for (i in 0 until appsArr.length()) {
            val obj = appsArr.getJSONObject(i)
            val webUrl = obj.optString("webUrl").takeIf { it.isNotBlank() && it != "null" }
            val key = obj.getString("componentKey")
            if (webUrl != null) {
                webLinksCount++
            } else if (currentlyInstalledKeys.isNotEmpty() && !currentlyInstalledKeys.contains(key)) {
                missingAppsCount++
            }
        }

        return BackupPreviewReport(
            version = version,
            exportedAt = exportedAt,
            folderCount = foldersArr.length(),
            appAssignmentsCount = appsArr.length(),
            webLinksCount = webLinksCount,
            pageCount = pagesArr.length(),
            homeItemCount = itemsArr.length(),
            shelfItemCount = shelfArr.length(),
            missingAppsCount = missingAppsCount,
            rawJson = jsonString
        )
    }

    data class ParsedBackup(
        val themePresetId: String?,
        val gridConfig: GridConfig?,
        val folders: List<FolderEntity>,
        val appRecords: List<AppEntry>,
        val pages: List<HomePageEntity>,
        val homeItems: List<HomeItemEntity>,
        val shelfItems: List<ShelfItemEntity>,
        val folderMembers: List<FolderMemberEntity> = emptyList(),
        val settingsLayoutStyle: String? = null,
        val textureOverlay: String? = null,
        val customBgHex: String? = null,
        val customSurfaceHex: String? = null,
        val customAccentHex: String? = null,
        val customTextPrimaryHex: String? = null,
        val customTextMutedHex: String? = null
    )

    fun parseBackup(jsonString: String): ParsedBackup {
        val root = JSONObject(jsonString)
        val themePresetId = root.optString("themePresetId").takeIf { it.isNotBlank() && it != "null" }
        val settingsLayoutStyle = root.optString("settingsLayoutStyle").takeIf { it.isNotBlank() && it != "null" }
        val textureOverlay = root.optString("textureOverlay").takeIf { it.isNotBlank() && it != "null" }
        val paletteObj = root.optJSONObject("customPalette")
        val customBgHex = paletteObj?.optString("bgHex")?.let(::normalizeHexColor)
        val customSurfaceHex = paletteObj?.optString("surfaceHex")?.let(::normalizeHexColor)
        val customAccentHex = paletteObj?.optString("accentHex")?.let(::normalizeHexColor)
        val customTextPrimaryHex = paletteObj?.optString("textPrimaryHex")?.let(::normalizeHexColor)
        val customTextMutedHex = paletteObj?.optString("textMutedHex")?.let(::normalizeHexColor)

        val gridConfig = root.optJSONObject("gridConfig")?.let { g ->
            val fallbackFont = g.optString("fontPreset", "SYSTEM")
            GridConfig(
                columns = g.optInt("columns", 5),
                rows = g.optInt("rows", 6),
                horizontalPaddingDp = g.optDouble("horizontalPaddingDp", 12.0).toFloat(),
                verticalPaddingDp = g.optDouble("verticalPaddingDp", 16.0).toFloat(),
                cellGapDp = g.optDouble("cellGapDp", 6.0).toFloat(),
                iconSizeDp = g.optDouble("iconSizeDp", 52.0).toFloat(),
                labelSizeSp = g.optDouble("labelSizeSp", 11.0).toFloat(),
                showHomeLabels = g.optBoolean("showHomeLabels", true),
                showDock = g.optBoolean("showDock", true),
                clockWidgetStyle = g.optString("clockWidgetStyle", "DIGITAL_TACTICAL"),
                drawerViewMode = g.optString("drawerViewMode", "GRID"),
                drawerColumns = g.optInt("drawerColumns", 4),
                showDrawerLabels = g.optBoolean("showDrawerLabels", true),
                showAlphaJumpRail = g.optBoolean("showAlphaJumpRail", true),
                isLayoutLocked = g.optBoolean("isLayoutLocked", false),
                reducedMotion = g.optBoolean("reducedMotion", false),
                wallpaperDimAlpha = g.optDouble("wallpaperDimAlpha", 0.0).toFloat(),
                swipeUpGesture = g.optString("swipeUpGesture", "OPEN_DRAWER"),
                swipeDownGesture = g.optString("swipeDownGesture", "OPEN_SHELF"),
                doubleTapGesture = g.optString("doubleTapGesture", "OPEN_QUICK_MENU"),
                fontPreset = fallbackFont,
                iconPackPackage = g.optString("iconPackPackage").takeIf { it.isNotBlank() && it != "null" },
                iconTreatment = g.optString("iconTreatment", "ORIGINAL"),
                iconShapeMask = g.optString("iconShapeMask", "DEFAULT"),
                wallpaperMode = g.optString("wallpaperMode", "SOLID"),
                wallpaperBlurDp = g.optDouble("wallpaperBlurDp", 0.0).toFloat(),
                wallpaperGrayscale = g.optBoolean("wallpaperGrayscale", false),
                wallpaperVignette = g.optDouble("wallpaperVignette", 0.25).toFloat(),
                badgeMode = g.optString("badgeMode", "COUNT"),
                showDockInboxBadge = g.optBoolean("showDockInboxBadge", true),
                drawerSortMode = g.optString("drawerSortMode", "ALPHA"),
                showProfileBadges = g.optBoolean("showProfileBadges", true),
                badgePlacement = g.optString("badgePlacement", "TOP_END"),
                badgeColorHex = g.optString("badgeColorHex", "#981518"),
                titleFontPreset = g.optString("titleFontPreset").takeIf { it.isNotBlank() && it != "null" } ?: fallbackFont,
                labelShadowEnabled = g.optBoolean("labelShadowEnabled", true),
                labelColorHex = g.optString("labelColorHex").takeIf { it.isNotBlank() && it != "null" }?.let(::normalizeHexColor),
                dockSlotsPerPage = g.optInt("dockSlotsPerPage", 4).coerceIn(3, 6),
                showDockLabels = g.optBoolean("showDockLabels", false),
                showDockSearchBar = g.optBoolean("showDockSearchBar", false),
                dockSearchPosition = g.optString("dockSearchPosition", "ABOVE"),
                dockHeightDp = g.optDouble("dockHeightDp", 72.0).toFloat().coerceIn(56f, 112f),
                dockBgAlpha = g.optDouble("dockBgAlpha", 0.92).toFloat().coerceIn(0f, 1f),
                dockBgColorHex = g.optString("dockBgColorHex").takeIf { it.isNotBlank() && it != "null" }?.let(::normalizeHexColor),
                showDockActionButtons = g.optBoolean("showDockActionButtons", true),
                rssFeedsRaw = g.optString("rssFeedsRaw", ""),
                enableFreeformActions = g.optBoolean("enableFreeformActions", true),
                swipeUpAppKey = g.optString("swipeUpAppKey").takeIf { it.isNotBlank() && it != "null" },
                swipeDownAppKey = g.optString("swipeDownAppKey").takeIf { it.isNotBlank() && it != "null" },
                doubleTapAppKey = g.optString("doubleTapAppKey").takeIf { it.isNotBlank() && it != "null" },
                use12HourClock = g.optBoolean("use12HourClock", false),
                pageTransitionStyle = g.optString("pageTransitionStyle", "SLIDE"),
                autoFocusSearchKeyboard = g.optBoolean("autoFocusSearchKeyboard", false),
                weatherCityLabel = g.optString("weatherCityLabel").takeIf { it.isNotBlank() && it != "null" },
                weatherLat = if (g.has("weatherLat") && !g.isNull("weatherLat")) g.optDouble("weatherLat").takeIf { !it.isNaN() } else null,
                weatherLon = if (g.has("weatherLon") && !g.isNull("weatherLon")) g.optDouble("weatherLon").takeIf { !it.isNaN() } else null,
                weatherUseFahrenheit = g.optBoolean("weatherUseFahrenheit", true),
                pageMoodsJson = g.optString("pageMoodsJson", ""),
                showDrawerFolderTabs = g.optBoolean("showDrawerFolderTabs", true),
                enableEdgePanels = g.optBoolean("enableEdgePanels", true),
                enableAiFeatures = g.optBoolean("enableAiFeatures", true),
                aiProviderMode = g.optString("aiProviderMode", "AUTO"),
                openRouterApiKey = g.optString("openRouterApiKey", ""),
                openRouterModelId = com.example.core.ai.OpenRouterClient.normalizeModelId(
                    g.optString("openRouterModelId", "openrouter/free")
                ),
                aiPersonalityPreset = g.optString("aiPersonalityPreset", "TACTICAL"),
                aiCustomPersonality = g.optString("aiCustomPersonality", ""),
                labsQuickNoteCaptureEnabled = g.optBoolean("labsQuickNoteCaptureEnabled", true),
                labsExtraSearchToolsEnabled = g.optBoolean("labsExtraSearchToolsEnabled", true),
                labsDustRadarEnabled = g.optBoolean("labsDustRadarEnabled", true),
                labsDustRadarDaysThreshold = g.optInt("labsDustRadarDaysThreshold", 30).coerceIn(7, 365),
                labsDustRadarAiEnabled = g.optBoolean("labsDustRadarAiEnabled", true)
            )
        }

        val folders = mutableListOf<FolderEntity>()
        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until foldersArr.length()) {
            val f = foldersArr.getJSONObject(i)
            folders.add(
                FolderEntity(
                    folderId = f.getString("folderId"),
                    name = f.getString("name"),
                    sortOrder = f.optInt("sortOrder", i),
                    shapeStyle = f.optString("shapeStyle", "CUT_CORNER"),
                    coverIconUri = f.optString("coverIconUri").takeIf { it.isNotBlank() && it != "null" },
                    badgeStyle = f.optString("badgeStyle", "DOT"),
                    accentColorHex = f.optString("accentColorHex", "#981518"),
                    backgroundColorHex = f.optString("backgroundColorHex", "#0B0F0F"),
                    bgOpacity = f.optDouble("bgOpacity", 0.88).toFloat(),
                    blurEnabled = f.optBoolean("blurEnabled", true),
                    innerColumns = f.optInt("innerColumns", 4),
                    showLabelsInside = f.optBoolean("showLabelsInside", true),
                    coverMode = f.optString("coverMode", "GRID_2X2"),
                    coverSymbol = f.optString("coverSymbol").takeIf { it.isNotBlank() && it != "null" },
                    coverPackIconName = f.optString("coverPackIconName").takeIf { it.isNotBlank() && it != "null" },
                    cornerRadiusDp = f.optDouble("cornerRadiusDp", 14.0).toFloat(),
                    openingStyle = f.optString("openingStyle", "CARD"),
                    sortMode = f.optString("sortMode", "ALPHABETICAL"),
                    manualOrderKeys = f.optString("manualOrderKeys").takeIf { it.isNotBlank() && it != "null" },
                    parentFolderId = f.optString("parentFolderId").takeIf { it.isNotBlank() && it != "null" },
                    isLocked = f.optBoolean("isLocked", false)
                )
            )
        }

        val folderMembers = mutableListOf<FolderMemberEntity>()
        val membersArr = root.optJSONArray("folderMembers") ?: JSONArray()
        for (i in 0 until membersArr.length()) {
            val m = membersArr.getJSONObject(i)
            folderMembers.add(
                FolderMemberEntity(
                    folderId = m.getString("folderId"),
                    componentKey = m.getString("componentKey"),
                    sortOrder = m.optInt("sortOrder", i)
                )
            )
        }

        val appRecords = mutableListOf<AppEntry>()
        val appsArr = root.optJSONArray("appRecords") ?: JSONArray()
        for (i in 0 until appsArr.length()) {
            val a = appsArr.getJSONObject(i)
            val label = a.getString("label")
            appRecords.add(
                AppEntry(
                    componentKey = a.getString("componentKey"),
                    packageName = a.getString("packageName"),
                    activityName = a.getString("activityName"),
                    userSerial = a.optLong("userSerial", 0L),
                    label = label,
                    labelLower = label.lowercase(),
                    isPwaOrShortcut = a.optBoolean("isPwaOrShortcut", false),
                    shortcutId = a.optString("shortcutId").takeIf { it.isNotBlank() && it != "null" },
                    webUrl = a.optString("webUrl").takeIf { it.isNotBlank() && it != "null" },
                    customLabel = a.optString("customLabel").takeIf { it.isNotBlank() && it != "null" },
                    customIconUri = a.optString("customIconUri").takeIf { it.isNotBlank() && it != "null" },
                    notes = a.optString("notes").takeIf { it.isNotBlank() && it != "null" },
                    searchAliases = a.optString("searchAliases").takeIf { it.isNotBlank() && it != "null" },
                    folderId = a.optString("folderId").takeIf { it.isNotBlank() && it != "null" },
                    isEvictedFromMainDrawer = a.optBoolean("isEvictedFromMainDrawer", false),
                    isHidden = a.optBoolean("isHidden", false),
                    pinnedToDock = a.optBoolean("pinnedToDock", false),
                    dockOrder = a.optInt("dockOrder", -1),
                    customPackIconSpec = a.optString("customPackIconSpec").takeIf { it.isNotBlank() && it != "null" },
                    isFavorite = a.optBoolean("isFavorite", false),
                    customTags = a.optString("customTags").takeIf { it.isNotBlank() && it != "null" },
                    customBadgeColorHex = a.optString("customBadgeColorHex").takeIf { it.isNotBlank() && it != "null" },
                    isLocked = a.optBoolean("isLocked", false),
                    preferFreeform = a.optBoolean("preferFreeform", false),
                    lastLaunchedAt = a.optLong("lastLaunchedAt", 0L),
                    customIconShape = a.optString("customIconShape").takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }

        val pages = mutableListOf<HomePageEntity>()
        val pagesArr = root.optJSONArray("pages") ?: JSONArray()
        for (i in 0 until pagesArr.length()) {
            val p = pagesArr.getJSONObject(i)
            pages.add(
                HomePageEntity(
                    pageId = p.getString("pageId"),
                    pageOrder = p.optInt("pageOrder", i),
                    isDefaultLanding = p.optBoolean("isDefaultLanding", i == 0),
                    label = p.optString("label").takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }

        val homeItems = mutableListOf<HomeItemEntity>()
        val itemsArr = root.optJSONArray("homeItems") ?: JSONArray()
        for (i in 0 until itemsArr.length()) {
            val item = itemsArr.getJSONObject(i)
            homeItems.add(
                HomeItemEntity(
                    itemId = item.getString("itemId"),
                    pageId = item.getString("pageId"),
                    itemType = item.getString("itemType"),
                    refId = item.getString("refId"),
                    gridRow = item.getInt("gridRow"),
                    gridCol = item.getInt("gridCol"),
                    rowSpan = item.optInt("rowSpan", 1),
                    colSpan = item.optInt("colSpan", 1),
                    customLabel = item.optString("customLabel").takeIf { it.isNotBlank() && it != "null" },
                    overrideBadgeStyle = item.optString("overrideBadgeStyle").takeIf { it.isNotBlank() && it != "null" },
                    swipeUpTargetKey = item.optString("swipeUpTargetKey").takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }

        val shelfItems = mutableListOf<ShelfItemEntity>()
        val shelfArr = root.optJSONArray("shelfItems") ?: JSONArray()
        for (i in 0 until shelfArr.length()) {
            val s = shelfArr.getJSONObject(i)
            shelfItems.add(
                ShelfItemEntity(
                    shelfId = s.getString("shelfId"),
                    title = s.getString("title"),
                    content = s.getString("content"),
                    url = s.optString("url").takeIf { it.isNotBlank() && it != "null" },
                    isPinned = s.optBoolean("isPinned", false),
                    isArchived = s.optBoolean("isArchived", false),
                    createdAt = s.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        return ParsedBackup(
            themePresetId = themePresetId,
            gridConfig = gridConfig,
            folders = folders,
            appRecords = appRecords,
            pages = pages,
            homeItems = homeItems,
            shelfItems = shelfItems,
            folderMembers = folderMembers,
            settingsLayoutStyle = settingsLayoutStyle,
            textureOverlay = textureOverlay,
            customBgHex = customBgHex,
            customSurfaceHex = customSurfaceHex,
            customAccentHex = customAccentHex,
            customTextPrimaryHex = customTextPrimaryHex,
            customTextMutedHex = customTextMutedHex
        )
    }
}
