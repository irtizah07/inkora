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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DetectiveBoardEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.components.formatRelativeDate
import com.example.ui.theme.InkoraTheme

@Composable
fun DetectiveBoardsListScreen(
  boards: List<DetectiveBoardEntity>,
  allNodes: List<DetectiveNodeEntity>,
  onCreateBoard: (String) -> Unit,
  onOpenBoard: (String) -> Unit,
  onRenameBoard: (DetectiveBoardEntity, String) -> Unit,
  onDeleteBoard: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  var showCreateDialog by remember { mutableStateOf(false) }
  var boardToRename by remember { mutableStateOf<DetectiveBoardEntity?>(null) }
  var boardToDelete by remember { mutableStateOf<DetectiveBoardEntity?>(null) }

  val nodeCountByBoard = remember(allNodes) { allNodes.groupingBy { it.boardId }.eachCount() }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colors.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateDialog = true },
        containerColor = colors.primaryAccent,
        contentColor = androidx.compose.ui.graphics.Color.White,
        modifier = Modifier.testTag("detective_create_board_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "New Investigation Board")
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

      Column(modifier = Modifier.fillMaxSize().widthIn(max = 1120.dp).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(
          text = "Detective Mode",
          style = MaterialTheme.typography.headlineLarge,
          color = colors.primaryText,
        )
        Text(
          text = "Connect ideas on your investigation board.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.mutedText,
        )
        Spacer(Modifier.height(16.dp))

        if (boards.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Hub,
                contentDescription = null,
                tint = colors.secondaryAccent,
                modifier = Modifier.size(52.dp),
              )
              Text(
                text = "No investigation boards yet",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
              )
              Text(
                text = "Tap + to open an infinite canvas for clues, photos, and connections.",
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
            items(boards, key = { it.id }) { board ->
              var menuExpanded by remember { mutableStateOf(false) }
              val nodeCount = nodeCountByBoard[board.id] ?: 0
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.card)
                    .border(1.dp, colors.secondaryAccent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .clickable { onOpenBoard(board.id) }
                    .testTag("board_card_${board.id}")
              ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                  val step = 20.dp.toPx()
                  var x = 12f
                  while (x < size.width) {
                    var y = 12f
                    while (y < size.height) {
                      drawCircle(
                        color = colors.canvasGrid.copy(alpha = 0.7f),
                        radius = 1.dp.toPx(),
                        center = Offset(x, y),
                      )
                      y += step
                    }
                    x += step
                  }
                }
                Column(
                  modifier = Modifier.padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = board.caseStatus.uppercase(),
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.secondaryAccent,
                      modifier =
                        Modifier
                          .clip(RoundedCornerShape(8.dp))
                          .background(colors.secondaryAccent.copy(alpha = 0.14f))
                          .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Box {
                      IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp),
                      ) {
                        Icon(
                          Icons.Rounded.MoreVert,
                          contentDescription = "Board options",
                          tint = colors.mutedText,
                        )
                      }
                      DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.card,
                      ) {
                        DropdownMenuItem(
                          text = { Text("Rename", color = colors.primaryText) },
                          leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colors.primaryText) },
                          onClick = {
                            menuExpanded = false
                            boardToRename = board
                          },
                        )
                        DropdownMenuItem(
                          text = { Text("Delete Board", color = MaterialTheme.colorScheme.error) },
                          leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                          onClick = {
                            menuExpanded = false
                            boardToDelete = board
                          },
                        )
                      }
                    }
                  }

                  Text(
                    text = board.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )

                  if (board.caseDescription.isNotBlank()) {
                    Text(
                      text = board.caseDescription,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.mutedText,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "$nodeCount cards",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.mutedText,
                    )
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
    }
  }

  if (showCreateDialog) {
    TextInputDialog(
      title = "New Investigation Board",
      initialValue = "",
      placeholder = "e.g., Harbor Mystery or Product Map",
      confirmLabel = "Create",
      onConfirm = { name ->
        showCreateDialog = false
        onCreateBoard(name)
      },
      onDismiss = { showCreateDialog = false },
    )
  }

  boardToRename?.let { target ->
    TextInputDialog(
      title = "Rename Board",
      initialValue = target.name,
      placeholder = "Board name",
      onConfirm = { newName ->
        onRenameBoard(target, newName)
        boardToRename = null
      },
      onDismiss = { boardToRename = null },
    )
  }

  boardToDelete?.let { target ->
    ConfirmDeleteDialog(
      title = "Delete Investigation Board?",
      message = "This will permanently delete \"${target.name}\" and all connected clues.",
      confirmLabel = "Delete Board",
      onConfirm = {
        onDeleteBoard(target.id)
        boardToDelete = null
      },
      onDismiss = { boardToDelete = null },
    )
  }
}
