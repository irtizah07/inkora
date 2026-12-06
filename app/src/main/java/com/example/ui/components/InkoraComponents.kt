package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.SavingStatus
import com.example.ui.theme.InkoraDanger
import com.example.ui.theme.InkoraSuccess
import com.example.ui.theme.InkoraTheme
import com.example.ui.theme.PlusJakartaSansFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InkoraLogoMark(
  modifier: Modifier = Modifier,
  iconSize: Dp = 32.dp,
  showWordmark: Boolean = true,
) {
  val colors = InkoraTheme.colors
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    Image(
      painter = painterResource(id = R.drawable.inkora_nib_emblem),
      contentDescription = "Inkora Logo",
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(iconSize),
    )
    if (showWordmark) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "inkora",
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = colors.primaryText,
      )
    }
  }
}

@Composable
fun ThemeToggleButton(
  isDarkTheme: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  IconButton(
    onClick = onToggle,
    modifier =
      modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(colors.card)
        .border(1.dp, colors.border, CircleShape)
        .testTag("theme_toggle_button"),
  ) {
    Icon(
      imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
      contentDescription = if (isDarkTheme) "Switch to White Theme" else "Switch to Dark Theme",
      tint = colors.secondaryAccent,
    )
  }
}

@Composable
fun SavingIndicatorBadge(status: SavingStatus, modifier: Modifier = Modifier) {
  val colors = InkoraTheme.colors
  if (status == SavingStatus.IDLE) return
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .background(colors.subtleSurface)
        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
        .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector =
        if (status == SavingStatus.SAVING) Icons.Rounded.Sync else Icons.Rounded.CheckCircle,
      contentDescription = null,
      tint = if (status == SavingStatus.SAVING) colors.secondaryAccent else InkoraSuccess,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = if (status == SavingStatus.SAVING) "Saving..." else "Saved",
      style = MaterialTheme.typography.labelSmall,
      color = colors.mutedText,
    )
  }
}

@Composable
fun HighlightedText(
  text: String,
  query: String,
  style: TextStyle,
  color: androidx.compose.ui.graphics.Color,
  maxLines: Int = Int.MAX_VALUE,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  val annotated: AnnotatedString =
    remember(text, query, colors.primaryAccent) {
      if (query.isBlank()) {
        AnnotatedString(text)
      } else {
        buildAnnotatedString {
          append(text)
          var startIndex = 0
          while (startIndex < text.length) {
            val found = text.indexOf(query, startIndex = startIndex, ignoreCase = true)
            if (found < 0) break
            addStyle(
              style =
                SpanStyle(
                  background = colors.primaryAccent.copy(alpha = 0.24f),
                  color = colors.secondaryAccent,
                  fontWeight = FontWeight.SemiBold,
                ),
              start = found,
              end = found + query.length,
            )
            startIndex = found + query.length
          }
        }
      }
    }
  Text(
    text = annotated,
    style = style,
    color = color,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}

@Composable
fun ConfirmDeleteDialog(
  title: String,
  message: String,
  confirmLabel: String = "Delete",
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    titleContentColor = colors.primaryText,
    textContentColor = colors.mutedText,
    title = { Text(title, style = MaterialTheme.typography.titleMedium) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = InkoraDanger),
        modifier = Modifier.testTag("confirm_delete_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel", color = colors.primaryText) }
    },
  )
}

@Composable
fun TextInputDialog(
  title: String,
  initialValue: String,
  placeholder: String,
  confirmLabel: String = "Save",
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var text by remember(initialValue) { mutableStateOf(initialValue) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    titleContentColor = colors.primaryText,
    title = { Text(title, style = MaterialTheme.typography.titleMedium) },
    text = {
      Column {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          placeholder = { Text(placeholder) },
          singleLine = true,
          modifier = Modifier.testTag("dialog_text_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(text) },
        modifier = Modifier.testTag("dialog_confirm_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = colors.mutedText) }
    },
  )
}

fun formatRelativeDate(timestamp: Long): String {
  val now = System.currentTimeMillis()
  val diff = now - timestamp
  return when {
    diff < 60_000L -> "Just now"
    diff < 3_600_000L -> "${diff / 60_000L}m ago"
    diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
    else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
  }
}
