package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.data.local.DetectiveNodeEntity
import com.example.ui.theme.DetectiveColorPresets
import com.example.ui.theme.InkoraTheme
import com.example.ui.theme.NoteColorOption
import java.io.File
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DetectiveCardItem(
  node: DetectiveNodeEntity,
  index: Int,
  position: Offset,
  cardSize: Pair<Float, Float>,
  pinFraction: Offset,
  panX: Float,
  panY: Float,
  zoom: Float,
  isSelected: Boolean,
  isLinkSource: Boolean,
  isHoveredTarget: Boolean,
  onTap: (DetectiveNodeEntity) -> Unit,
  onDoubleTap: (DetectiveNodeEntity) -> Unit,
  onDragStart: (DetectiveNodeEntity) -> Unit,
  onDragDelta: (DetectiveNodeEntity, Offset) -> Unit,
  onDragEnd: (DetectiveNodeEntity) -> Unit,
  onDragCancel: (DetectiveNodeEntity) -> Unit,
  onPinDragStart: (DetectiveNodeEntity) -> Unit,
  onPinDragDelta: (DetectiveNodeEntity, Offset) -> Unit,
  onPinDragEnd: (DetectiveNodeEntity) -> Unit,
  onPinDragCancel: (DetectiveNodeEntity) -> Unit,
  onResizeStart: (DetectiveNodeEntity) -> Unit,
  onResizeDelta: (DetectiveNodeEntity, Offset) -> Unit,
  onResizeEnd: (DetectiveNodeEntity) -> Unit,
  onResizeCancel: (DetectiveNodeEntity) -> Unit,
  onConnectDragStart: (DetectiveNodeEntity, Offset) -> Unit,
  onConnectDragDelta: (Offset) -> Unit,
  onConnectDragEnd: () -> Unit,
  onConnectDragCancel: () -> Unit,
) {
  val colors = InkoraTheme.colors
  val density = LocalDensity.current
  val densityPx = density.density

  val currentNode by rememberUpdatedState(node)
  val latestPanX by rememberUpdatedState(panX)
  val latestPanY by rememberUpdatedState(panY)
  val latestZoom by rememberUpdatedState(zoom)
  val latestPosition by rememberUpdatedState(position)
  val latestSize by rememberUpdatedState(cardSize)

  val screenPos =
    DetectiveBoardGeometry.worldToScreen(position.x, position.y, panX, panY, zoom, densityPx)
  val cardColor = NoteColorOption.fromKey(node.colorHex).resolve(colors.isDark)
  val pinColor = DetectiveColorPresets.parseHex(node.pinColorHex, colors.secondaryAccent)
  val cardZ = if (isSelected || isHoveredTarget) 10f else 1f + (index * 0.001f)

  Box(
    modifier =
      Modifier
        .zIndex(cardZ)
        .offset { IntOffset(screenPos.x.roundToInt(), screenPos.y.roundToInt()) }
        .size(width = (cardSize.first * zoom).dp, height = (cardSize.second * zoom).dp)
        .graphicsLayer { rotationZ = node.rotation }
        .shadow(if (isSelected) 12.dp else 4.dp, RoundedCornerShape(14.dp))
        .clip(RoundedCornerShape(14.dp))
        .background(cardColor)
        .border(
          width = if (isSelected || isLinkSource || isHoveredTarget) 2.dp else 1.dp,
          color =
            when {
              isHoveredTarget -> colors.secondaryAccent
              isLinkSource -> colors.secondaryAccent
              isSelected -> colors.primaryAccent
              else -> colors.border
            },
          shape = RoundedCornerShape(14.dp),
        )
        .pointerInput(node.id) {
          detectTapGestures(
            onTap = { onTap(currentNode) },
          )
        }
        .pointerInput(node.id) {
          detectDragGestures(
            onDragStart = { onDragStart(currentNode) },
            onDrag = { change, dragAmount ->
              change.consume()
              onDragDelta(currentNode, dragAmount)
            },
            onDragEnd = { onDragEnd(currentNode) },
            onDragCancel = { onDragCancel(currentNode) },
          )
        }
        .testTag("detective_node_${node.id}")
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding((10f * zoom).coerceIn(6f, 16f).dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = node.category,
        style = MaterialTheme.typography.labelSmall,
        color = colors.secondaryAccent,
        maxLines = 1,
      )

      if (node.type == "IMAGE" && !node.imagePath.isNullOrBlank()) {
        AsyncImage(
          model = File(node.imagePath),
          contentDescription = node.caption,
          contentScale = ContentScale.Crop,
          modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(8.dp)),
        )
        if (node.caption.isNotBlank()) {
          Text(
            text = node.caption,
            style = MaterialTheme.typography.bodySmall,
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      } else {
        if (node.title.isNotBlank()) {
          Text(
            text = node.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (node.body.isNotBlank()) {
          Text(
            text = node.body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedText,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (node.isPinned) {
      val pinDp = (13f * node.pinSize * zoom).coerceIn(9f, 26f).dp
      val pinSizePx = with(density) { pinDp.toPx() }
      val cardWpx = with(density) { (cardSize.first * zoom).dp.toPx() }
      val cardHpx = with(density) { (cardSize.second * zoom).dp.toPx() }
      val pinOffsetX = (cardWpx * pinFraction.x - pinSizePx / 2f).roundToInt()
      val pinOffsetY = (cardHpx * pinFraction.y - pinSizePx / 2f).roundToInt()

      Box(
        modifier =
          Modifier
            .offset { IntOffset(pinOffsetX, pinOffsetY) }
            .then(
              if (isSelected) {
                Modifier.pointerInput(node.id) {
                  detectDragGestures(
                    onDragStart = { onPinDragStart(currentNode) },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      onPinDragDelta(currentNode, dragAmount)
                    },
                    onDragEnd = { onPinDragEnd(currentNode) },
                    onDragCancel = { onPinDragCancel(currentNode) },
                  )
                }
              } else {
                Modifier
              }
            )
            .testTag("detective_pin_${node.id}")
      ) {
        DetectivePinMarker(styleKey = node.pinStyle, color = pinColor, size = pinDp)
      }
    }

    if (isSelected) {
      // Drag-to-Connect Handle (Right Edge Center)
      Box(
        modifier =
          Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 2.dp)
            .size(28.dp)
            .clip(CircleShape)
            .background(colors.secondaryAccent)
            .border(2.dp, colors.card, CircleShape)
            .pointerInput(node.id) {
              detectDragGestures(
                onDragStart = { localOffset ->
                  val n = currentNode
                  val nPos = latestPosition
                  val nSize = latestSize
                  val nScreen =
                    DetectiveBoardGeometry.worldToScreen(
                      nPos.x,
                      nPos.y,
                      latestPanX,
                      latestPanY,
                      latestZoom,
                      densityPx,
                    )
                  val cardWpx = nSize.first * densityPx * latestZoom
                  val cardHpx = nSize.second * densityPx * latestZoom
                  val rad = n.rotation * (Math.PI.toFloat() / 180f)
                  val dx = cardWpx / 2f - 16f * densityPx
                  val handleCenterX = nScreen.x + cardWpx / 2f + dx * cos(rad)
                  val handleCenterY = nScreen.y + cardHpx / 2f + dx * sin(rad)
                  onConnectDragStart(
                    n,
                    Offset(
                      handleCenterX + (localOffset.x - 14f * densityPx),
                      handleCenterY + (localOffset.y - 14f * densityPx),
                    ),
                  )
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onConnectDragDelta(dragAmount)
                },
                onDragEnd = { onConnectDragEnd() },
                onDragCancel = { onConnectDragCancel() },
              )
            }
            .testTag("node_drag_connect_handle"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Hub,
          contentDescription = "Drag to connect thread",
          tint = colors.background,
          modifier = Modifier.size(16.dp),
        )
      }

      // Corner Resize Handle (Bottom-Right)
      Box(
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .size(26.dp)
            .clip(RoundedCornerShape(topStart = 10.dp))
            .background(colors.primaryAccent.copy(alpha = 0.88f))
            .pointerInput(node.id) {
              detectDragGestures(
                onDragStart = { onResizeStart(currentNode) },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onResizeDelta(currentNode, dragAmount)
                },
                onDragEnd = { onResizeEnd(currentNode) },
                onDragCancel = { onResizeCancel(currentNode) },
              )
            }
            .testTag("node_resize_handle"),
        contentAlignment = Alignment.Center,
      ) {
        Text("↘", color = Color.White, style = MaterialTheme.typography.labelSmall)
      }
    }
  }
}
