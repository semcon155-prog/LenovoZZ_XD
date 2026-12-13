package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.UserEntity
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AppAppearance
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatPurple

@Composable
fun SettingsScreen(
    user: UserEntity,
    projectCount: Int,
    currentLanguage: AppLanguage,
    currentAppearance: AppAppearance,
    onLanguageChange: (AppLanguage) -> Unit,
    onAppearanceChange: (AppAppearance) -> Unit,
    onChangePassword: (current: String, newPass: String, confirm: String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteAccount: (password: String, (Result<Unit>) -> Unit) -> Unit,
    onOpenProjects: () -> Unit,
    onLogout: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navSettings,
                subtitle = "Manage your profile, language, appearance, security & studio session",
                icon = Icons.Rounded.Settings
            )

            // Profile Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = TagwatCyan, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(strings.settingsProfile, style = MaterialTheme.typography.labelMedium, color = TagwatCyan)
                        Text("@${user.username}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onOpenProjects) {
                    Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.navProjects} ($projectCount)")
                }
            }

            Spacer(Modifier.height(12.dp))

            // Language & Appearance
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = TagwatPurple)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settingsLanguage, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                ChipSelectorRow(
                    label = "App & AI Output Language",
                    options = AppLanguage.entries.map { it.displayName },
                    selected = currentLanguage.displayName
                ) { chosen ->
                    val lang = AppLanguage.entries.first { it.displayName == chosen }
                    onLanguageChange(lang)
                }

                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = TagwatCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settingsAppearance, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                val appearanceOptions = mapOf(
                    "Obsidian Black" to AppAppearance.OBSIDIAN,
                    "Midnight Blue" to AppAppearance.MIDNIGHT,
                    "High-Contrast Light" to AppAppearance.LIGHT
                )
                val currentLabel = appearanceOptions.entries.firstOrNull { it.value == currentAppearance }?.key ?: "Obsidian Black"
                ChipSelectorRow(
                    label = "Studio Theme",
                    options = appearanceOptions.keys.toList(),
                    selected = currentLabel
                ) { chosen ->
                    appearanceOptions[chosen]?.let(onAppearanceChange)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Security Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = TagwatCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settingsSecurity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Passwords are protected with salted PBKDF2-HMAC-SHA256 hashing. All projects, prompts, images, and videos are isolated to your account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showChangePasswordDialog = true },
                        modifier = Modifier.testTag("change_password_button")
                    ) {
                        Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.settingsChangePassword)
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier.testTag("logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.settingsLogout)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showDeleteAccountDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("delete_account_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.settingsDeleteAccount)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showChangePasswordDialog) {
        var cur by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(strings.settingsChangePassword) },
            text = {
                Column {
                    OutlinedTextField(
                        value = cur,
                        onValueChange = { cur = it; err = null },
                        label = { Text(strings.currentPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = next,
                        onValueChange = { next = it; err = null },
                        label = { Text(strings.newPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; err = null },
                        label = { Text(strings.confirmNewPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (err != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onChangePassword(cur, next, confirm) { result ->
                        result.fold(
                            onSuccess = {
                                showChangePasswordDialog = false
                                onShowMessage("Password updated successfully.")
                            },
                            onFailure = { err = it.localizedMessage ?: "Failed to update password." }
                        )
                    }
                }) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { showChangePasswordDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showDeleteAccountDialog) {
        var pass by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account Permanently?") },
            text = {
                Column {
                    Text("This permanently deletes @${user.username} and all your projects, saved prompts, characters, and generated media.")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it; err = null },
                        label = { Text("Enter password to confirm") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (err != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteAccount(pass) { res ->
                            res.fold(
                                onSuccess = { showDeleteAccountDialog = false },
                                onFailure = { err = it.localizedMessage ?: "Could not delete account." }
                            )
                        }
                    }
                ) { Text("Delete Forever") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text(strings.cancel) } }
        )
    }
}
