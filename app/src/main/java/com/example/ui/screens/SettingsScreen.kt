package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.InkoraPreferences
import com.example.data.backup.BackupResult
import com.example.ui.components.InkoraLogoMark
import com.example.ui.theme.DetectiveColorPresets
import com.example.ui.theme.FontSizePreset
import com.example.ui.theme.InkoraTheme
import com.example.ui.theme.NoteColorOption

@Composable
fun SettingsScreen(
  preferences: InkoraPreferences,
  backupFeedback: BackupResult?,
  onSetDarkTheme: (Boolean) -> Unit,
  onSetFontSizePreset: (String) -> Unit,
  onSetDefaultNoteColor: (String) -> Unit,
  onSetDefaultNoteFontSize: (String) -> Unit,
  onSetDefaultThreadColor: (String) -> Unit,
  onSetDefaultPinColor: (String) -> Unit,
  onSetGridVisible: (Boolean) -> Unit,
  onReplayWelcome: () -> Unit,
  onExportBackup: (Uri) -> Unit,
  onImportBackup: (Uri, Boolean) -> Unit,
  onClearBackupFeedback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  val snackbarHostState = remember { SnackbarHostState() }
  var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

  LaunchedEffect(backupFeedback) {
    backupFeedback?.let {
      snackbarHostState.showSnackbar(it.message)
      onClearBackupFeedback()
    }
  }

  val exportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
      if (uri != null) onExportBackup(uri)
    }

  val importLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) pendingImportUri = uri
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colors.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        item {
          Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = colors.primaryText,
          )
          Text(
            text = "Customize appearance, notes, detective board, and local backups.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.mutedText,
          )
        }

        // APPEARANCE
        item {
          SettingsSectionCard(title = "Appearance") {
            // Theme Switch
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ThemeChoiceChip(
                label = "White Theme",
                icon = Icons.Rounded.LightMode,
                selected = !preferences.isDarkTheme,
                onClick = { onSetDarkTheme(false) },
                modifier = Modifier.weight(1f).testTag("settings_white_theme_button"),
              )
              ThemeChoiceChip(
                label = "Dark Theme",
                icon = Icons.Rounded.DarkMode,
                selected = preferences.isDarkTheme,
                onClick = { onSetDarkTheme(true) },
                modifier = Modifier.weight(1f).testTag("settings_dark_theme_button"),
              )
            }

            HorizontalDivider(color = colors.border)

            Text("App Font Size", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FontSizePreset.entries.forEach { preset ->
                FilterChip(
                  selected = preferences.fontSizePreset == preset.key,
                  onClick = { onSetFontSizePreset(preset.key) },
                  label = { Text(preset.label) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = colors.primaryAccent.copy(alpha = 0.16f),
                      selectedLabelColor = colors.secondaryAccent,
                    ),
                )
              }
            }

            HorizontalDivider(color = colors.border)

            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(onClick = onReplayWelcome)
                  .padding(vertical = 8.dp)
                  .testTag("settings_replay_welcome_button"),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = colors.secondaryAccent)
                Column {
                  Text("Replay Welcome Guide", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                  Text("View the 4-screen Inkora introduction again", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                }
              }
            }
          }
        }

        // NOTES
        item {
          SettingsSectionCard(title = "Normal Notes") {
            Text("Default Note Colour", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              NoteColorOption.entries.forEach { option ->
                val selected = preferences.defaultNoteColor == option.key
                Box(
                  modifier =
                    Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(option.resolve(colors.isDark))
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) colors.primaryAccent else colors.border,
                        shape = CircleShape,
                      )
                      .clickable { onSetDefaultNoteColor(option.key) }
                )
              }
            }

            HorizontalDivider(color = colors.border)

            Text("Default Editor Font Size", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FontSizePreset.entries.forEach { preset ->
                FilterChip(
                  selected = preferences.defaultNoteFontSize == preset.key,
                  onClick = { onSetDefaultNoteFontSize(preset.key) },
                  label = { Text(preset.label) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = colors.primaryAccent.copy(alpha = 0.16f),
                      selectedLabelColor = colors.secondaryAccent,
                    ),
                )
              }
            }
          }
        }

        // DETECTIVE BOARD
        item {
          SettingsSectionCard(title = "Detective Board") {
            Text("Default Thread Colour", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DetectiveColorPresets.threadPresets.forEach { (hex, _) ->
                val selected = preferences.defaultThreadColor.equals(hex, ignoreCase = true)
                Box(
                  modifier =
                    Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(DetectiveColorPresets.parseHex(hex))
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) colors.primaryText else colors.border,
                        shape = CircleShape,
                      )
                      .clickable { onSetDefaultThreadColor(hex) }
                )
              }
            }

            HorizontalDivider(color = colors.border)

            Text("Default Pin Colour", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DetectiveColorPresets.pinPresets.forEach { (hex, _) ->
                val selected = preferences.defaultPinColor.equals(hex, ignoreCase = true)
                Box(
                  modifier =
                    Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(DetectiveColorPresets.parseHex(hex))
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) colors.primaryText else colors.border,
                        shape = CircleShape,
                      )
                      .clickable { onSetDefaultPinColor(hex) }
                )
              }
            }

            HorizontalDivider(color = colors.border)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.GridOn, contentDescription = null, tint = colors.secondaryAccent)
                Column {
                  Text("Canvas Grid Visibility", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                  Text("Show subtle dotted grid on infinite boards", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                }
              }
              Switch(
                checked = preferences.gridVisible,
                onCheckedChange = onSetGridVisible,
                colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryAccent),
                modifier = Modifier.testTag("settings_grid_switch"),
              )
            }
          }
        }

        // DATA & BACKUP
        item {
          SettingsSectionCard(title = "Data & Backup") {
            Text(
              "Export a complete Inkora backup (notes, attached photos, detective boards, threads, and preferences) or restore from a saved file.",
              style = MaterialTheme.typography.bodySmall,
              color = colors.mutedText,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { exportLauncher.launch("inkora_backup_${System.currentTimeMillis()}.json") },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_export_button"),
              ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export / Backup", maxLines = 1)
              }
              OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_import_button"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.secondaryAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import / Restore", color = colors.primaryText, maxLines = 1)
              }
            }
          }
        }

        // ABOUT
        item {
          SettingsSectionCard(title = "About") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              InkoraLogoMark(iconSize = 36.dp, showWordmark = false)
              Column {
                Text("INKORA v1.0", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Text("Your Thoughts. Your Space. Your Connections.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryAccent)
              }
            }
            HorizontalDivider(color = colors.border)
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Rounded.Security, contentDescription = null, tint = colors.secondaryAccent, modifier = Modifier.size(20.dp))
              Text(
                "Privacy First: All notes, photographs, and investigation boards are stored locally on your device. No account, login, or tracking is required.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
              )
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(20.dp))
              Text(
                "Built for calm everyday writing and visual investigation across phones, tablets, and desktops.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
              )
            }
          }
        }

        // Developer Credit Footer
        item {
          Text(
            text = "Created and Developed by IRTIZAH07.",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.secondaryAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          )
        }
      }
    }
  }

  pendingImportUri?.let { uri ->
    AlertDialog(
      onDismissRequest = { pendingImportUri = null },
      containerColor = colors.card,
      title = { Text("Restore Backup", color = colors.primaryText) },
      text = {
        Text(
          "Choose whether to merge this backup with your current notes or replace everything on this device.",
          color = colors.mutedText,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onImportBackup(uri, false)
            pendingImportUri = null
          }
        ) {
          Text("Merge")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(onClick = { pendingImportUri = null }) { Text("Cancel", color = colors.mutedText) }
          OutlinedButton(
            onClick = {
              onImportBackup(uri, true)
              pendingImportUri = null
            }
          ) {
            Text("Replace All", color = MaterialTheme.colorScheme.error)
          }
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  val colors = InkoraTheme.colors
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(colors.card)
        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
        .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = colors.secondaryAccent,
    )
    content()
  }
}

@Composable
private fun ThemeChoiceChip(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  Row(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          if (selected) colors.primaryAccent.copy(alpha = 0.16f) else colors.subtleSurface
        )
        .border(
          width = if (selected) 1.5.dp else 1.dp,
          color = if (selected) colors.primaryAccent else colors.border,
          shape = RoundedCornerShape(14.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) colors.secondaryAccent else colors.mutedText,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) colors.primaryText else colors.mutedText,
      maxLines = 1,
    )
  }
}
