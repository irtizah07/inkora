package com.example

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.InkoraPreferences
import com.example.data.InkoraRepository
import com.example.data.PreferencesManager
import com.example.data.backup.BackupManager
import com.example.data.local.DetectiveConnectionEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.data.local.InkoraDatabase
import com.example.data.local.RichFormattingCodec
import com.example.data.local.RichStyleSpan
import com.example.data.local.RichStyleType
import com.example.data.media.MediaStorageHelper
import com.example.ui.InkoraApp
import com.example.ui.InkoraViewModel
import com.example.ui.screens.DetectiveBoardGeometry
import com.example.ui.screens.DetectiveBoardScreen
import com.example.ui.theme.InkoraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class InkoraRobolectricTests {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: InkoraDatabase
  private lateinit var repository: InkoraRepository
  private lateinit var prefs: PreferencesManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, InkoraDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    prefs = PreferencesManager(context)
    val media = MediaStorageHelper(context)
    val backup = BackupManager(context, db.inkoraDao(), prefs, media)
    repository = InkoraRepository(db.inkoraDao(), prefs, media, backup)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `theme and onboarding preferences persist cleanly`() = runBlocking {
    prefs.setDarkTheme(false)
    prefs.setOnboardingCompleted(true)
    val snap = prefs.getInitialSnapshot()
    assertFalse(snap.isDarkTheme)
    assertTrue(snap.onboardingCompleted)

    prefs.setDarkTheme(true)
    assertTrue(prefs.getInitialSnapshot().isDarkTheme)
  }

  @Test
  fun `normal notes lifecycle and duplication persist`() = runBlocking {
    val created = repository.createNote("COBALT", "Case Brief", "Initial observations")
    val saved = created.copy(isPinned = true)
    repository.saveNote(saved)

    val all = repository.allNotes.first()
    assertEquals(1, all.size)
    assertTrue(all.first().isPinned)
    assertEquals("Case Brief", all.first().title)

    val duplicate = repository.duplicateNote(saved)
    assertEquals(2, repository.allNotes.first().size)
    assertTrue(duplicate.title.contains("(Copy)"))

    repository.moveNoteToTrash(duplicate)
    assertTrue(repository.allNotes.first().first { it.id == duplicate.id }.isDeleted)

    repository.restoreNoteFromTrash(repository.allNotes.first().first { it.id == duplicate.id })
    assertFalse(repository.allNotes.first().first { it.id == duplicate.id }.isDeleted)
  }

  @Test
  fun `detective board nodes connections duplicate prevention and deletion work`() = runBlocking {
    val board = repository.createBoard("Harbor Case", "#2563EB", "#38BDF8")
    val nodeB =
      DetectiveNodeEntity(
        boardId = board.id,
        type = "QUICK",
        title = "Dock Receipt",
        body = "Timestamp 22:15",
        x = 340f,
        y = 220f,
        rotation = 5f,
        isPinned = true,
        pinStyle = "DIAMOND",
        pinColorHex = "#FFFFFF",
        pinSize = 1.4f,
      )
    repository.saveNode(nodeB)

    val nodes = repository.observeNodesForBoard(board.id).first()
    assertEquals(2, nodes.size)

    val conn =
      DetectiveConnectionEntity(
        boardId = board.id,
        fromNodeId = nodes[0].id,
        toNodeId = nodes[1].id,
        label = "Matches",
        colorHex = "#38BDF8",
        lineStyle = "DASHED",
        curveStyle = "CURVED",
      )
    assertTrue(repository.createConnectionIfAbsent(conn))
    // Duplicate connection (even reversed direction) must be prevented
    assertFalse(
      repository.createConnectionIfAbsent(
        conn.copy(id = "dup-id", fromNodeId = nodes[1].id, toNodeId = nodes[0].id)
      )
    )

    val json = repository.backupManager.exportJsonString()
    assertTrue(json.contains("Harbor Case"))
    assertTrue(json.contains("Dock Receipt"))
    assertTrue(json.contains("DIAMOND"))

    val restoreResult = repository.backupManager.importJsonString(json, replaceExisting = true)
    assertTrue(restoreResult.success)

    val restoredBoards = repository.allBoards.first()
    assertEquals(1, restoredBoards.size)
    assertEquals("Harbor Case", restoredBoards.first().name)
    val restoredConns = repository.observeConnectionsForBoard(board.id).first()
    assertEquals(1, restoredConns.size)
    assertEquals("Matches", restoredConns.first().label)

    // Deleting a node removes its connected threads cleanly
    repository.deleteNodeAndConnections(nodes[1].id, null)
    assertEquals(0, repository.observeConnectionsForBoard(board.id).first().size)
    assertEquals(1, repository.observeNodesForBoard(board.id).first().size)
  }

  @Test
  fun `detective board geometry handles rotated pins and thread hit testing`() {
    val nodeA =
      DetectiveNodeEntity(
        id = "a",
        boardId = "b1",
        x = 100f,
        y = 100f,
        width = 200f,
        height = 140f,
        rotation = 0f,
        isPinned = true,
        pinXFraction = 0.5f,
        pinYFraction = 0.1f,
      )
    val nodeB =
      DetectiveNodeEntity(
        id = "b",
        boardId = "b1",
        x = 300f,
        y = 100f,
        width = 200f,
        height = 140f,
        rotation = 15f,
        isPinned = false,
      )
    val anchorA = DetectiveBoardGeometry.computeNodeAnchorWorld(nodeA, Offset(100f, 100f), 200f to 140f)
    assertEquals(200f, anchorA.x, 0.1f)
    assertEquals(114f, anchorA.y, 0.1f)

    val anchorB = DetectiveBoardGeometry.computeNodeAnchorWorld(nodeB, Offset(300f, 100f), 200f to 140f)
    // Rotated around center (400, 170) so anchor shifts properly
    assertTrue(anchorB.x > 400f)

    val conn =
      DetectiveConnectionEntity(
        id = "c1",
        boardId = "b1",
        fromNodeId = "a",
        toNodeId = "b",
        curveStyle = "STRAIGHT",
      )
    val map = mapOf("a" to nodeA, "b" to nodeB)
    val midScreen = Offset((anchorA.x + anchorB.x) / 2f, (anchorA.y + anchorB.y) / 2f)
    val hit =
      DetectiveBoardGeometry.findTappedConnection(
        tapScreen = midScreen,
        connections = listOf(conn),
        nodeMap = map,
        positionFor = { Offset(it.x, it.y) },
        sizeFor = { it.width to it.height },
        panX = 0f,
        panY = 0f,
        zoom = 1f,
        density = 1f,
        hitRadiusPx = 24f,
      )
    assertNotNull(hit)
  }

  @Test
  fun `detective board notes remain continuously visible across selection, canvas click, zoom, and connections`() {
    val board = runBlocking { repository.createBoard("Signal Case", "#2563EB", "#38BDF8") }
    val node1 = runBlocking { repository.observeNodesForBoard(board.id).first().first() }
    val node2 =
      DetectiveNodeEntity(
        id = "node-2",
        boardId = board.id,
        type = "TEXT",
        title = "Witness Statement",
        body = "Saw blue sedan near Pier 4",
        isPinned = false,
        x = 60f,
        y = 320f,
        width = 220f,
        height = 140f,
      )
    runBlocking { repository.saveNode(node2) }

    composeTestRule.setContent {
      InkoraTheme(darkTheme = true) {
        DetectiveBoardScreen(
          boardId = board.id,
          repository = repository,
          preferences = InkoraPreferences(isDarkTheme = true),
          onNavigateBack = {},
        )
      }
    }
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("detective_node_${node1.id}").fetchSemanticsNodes().isNotEmpty() &&
        composeTestRule.onAllNodesWithTag("detective_node_${node2.id}").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.waitForIdle()

    // 1. Both notes render immediately without clicking anything
    composeTestRule.onNodeWithTag("detective_node_${node1.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").assertIsDisplayed()
    // Pin marker only exists on pinned node1, not unpinned node2
    composeTestRule.onNodeWithTag("detective_pin_${node1.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_pin_${node2.id}").assertDoesNotExist()

    // 2. Select node1, then verify connection handle & both nodes stay visible
    composeTestRule.onNodeWithTag("detective_node_${node1.id}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("node_drag_connect_handle").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").assertIsDisplayed()

    // 3. Connect node1 -> node2 via Connect button, then deselect by clicking empty canvas
    composeTestRule.onNodeWithTag("node_connect_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runBlocking { repository.observeConnectionsForBoard(board.id).first().isNotEmpty() }
    }
    composeTestRule.waitForIdle()

    // Verify connection created & both nodes visible
    val conns = runBlocking { repository.observeConnectionsForBoard(board.id).first() }
    assertEquals(1, conns.size)
    composeTestRule.onNodeWithTag("thread_pill_${conns.first().id}").assertIsDisplayed()

    // 4. Click empty canvas space -> neither note disappears and connection pill remains visible
    composeTestRule.onNodeWithTag("detective_canvas_surface").performTouchInput {
      click(Offset(10f, 10f))
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("detective_node_${node1.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("thread_pill_${conns.first().id}").assertIsDisplayed()

    // 5. Edit thread style & color (#FFFFFF / Straight / Dashed), then verify persisted
    composeTestRule.onNodeWithTag("thread_pill_${conns.first().id}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("color_preset_White").performScrollTo().performClick()
    composeTestRule.onNodeWithText("Dashed").performScrollTo().performClick()
    composeTestRule.onNodeWithText("Straight").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("thread_apply_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runBlocking {
        repository.observeConnectionsForBoard(board.id).first().firstOrNull()?.colorHex == "#FFFFFF"
      }
    }
    val updatedConn = runBlocking { repository.observeConnectionsForBoard(board.id).first().first() }
    assertEquals("#FFFFFF", updatedConn.colorHex)
    assertEquals("DASHED", updatedConn.lineStyle)
    assertEquals("STRAIGHT", updatedConn.curveStyle)

    // 6. Customize pin on node2 (enable pin + select Diamond style) -> pin renders and persists
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("node_pin_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pin_enable_switch").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pin_style_diamond").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("pin_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithTag("detective_pin_${node2.id}").fetchSemanticsNodes().isNotEmpty()
    }
    val updatedNode2 = runBlocking {
      repository.observeNodesForBoard(board.id).first().first { it.id == node2.id }
    }
    assertTrue(updatedNode2.isPinned)
    assertEquals("DIAMOND", updatedNode2.pinStyle)

    // 7. Zoom in, zoom out, fit to screen -> both notes remain visible
    composeTestRule.onNodeWithTag("board_zoom_in_button").performClick()
    composeTestRule.onNodeWithTag("board_zoom_out_button").performClick()
    composeTestRule.onNodeWithTag("board_fit_screen_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("detective_node_${node1.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").assertIsDisplayed()

    // 8. Drag node2 -> still visible
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").performTouchInput { swipeRight() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("detective_node_${node1.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").assertIsDisplayed()

    // 9. Delete thread via EditConnectionDialog -> thread removed cleanly, notes stay visible
    composeTestRule.onNodeWithTag("thread_pill_${conns.first().id}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("thread_delete_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runBlocking { repository.observeConnectionsForBoard(board.id).first().isEmpty() }
    }
    composeTestRule.onNodeWithTag("detective_node_${node1.id}").assertIsDisplayed()
    composeTestRule.onNodeWithTag("detective_node_${node2.id}").assertIsDisplayed()
  }

  @Test
  fun `html paste sanitization strips website styling and preserves readable text`() {
    val html = "<div style='color:red;font-size:40px'><b>Important</b><br/>Clue&nbsp;Line</div>"
    val sanitized = RichFormattingCodec.sanitizePastedContent(null, html)
    assertTrue(sanitized.contains("Important"))
    assertTrue(sanitized.contains("Clue Line"))
    assertFalse(sanitized.contains("style="))

    val spans = listOf(RichStyleSpan(0, 5, RichStyleType.BOLD))
    val adjusted = RichFormattingCodec.adjustSpansForTextChange("Hello world", "Say Hello world", spans)
    assertEquals(4, adjusted.first().start)
    assertEquals(9, adjusted.first().end)
  }

  @Test
  fun `welcome flow transitions to home dashboard and toggles theme`() {
    val app = context as android.app.Application
    val viewModel = InkoraViewModel(app)
    runBlocking { viewModel.repository.preferencesManager.setOnboardingCompleted(false) }

    composeTestRule.setContent { InkoraApp(viewModel = viewModel) }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Your thoughts deserve a place.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("welcome_skip_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("home_normal_notes_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_detective_mode_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_toggle_button").performClick()
    composeTestRule.waitForIdle()
  }
}
