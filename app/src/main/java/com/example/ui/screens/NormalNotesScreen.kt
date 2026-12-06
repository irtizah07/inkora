package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.NoteEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.HighlightedText
import com.example.ui.components.TextInputDialog
import com.example.ui.components.formatRelativeDate
import com.example.ui.theme.InkoraTheme
import com.example.ui.theme.NoteColorOption

enum class NoteFolderTab(val label: String) {
  ALL("All Notes"),
  PINNED("Pinned"),
  ARCHIVED("Archived"),
  DELETED("Recently Deleted"),
}

enum class NoteSortOption(val label: String) {
  UPDATED_DESC("Date Updated"),
  CREATED_DESC("Date Created"),
  TITLE_ASC("Title A–Z"),
}

@Composable
fun NormalNotesScreen(
  notes: List<NoteEntity>,
  attachments: List<NoteAttachmentEntity>,
  onCreateNote: () -> Unit,
  onOpenNote: (String) -> Unit,
  onTogglePin: (NoteEntity) -> Unit,
  onToggleArchive: (NoteEntity) -> Unit,
  onRenameNote: (NoteEntity, String) -> Unit,
  onDuplicateNote: (NoteEntity) -> Unit,
  onMoveToTrash: (NoteEntity) -> Unit,
  onRestoreNote: (NoteEntity) -> Unit,
  onDeletePermanently: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  var selectedTab by remember { mutableStateOf(NoteFolderTab.ALL) }
  var sortOption by remember { mutableStateOf(NoteSortOption.UPDATED_DESC) }
  var showSortMenu by remember { mutableStateOf(false) }
  var searchText by remember { mutableStateOf("") }
  var noteToRename by remember { mutableStateOf<NoteEntity?>(null) }
  var noteToPermanentDelete by remember { mutableStateOf<NoteEntity?>(null) }

  val attachmentCountByNote = remember(attachments) { attachments.groupingBy { it.noteId }.eachCount() }

  val filteredNotes =
    remember(notes, selectedTab, sortOption, searchText) {
      val byTab =
        when (selectedTab) {
          NoteFolderTab.ALL -> notes.filter { !it.isDeleted && !it.isArchived }
          NoteFolderTab.PINNED -> notes.filter { !it.isDeleted && !it.isArchived && it.isPinned }
          NoteFolderTab.ARCHIVED -> notes.filter { !it.isDeleted && it.isArchived }
          NoteFolderTab.DELETED -> notes.filter { it.isDeleted }
        }
      val byQuery =
        if (searchText.isBlank()) byTab
        else {
          val q = searchText.trim()
          byTab.filter {
            it.title.contains(q, ignoreCase = true) || it.content.contains(q, ignoreCase = true)
          }
        }
      when (sortOption) {
        NoteSortOption.UPDATED_DESC ->
          byQuery.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
        NoteSortOption.CREATED_DESC ->
          byQuery.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.createdAt })
        NoteSortOption.TITLE_ASC ->
          byQuery.sortedWith(
            compareByDescending<NoteEntity> { it.isPinned }.thenBy {
              it.title.ifBlank { "Untitled" }.lowercase()
            }
          )
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colors.background,
    floatingActionButton = {
      if (selectedTab != NoteFolderTab.DELETED) {
        FloatingActionButton(
          onClick = onCreateNote,
          containerColor = colors.primaryAccent,
          contentColor = androidx.compose.ui.graphics.Color.White,
          modifier = Modifier.testTag("notes_create_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "New Note")
        }
      }
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val columns =
        when {
          maxWidth >= 960.dp -> 3
          maxWidth >= 600.dp -> 2
          else -> 1
        }

      Column(
        modifier = Modifier.fillMaxSize().widthIn(max = 1120.dp).padding(horizontal = 16.dp),
      ) {
        Spacer(Modifier.height(12.dp))
        // Header + Sort
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Normal Notes",
              style = MaterialTheme.typography.headlineLarge,
              color = colors.primaryText,
            )
            Text(
              text = "${filteredNotes.size} ${if (filteredNotes.size == 1) "note" else "notes"}",
              style = MaterialTheme.typography.bodySmall,
              color = colors.mutedText,
            )
          }

          Box {
            IconButton(
              onClick = { showSortMenu = true },
              modifier = Modifier.size(48.dp).testTag("notes_sort_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = "Sort notes",
                tint = colors.primaryText,
              )
            }
            DropdownMenu(
              expanded = showSortMenu,
              onDismissRequest = { showSortMenu = false },
              containerColor = colors.card,
            ) {
              NoteSortOption.entries.forEach { option ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = option.label,
                      color =
                        if (sortOption == option) colors.primaryAccent else colors.primaryText,
                    )
                  },
                  onClick = {
                    sortOption = option
                    showSortMenu = false
                  },
                )
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Search inside Normal Notes
        OutlinedTextField(
          value = searchText,
          onValueChange = { searchText = it },
          placeholder = { Text("Filter notes...", color = colors.mutedText) },
          leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.mutedText)
          },
          trailingIcon = {
            if (searchText.isNotEmpty()) {
              IconButton(onClick = { searchText = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.mutedText)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = colors.card,
              unfocusedContainerColor = colors.card,
              focusedBorderColor = colors.primaryAccent,
              unfocusedBorderColor = colors.border,
              focusedTextColor = colors.primaryText,
              unfocusedTextColor = colors.primaryText,
            ),
          modifier = Modifier.fillMaxWidth().testTag("notes_filter_field"),
        )

        Spacer(Modifier.height(10.dp))

        // Organisation Chips
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NoteFolderTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            FilterChip(
              selected = selected,
              onClick = { selectedTab = tab },
              label = { Text(tab.label, maxLines = 1) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = colors.primaryAccent.copy(alpha = 0.16f),
                  selectedLabelColor = colors.secondaryAccent,
                  containerColor = colors.card,
                  labelColor = colors.mutedText,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = colors.border,
                  selectedBorderColor = colors.primaryAccent,
                ),
              modifier = Modifier.testTag("notes_tab_${tab.name.lowercase()}"),
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        if (filteredNotes.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier.size(48.dp),
              )
              Text(
                text =
                  when {
                    searchText.isNotBlank() -> "No matching notes found"
                    selectedTab == NoteFolderTab.PINNED -> "No pinned notes yet"
                    selectedTab == NoteFolderTab.ARCHIVED -> "No archived notes"
                    selectedTab == NoteFolderTab.DELETED -> "Recently Deleted is empty"
                    else -> "Your notebook is ready"
                  },
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
              )
              Text(
                text =
                  if (selectedTab == NoteFolderTab.ALL && searchText.isBlank()) {
                    "Tap + to write your first note with rich formatting and photos."
                  } else {
                    "Notes you organize here will appear automatically."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
              )
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(filteredNotes, key = { it.id }) { note ->
              NoteListCard(
                note = note,
                attachmentCount = attachmentCountByNote[note.id] ?: 0,
                searchQuery = searchText,
                onClick = { if (!note.isDeleted) onOpenNote(note.id) },
                onTogglePin = { onTogglePin(note) },
                onToggleArchive = { onToggleArchive(note) },
                onRename = { noteToRename = note },
                onDuplicate = { onDuplicateNote(note) },
                onMoveToTrash = { onMoveToTrash(note) },
                onRestore = { onRestoreNote(note) },
                onDeletePermanently = { noteToPermanentDelete = note },
              )
            }
          }
        }
      }
    }
  }

  noteToRename?.let { target ->
    TextInputDialog(
      title = "Rename Note",
      initialValue = target.title,
      placeholder = "Note title",
      onConfirm = { newTitle ->
        onRenameNote(target, newTitle)
        noteToRename = null
      },
      onDismiss = { noteToRename = null },
    )
  }

  noteToPermanentDelete?.let { target ->
    ConfirmDeleteDialog(
      title = "Delete Permanently?",
      message = "This will permanently remove \"${target.title.ifBlank { "Untitled Note" }}\" and its photos.",
      confirmLabel = "Delete Forever",
      onConfirm = {
        onDeletePermanently(target.id)
        noteToPermanentDelete = null
      },
      onDismiss = { noteToPermanentDelete = null },
    )
  }
}

@Composable
private fun NoteListCard(
  note: NoteEntity,
  attachmentCount: Int,
  searchQuery: String,
  onClick: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleArchive: () -> Unit,
  onRename: () -> Unit,
  onDuplicate: () -> Unit,
  onMoveToTrash: () -> Unit,
  onRestore: () -> Unit,
  onDeletePermanently: () -> Unit,
) {
  val colors = InkoraTheme.colors
  var menuExpanded by remember { mutableStateOf(false) }
  val cardColor = NoteColorOption.fromKey(note.colorTag).resolve(colors.isDark)

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(cardColor)
        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .padding(16.dp)
        .testTag("note_card_${note.id}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f).padding(end = 4.dp),
      ) {
        if (note.isPinned) {
          Icon(
            imageVector = Icons.Rounded.PushPin,
            contentDescription = "Pinned",
            tint = colors.secondaryAccent,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
        }
        HighlightedText(
          text = note.title.ifBlank { "Untitled Note" },
          query = searchQuery,
          style = MaterialTheme.typography.titleMedium,
          color = colors.primaryText,
          maxLines = 1,
        )
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.size(36.dp).testTag("note_menu_${note.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "Note options",
            tint = colors.mutedText,
            modifier = Modifier.size(20.dp),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
          containerColor = colors.card,
        ) {
          if (note.isDeleted) {
            DropdownMenuItem(
              text = { Text("Restore", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, null, tint = colors.secondaryAccent) },
              onClick = {
                menuExpanded = false
                onRestore()
              },
            )
            DropdownMenuItem(
              text = { Text("Delete Permanently", color = MaterialTheme.colorScheme.error) },
              leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
              onClick = {
                menuExpanded = false
                onDeletePermanently()
              },
            )
          } else {
            DropdownMenuItem(
              text = { Text(if (note.isPinned) "Unpin" else "Pin", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = colors.secondaryAccent) },
              onClick = {
                menuExpanded = false
                onTogglePin()
              },
            )
            DropdownMenuItem(
              text = { Text("Rename", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colors.primaryText) },
              onClick = {
                menuExpanded = false
                onRename()
              },
            )
            DropdownMenuItem(
              text = { Text("Duplicate", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = colors.primaryText) },
              onClick = {
                menuExpanded = false
                onDuplicate()
              },
            )
            DropdownMenuItem(
              text = { Text(if (note.isArchived) "Unarchive" else "Archive", color = colors.primaryText) },
              leadingIcon = {
                Icon(
                  if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                  null,
                  tint = colors.primaryText,
                )
              },
              onClick = {
                menuExpanded = false
                onToggleArchive()
              },
            )
            DropdownMenuItem(
              text = { Text("Move to Trash", color = MaterialTheme.colorScheme.error) },
              leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
              onClick = {
                menuExpanded = false
                onMoveToTrash()
              },
            )
          }
        }
      }
    }

    if (note.content.isNotBlank()) {
      HighlightedText(
        text = note.content,
        query = searchQuery,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.mutedText,
        maxLines = 3,
      )
    } else {
      Text(
        text = "Empty note",
        style = MaterialTheme.typography.bodySmall,
        color = colors.mutedText.copy(alpha = 0.7f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = formatRelativeDate(note.updatedAt),
        style = MaterialTheme.typography.labelSmall,
        color = colors.mutedText,
      )
      if (attachmentCount > 0) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(
            imageVector = Icons.Rounded.Image,
            contentDescription = null,
            tint = colors.secondaryAccent,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "$attachmentCount",
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryAccent,
          )
        }
      }
    }
  }
}
