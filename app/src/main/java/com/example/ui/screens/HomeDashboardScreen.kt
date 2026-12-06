package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DetectiveBoardEntity
import com.example.data.local.NoteEntity
import com.example.ui.GlobalSearchResults
import com.example.ui.components.HighlightedText
import com.example.ui.components.InkoraLogoMark
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.formatRelativeDate
import com.example.ui.theme.InkoraTheme

@Composable
fun HomeDashboardScreen(
  isDarkTheme: Boolean,
  notes: List<NoteEntity>,
  boards: List<DetectiveBoardEntity>,
  searchQuery: String,
  searchResults: GlobalSearchResults,
  onSearchQueryChange: (String) -> Unit,
  onClearSearch: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenNormalNotes: () -> Unit,
  onOpenDetectiveMode: () -> Unit,
  onCreateNewNote: () -> Unit,
  onOpenNote: (String) -> Unit,
  onOpenBoard: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  val activeNotes = notes.filter { !it.isDeleted && !it.isArchived }
  val recentNotes =
    notes.filter { !it.isDeleted }.sortedByDescending { it.lastOpenedAt }.take(4)
  val recentBoards = boards.sortedByDescending { it.lastOpenedAt }.take(2)

  BoxWithConstraints(
    modifier = modifier.fillMaxSize().background(colors.background)
  ) {
    val isWide = maxWidth >= 680.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Bar
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InkoraLogoMark()
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ThemeToggleButton(isDarkTheme = isDarkTheme, onToggle = onToggleTheme)
            IconButton(
              onClick = onOpenSettings,
              modifier =
                Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(colors.card)
                  .border(1.dp, colors.border, CircleShape)
                  .testTag("home_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = colors.primaryText,
              )
            }
          }
        }
      }

      // Simple Welcome Message & Create Note Shortcut
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Welcome back",
              style = MaterialTheme.typography.headlineMedium,
              color = colors.primaryText,
            )
            Text(
              text = "Your Thoughts. Your Space. Your Connections.",
              style = MaterialTheme.typography.bodySmall,
              color = colors.mutedText,
            )
          }
          Button(
            onClick = onCreateNewNote,
            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(48.dp).testTag("home_create_note_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Create Note")
          }
        }
      }

      // Global Search Field
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = {
            Text(
              "Search notes, boards, or clues...",
              color = colors.mutedText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "Search",
              tint = colors.secondaryAccent,
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = onClearSearch,
                modifier = Modifier.testTag("home_clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                  tint = colors.mutedText,
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = colors.card,
              unfocusedContainerColor = colors.card,
              focusedBorderColor = colors.primaryAccent,
              unfocusedBorderColor = colors.border,
              focusedTextColor = colors.primaryText,
              unfocusedTextColor = colors.primaryText,
            ),
          modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp).testTag("home_search_field"),
        )
      }

      // Instant Global Search Results
      if (searchQuery.isNotBlank()) {
        if (searchResults.isEmpty) {
          item {
            Column(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .widthIn(max = 920.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .background(colors.card)
                  .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                  .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                "No matches found for \"${searchResults.query}\"",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                "Try another word from a note title, note body, or investigation board.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
              )
            }
          }
        } else {
          if (searchResults.notes.isNotEmpty()) {
            item {
              Text(
                "Normal Notes (${searchResults.notes.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryAccent,
                modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              )
            }
            items(searchResults.notes, key = { "sn_${it.id}" }) { note ->
              SearchResultCard(
                title = note.title.ifBlank { "Untitled Note" },
                subtitle = note.content.ifBlank { "Empty note" },
                badge = if (note.isArchived) "Archived" else "Note",
                query = searchResults.query,
                onClick = { onOpenNote(note.id) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              )
            }
          }
          if (searchResults.boards.isNotEmpty()) {
            item {
              Text(
                "Detective Boards (${searchResults.boards.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryAccent,
                modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              )
            }
            items(searchResults.boards, key = { "sb_${it.id}" }) { board ->
              SearchResultCard(
                title = board.name,
                subtitle = board.caseTitle.ifBlank { "Investigation Board • ${board.caseStatus}" },
                badge = "Board",
                query = searchResults.query,
                onClick = { onOpenBoard(board.id) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              )
            }
          }
          if (searchResults.detectiveNodes.isNotEmpty()) {
            item {
              Text(
                "Detective Notes (${searchResults.detectiveNodes.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryAccent,
                modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              )
            }
            items(searchResults.detectiveNodes, key = { "sdn_${it.node.id}" }) { hit ->
              SearchResultCard(
                title = hit.node.title.ifBlank { "Quick Card" },
                subtitle = hit.node.body.ifBlank { hit.node.caption.ifBlank { "In ${hit.boardName}" } },
                badge = hit.boardName,
                query = searchResults.query,
                onClick = { onOpenBoard(hit.node.boardId) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              )
            }
          }
        }
      } else {
        // Two Main Distinguishable Sections
        item {
          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              NormalNotesSectionCard(
                count = activeNotes.size,
                onClick = onOpenNormalNotes,
                modifier = Modifier.weight(1f),
              )
              DetectiveModeSectionCard(
                count = boards.size,
                onClick = onOpenDetectiveMode,
                modifier = Modifier.weight(1f),
              )
            }
          } else {
            Column(
              modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              NormalNotesSectionCard(
                count = activeNotes.size,
                onClick = onOpenNormalNotes,
                modifier = Modifier.fillMaxWidth(),
              )
              DetectiveModeSectionCard(
                count = boards.size,
                onClick = onOpenDetectiveMode,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }

        // Recently Opened Section
        if (recentNotes.isNotEmpty() || recentBoards.isNotEmpty()) {
          item {
            Text(
              text = "Recently Opened",
              style = MaterialTheme.typography.titleMedium,
              color = colors.primaryText,
              modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp).padding(top = 4.dp),
            )
          }
          items(recentNotes, key = { "recent_note_${it.id}" }) { note ->
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .widthIn(max = 920.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(colors.card)
                  .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                  .clickable { onOpenNote(note.id) }
                  .padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              ) {
                Icon(
                  imageVector =
                    if (note.isPinned) Icons.Rounded.PushPin else Icons.Rounded.Description,
                  contentDescription = null,
                  tint = if (note.isPinned) colors.secondaryAccent else colors.primaryAccent,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = note.title.ifBlank { "Untitled Note" },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      note.content.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
                        ?: "No text yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Text(
                text = formatRelativeDate(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedText,
              )
            }
          }

          items(recentBoards, key = { "recent_board_${it.id}" }) { board ->
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .widthIn(max = 920.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(colors.card)
                  .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                  .clickable { onOpenBoard(board.id) }
                  .padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Hub,
                  contentDescription = null,
                  tint = colors.secondaryAccent,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = board.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Detective Board • ${board.caseStatus}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Text(
                text = formatRelativeDate(board.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedText,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NormalNotesSectionCard(
  count: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .background(colors.card)
        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .padding(16.dp)
        .testTag("home_normal_notes_card"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.primaryAccent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Description,
          contentDescription = null,
          tint = colors.primaryAccent,
          modifier = Modifier.size(24.dp),
        )
      }
      Text(
        text = "$count notes",
        style = MaterialTheme.typography.labelSmall,
        color = colors.mutedText,
      )
    }
    Column {
      Text(
        text = "NORMAL NOTES",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.primaryText,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Write, collect and organise your thoughts.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.mutedText,
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "Open Normal Notes",
        style = MaterialTheme.typography.labelLarge,
        color = colors.primaryAccent,
      )
      Spacer(Modifier.width(6.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = colors.primaryAccent,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun DetectiveModeSectionCard(
  count: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                colors.card,
                colors.primaryAccent.copy(alpha = if (colors.isDark) 0.18f else 0.08f),
              )
          )
        )
        .border(1.5.dp, colors.secondaryAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        .clickable(onClick = onClick)
        .testTag("home_detective_mode_card")
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val step = 22.dp.toPx()
      var x = 14f
      while (x < size.width) {
        var y = 14f
        while (y < size.height) {
          drawCircle(
            color = colors.secondaryAccent.copy(alpha = 0.14f),
            radius = 1.2.dp.toPx(),
            center = Offset(x, y),
          )
          y += step
        }
        x += step
      }
    }

    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(colors.secondaryAccent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Hub,
            contentDescription = null,
            tint = colors.secondaryAccent,
            modifier = Modifier.size(24.dp),
          )
        }
        Text(
          text = "$count boards",
          style = MaterialTheme.typography.labelSmall,
          color = colors.secondaryAccent,
        )
      }
      Column {
        Text(
          text = "DETECTIVE MODE",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = colors.primaryText,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Connect ideas on your investigation board.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.mutedText,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "Open Detective Mode",
          style = MaterialTheme.typography.labelLarge,
          color = colors.secondaryAccent,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = colors.secondaryAccent,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun SearchResultCard(
  title: String,
  subtitle: String,
  badge: String,
  query: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(colors.card)
        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      HighlightedText(
        text = title,
        query = query,
        style = MaterialTheme.typography.titleSmall,
        color = colors.primaryText,
        maxLines = 1,
        modifier = Modifier.weight(1f).padding(end = 8.dp),
      )
      Text(
        text = badge,
        style = MaterialTheme.typography.labelSmall,
        color = colors.secondaryAccent,
      )
    }
    HighlightedText(
      text = subtitle,
      query = query,
      style = MaterialTheme.typography.bodySmall,
      color = colors.mutedText,
      maxLines = 2,
    )
  }
}
