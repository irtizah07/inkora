package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.InkoraRepository
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.NoteEntity
import com.example.data.local.RichFormattingCodec
import com.example.data.local.RichStyleSpan
import com.example.data.local.RichStyleType
import com.example.ui.SavingStatus
import com.example.ui.components.SavingIndicatorBadge
import com.example.ui.theme.FontSizePreset
import com.example.ui.theme.InkoraTheme
import com.example.ui.theme.NoteColorOption
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class EditorSnapshot(
  val title: String,
  val text: String,
  val spans: List<RichStyleSpan>,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteEditorScreen(
  noteId: String,
  repository: InkoraRepository,
  defaultFontSizePreset: String,
  onNavigateBack: () -> Unit,
  onDuplicatedNavigate: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = InkoraTheme.colors
  val snackbarHostState = remember { SnackbarHostState() }

  val persistedNote by repository.observeNoteById(noteId).collectAsStateWithLifecycle(initialValue = null)
  val attachments by repository.observeAttachmentsForNote(noteId).collectAsStateWithLifecycle(initialValue = emptyList())

  var initializedForId by remember { mutableStateOf<String?>(null) }
  var title by remember { mutableStateOf("") }
  var bodyField by remember { mutableStateOf(TextFieldValue("")) }
  var styleSpans by remember { mutableStateOf<List<RichStyleSpan>>(emptyList()) }
  var colorTag by remember { mutableStateOf("DEFAULT") }
  var fontSizeOverride by remember { mutableStateOf<String?>(null) }
  var isPinned by remember { mutableStateOf(false) }
  var isArchived by remember { mutableStateOf(false) }
  var savingStatus by remember { mutableStateOf(SavingStatus.IDLE) }

  val undoStack = remember { mutableStateListOf<EditorSnapshot>() }
  val redoStack = remember { mutableStateListOf<EditorSnapshot>() }

  var showColorDialog by remember { mutableStateOf(false) }
  var showFontSizeDialog by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var previewAttachment by remember { mutableStateOf<NoteAttachmentEntity?>(null) }

  LaunchedEffect(noteId) {
    repository.touchNoteOpened(noteId)
  }

  LaunchedEffect(persistedNote?.id) {
    val note = persistedNote ?: return@LaunchedEffect
    if (initializedForId != note.id) {
      initializedForId = note.id
      title = note.title
      bodyField = TextFieldValue(note.content, TextRange(note.content.length))
      styleSpans = RichFormattingCodec.decode(note.formattingJson)
      colorTag = note.colorTag
      fontSizeOverride = note.fontSizeOverride
      isPinned = note.isPinned
      isArchived = note.isArchived
      undoStack.clear()
      redoStack.clear()
    }
  }

  fun currentNoteSnapshot(): NoteEntity? {
    val base = persistedNote ?: return null
    return base.copy(
      title = title,
      content = bodyField.text,
      formattingJson = RichFormattingCodec.encode(styleSpans),
      colorTag = colorTag,
      fontSizeOverride = fontSizeOverride,
      isPinned = isPinned,
      isArchived = isArchived,
    )
  }

  // Debounced autosave
  LaunchedEffect(title, bodyField.text, styleSpans, colorTag, fontSizeOverride, isPinned, isArchived) {
    if (initializedForId != noteId) return@LaunchedEffect
    val snapshot = currentNoteSnapshot() ?: return@LaunchedEffect
    savingStatus = SavingStatus.SAVING
    delay(450)
    repository.saveNote(snapshot)
    savingStatus = SavingStatus.SAVED
  }

  // Ensure final save on exit
  DisposableEffect(noteId) {
    onDispose {
      val snapshot = currentNoteSnapshot()
      if (snapshot != null && initializedForId == noteId) {
        scope.launch { repository.saveNote(snapshot) }
      }
    }
  }

  BackHandler {
    val snapshot = currentNoteSnapshot()
    if (snapshot != null) {
      scope.launch {
        repository.saveNote(snapshot)
        onNavigateBack()
      }
    } else {
      onNavigateBack()
    }
  }

  val photoPicker =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris: List<Uri> ->
      if (uris.isNotEmpty()) {
        scope.launch {
          var added = 0
          uris.forEach { uri ->
            if (repository.addAttachmentToNote(noteId, uri) != null) added++
          }
          if (added > 0) {
            snackbarHostState.showSnackbar("Attached $added photo${if (added > 1) "s" else ""}")
          }
        }
      }
    }

  fun pushUndoSnapshot() {
    val snap = EditorSnapshot(title, bodyField.text, styleSpans)
    if (undoStack.lastOrNull() != snap) {
      undoStack.add(snap)
      if (undoStack.size > 40) undoStack.removeAt(0)
      redoStack.clear()
    }
  }

  fun performUndo() {
    val prev = undoStack.removeLastOrNull() ?: return
    redoStack.add(EditorSnapshot(title, bodyField.text, styleSpans))
    title = prev.title
    bodyField = TextFieldValue(prev.text, TextRange(prev.text.length))
    styleSpans = prev.spans
  }

  fun performRedo() {
    val next = redoStack.removeLastOrNull() ?: return
    undoStack.add(EditorSnapshot(title, bodyField.text, styleSpans))
    title = next.title
    bodyField = TextFieldValue(next.text, TextRange(next.text.length))
    styleSpans = next.spans
  }

  fun applySpanToSelection(styleType: RichStyleType) {
    val sel = bodyField.selection
    if (sel.collapsed) {
      scope.launch { snackbarHostState.showSnackbar("Select text first to apply formatting") }
      return
    }
    pushUndoSnapshot()
    val s = minOf(sel.start, sel.end)
    val e = maxOf(sel.start, sel.end)
    val alreadyHas = styleSpans.any { it.style == styleType && it.start <= s && it.end >= e }
    styleSpans =
      if (alreadyHas) {
        styleSpans.filterNot { it.style == styleType && it.start <= s && it.end >= e }
      } else {
        styleSpans + RichStyleSpan(s, e, styleType)
      }
  }

  fun insertLinePrefix(prefix: String) {
    pushUndoSnapshot()
    val text = bodyField.text
    val cursor = bodyField.selection.start.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
    val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
    styleSpans = RichFormattingCodec.adjustSpansForTextChange(text, newText, styleSpans)
    val newCursor = (cursor + prefix.length).coerceIn(0, newText.length)
    bodyField = TextFieldValue(newText, TextRange(newCursor))
  }

  fun toggleChecklistAtCurrentLine() {
    pushUndoSnapshot()
    val text = bodyField.text
    val cursor = bodyField.selection.start.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', startIndex = lineStart).let { if (it < 0) text.length else it }
    val line = text.substring(lineStart, lineEnd)
    val updatedLine =
      when {
        line.startsWith("☐ ") -> "☑ " + line.removePrefix("☐ ")
        line.startsWith("☑ ") -> "☐ " + line.removePrefix("☑ ")
        else -> "☐ $line"
      }
    val newText = text.substring(0, lineStart) + updatedLine + text.substring(lineEnd)
    styleSpans = RichFormattingCodec.adjustSpansForTextChange(text, newText, styleSpans)
    bodyField = TextFieldValue(newText, TextRange((lineStart + updatedLine.length).coerceIn(0, newText.length)))
  }

  fun pasteFromClipboard() {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = cm.primaryClip ?: return
    if (clip.itemCount == 0) return
    val item = clip.getItemAt(0)

    // Check if clipboard holds an image URI
    val uri = item.uri
    if (uri != null) {
      scope.launch {
        val attached = repository.addAttachmentToNote(noteId, uri)
        if (attached != null) {
          snackbarHostState.showSnackbar("Pasted image from clipboard")
          return@launch
        }
      }
    }

    val cleaned = RichFormattingCodec.sanitizePastedContent(item.coerceToText(context)?.toString(), item.htmlText)
    if (cleaned.isNotEmpty()) {
      pushUndoSnapshot()
      val text = bodyField.text
      val sel = bodyField.selection
      val start = minOf(sel.start, sel.end).coerceIn(0, text.length)
      val end = maxOf(sel.start, sel.end).coerceIn(0, text.length)
      val newText = text.substring(0, start) + cleaned + text.substring(end)
      styleSpans = RichFormattingCodec.adjustSpansForTextChange(text, newText, styleSpans)
      bodyField = TextFieldValue(newText, TextRange(start + cleaned.length))
    }
  }

  fun copyNoteContent() {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val combined = buildString {
      if (title.isNotBlank()) append(title).append("\n\n")
      append(bodyField.text)
    }
    cm.setPrimaryClip(ClipData.newPlainText(title.ifBlank { "Inkora Note" }, combined))
    scope.launch { snackbarHostState.showSnackbar("Note copied to clipboard") }
  }

  val activeFontPreset = FontSizePreset.fromKey(fontSizeOverride ?: defaultFontSizePreset)
  val baseFontSp = 16f * activeFontPreset.scale
  val noteBackground = NoteColorOption.fromKey(colorTag).resolve(colors.isDark)

  val visualTransformation =
    remember(styleSpans, baseFontSp) {
      VisualTransformation { text ->
        TransformedText(
          RichFormattingCodec.buildStyledText(text.text, styleSpans, baseFontSp),
          OffsetMapping.Identity,
        )
      }
    }

  val dropTarget = remember {
    object : DragAndDropTarget {
      override fun onDrop(event: DragAndDropEvent): Boolean {
        val clipData = event.toAndroidDragEvent().clipData ?: return false
        var handled = false
        for (i in 0 until clipData.itemCount) {
          val uri = clipData.getItemAt(i).uri
          if (uri != null) {
            handled = true
            scope.launch { repository.addAttachmentToNote(noteId, uri) }
          }
        }
        return handled
      }
    }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(noteBackground)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding()
        .dragAndDropTarget(shouldStartDragAndDrop = { true }, target = dropTarget)
  ) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
      // Top Editor Bar
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          IconButton(
            onClick = {
              val snapshot = currentNoteSnapshot()
              if (snapshot != null) {
                scope.launch {
                  repository.saveNote(snapshot)
                  onNavigateBack()
                }
              } else {
                onNavigateBack()
              }
            },
            modifier = Modifier.size(48.dp).testTag("editor_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
          }
          SavingIndicatorBadge(status = savingStatus)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { performUndo() },
            enabled = undoStack.isNotEmpty(),
            modifier = Modifier.size(44.dp).testTag("editor_undo_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.Undo,
              contentDescription = "Undo",
              tint = if (undoStack.isNotEmpty()) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
            )
          }
          IconButton(
            onClick = { performRedo() },
            enabled = redoStack.isNotEmpty(),
            modifier = Modifier.size(44.dp).testTag("editor_redo_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.Redo,
              contentDescription = "Redo",
              tint = if (redoStack.isNotEmpty()) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
            )
          }
          IconButton(
            onClick = { isPinned = !isPinned },
            modifier = Modifier.size(44.dp).testTag("editor_pin_button"),
          ) {
            Icon(
              Icons.Rounded.PushPin,
              contentDescription = if (isPinned) "Unpin note" else "Pin note",
              tint = if (isPinned) colors.secondaryAccent else colors.mutedText,
            )
          }
          Box {
            IconButton(
              onClick = { showMoreMenu = true },
              modifier = Modifier.size(44.dp).testTag("editor_more_button"),
            ) {
              Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = colors.primaryText)
            }
            DropdownMenu(
              expanded = showMoreMenu,
              onDismissRequest = { showMoreMenu = false },
              containerColor = colors.card,
            ) {
              DropdownMenuItem(
                text = { Text("Note Color", color = colors.primaryText) },
                leadingIcon = { Icon(Icons.Rounded.Palette, null, tint = colors.secondaryAccent) },
                onClick = {
                  showMoreMenu = false
                  showColorDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Font Size", color = colors.primaryText) },
                leadingIcon = { Icon(Icons.Rounded.FormatSize, null, tint = colors.primaryText) },
                onClick = {
                  showMoreMenu = false
                  showFontSizeDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Copy Note Content", color = colors.primaryText) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = colors.primaryText) },
                onClick = {
                  showMoreMenu = false
                  copyNoteContent()
                },
              )
              DropdownMenuItem(
                text = { Text("Duplicate Note", color = colors.primaryText) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = colors.primaryText) },
                onClick = {
                  showMoreMenu = false
                  currentNoteSnapshot()?.let { snap ->
                    scope.launch {
                      repository.saveNote(snap)
                      val dup = repository.duplicateNote(snap)
                      onDuplicatedNavigate(dup.id)
                    }
                  }
                },
              )
              DropdownMenuItem(
                text = { Text(if (isArchived) "Unarchive" else "Archive", color = colors.primaryText) },
                onClick = {
                  showMoreMenu = false
                  isArchived = !isArchived
                },
              )
              DropdownMenuItem(
                text = { Text("Move to Trash", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                  showMoreMenu = false
                  currentNoteSnapshot()?.let { snap ->
                    scope.launch {
                      repository.moveNoteToTrash(snap)
                      onNavigateBack()
                    }
                  }
                },
              )
            }
          }
        }
      }

      // Clean Horizontal Formatting Toolbar
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .widthIn(max = 880.dp)
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card.copy(alpha = 0.9f))
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FormatToolButton(Icons.Rounded.FormatBold, "Bold") { applySpanToSelection(RichStyleType.BOLD) }
        FormatToolButton(Icons.Rounded.FormatItalic, "Italic") { applySpanToSelection(RichStyleType.ITALIC) }
        FormatToolButton(Icons.Rounded.FormatUnderlined, "Underline") { applySpanToSelection(RichStyleType.UNDERLINE) }
        FormatToolButton(Icons.Rounded.Title, "Heading") { applySpanToSelection(RichStyleType.H1) }
        FormatToolButton(Icons.AutoMirrored.Rounded.FormatListBulleted, "Bullet list") { insertLinePrefix("• ") }
        FormatToolButton(Icons.Rounded.FormatListNumbered, "Numbered list") { insertLinePrefix("1. ") }
        FormatToolButton(Icons.Rounded.CheckBox, "Checklist") { toggleChecklistAtCurrentLine() }
        FormatToolButton(Icons.Rounded.ContentPaste, "Paste clean text") { pasteFromClipboard() }
        FormatToolButton(Icons.Rounded.AddPhotoAlternate, "Attach photo", testTag = "editor_attach_photo_button") {
          photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
      }

      // Main Writing Area + Attached Photos
      Column(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .widthIn(max = 880.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        BasicTextField(
          value = title,
          onValueChange = {
            pushUndoSnapshot()
            title = it
          },
          textStyle = MaterialTheme.typography.headlineMedium.copy(color = colors.primaryText),
          cursorBrush = SolidColor(colors.primaryAccent),
          decorationBox = { inner ->
            if (title.isEmpty()) {
              Text(
                "Note title",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.mutedText.copy(alpha = 0.6f),
              )
            }
            inner()
          },
          modifier = Modifier.fillMaxWidth().testTag("editor_title_field"),
        )

        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

        BasicTextField(
          value = bodyField,
          onValueChange = { newValue ->
            if (newValue.text != bodyField.text) {
              pushUndoSnapshot()
              styleSpans =
                RichFormattingCodec.adjustSpansForTextChange(
                  bodyField.text,
                  newValue.text,
                  styleSpans,
                )
            }
            bodyField = newValue
          },
          textStyle =
            MaterialTheme.typography.bodyLarge.copy(
              color = colors.primaryText,
              fontSize = baseFontSp.sp,
              lineHeight = (baseFontSp * 1.5f).sp,
            ),
          visualTransformation = visualTransformation,
          cursorBrush = SolidColor(colors.primaryAccent),
          decorationBox = { inner ->
            if (bodyField.text.isEmpty()) {
              Text(
                "Start writing, paste clippings, or attach photographs...",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.mutedText.copy(alpha = 0.6f),
              )
            }
            inner()
          },
          modifier = Modifier.fillMaxWidth().height(340.dp).testTag("editor_body_field"),
        )

        // Photo Attachments Gallery
        if (attachments.isNotEmpty()) {
          Text(
            "Attached Photographs (${attachments.size})",
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryAccent,
          )
          attachments.forEach { attachment ->
            Column(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(colors.card)
                  .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                  .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                  model = File(attachment.filePath),
                  contentDescription = "Attached note photograph",
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier
                      .fillMaxWidth(attachment.widthFraction.coerceIn(0.4f, 1.0f))
                      .height(210.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { previewAttachment = attachment },
                )
                IconButton(
                  onClick = { scope.launch { repository.deleteAttachment(attachment) } },
                  modifier =
                    Modifier
                      .align(Alignment.TopEnd)
                      .padding(6.dp)
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(colors.background.copy(alpha = 0.85f)),
                ) {
                  Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Remove photo",
                    tint = colors.primaryText,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text("Size", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
                Slider(
                  value = attachment.widthFraction,
                  onValueChange = { newFrac ->
                    scope.launch {
                      repository.updateAttachment(attachment.copy(widthFraction = newFrac))
                    }
                  },
                  valueRange = 0.45f..1.0f,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
    )
  }

  if (showColorDialog) {
    AlertDialog(
      onDismissRequest = { showColorDialog = false },
      containerColor = colors.card,
      title = { Text("Note Appearance Color", color = colors.primaryText) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          NoteColorOption.entries.forEach { option ->
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(option.resolve(colors.isDark))
                  .border(
                    width = if (colorTag == option.key) 2.dp else 1.dp,
                    color = if (colorTag == option.key) colors.primaryAccent else colors.border,
                    shape = RoundedCornerShape(12.dp),
                  )
                  .clickable {
                    colorTag = option.key
                    showColorDialog = false
                  }
                  .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(option.label, color = colors.primaryText, fontWeight = FontWeight.Medium)
              if (colorTag == option.key) {
                Text("Selected", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showColorDialog = false }) { Text("Close") }
      },
    )
  }

  if (showFontSizeDialog) {
    AlertDialog(
      onDismissRequest = { showFontSizeDialog = false },
      containerColor = colors.card,
      title = { Text("Note Font Size", color = colors.primaryText) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          FontSizePreset.entries.forEach { preset ->
            val selected = (fontSizeOverride ?: defaultFontSizePreset) == preset.key
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (selected) colors.primaryAccent.copy(alpha = 0.14f) else colors.subtleSurface)
                  .clickable {
                    fontSizeOverride = preset.key
                    showFontSizeDialog = false
                  }
                  .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(preset.label, color = colors.primaryText)
              if (selected) {
                Text("Active", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showFontSizeDialog = false }) { Text("Done") }
      },
    )
  }

  previewAttachment?.let { att ->
    Dialog(onDismissRequest = { previewAttachment = null }) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.card)
            .padding(12.dp)
      ) {
        AsyncImage(
          model = File(att.filePath),
          contentDescription = "Full photo preview",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(14.dp)),
        )
        IconButton(
          onClick = { previewAttachment = null },
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp)
              .clip(CircleShape)
              .background(colors.background.copy(alpha = 0.85f)),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = colors.primaryText)
        }
      }
    }
  }
}

@Composable
private fun FormatToolButton(
  icon: ImageVector,
  label: String,
  testTag: String? = null,
  onClick: () -> Unit,
) {
  val colors = InkoraTheme.colors
  IconButton(
    onClick = onClick,
    modifier =
      Modifier
        .size(42.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = colors.primaryText,
      modifier = Modifier.size(20.dp),
    )
  }
}
