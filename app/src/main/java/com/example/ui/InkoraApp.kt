package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.InkoraLogoMark
import com.example.ui.screens.DetectiveBoardScreen
import com.example.ui.screens.DetectiveBoardsListScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NormalNotesScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.FontSizePreset
import com.example.ui.theme.InkoraTheme

object InkoraRoutes {
  const val WELCOME = "welcome"
  const val HOME = "home"
  const val NORMAL_NOTES = "normal_notes"
  const val NOTE_EDITOR = "note_editor/{noteId}"
  const val DETECTIVE_LIST = "detective_list"
  const val DETECTIVE_BOARD = "detective_board/{boardId}"
  const val SETTINGS = "settings"

  fun noteEditor(noteId: String) = "note_editor/$noteId"
  fun detectiveBoard(boardId: String) = "detective_board/$boardId"
}

private data class TopLevelDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val topLevelDestinations =
  listOf(
    TopLevelDestination(InkoraRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopLevelDestination(InkoraRoutes.NORMAL_NOTES, "Notes", Icons.Rounded.Description, Icons.Outlined.Description),
    TopLevelDestination(InkoraRoutes.DETECTIVE_LIST, "Detective", Icons.Rounded.Hub, Icons.Outlined.Hub),
    TopLevelDestination(InkoraRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
  )

@Composable
fun InkoraApp(viewModel: InkoraViewModel) {
  val preferences by viewModel.preferences.collectAsStateWithLifecycle()
  val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
  val allAttachments by viewModel.allAttachments.collectAsStateWithLifecycle()
  val allBoards by viewModel.allBoards.collectAsStateWithLifecycle()
  val allNodes by viewModel.allDetectiveNodes.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
  val backupFeedback by viewModel.backupFeedback.collectAsStateWithLifecycle()

  val fontPreset = FontSizePreset.fromKey(preferences.fontSizePreset)

  InkoraTheme(darkTheme = preferences.isDarkTheme, fontSizePreset = fontPreset) {
    val colors = InkoraTheme.colors
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val startDestination =
      if (preferences.onboardingCompleted) InkoraRoutes.HOME else InkoraRoutes.WELCOME

    val showChrome =
      currentRoute in
        setOf(
          InkoraRoutes.HOME,
          InkoraRoutes.NORMAL_NOTES,
          InkoraRoutes.DETECTIVE_LIST,
          InkoraRoutes.SETTINGS,
        )

    fun navigateTopLevel(route: String) {
      navController.navigate(route) {
        popUpTo(InkoraRoutes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.background)) {
      val useNavigationRail = maxWidth >= 680.dp

      Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
          if (showChrome && !useNavigationRail) {
            NavigationBar(
              containerColor = colors.card,
              contentColor = colors.primaryText,
              windowInsets = WindowInsets.navigationBars,
            ) {
              topLevelDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(dest.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = dest.label,
                    )
                  },
                  label = { Text(dest.label, maxLines = 1) },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = colors.secondaryAccent,
                      selectedTextColor = colors.secondaryAccent,
                      indicatorColor = colors.primaryAccent.copy(alpha = 0.18f),
                      unselectedIconColor = colors.mutedText,
                      unselectedTextColor = colors.mutedText,
                    ),
                  modifier = Modifier.testTag("nav_${dest.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .then(if (showChrome) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
        ) {
          if (showChrome && useNavigationRail) {
            NavigationRail(
              containerColor = colors.card,
              contentColor = colors.primaryText,
              header = {
                InkoraLogoMark(
                  iconSize = 30.dp,
                  showWordmark = false,
                  modifier = Modifier.padding(vertical = 12.dp),
                )
              },
              modifier = Modifier.fillMaxHeight(),
            ) {
              Spacer(Modifier.weight(0.2f))
              topLevelDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTopLevel(dest.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = dest.label,
                    )
                  },
                  label = { Text(dest.label) },
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor = colors.secondaryAccent,
                      selectedTextColor = colors.secondaryAccent,
                      indicatorColor = colors.primaryAccent.copy(alpha = 0.18f),
                      unselectedIconColor = colors.mutedText,
                      unselectedTextColor = colors.mutedText,
                    ),
                  modifier = Modifier.testTag("rail_${dest.route}"),
                )
              }
              Spacer(Modifier.weight(1f))
            }
          }

          NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(InkoraRoutes.WELCOME) {
              WelcomeScreen(
                onFinishOnboarding = {
                  viewModel.completeOnboarding()
                  navController.navigate(InkoraRoutes.HOME) {
                    popUpTo(InkoraRoutes.WELCOME) { inclusive = true }
                  }
                }
              )
            }

            composable(InkoraRoutes.HOME) {
              HomeDashboardScreen(
                isDarkTheme = preferences.isDarkTheme,
                notes = allNotes,
                boards = allBoards,
                searchQuery = searchQuery,
                searchResults = searchResults,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onClearSearch = viewModel::clearSearchQuery,
                onToggleTheme = viewModel::toggleTheme,
                onOpenSettings = { navigateTopLevel(InkoraRoutes.SETTINGS) },
                onOpenNormalNotes = { navigateTopLevel(InkoraRoutes.NORMAL_NOTES) },
                onOpenDetectiveMode = { navigateTopLevel(InkoraRoutes.DETECTIVE_LIST) },
                onCreateNewNote = {
                  viewModel.createNewNote { noteId ->
                    navController.navigate(InkoraRoutes.noteEditor(noteId))
                  }
                },
                onOpenNote = { noteId ->
                  navController.navigate(InkoraRoutes.noteEditor(noteId))
                },
                onOpenBoard = { boardId ->
                  navController.navigate(InkoraRoutes.detectiveBoard(boardId))
                },
              )
            }

            composable(InkoraRoutes.NORMAL_NOTES) {
              NormalNotesScreen(
                notes = allNotes,
                attachments = allAttachments,
                onCreateNote = {
                  viewModel.createNewNote { noteId ->
                    navController.navigate(InkoraRoutes.noteEditor(noteId))
                  }
                },
                onOpenNote = { noteId ->
                  navController.navigate(InkoraRoutes.noteEditor(noteId))
                },
                onTogglePin = viewModel::togglePinNote,
                onToggleArchive = viewModel::toggleArchiveNote,
                onRenameNote = viewModel::renameNote,
                onDuplicateNote = { note -> viewModel.duplicateNote(note) },
                onMoveToTrash = viewModel::moveNoteToTrash,
                onRestoreNote = viewModel::restoreNoteFromTrash,
                onDeletePermanently = viewModel::deleteNotePermanently,
              )
            }

            composable(
              route = InkoraRoutes.NOTE_EDITOR,
              arguments = listOf(navArgument("noteId") { type = NavType.StringType }),
            ) { entry ->
              val noteId = entry.arguments?.getString("noteId") ?: return@composable
              NoteEditorScreen(
                noteId = noteId,
                repository = viewModel.repository,
                defaultFontSizePreset = preferences.defaultNoteFontSize,
                onNavigateBack = { navController.popBackStack() },
                onDuplicatedNavigate = { newId ->
                  navController.navigate(InkoraRoutes.noteEditor(newId))
                },
              )
            }

            composable(InkoraRoutes.DETECTIVE_LIST) {
              DetectiveBoardsListScreen(
                boards = allBoards,
                allNodes = allNodes,
                onCreateBoard = { name ->
                  viewModel.createNewBoard(name) { boardId ->
                    navController.navigate(InkoraRoutes.detectiveBoard(boardId))
                  }
                },
                onOpenBoard = { boardId ->
                  navController.navigate(InkoraRoutes.detectiveBoard(boardId))
                },
                onRenameBoard = viewModel::renameBoard,
                onDeleteBoard = viewModel::deleteBoard,
              )
            }

            composable(
              route = InkoraRoutes.DETECTIVE_BOARD,
              arguments = listOf(navArgument("boardId") { type = NavType.StringType }),
            ) { entry ->
              val boardId = entry.arguments?.getString("boardId") ?: return@composable
              DetectiveBoardScreen(
                boardId = boardId,
                repository = viewModel.repository,
                preferences = preferences,
                onNavigateBack = { navController.popBackStack() },
              )
            }

            composable(InkoraRoutes.SETTINGS) {
              SettingsScreen(
                preferences = preferences,
                backupFeedback = backupFeedback,
                onSetDarkTheme = viewModel::setDarkTheme,
                onSetFontSizePreset = viewModel::setFontSizePreset,
                onSetDefaultNoteColor = viewModel::setDefaultNoteColor,
                onSetDefaultNoteFontSize = viewModel::setDefaultNoteFontSize,
                onSetDefaultThreadColor = viewModel::setDefaultThreadColor,
                onSetDefaultPinColor = viewModel::setDefaultPinColor,
                onSetGridVisible = viewModel::setGridVisible,
                onReplayWelcome = {
                  viewModel.replayOnboarding()
                  navController.navigate(InkoraRoutes.WELCOME)
                },
                onExportBackup = viewModel::exportBackup,
                onImportBackup = viewModel::importBackup,
                onClearBackupFeedback = viewModel::clearBackupFeedback,
              )
            }
          }
        }
      }
    }
  }
}
