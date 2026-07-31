package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AutoLockTimeout
import com.example.data.model.ThemeMode
import com.example.ui.theme.PrimaryBlue
import com.example.ui.viewmodel.VaultViewModel

import androidx.compose.material3.TopAppBarDefaults
import com.example.ui.components.GlassCard
import com.example.ui.theme.DarkBorderGlass
import com.example.ui.theme.DarkTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: VaultViewModel,
    onChangeLockClick: () -> Unit
) {
    val settings by viewModel.securitySettings.collectAsState()
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About MX Private Gallery", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("MX Private Gallery v1.0.0")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("A 100% offline, highly secure private media vault. All photos and videos are stored locally on device and encrypted using AES-256 GCM.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Zero cloud tracking. Zero internet required. Everything stays under your control.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold, color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0C10))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "Security & Protection",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryBlue,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )

            SettingsCard {
                SettingsItem(
                    title = "Change Security Lock",
                    subtitle = "Current: ${settings.lockType.name}",
                    icon = Icons.Default.Security,
                    onClick = onChangeLockClick
                )

                SettingsItem(
                    title = "Fingerprint / Face Unlock",
                    subtitle = "Use biometric authentication to open vault",
                    icon = Icons.Default.Fingerprint,
                    trailing = {
                        Switch(
                            checked = settings.isBiometricEnabled,
                            onCheckedChange = { viewModel.repository.preferencesManager.setBiometricEnabled(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue)
                        )
                    }
                )

                SettingsItem(
                    title = "Auto Lock Timeout",
                    subtitle = settings.autoLockTimeout.label,
                    icon = Icons.Default.LockClock,
                    onClick = { showAutoLockDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Appearance & Preferences",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryBlue,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )

            SettingsCard {
                SettingsItem(
                    title = "App Theme",
                    subtitle = settings.themeMode.label,
                    icon = Icons.Default.Palette,
                    onClick = { showThemeDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Information & Privacy",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryBlue,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )

            SettingsCard {
                SettingsItem(
                    title = "About MX Private Gallery",
                    subtitle = "Version 1.0.0 (Offline Build)",
                    icon = Icons.Default.Info,
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Select App Theme") },
            text = {
                Column {
                    ThemeMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.repository.preferencesManager.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (settings.themeMode == mode) FontWeight.Bold else FontWeight.Normal,
                                color = if (settings.themeMode == mode) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showAutoLockDialog) {
        AlertDialog(
            onDismissRequest = { showAutoLockDialog = false },
            title = { Text("Auto Lock Timeout") },
            text = {
                Column {
                    AutoLockTimeout.values().forEach { timeout ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.repository.preferencesManager.setAutoLockTimeout(timeout)
                                    showAutoLockDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeout.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (settings.autoLockTimeout == timeout) FontWeight.Bold else FontWeight.Normal,
                                color = if (settings.autoLockTimeout == timeout) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backgroundColor = Color(0x1AFFFFFF),
        borderColor = DarkBorderGlass
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = PrimaryBlue,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = DarkTextSecondary)
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = DarkTextSecondary
            )
        }
    }
}
