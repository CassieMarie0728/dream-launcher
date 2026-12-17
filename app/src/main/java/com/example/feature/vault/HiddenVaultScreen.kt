package com.example.feature.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

@Composable
fun HiddenVaultScreen(
    hiddenApps: List<AppEntry>,
    visibleApps: List<AppEntry>,
    hasVaultPin: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onHideApps: (List<String>) -> Unit,
    onUnhideApps: (List<String>) -> Unit,
    onSetVaultPin: (String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    var searchQuery by remember { mutableStateOf("") }
    var showHidePicker by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }

    val filteredHidden = remember(hiddenApps, searchQuery) {
        if (searchQuery.isBlank()) hiddenApps
        else {
            val q = searchQuery.trim().lowercase()
            hiddenApps.filter {
                it.labelLower.contains(q) ||
                    (it.customLabel?.lowercase()?.contains(q) == true) ||
                    (it.searchAliases?.lowercase()?.contains(q) == true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("hidden_vault_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close Vault",
                        tint = GhostSkinWhite
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HIDDEN VAULT // STEALTH",
                        color = GhostSkinWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${hiddenApps.size} concealed • excluded from Drawer, Folders & Home",
                        color = AftermathAsh,
                        fontSize = 10.sp
                    )
                }
                IconButton(onClick = { showPinSetupDialog = true }) {
                    Icon(
                        imageVector = if (hasVaultPin) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (hasVaultPin) "Manage Vault PIN" else "Set Vault PIN",
                        tint = if (hasVaultPin) BloodOathRed else AftermathAsh
                    )
                }
                Button(
                    onClick = { showHidePicker = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                    shape = CutCornerShape(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("HIDE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text("Search hidden apps...", color = AftermathAsh.copy(alpha = 0.6f), fontSize = 12.sp)
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = BloodOathRed)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = AftermathAsh)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = GhostSkinWhite,
                    unfocusedTextColor = GhostSkinWhite,
                    focusedBorderColor = BloodOathRed,
                    unfocusedBorderColor = GunmetalGray
                ),
                shape = CutCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            if (filteredHidden.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = BloodOathRed.copy(alpha = 0.7f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (hiddenApps.isEmpty()) "Vault is Empty" else "No Matching Hidden Apps",
                            color = GhostSkinWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Apps hidden here stay installed and launchable, but vanish completely from the Drawer, Folders, Dock, and Home grid.",
                            color = AftermathAsh,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredHidden, key = { it.componentKey }) { app ->
                        VaultAppRow(
                            app = app,
                            onLaunch = { onLaunchApp(app) },
                            onUnhide = { onUnhideApps(listOf(app.componentKey)) }
                        )
                    }
                }
            }
        }

        if (showHidePicker) {
            HideAppsPickerModal(
                visibleApps = visibleApps,
                onConfirmHide = { keys ->
                    onHideApps(keys)
                    showHidePicker = false
                },
                onDismiss = { showHidePicker = false }
            )
        }

        if (showPinSetupDialog) {
            VaultPinSetupDialog(
                hasExistingPin = hasVaultPin,
                onSavePin = { newPin ->
                    onSetVaultPin(newPin)
                    showPinSetupDialog = false
                },
                onDismiss = { showPinSetupDialog = false }
            )
        }
    }
}

@Composable
private fun VaultAppRow(
    app: AppEntry,
    onLaunch: () -> Unit,
    onUnhide: () -> Unit
) {
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = if (iconCache != null) iconCache.styleSignature.collectAsState().value else ""
    var bitmap by remember(app.componentKey, app.customIconUri, styleSig) {
        mutableStateOf(iconCache?.getFromMemory(app))
    }

    LaunchedEffect(app.componentKey, app.customIconUri, styleSig) {
        val loaded = iconCache?.getOrLoadIcon(app)
        if (loaded != null) bitmap = loaded
    }

    val displayLabel = app.customLabel ?: app.label
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(8.dp))
            .background(DarkTitaniumSurface.copy(alpha = 0.85f))
            .border(1.dp, GunmetalGray.copy(alpha = 0.5f), CutCornerShape(8.dp))
            .clickable(onClick = onLaunch)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = displayLabel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(GhostSkinWhite.copy(alpha = 0.08f))
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayLabel,
                color = GhostSkinWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap to launch stealthily • ${app.webUrl ?: app.packageName}",
                color = AftermathAsh,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onUnhide) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = "Unhide app",
                tint = BloodOathRed
            )
        }
    }
}

@Composable
private fun HideAppsPickerModal(
    visibleApps: List<AppEntry>,
    onConfirmHide: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selectedKeys = remember { mutableStateListOf<String>() }

    val filtered = remember(visibleApps, query) {
        if (query.isBlank()) visibleApps
        else {
            val q = query.trim().lowercase()
            visibleApps.filter {
                it.labelLower.contains(q) || (it.customLabel?.lowercase()?.contains(q) == true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("CONCEAL APPS IN VAULT", color = GhostSkinWhite, fontSize = 15.sp, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter apps...", color = AftermathAsh, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GhostSkinWhite,
                        unfocusedTextColor = GhostSkinWhite,
                        focusedBorderColor = BloodOathRed,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.componentKey }) { app ->
                        val selected = selectedKeys.contains(app.componentKey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .background(if (selected) BloodOathRed.copy(alpha = 0.25f) else Color(0xFF0F1113))
                                .border(1.dp, if (selected) BloodOathRed else GunmetalGray.copy(alpha = 0.4f), CutCornerShape(6.dp))
                                .clickable {
                                    if (selected) selectedKeys.remove(app.componentKey)
                                    else selectedKeys.add(app.componentKey)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = app.customLabel ?: app.label,
                                color = GhostSkinWhite,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (selected) "HIDE" else "",
                                color = BloodOathRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onConfirmHide(selectedKeys.toList()) },
                        enabled = selectedKeys.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("HIDE (${selectedKeys.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun VaultPinUnlockDialog(
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
    title: String = "UNLOCK HIDDEN VAULT",
    subtitle: String = "Enter your Vault PIN to access concealed apps."
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("vault_pin_unlock_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, color = GhostSkinWhite, fontSize = 15.sp, fontWeight = FontWeight.Black)
                Text(subtitle, color = AftermathAsh, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8) pinInput = it; errorMsg = null },
                    placeholder = { Text("Enter PIN", color = AftermathAsh) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GhostSkinWhite,
                        unfocusedTextColor = GhostSkinWhite,
                        focusedBorderColor = BloodOathRed,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMsg!!, color = BloodOathRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                if (onVerifyPin(pinInput)) {
                                    onUnlocked()
                                } else {
                                    errorMsg = "Incorrect PIN"
                                    pinInput = ""
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                        shape = CutCornerShape(8.dp)
                    ) {
                        Text("UNLOCK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun VaultPinSetupDialog(
    hasExistingPin: Boolean,
    onSavePin: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DarkTitaniumSurface,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (hasExistingPin) "UPDATE OR REMOVE VAULT PIN" else "SET HIDDEN VAULT PIN",
                    color = GhostSkinWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Stored locally using salted SHA-256 hashing. Min 4 digits.",
                    color = AftermathAsh,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8 && it.all { ch -> ch.isDigit() }) { pinInput = it; errorMsg = null } },
                    placeholder = { Text("4-8 digit PIN", color = AftermathAsh) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GhostSkinWhite,
                        unfocusedTextColor = GhostSkinWhite,
                        focusedBorderColor = BloodOathRed,
                        unfocusedBorderColor = GunmetalGray
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMsg!!, color = BloodOathRed, fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (hasExistingPin) {
                        Button(
                            onClick = { onSavePin(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text("REMOVE PIN", fontSize = 11.sp)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Row {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                        ) {
                            Text("Cancel", color = AftermathAsh)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (pinInput.length < 4) {
                                    errorMsg = "Enter at least 4 digits"
                                } else {
                                    onSavePin(pinInput)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text("SAVE PIN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
