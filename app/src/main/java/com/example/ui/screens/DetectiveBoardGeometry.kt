package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import com.example.data.local.DetectiveConnectionEntity
import com.example.data.local.DetectiveNodeEntity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object DetectiveBoardGeometry {
  fun worldToScreen(
    worldX: Float,
    worldY: Float,
    panX: Float,
    panY: Float,
    zoom: Float,
    density: Float,
  ): Offset = Offset(worldX * density * zoom + panX, worldY * density * zoom + panY)

  fun screenToWorld(
    screenX: Float,
    screenY: Float,
    panX: Float,
    panY: Float,
    zoom: Float,
    density: Float,
  ): Offset {
    val scale = (density * zoom).coerceAtLeast(0.01f)
    return Offset((screenX - panX) / scale, (screenY - panY) / scale)
  }

  /**
   * Computes the exact world coordinates of a node's thread attachment point (its pin if enabled,
   * or top-center if unpinned), accounting for card dimensions and card rotation around center.
   */
  fun computeNodeAnchorWorld(
    node: DetectiveNodeEntity,
    position: Offset,
    size: Pair<Float, Float>,
  ): Offset {
    val w = size.first
    val h = size.second
    val anchorFracX = if (node.isPinned) node.pinXFraction.coerceIn(0.08f, 0.92f) else 0.5f
    val anchorFracY = if (node.isPinned) node.pinYFraction.coerceIn(0.05f, 0.92f) else 0.08f

    val localX = w * anchorFracX
    val localY = h * anchorFracY
    val cx = w / 2f
    val cy = h / 2f

    val dx = localX - cx
    val dy = localY - cy
    val rad = node.rotation * (PI.toFloat() / 180f)
    val cosA = cos(rad)
    val sinA = sin(rad)

    val rotX = dx * cosA - dy * sinA + cx
    val rotY = dx * sinA + dy * cosA + cy
    return Offset(position.x + rotX, position.y + rotY)
  }

  /** Computes the midpoint of a thread in screen coordinates (matching the curved or straight path). */
  fun computeConnectionMidpointScreen(
    start: Offset,
    end: Offset,
    curveStyle: String,
    zoom: Float,
  ): Offset {
    if (curveStyle != "CURVED") {
      return Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    }
    // Evaluate cubic Bezier at t = 0.5
    val dx = (end.x - start.x) * 0.3f
    val sag = 45f * zoom
    val c1 = Offset(start.x + dx, start.y + sag)
    val c2 = Offset(end.x - dx, end.y + sag)
    val x = 0.125f * start.x + 0.375f * c1.x + 0.375f * c2.x + 0.125f * end.x
    val y = 0.125f * start.y + 0.375f * c1.y + 0.375f * c2.y + 0.125f * end.y
    return Offset(x, y)
  }

  /** Hit-tests anywhere along a straight or curved thread path in screen space. */
  fun findTappedConnection(
    tapScreen: Offset,
    connections: List<DetectiveConnectionEntity>,
    nodeMap: Map<String, DetectiveNodeEntity>,
    positionFor: (DetectiveNodeEntity) -> Offset,
    sizeFor: (DetectiveNodeEntity) -> Pair<Float, Float>,
    panX: Float,
    panY: Float,
    zoom: Float,
    density: Float,
    hitRadiusPx: Float,
  ): DetectiveConnectionEntity? {
    for (conn in connections) {
      val from = nodeMap[conn.fromNodeId] ?: continue
      val to = nodeMap[conn.toNodeId] ?: continue
      val aWorld = computeNodeAnchorWorld(from, positionFor(from), sizeFor(from))
      val bWorld = computeNodeAnchorWorld(to, positionFor(to), sizeFor(to))
      val a = worldToScreen(aWorld.x, aWorld.y, panX, panY, zoom, density)
      val b = worldToScreen(bWorld.x, bWorld.y, panX, panY, zoom, density)

      if (conn.curveStyle == "CURVED") {
        val dx = (b.x - a.x) * 0.3f
        val sag = 45f * zoom
        val c1 = Offset(a.x + dx, a.y + sag)
        val c2 = Offset(b.x - dx, b.y + sag)
        var prev = a
        val steps = 16
        for (i in 1..steps) {
          val t = i.toFloat() / steps
          val u = 1f - t
          val pt =
            Offset(
              u * u * u * a.x + 3 * u * u * t * c1.x + 3 * u * t * t * c2.x + t * t * t * b.x,
              u * u * u * a.y + 3 * u * u * t * c1.y + 3 * u * t * t * c2.y + t * t * t * b.y,
            )
          if (distancePointToSegment(tapScreen, prev, pt) <= hitRadiusPx) {
            return conn
          }
          prev = pt
        }
      } else {
        if (distancePointToSegment(tapScreen, a, b) <= hitRadiusPx) {
          return conn
        }
      }
    }
    return null
  }

  fun distancePointToSegment(p: Offset, a: Offset, b: Offset): Float {
    val abX = b.x - a.x
    val abY = b.y - a.y
    val lenSq = abX * abX + abY * abY
    if (lenSq <= 0.0001f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * abX + (p.y - a.y) * abY) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * abX
    val projY = a.y + t * abY
    return hypot(p.x - projX, p.y - projY)
  }

  /** Hit-tests whether a screen point falls inside a node's rotated bounding box. */
  fun findNodeAtScreenPoint(
    screenPoint: Offset,
    nodes: List<DetectiveNodeEntity>,
    excludeNodeId: String?,
    positionFor: (DetectiveNodeEntity) -> Offset,
    sizeFor: (DetectiveNodeEntity) -> Pair<Float, Float>,
    panX: Float,
    panY: Float,
    zoom: Float,
    density: Float,
  ): DetectiveNodeEntity? {
    val worldPt = screenToWorld(screenPoint.x, screenPoint.y, panX, panY, zoom, density)
    // Check reverse order (topmost card first)
    for (node in nodes.asReversed()) {
      if (node.id == excludeNodeId) continue
      val pos = positionFor(node)
      val size = sizeFor(node)
      val cx = pos.x + size.first / 2f
      val cy = pos.y + size.second / 2f
      val dx = worldPt.x - cx
      val dy = worldPt.y - cy
      val rad = -node.rotation * (PI.toFloat() / 180f)
      val localX = dx * cos(rad) - dy * sin(rad) + size.first / 2f
      val localY = dx * sin(rad) + dy * cos(rad) + size.second / 2f
      if (localX in 0f..size.first && localY in 0f..size.second) {
        return node
      }
    }
    return null
  }
}
