package com.example.feature.vault.shared

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.vault.GitHubRepoStatus
import com.example.core.vault.GitHubVaultSync
import com.example.core.vault.VaultRepoConfig
import com.example.feature.vault.code.editorFieldColors
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun GitHubRepoConfigDialog(
    title: String,
    defaultRepoName: String,
    initialConfig: VaultRepoConfig,
    isSyncing: Boolean,
    onSaveConfig: (VaultRepoConfig) -> Unit,
    onTestRepo: (VaultRepoConfig, (Result<GitHubRepoStatus>) -> Unit) -> Unit,
    onCreatePrivateRepo: (repoName: String, tokenOverride: String?, (Result<GitHubRepoStatus>) -> Unit) -> Unit,
    onPushAll: () -> Unit,
    onPullRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val style = LocalBlackoutStyle.current
    var owner by remember { mutableStateOf(initialConfig.owner) }
    var repo by remember { mutableStateOf(initialConfig.repo.ifBlank { defaultRepoName }) }
    var branch by remember { mutableStateOf(initialConfig.branch.ifBlank { "main" }) }
    var autoSync by remember { mutableStateOf(initialConfig.autoSync) }
    var tokenOverride by remember { mutableStateOf(initialConfig.tokenOverride) }
    var isWorking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val secretSource = remember { GitHubVaultSync.resolveSecretTokenSource() }

    val currentDraft = VaultRepoConfig(
        owner = owner.trim(),
        repo = repo.trim(),
        branch = branch.trim().ifBlank { "main" },
        autoSync = autoSync,
        tokenOverride = tokenOverride.trim()
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = style.surfaceColor,
            shape = CutCornerShape(topStart = 18.dp, topEnd = 18.dp),
            border = BorderStroke(1.dp, style.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .testTag("github_repo_config_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = style.accentColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title.uppercase(),
                        color = style.textPrimaryColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = style.titleFontFamily,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = style.textMutedColor)
                    }
                }

                // Token status chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(style.bgColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Key,
                        contentDescription = null,
                        tint = if (secretSource != null || tokenOverride.isNotBlank()) Color(0xFF66BB6A) else Color(0xFFFFB74D),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            tokenOverride.isNotBlank() -> "Using local token override (stays off backups)."
                            secretSource != null -> "Using GitHub token from Secrets ($secretSource)."
                            else -> "No Secrets token detected (expected GITHUB_FG_TOKEN or GITHUB_TOKEN). Paste one below."
                        },
                        color = style.textMutedColor,
                        fontSize = 10.5.sp
                    )
                }

                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    singleLine = true,
                    label = { Text("GitHub Username / Owner", fontSize = 11.sp) },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repo,
                    onValueChange = { repo = it },
                    singleLine = true,
                    label = { Text("Private Repository Name", fontSize = 11.sp) },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branch,
                    onValueChange = { branch = it },
                    singleLine = true,
                    label = { Text("Branch", fontSize = 11.sp) },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tokenOverride,
                    onValueChange = { tokenOverride = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text("Optional Token Override (leave blank to use Secrets)", fontSize = 10.sp) },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-backup on save", color = style.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Commits changes to your private repo in the background.", color = style.textMutedColor, fontSize = 10.sp)
                    }
                    Switch(
                        checked = autoSync,
                        onCheckedChange = { autoSync = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = style.accentColor)
                    )
                }

                if (!statusText.isNullOrBlank()) {
                    Text(
                        text = statusText!!,
                        color = if (statusIsError) Color(0xFFFF8A80) else Color(0xFF66BB6A),
                        fontSize = 11.sp
                    )
                }

                // Test & Create Private Repo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isWorking = true
                            statusText = "Checking repository..."
                            statusIsError = false
                            onTestRepo(currentDraft) { res ->
                                isWorking = false
                                res.onSuccess { info ->
                                    statusIsError = false
                                    branch = info.defaultBranch
                                    val vis = if (info.isPrivate) "PRIVATE" else "PUBLIC"
                                    statusText = "Connected to ${info.fullName} ($vis)"
                                }.onFailure {
                                    statusIsError = true
                                    statusText = it.message ?: "Verification failed"
                                }
                            }
                        },
                        enabled = !isWorking && !isSyncing,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, GunmetalGray),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        if (isWorking) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        } else {
                            Text("TEST REPO", color = style.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            isWorking = true
                            statusText = "Creating private repo..."
                            statusIsError = false
                            onCreatePrivateRepo(repo.trim().ifBlank { defaultRepoName }, tokenOverride.trim().ifBlank { null }) { res ->
                                isWorking = false
                                res.onSuccess { info ->
                                    val parts = info.fullName.split("/")
                                    if (parts.size == 2) {
                                        owner = parts[0]
                                        repo = parts[1]
                                    }
                                    branch = info.defaultBranch
                                    val createdCfg = VaultRepoConfig(
                                        owner = owner,
                                        repo = repo,
                                        branch = branch,
                                        autoSync = autoSync,
                                        tokenOverride = tokenOverride.trim()
                                    )
                                    onSaveConfig(createdCfg)
                                    statusIsError = false
                                    statusText = "Created PRIVATE repo ${info.fullName} & connected!"
                                }.onFailure {
                                    statusIsError = true
                                    statusText = it.message ?: "Could not create repo"
                                }
                            }
                        },
                        enabled = !isWorking && !isSyncing,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, style.accentColor.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = style.accentColor, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CREATE PRIVATE", color = style.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }

                // Push All / Pull Restore
                if (currentDraft.isConnected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveConfig(currentDraft)
                                onPushAll()
                            },
                            enabled = !isSyncing,
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFF66BB6A).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color(0xFF66BB6A), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PUSH ALL", color = style.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveConfig(currentDraft)
                                onPullRestore()
                            },
                            enabled = !isSyncing,
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PULL / RESTORE", color = style.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Button(
                    onClick = {
                        onSaveConfig(currentDraft)
                        onDismiss()
                    },
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = style.accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("github_repo_save_button")
                ) {
                    Text("SAVE CONNECTION", color = style.textPrimaryColor, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
