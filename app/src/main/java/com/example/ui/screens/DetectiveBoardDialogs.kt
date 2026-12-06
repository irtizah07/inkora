package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.DetectiveBoardEntity
import com.example.data.local.DetectiveConnectionEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.data.local.TimelineEntryEntity
import com.example.ui.theme.DetectiveColorPresets
import com.example.ui.theme.InkoraDanger
import com.example.ui.theme.InkoraTheme
import com.example.ui.theme.NoteColorOption
import java.io.File
import java.util.UUID

private val nodeCategories = listOf("Note", "Clue", "Evidence", "Observation", "Question", "Suspect", "Conclusion")
private val caseStatuses = listOf("Active", "Paused", "Solved", "Cold")

enum class PinStyleOption(val key: String, val label: String) {
  TACK("TACK", "Pushpin"),
  CIRCLE("CIRCLE", "Dot"),
  RING("RING", "Ring"),
  DIAMOND("DIAMOND", "Diamond");

  companion object {
    fun fromKey(key: String?): PinStyleOption = entries.firstOrNull { it.key == key } ?: TACK
  }
}

@Composable
fun DetectivePinMarker(
  styleKey: String,
  color: Color,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val borderContrast = InkoraTheme.colors.background
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val center = Offset(w / 2f, h / 2f)
    val r = minOf(w, h) / 2f

    when (PinStyleOption.fromKey(styleKey)) {
      PinStyleOption.TACK -> {
        drawCircle(color = Color.Black.copy(alpha = 0.28f), radius = r * 0.92f, center = center + Offset(1f, 2f))
        drawCircle(color = color, radius = r * 0.88f, center = center)
        drawCircle(
          color = borderContrast.copy(alpha = 0.7f),
          radius = r * 0.88f,
          center = center,
          style = Stroke(width = (r * 0.22f).coerceAtLeast(1f)),
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.65f),
          radius = r * 0.28f,
          center = Offset(center.x - r * 0.24f, center.y - r * 0.24f),
        )
      }
      PinStyleOption.CIRCLE -> {
        drawCircle(color = color, radius = r * 0.85f, center = center)
        drawCircle(
          color = borderContrast,
          radius = r * 0.85f,
          center = center,
          style = Stroke(width = (r * 0.18f).coerceAtLeast(1f)),
        )
      }
      PinStyleOption.RING -> {
        drawCircle(
          color = color,
          radius = r * 0.75f,
          center = center,
          style = Stroke(width = (r * 0.36f).coerceAtLeast(2f)),
        )
        drawCircle(color = borderContrast.copy(alpha = 0.85f), radius = r * 0.26f, center = center)
      }
      PinStyleOption.DIAMOND -> {
        val path =
          Path().apply {
            moveTo(center.x, center.y - r * 0.92f)
            lineTo(center.x + r * 0.92f, center.y)
            lineTo(center.x, center.y + r * 0.92f)
            lineTo(center.x - r * 0.92f, center.y)
            close()
          }
        drawPath(path = path, color = color)
        drawPath(
          path = path,
          color = borderContrast.copy(alpha = 0.8f),
          style = Stroke(width = (r * 0.18f).coerceAtLeast(1f)),
        )
      }
    }
  }
}

@Composable
fun CustomColorPickerSection(
  hex: String,
  presets: List<Pair<String, String>>,
  onHexChange: (String) -> Unit,
) {
  val colors = InkoraTheme.colors
  var showCustomPicker by remember { mutableStateOf(false) }
  val parsedColor = DetectiveColorPresets.parseHex(hex, colors.primaryAccent)
  val hsv = remember(parsedColor) {
    FloatArray(3).also { android.graphics.Color.colorToHSV(parsedColor.toArgb(), it) }
  }
  var hue by remember(hex) { mutableFloatStateOf(hsv[0]) }
  var sat by remember(hex) { mutableFloatStateOf(hsv[1].coerceAtLeast(0.15f)) }
  var value by remember(hex) { mutableFloatStateOf(hsv[2].coerceAtLeast(0.25f)) }

  fun emitHsv() {
    val c = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    val formatted = String.format("#%06X", 0xFFFFFF and c)
    onHexChange(formatted)
  }

  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    presets.forEach { (presetHex, label) ->
      val selected = hex.equals(presetHex, ignoreCase = true)
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(DetectiveColorPresets.parseHex(presetHex))
            .border(
              width = if (selected) 2.5.dp else 1.dp,
              color = if (selected) colors.primaryText else colors.border,
              shape = CircleShape,
            )
            .clickable { onHexChange(presetHex) }
            .testTag("color_preset_$label")
      )
    }
    FilterChip(
      selected = showCustomPicker,
      onClick = { showCustomPicker = !showCustomPicker },
      label = { Text("Custom") },
    )
  }

  if (showCustomPicker) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(colors.subtleSurface)
          .border(1.dp, colors.border, RoundedCornerShape(12.dp))
          .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      // Rainbow Hue Strip Preview
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
              Brush.horizontalGradient(
                listOf(
                  Color.Red,
                  Color.Yellow,
                  Color.Green,
                  Color.Cyan,
                  Color.Blue,
                  Color.Magenta,
                  Color.Red,
                )
              )
            )
      )
      Text("Hue", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
      Slider(
        value = hue,
        onValueChange = {
          hue = it
          emitHsv()
        },
        valueRange = 0f..360f,
      )
      Text("Saturation", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
      Slider(
        value = sat,
        onValueChange = {
          sat = it
          emitHsv()
        },
        valueRange = 0f..1f,
      )
      Text("Brightness", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
      Slider(
        value = value,
        onValueChange = {
          value = it
          emitHsv()
        },
        valueRange = 0.1f..1f,
      )
    }
  }

  OutlinedTextField(
    value = hex,
    onValueChange = onHexChange,
    label = { Text("HEX Color") },
    placeholder = { Text("#2563EB") },
    leadingIcon = {
      Box(
        modifier =
          Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(parsedColor)
            .border(1.dp, colors.border, CircleShape)
      )
    },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
fun CustomizePinDialog(
  node: DetectiveNodeEntity,
  onSave: (DetectiveNodeEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var isPinned by remember(node.id) { mutableStateOf(node.isPinned) }
  var pinStyle by remember(node.id) { mutableStateOf(node.pinStyle) }
  var pinColorHex by remember(node.id) { mutableStateOf(node.pinColorHex) }
  var pinSize by remember(node.id) { mutableFloatStateOf(node.pinSize) }
  var pinXFraction by remember(node.id) { mutableFloatStateOf(node.pinXFraction) }
  var pinYFraction by remember(node.id) { mutableFloatStateOf(node.pinYFraction) }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp),
    containerColor = colors.card,
    title = { Text("Customize Pin", color = colors.primaryText) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Enable Pin on Note", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
          Switch(
            checked = isPinned,
            onCheckedChange = { isPinned = it },
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryAccent),
            modifier = Modifier.testTag("pin_enable_switch"),
          )
        }

        if (isPinned) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.subtleSurface)
                .padding(12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DetectivePinMarker(
              styleKey = pinStyle,
              color = DetectiveColorPresets.parseHex(pinColorHex, colors.secondaryAccent),
              size = (18f * pinSize).dp,
            )
          }

          Text("Pin Style", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PinStyleOption.entries.forEach { opt ->
              FilterChip(
                selected = pinStyle == opt.key,
                onClick = { pinStyle = opt.key },
                label = { Text(opt.label) },
                modifier = Modifier.testTag("pin_style_${opt.key.lowercase()}"),
              )
            }
          }

          Text("Pin Color", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
          CustomColorPickerSection(
            hex = pinColorHex,
            presets = DetectiveColorPresets.pinPresets,
            onHexChange = { pinColorHex = it },
          )

          Text("Pin Size (${String.format("%.1fx", pinSize)})", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
          Slider(value = pinSize, onValueChange = { pinSize = it }, valueRange = 0.7f..1.8f)

          Text("Pin Position", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
              selected = pinXFraction < 0.3f,
              onClick = { pinXFraction = 0.14f; pinYFraction = 0.08f },
              label = { Text("Top Left") },
            )
            FilterChip(
              selected = pinXFraction in 0.3f..0.7f,
              onClick = { pinXFraction = 0.5f; pinYFraction = 0.08f },
              label = { Text("Center") },
            )
            FilterChip(
              selected = pinXFraction > 0.7f,
              onClick = { pinXFraction = 0.86f; pinYFraction = 0.08f },
              label = { Text("Top Right") },
            )
          }
          Text("Horizontal Position", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
          Slider(value = pinXFraction, onValueChange = { pinXFraction = it }, valueRange = 0.1f..0.9f)
          Text("Vertical Position", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
          Slider(value = pinYFraction, onValueChange = { pinYFraction = it }, valueRange = 0.05f..0.9f)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            node.copy(
              isPinned = isPinned,
              pinStyle = pinStyle,
              pinColorHex = pinColorHex.trim().ifBlank { "#38BDF8" },
              pinSize = pinSize,
              pinXFraction = pinXFraction,
              pinYFraction = pinYFraction,
            )
          )
        },
        modifier = Modifier.testTag("pin_save_button"),
      ) {
        Text("Save Pin")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = colors.mutedText) }
    },
  )
}

@Composable
fun EditDetectiveNodeDialog(
  node: DetectiveNodeEntity,
  onSave: (DetectiveNodeEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var title by remember(node.id) { mutableStateOf(node.title) }
  var body by remember(node.id) { mutableStateOf(node.body) }
  var caption by remember(node.id) { mutableStateOf(node.caption) }
  var category by remember(node.id) { mutableStateOf(node.category) }
  var colorHex by remember(node.id) { mutableStateOf(node.colorHex) }
  var isPinned by remember(node.id) { mutableStateOf(node.isPinned) }
  var pinStyle by remember(node.id) { mutableStateOf(node.pinStyle) }
  var pinColorHex by remember(node.id) { mutableStateOf(node.pinColorHex) }
  var pinSize by remember(node.id) { mutableFloatStateOf(node.pinSize) }
  var rotation by remember(node.id) { mutableFloatStateOf(node.rotation) }
  var width by remember(node.id) { mutableFloatStateOf(node.width) }
  var height by remember(node.id) { mutableFloatStateOf(node.height) }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp),
    containerColor = colors.card,
    title = {
      Text(
        if (node.type == "IMAGE") "Edit Image Card" else if (node.type == "QUICK") "Edit Quick Note" else "Edit Detective Card",
        color = colors.primaryText,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (node.type == "IMAGE") {
          OutlinedTextField(
            value = caption,
            onValueChange = { caption = it },
            label = { Text("Caption") },
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Details") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Text("Category", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          nodeCategories.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat) },
            )
          }
        }

        Text("Card Color", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NoteColorOption.entries.forEach { opt ->
            Box(
              modifier =
                Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(opt.resolve(colors.isDark))
                  .border(
                    width = if (colorHex == opt.key) 2.5.dp else 1.dp,
                    color = if (colorHex == opt.key) colors.primaryAccent else colors.border,
                    shape = CircleShape,
                  )
                  .clickable { colorHex = opt.key }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Show Pin", style = MaterialTheme.typography.labelMedium, color = colors.primaryText)
          Switch(
            checked = isPinned,
            onCheckedChange = { isPinned = it },
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryAccent),
          )
        }

        if (isPinned) {
          Text("Pin Style", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PinStyleOption.entries.forEach { opt ->
              FilterChip(
                selected = pinStyle == opt.key,
                onClick = { pinStyle = opt.key },
                label = { Text(opt.label) },
              )
            }
          }
          Text("Pin Color", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
          CustomColorPickerSection(
            hex = pinColorHex,
            presets = DetectiveColorPresets.pinPresets,
            onHexChange = { pinColorHex = it },
          )
          Text("Pin Size", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
          Slider(value = pinSize, onValueChange = { pinSize = it }, valueRange = 0.7f..1.8f)
        }

        Text("Rotation (${rotation.toInt()}°)", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
        Slider(value = rotation, onValueChange = { rotation = it }, valueRange = -15f..15f)

        Text("Card Width (${width.toInt()})", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
        Slider(value = width, onValueChange = { width = it }, valueRange = 170f..400f)

        Text("Card Height (${height.toInt()})", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
        Slider(value = height, onValueChange = { height = it }, valueRange = 110f..360f)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            node.copy(
              title = title,
              body = body,
              caption = caption,
              category = category,
              colorHex = colorHex,
              isPinned = isPinned,
              pinStyle = pinStyle,
              pinColorHex = pinColorHex.trim().ifBlank { "#38BDF8" },
              pinSize = pinSize,
              rotation = rotation,
              width = width,
              height = height,
            )
          )
        }
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = colors.mutedText) }
    },
  )
}

@Composable
fun EditConnectionDialog(
  connection: DetectiveConnectionEntity,
  onSave: (DetectiveConnectionEntity) -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var label by remember(connection.id) { mutableStateOf(connection.label) }
  var colorHex by remember(connection.id) { mutableStateOf(connection.colorHex) }
  var thickness by remember(connection.id) { mutableFloatStateOf(connection.thickness) }
  var lineStyle by remember(connection.id) { mutableStateOf(connection.lineStyle) }
  var curveStyle by remember(connection.id) { mutableStateOf(connection.curveStyle) }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp),
    containerColor = colors.card,
    title = { Text("Customize Thread", color = colors.primaryText) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Relationship Label (optional)") },
          placeholder = { Text("e.g., Matches, Suspect, Alibi") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("Thread Color", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
        CustomColorPickerSection(
          hex = colorHex,
          presets = DetectiveColorPresets.threadPresets,
          onHexChange = { colorHex = it },
        )

        Text("Thickness (${thickness.toInt()}px)", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
        Slider(value = thickness, onValueChange = { thickness = it }, valueRange = 1.5f..8f)

        Text("Line Style", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = lineStyle == "SOLID",
            onClick = { lineStyle = "SOLID" },
            label = { Text("Solid") },
          )
          FilterChip(
            selected = lineStyle == "DASHED",
            onClick = { lineStyle = "DASHED" },
            label = { Text("Dashed") },
          )
        }

        Text("Path Shape", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = curveStyle == "CURVED",
            onClick = { curveStyle = "CURVED" },
            label = { Text("Curved") },
          )
          FilterChip(
            selected = curveStyle == "STRAIGHT",
            onClick = { curveStyle = "STRAIGHT" },
            label = { Text("Straight") },
          )
        }

        OutlinedButton(
          onClick = onDelete,
          modifier = Modifier.fillMaxWidth().testTag("thread_delete_button"),
        ) {
          Icon(Icons.Rounded.Delete, contentDescription = null, tint = InkoraDanger)
          Spacer(Modifier.size(6.dp))
          Text("Delete Thread", color = InkoraDanger)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            connection.copy(
              label = label.trim(),
              colorHex = colorHex.trim().ifBlank { "#2563EB" },
              thickness = thickness,
              lineStyle = lineStyle,
              curveStyle = curveStyle,
            )
          )
        },
        modifier = Modifier.testTag("thread_apply_button"),
      ) {
        Text("Apply")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = colors.mutedText) }
    },
  )
}

@Composable
fun CaseDetailsDialog(
  board: DetectiveBoardEntity,
  onSave: (DetectiveBoardEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var caseTitle by remember(board.id) { mutableStateOf(board.caseTitle) }
  var caseDescription by remember(board.id) { mutableStateOf(board.caseDescription) }
  var caseStatus by remember(board.id) { mutableStateOf(board.caseStatus) }
  var observations by remember(board.id) { mutableStateOf(board.observations) }
  var questions by remember(board.id) { mutableStateOf(board.questions) }
  var conclusions by remember(board.id) { mutableStateOf(board.conclusions) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = { Text("Case Information", color = colors.primaryText) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Case Status", style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          caseStatuses.forEach { st ->
            FilterChip(
              selected = caseStatus == st,
              onClick = { caseStatus = st },
              label = { Text(st) },
            )
          }
        }
        OutlinedTextField(
          value = caseTitle,
          onValueChange = { caseTitle = it },
          label = { Text("Case Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = caseDescription,
          onValueChange = { caseDescription = it },
          label = { Text("Case Description") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = observations,
          onValueChange = { observations = it },
          label = { Text("Important Observations") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = questions,
          onValueChange = { questions = it },
          label = { Text("Open Questions") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = conclusions,
          onValueChange = { conclusions = it },
          label = { Text("Conclusions") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            board.copy(
              caseTitle = caseTitle,
              caseDescription = caseDescription,
              caseStatus = caseStatus,
              observations = observations,
              questions = questions,
              conclusions = conclusions,
            )
          )
        }
      ) {
        Text("Save Case")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = colors.mutedText) }
    },
  )
}

@Composable
fun InvestigationTimelineDialog(
  boardId: String,
  entries: List<TimelineEntryEntity>,
  onSaveEntry: (TimelineEntryEntity) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var dateLabel by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var evidenceRef by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = { Text("Investigation Timeline", color = colors.primaryText) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (entries.isEmpty()) {
          Text(
            "No timeline entries yet. Add key dates and events below.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedText,
          )
        } else {
          entries.forEach { entry ->
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.subtleSurface)
                  .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                  .padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (entry.dateLabel.isNotBlank()) {
                  Text(entry.dateLabel, style = MaterialTheme.typography.labelSmall, color = colors.secondaryAccent)
                }
                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                if (entry.description.isNotBlank()) {
                  Text(entry.description, style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                }
                if (entry.evidenceRef.isNotBlank()) {
                  Text("Evidence: ${entry.evidenceRef}", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
                }
              }
              IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Remove entry", tint = InkoraDanger, modifier = Modifier.size(18.dp))
              }
            }
          }
        }

        HorizontalDivider(color = colors.border)
        Text("Add Timeline Entry", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
        OutlinedTextField(
          value = dateLabel,
          onValueChange = { dateLabel = it },
          label = { Text("Time / Date (e.g., 10:42 PM)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Event Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Details") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = evidenceRef,
          onValueChange = { evidenceRef = it },
          label = { Text("Evidence Reference (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            if (title.isNotBlank()) {
              onSaveEntry(
                TimelineEntryEntity(
                  id = UUID.randomUUID().toString(),
                  boardId = boardId,
                  dateLabel = dateLabel.trim(),
                  title = title.trim(),
                  description = description.trim(),
                  evidenceRef = evidenceRef.trim(),
                  orderIndex = entries.size,
                )
              )
              dateLabel = ""
              title = ""
              description = ""
              evidenceRef = ""
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text("Add Entry")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}

@Composable
fun EvidenceAttachmentsDialog(
  nodes: List<DetectiveNodeEntity>,
  onFocusNode: (DetectiveNodeEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = InkoraTheme.colors
  val evidenceNodes = remember(nodes) { nodes.filter { it.type == "IMAGE" || it.category == "Evidence" } }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = { Text("Evidence Gallery (${evidenceNodes.size})", color = colors.primaryText) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (evidenceNodes.isEmpty()) {
          Text(
            "No image evidence added to this board yet. Tap the photo icon on the top bar to attach evidence.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedText,
          )
        } else {
          evidenceNodes.forEach { node ->
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.subtleSurface)
                  .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                  .clickable { onFocusNode(node) }
                  .padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (!node.imagePath.isNullOrBlank()) {
                AsyncImage(
                  model = File(node.imagePath),
                  contentDescription = node.caption,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(node.title.ifBlank { "Evidence" }, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                Text(node.caption.ifBlank { node.body }, style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
