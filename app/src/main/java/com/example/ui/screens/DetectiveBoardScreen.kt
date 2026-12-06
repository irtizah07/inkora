package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InkoraPreferences
import com.example.data.InkoraRepository
import com.example.data.local.DetectiveConnectionEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.DetectiveColorPresets
import com.example.ui.theme.InkoraDanger
import com.example.ui.theme.InkoraTheme
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class BoardCanvasSnapshot(
  val nodes: List<DetectiveNodeEntity>,
  val connections: List<DetectiveConnectionEntity>,
)

@Composable
fun DetectiveBoardScreen(
  boardId: String,
  repository: InkoraRepository,
  preferences: InkoraPreferences,
  onNavigateBack: () -> Unit,
) {
  val colors = InkoraTheme.colors
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val densityPx = density.density

  val board by repository.observeBoardById(boardId).collectAsStateWithLifecycle(initialValue = null)
  val nodes by repository.observeNodesForBoard(boardId).collectAsStateWithLifecycle(initialValue = emptyList())
  val connections by repository.observeConnectionsForBoard(boardId).collectAsStateWithLifecycle(initialValue = emptyList())
  val timelineEntries by repository.observeTimelineForBoard(boardId).collectAsStateWithLifecycle(initialValue = emptyList())

  var initializedViewport by remember(boardId) { mutableStateOf(false) }
  var panX by remember(boardId) { mutableFloatStateOf(0f) }
  var panY by remember(boardId) { mutableFloatStateOf(0f) }
  var zoom by remember(boardId) { mutableFloatStateOf(1f) }

  val livePositions = remember(boardId) { mutableStateMapOf<String, Offset>() }
  val liveSizes = remember(boardId) { mutableStateMapOf<String, Pair<Float, Float>>() }
  val livePinFractions = remember(boardId) { mutableStateMapOf<String, Offset>() }
  val activeDragIds = remember(boardId) { mutableStateMapOf<String, Boolean>() }

  var selectedNodeId by remember(boardId) { mutableStateOf<String?>(null) }
  var connectingFromId by remember(boardId) { mutableStateOf<String?>(null) }
  var isConnectMode by remember(boardId) { mutableStateOf(false) }

  var dragThreadSourceId by remember(boardId) { mutableStateOf<String?>(null) }
  var dragThreadPointerScreen by remember(boardId) { mutableStateOf<Offset?>(null) }
  var hoveredTargetNodeId by remember(boardId) { mutableStateOf<String?>(null) }

  var editingNode by remember { mutableStateOf<DetectiveNodeEntity?>(null) }
  var customizingPinNode by remember { mutableStateOf<DetectiveNodeEntity?>(null) }
  var editingConnection by remember { mutableStateOf<DetectiveConnectionEntity?>(null) }
  var nodeToDelete by remember { mutableStateOf<DetectiveNodeEntity?>(null) }

  var showMoreMenu by remember { mutableStateOf(false) }
  var showRenameBoardDialog by remember { mutableStateOf(false) }
  var showCaseInfoDialog by remember { mutableStateOf(false) }
  var showTimelineDialog by remember { mutableStateOf(false) }
  var showEvidenceDialog by remember { mutableStateOf(false) }

  val undoStack = remember(boardId) { mutableStateListOf<BoardCanvasSnapshot>() }
  val redoStack = remember(boardId) { mutableStateListOf<BoardCanvasSnapshot>() }

  val latestNodes by rememberUpdatedState(nodes)
  val latestConnections by rememberUpdatedState(connections)
  val latestPanX by rememberUpdatedState(panX)
  val latestPanY by rememberUpdatedState(panY)
  val latestZoom by rememberUpdatedState(zoom)
  val latestConnectingFromId by rememberUpdatedState(connectingFromId)
  val latestIsConnectMode by rememberUpdatedState(isConnectMode)

  val positionLookup: (DetectiveNodeEntity) -> Offset = { n ->
    livePositions[n.id] ?: Offset(n.x, n.y)
  }
  val sizeLookup: (DetectiveNodeEntity) -> Pair<Float, Float> = { n ->
    liveSizes[n.id] ?: (n.width to n.height)
  }
  val pinFractionLookup: (DetectiveNodeEntity) -> Offset = { n ->
    livePinFractions[n.id] ?: Offset(n.pinXFraction, n.pinYFraction)
  }
  val effectiveNodeLookup: (DetectiveNodeEntity) -> DetectiveNodeEntity = { n ->
    val pf = pinFractionLookup(n)
    n.copy(pinXFraction = pf.x, pinYFraction = pf.y)
  }
  val pushBoardUndo: () -> Unit = {
    undoStack.add(BoardCanvasSnapshot(latestNodes, latestConnections))
    if (undoStack.size > 30) undoStack.removeAt(0)
    redoStack.clear()
  }

  LaunchedEffect(boardId) { repository.touchBoardOpened(boardId) }

  LaunchedEffect(board?.id) {
    val b = board ?: return@LaunchedEffect
    if (!initializedViewport) {
      initializedViewport = true
      panX = b.panX
      panY = b.panY
      zoom = b.zoom.coerceIn(0.35f, 2.5f)
    }
  }

  LaunchedEffect(nodes) {
    val nodeMap = nodes.associateBy { it.id }
    livePositions.keys.toList().forEach { id ->
      if (activeDragIds[id] == true) return@forEach
      val n = nodeMap[id]
      val p = livePositions[id]
      if (n == null || (p != null && hypot(n.x - p.x, n.y - p.y) < 0.5f)) {
        livePositions.remove(id)
      }
    }
    liveSizes.keys.toList().forEach { id ->
      if (activeDragIds["size_$id"] == true) return@forEach
      val n = nodeMap[id]
      val s = liveSizes[id]
      if (n == null || (s != null && hypot(n.width - s.first, n.height - s.second) < 0.5f)) {
        liveSizes.remove(id)
      }
    }
    livePinFractions.keys.toList().forEach { id ->
      if (activeDragIds["pin_$id"] == true) return@forEach
      val n = nodeMap[id]
      val pf = livePinFractions[id]
      if (
        n == null ||
          (pf != null && hypot(n.pinXFraction - pf.x, n.pinYFraction - pf.y) < 0.01f)
      ) {
        livePinFractions.remove(id)
      }
    }
    if (selectedNodeId != null && nodeMap[selectedNodeId] == null) {
      selectedNodeId = null
    }
  }

  LaunchedEffect(panX, panY, zoom) {
    if (!initializedViewport) return@LaunchedEffect
    val b = board ?: return@LaunchedEffect
    if (b.panX == panX && b.panY == panY && b.zoom == zoom) return@LaunchedEffect
    delay(400)
    repository.saveBoard(b.copy(panX = panX, panY = panY, zoom = zoom))
  }

  BackHandler {
    when {
      dragThreadSourceId != null -> {
        dragThreadSourceId = null
        dragThreadPointerScreen = null
        hoveredTargetNodeId = null
      }
      connectingFromId != null -> connectingFromId = null
      isConnectMode -> isConnectMode = false
      selectedNodeId != null -> selectedNodeId = null
      else -> onNavigateBack()
    }
  }

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(colors.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    val viewportWidthPx = with(density) { maxWidth.toPx() }
    val viewportHeightPx = with(density) { maxHeight.toPx() }

    val imagePicker =
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
      ) { uri: Uri? ->
        if (uri != null) {
          scope.launch {
            pushBoardUndo()
            val worldCenter =
              DetectiveBoardGeometry.screenToWorld(
                screenX = viewportWidthPx / 2f,
                screenY = viewportHeightPx / 2f,
                panX = latestPanX,
                panY = latestPanY,
                zoom = latestZoom,
                density = densityPx,
              )
            val added =
              repository.addImageNodeFromUri(
                boardId = boardId,
                uri = uri,
                x = worldCenter.x - 115f,
                y = worldCenter.y - 115f,
                pinColorHex = preferences.defaultPinColor,
              )
            if (added != null) selectedNodeId = added.id
          }
        }
      }

    val fitAllNotes: () -> Unit = {
      val currentNodes = latestNodes
      if (currentNodes.isEmpty()) {
        panX = 0f
        panY = 0f
        zoom = 1f
      } else {
        val minX = currentNodes.minOf { positionLookup(it).x }
        val minY = currentNodes.minOf { positionLookup(it).y }
        val maxX = currentNodes.maxOf { positionLookup(it).x + sizeLookup(it).first }
        val maxY = currentNodes.maxOf { positionLookup(it).y + sizeLookup(it).second }
        val contentW = (maxX - minX).coerceAtLeast(160f)
        val contentH = (maxY - minY).coerceAtLeast(160f)
        val pad = 120f
        val targetZoom =
          minOf(
            (viewportWidthPx - pad) / (contentW * densityPx),
            (viewportHeightPx - pad * 1.6f) / (contentH * densityPx),
          ).coerceIn(0.4f, 1.4f)
        val centerX = (minX + maxX) / 2f * densityPx
        val centerY = (minY + maxY) / 2f * densityPx
        zoom = targetZoom
        panX = viewportWidthPx / 2f - centerX * targetZoom
        panY = viewportHeightPx / 2f - centerY * targetZoom
      }
    }

    val addNoteCard: (Boolean) -> Unit = { isQuick ->
      scope.launch {
        pushBoardUndo()
        val worldCenter =
          DetectiveBoardGeometry.screenToWorld(
            screenX = viewportWidthPx / 2f,
            screenY = viewportHeightPx / 2f,
            panX = latestPanX,
            panY = latestPanY,
            zoom = latestZoom,
            density = densityPx,
          )
        val w = if (isQuick) 190f else 240f
        val h = if (isQuick) 125f else 160f
        val newNode =
          DetectiveNodeEntity(
            id = UUID.randomUUID().toString(),
            boardId = boardId,
            type = if (isQuick) "QUICK" else "TEXT",
            title = if (isQuick) "Quick Idea" else "New Observation",
            body = if (isQuick) "Tap to jot down a fast clue..." else "Tap Edit to add investigation notes.",
            category = if (isQuick) "Clue" else "Note",
            pinColorHex = preferences.defaultPinColor,
            x = worldCenter.x - w / 2f,
            y = worldCenter.y - h / 2f,
            width = w,
            height = h,
          )
        repository.saveNode(newNode)
        selectedNodeId = newNode.id
      }
    }

    // INFINITE INTERACTIVE CANVAS LAYER
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .testTag("detective_canvas_surface")
          .pointerInput(boardId) {
            detectTransformGestures { centroid, pan, gestureZoom, _ ->
              val oldZoom = latestZoom
              val newZoom = (oldZoom * gestureZoom).coerceIn(0.35f, 2.5f)
              val zoomRatio = newZoom / oldZoom
              panX = centroid.x - (centroid.x - latestPanX) * zoomRatio + pan.x
              panY = centroid.y - (centroid.y - latestPanY) * zoomRatio + pan.y
              zoom = newZoom
            }
          }
          .pointerInput(boardId) {
            detectTapGestures { tapOffset ->
              val nodeMap = latestNodes.associateBy { it.id }
              val tappedConn =
                DetectiveBoardGeometry.findTappedConnection(
                  tapScreen = tapOffset,
                  connections = latestConnections,
                  nodeMap = nodeMap,
                  positionFor = positionLookup,
                  sizeFor = sizeLookup,
                  panX = latestPanX,
                  panY = latestPanY,
                  zoom = latestZoom,
                  density = densityPx,
                  hitRadiusPx = 28.dp.toPx(),
                )
              if (tappedConn != null) {
                editingConnection = tappedConn
              } else {
                selectedNodeId = null
                connectingFromId = null
                isConnectMode = false
              }
            }
          }
    ) {
      // LAYER 1 (BEHIND ALL CARDS): Dotted Grid + Persisted Threads + Live Drag Preview Thread
      Canvas(modifier = Modifier.fillMaxSize().zIndex(0f)) {
        if (preferences.gridVisible) {
          val spacing = 32.dp.toPx() * zoom
          if (spacing >= 10f) {
            val startX = ((panX % spacing) + spacing) % spacing
            val startY = ((panY % spacing) + spacing) % spacing
            var gx = startX
            while (gx < size.width) {
              var gy = startY
              while (gy < size.height) {
                drawCircle(
                  color = colors.canvasGrid,
                  radius = (1.4f * zoom).coerceIn(1f, 2.5f).dp.toPx() / density.density,
                  center = Offset(gx, gy),
                )
                gy += spacing
              }
              gx += spacing
            }
          }
        }

        val nodeMap = nodes.associateBy { it.id }
        connections.forEach { conn ->
          val from = nodeMap[conn.fromNodeId] ?: return@forEach
          val to = nodeMap[conn.toNodeId] ?: return@forEach
          val fromAnchorWorld =
            DetectiveBoardGeometry.computeNodeAnchorWorld(
              node = effectiveNodeLookup(from),
              position = positionLookup(from),
              size = sizeLookup(from),
            )
          val toAnchorWorld =
            DetectiveBoardGeometry.computeNodeAnchorWorld(
              node = effectiveNodeLookup(to),
              position = positionLookup(to),
              size = sizeLookup(to),
            )
          val start =
            DetectiveBoardGeometry.worldToScreen(
              fromAnchorWorld.x,
              fromAnchorWorld.y,
              panX,
              panY,
              zoom,
              densityPx,
            )
          val end =
            DetectiveBoardGeometry.worldToScreen(
              toAnchorWorld.x,
              toAnchorWorld.y,
              panX,
              panY,
              zoom,
              densityPx,
            )

          val threadColor = DetectiveColorPresets.parseHex(conn.colorHex, colors.primaryAccent)
          val strokeWidth = (conn.thickness * zoom).coerceIn(1.5f, 14f).dp.toPx() / density.density
          val effect =
            if (conn.lineStyle == "DASHED") {
              PathEffect.dashPathEffect(floatArrayOf(18f * zoom, 12f * zoom), 0f)
            } else {
              null
            }

          val path =
            Path().apply {
              moveTo(start.x, start.y)
              if (conn.curveStyle == "CURVED") {
                val dx = (end.x - start.x) * 0.3f
                val sag = 45f * zoom
                cubicTo(start.x + dx, start.y + sag, end.x - dx, end.y + sag, end.x, end.y)
              } else {
                lineTo(end.x, end.y)
              }
            }

          drawPath(
            path = path,
            color = threadColor.copy(alpha = 0.24f),
            style = Stroke(width = strokeWidth * 2.2f, cap = StrokeCap.Round),
          )
          drawPath(
            path = path,
            color = threadColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, pathEffect = effect),
          )
        }

        val dragSource = dragThreadSourceId?.let { nodeMap[it] }
        val dragEnd = dragThreadPointerScreen
        if (dragSource != null && dragEnd != null) {
          val srcAnchorWorld =
            DetectiveBoardGeometry.computeNodeAnchorWorld(
              node = effectiveNodeLookup(dragSource),
              position = positionLookup(dragSource),
              size = sizeLookup(dragSource),
            )
          val start =
            DetectiveBoardGeometry.worldToScreen(
              srcAnchorWorld.x,
              srcAnchorWorld.y,
              panX,
              panY,
              zoom,
              densityPx,
            )
          val previewColor = DetectiveColorPresets.parseHex(preferences.defaultThreadColor, colors.primaryAccent)
          drawLine(
            color = previewColor.copy(alpha = 0.35f),
            start = start,
            end = dragEnd,
            strokeWidth = 7f,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = previewColor,
            start = start,
            end = dragEnd,
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
          )
        }
      }

      // LAYER 2: Persistent Detective Note Cards (independent of selection state)
      nodes.forEachIndexed { index, node ->
        key(node.id) {
          DetectiveCardItem(
            node = node,
            index = index,
            position = positionLookup(node),
            cardSize = sizeLookup(node),
            pinFraction = pinFractionLookup(node),
            panX = panX,
            panY = panY,
            zoom = zoom,
            isSelected = selectedNodeId == node.id,
            isLinkSource = connectingFromId == node.id || dragThreadSourceId == node.id,
            isHoveredTarget = hoveredTargetNodeId == node.id,
            onTap = { n ->
              val sourceId = latestConnectingFromId
              when {
                sourceId != null && sourceId != n.id -> {
                  scope.launch {
                    pushBoardUndo()
                    repository.createConnectionIfAbsent(
                      DetectiveConnectionEntity(
                        boardId = boardId,
                        fromNodeId = sourceId,
                        toNodeId = n.id,
                        colorHex = preferences.defaultThreadColor,
                      )
                    )
                    connectingFromId = null
                    isConnectMode = false
                    selectedNodeId = n.id
                  }
                }
                latestIsConnectMode -> {
                  connectingFromId = n.id
                  isConnectMode = false
                  selectedNodeId = n.id
                }
                else -> selectedNodeId = n.id
              }
            },
            onDoubleTap = { n -> editingNode = n },
            onDragStart = { n ->
              selectedNodeId = n.id
              activeDragIds[n.id] = true
              livePositions[n.id] = livePositions[n.id] ?: Offset(n.x, n.y)
            },
            onDragDelta = { n, dragAmount ->
              val cur = livePositions[n.id] ?: Offset(n.x, n.y)
              val scale = (densityPx * latestZoom).coerceAtLeast(0.01f)
              livePositions[n.id] = Offset(cur.x + dragAmount.x / scale, cur.y + dragAmount.y / scale)
            },
            onDragEnd = { n ->
              activeDragIds.remove(n.id)
              val finalPos = livePositions[n.id]
              if (finalPos != null) {
                scope.launch {
                  pushBoardUndo()
                  repository.saveNode(n.copy(x = finalPos.x, y = finalPos.y))
                }
              }
            },
            onDragCancel = { n ->
              activeDragIds.remove(n.id)
              livePositions.remove(n.id)
            },
            onPinDragStart = { n ->
              activeDragIds["pin_${n.id}"] = true
              livePinFractions[n.id] = livePinFractions[n.id] ?: Offset(n.pinXFraction, n.pinYFraction)
            },
            onPinDragDelta = { n, dragAmount ->
              val sz = sizeLookup(n)
              val cur = livePinFractions[n.id] ?: Offset(n.pinXFraction, n.pinYFraction)
              val wPx = (sz.first * densityPx * latestZoom).coerceAtLeast(1f)
              val hPx = (sz.second * densityPx * latestZoom).coerceAtLeast(1f)
              livePinFractions[n.id] =
                Offset(
                  (cur.x + dragAmount.x / wPx).coerceIn(0.08f, 0.92f),
                  (cur.y + dragAmount.y / hPx).coerceIn(0.05f, 0.92f),
                )
            },
            onPinDragEnd = { n ->
              activeDragIds.remove("pin_${n.id}")
              val finalFrac = livePinFractions[n.id]
              if (finalFrac != null) {
                scope.launch {
                  pushBoardUndo()
                  repository.saveNode(n.copy(pinXFraction = finalFrac.x, pinYFraction = finalFrac.y))
                }
              }
            },
            onPinDragCancel = { n ->
              activeDragIds.remove("pin_${n.id}")
              livePinFractions.remove(n.id)
            },
            onResizeStart = { n ->
              activeDragIds["size_${n.id}"] = true
              liveSizes[n.id] = liveSizes[n.id] ?: (n.width to n.height)
            },
            onResizeDelta = { n, dragAmount ->
              val cur = liveSizes[n.id] ?: (n.width to n.height)
              val scale = (densityPx * latestZoom).coerceAtLeast(0.01f)
              liveSizes[n.id] =
                (cur.first + dragAmount.x / scale).coerceIn(160f, 440f) to
                  (cur.second + dragAmount.y / scale).coerceIn(100f, 400f)
            },
            onResizeEnd = { n ->
              activeDragIds.remove("size_${n.id}")
              val sz = liveSizes[n.id]
              if (sz != null) {
                scope.launch {
                  pushBoardUndo()
                  repository.saveNode(n.copy(width = sz.first, height = sz.second))
                }
              }
            },
            onResizeCancel = { n ->
              activeDragIds.remove("size_${n.id}")
              liveSizes.remove(n.id)
            },
            onConnectDragStart = { n, screenStart ->
              dragThreadSourceId = n.id
              dragThreadPointerScreen = screenStart
            },
            onConnectDragDelta = { dragAmount ->
              val cur = dragThreadPointerScreen
              if (cur != null) {
                val next = Offset(cur.x + dragAmount.x, cur.y + dragAmount.y)
                dragThreadPointerScreen = next
                val target =
                  DetectiveBoardGeometry.findNodeAtScreenPoint(
                    screenPoint = next,
                    nodes = latestNodes,
                    excludeNodeId = dragThreadSourceId,
                    positionFor = positionLookup,
                    sizeFor = sizeLookup,
                    panX = latestPanX,
                    panY = latestPanY,
                    zoom = latestZoom,
                    density = densityPx,
                  )
                hoveredTargetNodeId = target?.id
              }
            },
            onConnectDragEnd = {
              val srcId = dragThreadSourceId
              val endPt = dragThreadPointerScreen
              val target =
                if (srcId != null && endPt != null) {
                  DetectiveBoardGeometry.findNodeAtScreenPoint(
                    screenPoint = endPt,
                    nodes = latestNodes,
                    excludeNodeId = srcId,
                    positionFor = positionLookup,
                    sizeFor = sizeLookup,
                    panX = latestPanX,
                    panY = latestPanY,
                    zoom = latestZoom,
                    density = densityPx,
                  )
                } else {
                  null
                }
              if (srcId != null && target != null && target.id != srcId) {
                scope.launch {
                  pushBoardUndo()
                  repository.createConnectionIfAbsent(
                    DetectiveConnectionEntity(
                      boardId = boardId,
                      fromNodeId = srcId,
                      toNodeId = target.id,
                      colorHex = preferences.defaultThreadColor,
                    )
                  )
                  selectedNodeId = target.id
                }
              }
              dragThreadSourceId = null
              dragThreadPointerScreen = null
              hoveredTargetNodeId = null
            },
            onConnectDragCancel = {
              dragThreadSourceId = null
              dragThreadPointerScreen = null
              hoveredTargetNodeId = null
            },
          )
        }
      }

      // LAYER 3: Thread Relationship Label Pills
      val nodeMap = nodes.associateBy { it.id }
      connections.forEach { conn ->
        val from = nodeMap[conn.fromNodeId]
        val to = nodeMap[conn.toNodeId]
        if (from != null && to != null) {
          key(conn.id) {
            val fromAnchor =
              DetectiveBoardGeometry.computeNodeAnchorWorld(
                effectiveNodeLookup(from),
                positionLookup(from),
                sizeLookup(from),
              )
            val toAnchor =
              DetectiveBoardGeometry.computeNodeAnchorWorld(
                effectiveNodeLookup(to),
                positionLookup(to),
                sizeLookup(to),
              )
            val start =
              DetectiveBoardGeometry.worldToScreen(
                fromAnchor.x,
                fromAnchor.y,
                panX,
                panY,
                zoom,
                densityPx,
              )
            val end =
              DetectiveBoardGeometry.worldToScreen(
                toAnchor.x,
                toAnchor.y,
                panX,
                panY,
                zoom,
                densityPx,
              )
            val mid =
              DetectiveBoardGeometry.computeConnectionMidpointScreen(
                start = start,
                end = end,
                curveStyle = conn.curveStyle,
                zoom = zoom,
              )
            val threadColor = DetectiveColorPresets.parseHex(conn.colorHex, colors.primaryAccent)

            Box(
              modifier =
                Modifier
                  .zIndex(5f)
                  .offset { IntOffset((mid.x - 16).roundToInt(), (mid.y - 12).roundToInt()) }
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.card.copy(alpha = 0.94f))
                  .border(1.dp, threadColor, RoundedCornerShape(12.dp))
                  .clickable { editingConnection = conn }
                  .padding(horizontal = 8.dp, vertical = 2.dp)
                  .testTag("thread_pill_${conn.id}")
            ) {
              Text(
                text = conn.label.ifBlank { "•" },
                style = MaterialTheme.typography.labelSmall,
                color = threadColor,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // MINIMAL TOP FLOATING TOOLBAR
    Row(
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier =
          Modifier
            .weight(1f, fill = false)
            .padding(end = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card.copy(alpha = 0.92f))
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onNavigateBack,
          modifier = Modifier.size(42.dp).testTag("board_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
        }
        Text(
          text = board?.name ?: "Board",
          style = MaterialTheme.typography.titleSmall,
          color = colors.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(end = 10.dp).clickable { showRenameBoardDialog = true },
        )
      }

      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card.copy(alpha = 0.92f))
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { addNoteCard(false) },
          modifier = Modifier.size(40.dp).testTag("board_add_note_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Add Note", tint = colors.primaryAccent)
        }
        IconButton(
          onClick = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.size(40.dp).testTag("board_add_image_button"),
        ) {
          Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Add Image", tint = colors.secondaryAccent)
        }
        IconButton(
          onClick = {
            if (connectingFromId != null || isConnectMode) {
              connectingFromId = null
              isConnectMode = false
            } else if (selectedNodeId != null) {
              connectingFromId = selectedNodeId
            } else {
              isConnectMode = true
            }
          },
          modifier = Modifier.size(40.dp).testTag("board_connect_notes_button"),
        ) {
          Icon(
            Icons.Rounded.Hub,
            contentDescription = "Connect Notes",
            tint =
              if (connectingFromId != null || isConnectMode) colors.secondaryAccent
              else colors.primaryText,
          )
        }
        IconButton(
          onClick = {
            val prev = undoStack.removeLastOrNull() ?: return@IconButton
            redoStack.add(BoardCanvasSnapshot(latestNodes, latestConnections))
            scope.launch { repository.replaceBoardSnapshot(boardId, prev.nodes, prev.connections) }
          },
          enabled = undoStack.isNotEmpty(),
          modifier = Modifier.size(38.dp).testTag("board_undo_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Rounded.Undo,
            contentDescription = "Undo",
            tint = if (undoStack.isNotEmpty()) colors.primaryText else colors.mutedText.copy(alpha = 0.35f),
          )
        }
        IconButton(
          onClick = {
            val next = redoStack.removeLastOrNull() ?: return@IconButton
            undoStack.add(BoardCanvasSnapshot(latestNodes, latestConnections))
            scope.launch { repository.replaceBoardSnapshot(boardId, next.nodes, next.connections) }
          },
          enabled = redoStack.isNotEmpty(),
          modifier = Modifier.size(38.dp).testTag("board_redo_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Rounded.Redo,
            contentDescription = "Redo",
            tint = if (redoStack.isNotEmpty()) colors.primaryText else colors.mutedText.copy(alpha = 0.35f),
          )
        }
        Box {
          IconButton(
            onClick = { showMoreMenu = true },
            modifier = Modifier.size(40.dp).testTag("board_more_button"),
          ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = colors.primaryText)
          }
          DropdownMenu(
            expanded = showMoreMenu,
            onDismissRequest = { showMoreMenu = false },
            containerColor = colors.card,
          ) {
            DropdownMenuItem(
              text = { Text("Add Quick Note", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.Bolt, null, tint = colors.secondaryAccent) },
              onClick = {
                showMoreMenu = false
                addNoteCard(true)
              },
            )
            DropdownMenuItem(
              text = { Text("Case Information", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, tint = colors.primaryAccent) },
              onClick = {
                showMoreMenu = false
                showCaseInfoDialog = true
              },
            )
            DropdownMenuItem(
              text = { Text("Investigation Timeline", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.Timeline, null, tint = colors.secondaryAccent) },
              onClick = {
                showMoreMenu = false
                showTimelineDialog = true
              },
            )
            DropdownMenuItem(
              text = { Text("Evidence Gallery", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null, tint = colors.primaryText) },
              onClick = {
                showMoreMenu = false
                showEvidenceDialog = true
              },
            )
            DropdownMenuItem(
              text = { Text("Fit All Notes", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.FitScreen, null, tint = colors.primaryText) },
              onClick = {
                showMoreMenu = false
                fitAllNotes()
              },
            )
            DropdownMenuItem(
              text = { Text("Reset Position", color = colors.primaryText) },
              leadingIcon = { Icon(Icons.Rounded.Refresh, null, tint = colors.primaryText) },
              onClick = {
                showMoreMenu = false
                panX = 0f
                panY = 0f
                zoom = 1f
              },
            )
          }
        }
      }
    }

    if (connectingFromId != null || isConnectMode) {
      Row(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .padding(top = 68.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.primaryAccent)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text =
            if (isConnectMode) "Tap first note to start thread"
            else "Tap another note to connect thread",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
        )
        TextButton(
          onClick = {
            connectingFromId = null
            isConnectMode = false
          }
        ) {
          Text("Cancel", color = Color.White, fontWeight = FontWeight.Bold)
        }
      }
    }

    val selectedNode = nodes.firstOrNull { it.id == selectedNodeId }
    if (selectedNode != null && connectingFromId == null && dragThreadSourceId == null) {
      Row(
        modifier =
          Modifier
            .align(Alignment.BottomStart)
            .padding(start = 12.dp, bottom = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card.copy(alpha = 0.96f))
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        IconButton(
          onClick = { editingNode = selectedNode },
          modifier = Modifier.size(40.dp).testTag("node_edit_button"),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = "Edit note", tint = colors.primaryText)
        }
        IconButton(
          onClick = { customizingPinNode = selectedNode },
          modifier = Modifier.size(40.dp).testTag("node_pin_button"),
        ) {
          Icon(
            Icons.Rounded.PushPin,
            contentDescription = "Customize pin",
            tint = if (selectedNode.isPinned) colors.secondaryAccent else colors.mutedText,
          )
        }
        IconButton(
          onClick = { connectingFromId = selectedNode.id },
          modifier = Modifier.size(40.dp).testTag("node_connect_button"),
        ) {
          Icon(Icons.Rounded.Hub, contentDescription = "Connect thread", tint = colors.primaryAccent)
        }
        IconButton(
          onClick = {
            scope.launch {
              pushBoardUndo()
              val copyPath = repository.mediaHelper.copyExistingMedia(selectedNode.imagePath)
              val dup =
                selectedNode.copy(
                  id = UUID.randomUUID().toString(),
                  imagePath = copyPath,
                  x = selectedNode.x + 36f,
                  y = selectedNode.y + 36f,
                )
              repository.saveNode(dup)
              selectedNodeId = dup.id
            }
          },
          modifier = Modifier.size(40.dp).testTag("node_duplicate_button"),
        ) {
          Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate note", tint = colors.primaryText)
        }
        IconButton(
          onClick = { nodeToDelete = selectedNode },
          modifier = Modifier.size(40.dp).testTag("node_delete_button"),
        ) {
          Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = InkoraDanger)
        }
        IconButton(
          onClick = { selectedNodeId = null },
          modifier = Modifier.size(36.dp).testTag("node_deselect_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Deselect", tint = colors.mutedText)
        }
      }
    }

    // SMALL BOTTOM-RIGHT ZOOM & FIT CONTROLS
    Row(
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 12.dp, bottom = 14.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(colors.card.copy(alpha = 0.92f))
          .border(1.dp, colors.border, RoundedCornerShape(16.dp))
          .padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = { zoom = (zoom * 1.2f).coerceIn(0.35f, 2.5f) },
        modifier = Modifier.size(40.dp).testTag("board_zoom_in_button"),
      ) {
        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = colors.primaryText)
      }
      IconButton(
        onClick = { zoom = (zoom / 1.2f).coerceIn(0.35f, 2.5f) },
        modifier = Modifier.size(40.dp).testTag("board_zoom_out_button"),
      ) {
        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = colors.primaryText)
      }
      IconButton(
        onClick = fitAllNotes,
        modifier = Modifier.size(40.dp).testTag("board_fit_screen_button"),
      ) {
        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Fit to screen", tint = colors.secondaryAccent)
      }
    }
  }

  editingNode?.let { target ->
    EditDetectiveNodeDialog(
      node = target,
      onSave = { updated ->
        scope.launch {
          pushBoardUndo()
          repository.saveNode(updated)
        }
        editingNode = null
      },
      onDismiss = { editingNode = null },
    )
  }

  customizingPinNode?.let { target ->
    CustomizePinDialog(
      node = target,
      onSave = { updated ->
        scope.launch {
          pushBoardUndo()
          repository.saveNode(updated)
        }
        customizingPinNode = null
      },
      onDismiss = { customizingPinNode = null },
    )
  }

  editingConnection?.let { target ->
    EditConnectionDialog(
      connection = target,
      onSave = { updated ->
        scope.launch {
          pushBoardUndo()
          repository.saveConnection(updated)
        }
        editingConnection = null
      },
      onDelete = {
        scope.launch {
          pushBoardUndo()
          repository.deleteConnection(target.id)
        }
        editingConnection = null
      },
      onDismiss = { editingConnection = null },
    )
  }

  nodeToDelete?.let { target ->
    ConfirmDeleteDialog(
      title = "Delete Card?",
      message = "Remove \"${target.title.ifBlank { "this card" }}\" and its connected threads?",
      onConfirm = {
        scope.launch {
          pushBoardUndo()
          repository.deleteNodeAndConnections(target.id, target.imagePath)
        }
        if (selectedNodeId == target.id) selectedNodeId = null
        nodeToDelete = null
      },
      onDismiss = { nodeToDelete = null },
    )
  }

  if (showRenameBoardDialog) {
    board?.let { b ->
      TextInputDialog(
        title = "Rename Board",
        initialValue = b.name,
        placeholder = "Investigation board name",
        onConfirm = { newName ->
          scope.launch { repository.saveBoard(b.copy(name = newName.trim().ifBlank { b.name })) }
          showRenameBoardDialog = false
        },
        onDismiss = { showRenameBoardDialog = false },
      )
    }
  }

  if (showCaseInfoDialog) {
    board?.let { b ->
      CaseDetailsDialog(
        board = b,
        onSave = { updated ->
          scope.launch { repository.saveBoard(updated) }
          showCaseInfoDialog = false
        },
        onDismiss = { showCaseInfoDialog = false },
      )
    }
  }

  if (showTimelineDialog) {
    InvestigationTimelineDialog(
      boardId = boardId,
      entries = timelineEntries,
      onSaveEntry = { entry -> scope.launch { repository.saveTimelineEntry(entry) } },
      onDeleteEntry = { id -> scope.launch { repository.deleteTimelineEntry(id) } },
      onDismiss = { showTimelineDialog = false },
    )
  }

  if (showEvidenceDialog) {
    EvidenceAttachmentsDialog(
      nodes = nodes,
      onFocusNode = { target ->
        selectedNodeId = target.id
        panX = 120f - target.x * densityPx * zoom
        panY = 200f - target.y * densityPx * zoom
        showEvidenceDialog = false
      },
      onDismiss = { showEvidenceDialog = false },
    )
  }
}
