package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.InkoraTheme
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
  onFinishOnboarding: () -> Unit,
) {
  val colors = InkoraTheme.colors
  val pagerState = rememberPagerState(pageCount = { 4 })
  val scope = rememberCoroutineScope()

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors =
              listOf(
                colors.background,
                colors.subtleSurface,
                colors.background,
              )
          )
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Skip Row
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "INKORA",
          style = MaterialTheme.typography.labelLarge,
          color = colors.secondaryAccent,
        )
        TextButton(
          onClick = onFinishOnboarding,
          modifier = Modifier.testTag("welcome_skip_button"),
        ) {
          Text("Skip", color = colors.mutedText)
        }
      }

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 640.dp),
      ) { page ->
        when (page) {
          0 -> WelcomePageOne()
          1 -> WelcomePageTwo()
          2 -> WelcomePageThree()
          3 -> WelcomePageFour()
        }
      }

      // Indicators and Action Buttons
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          repeat(4) { index ->
            val selected = pagerState.currentPage == index
            Box(
              modifier =
                Modifier
                  .height(8.dp)
                  .width(if (selected) 24.dp else 8.dp)
                  .clip(CircleShape)
                  .background(
                    if (selected) colors.primaryAccent else colors.border
                  )
            )
          }
        }

        AnimatedContent(
          targetState = pagerState.currentPage == 3,
          transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
          label = "welcome_cta",
        ) { isLast ->
          if (isLast) {
            Button(
              onClick = onFinishOnboarding,
              colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(48.dp).testTag("welcome_get_started_button"),
            ) {
              Text("Get Started", style = MaterialTheme.typography.labelLarge)
              Spacer(Modifier.width(8.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          } else {
            OutlinedButton(
              onClick = {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(48.dp).testTag("welcome_next_button"),
            ) {
              Text("Next", color = colors.primaryText)
              Spacer(Modifier.width(6.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.primaryAccent,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WelcomePageOne() {
  val colors = InkoraTheme.colors
  Column(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier
          .size(120.dp)
          .clip(RoundedCornerShape(30.dp))
          .background(colors.card)
          .border(1.dp, colors.border, RoundedCornerShape(30.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.inkora_nib_emblem),
        contentDescription = "Inkora Emblem",
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(84.dp),
      )
    }
    Spacer(Modifier.height(28.dp))
    Text(
      text = "INKORA",
      style = MaterialTheme.typography.displayLarge,
      color = colors.primaryText,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    Text(
      text = "Your thoughts deserve a place.",
      style = MaterialTheme.typography.titleLarge,
      color = colors.secondaryAccent,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    Text(
      text = "A calm, distraction-free space for everyday writing and visual investigation.",
      style = MaterialTheme.typography.bodyLarge,
      color = colors.mutedText,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun WelcomePageTwo() {
  val colors = InkoraTheme.colors
  Column(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    // Normal Notes Preview Card
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(colors.card)
          .border(1.dp, colors.border, RoundedCornerShape(20.dp))
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Description, contentDescription = null, tint = colors.primaryAccent)
        Text(
          "Morning Architecture Notes",
          style = MaterialTheme.typography.titleMedium,
          color = colors.primaryText,
        )
      }
      Text(
        "Keep clean thoughts, rich formatting, pasted clippings, and reference photos together.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.mutedText,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.subtleSurface)
            .padding(10.dp),
      ) {
        Icon(Icons.Rounded.CheckBox, contentDescription = null, tint = colors.secondaryAccent, modifier = Modifier.size(18.dp))
        Text("Draft outline & attach reference image", style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.secondaryAccent, modifier = Modifier.size(16.dp))
        Text("2 Photos Attached • Autosaved", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
      }
    }

    Spacer(Modifier.height(28.dp))
    Text(
      text = "Write anything. Save everything.",
      style = MaterialTheme.typography.headlineMedium,
      color = colors.primaryText,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = "Fast, structured Normal Notes with instant autosave, checklists, and photo attachments.",
      style = MaterialTheme.typography.bodyMedium,
      color = colors.mutedText,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun WelcomePageThree() {
  val colors = InkoraTheme.colors
  Column(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    // Mini Detective Mode Preview Board
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .height(210.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(colors.card)
          .border(1.dp, colors.border, RoundedCornerShape(20.dp))
          .padding(12.dp)
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val dotGap = 24.dp.toPx()
        var x = 12f
        while (x < size.width) {
          var y = 12f
          while (y < size.height) {
            drawCircle(color = colors.canvasGrid, radius = 1.5.dp.toPx(), center = Offset(x, y))
            y += dotGap
          }
          x += dotGap
        }
        val p1 = Offset(size.width * 0.24f, size.height * 0.30f)
        val p2 = Offset(size.width * 0.76f, size.height * 0.34f)
        val p3 = Offset(size.width * 0.50f, size.height * 0.78f)
        val path1 =
          Path().apply {
            moveTo(p1.x, p1.y)
            cubicTo(size.width * 0.45f, size.height * 0.14f, size.width * 0.55f, size.height * 0.48f, p2.x, p2.y)
          }
        val path2 =
          Path().apply {
            moveTo(p1.x, p1.y)
            cubicTo(size.width * 0.20f, size.height * 0.62f, size.width * 0.35f, size.height * 0.72f, p3.x, p3.y)
          }
        drawPath(path1, color = colors.primaryAccent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path2, color = colors.secondaryAccent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
      }

      PreviewDetectiveCard(
        title = "Clue #1",
        subtitle = "Timeline match",
        pinColor = colors.primaryAccent,
        modifier = Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = 16.dp),
      )
      PreviewDetectiveCard(
        title = "Photo Ref",
        subtitle = "Station log",
        pinColor = colors.secondaryAccent,
        modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = 24.dp),
      )
      PreviewDetectiveCard(
        title = "Hypothesis",
        subtitle = "Connected link",
        pinColor = Color.White,
        modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-12).dp),
      )
    }

    Spacer(Modifier.height(28.dp))
    Text(
      text = "Connect your thoughts.",
      style = MaterialTheme.typography.headlineMedium,
      color = colors.primaryText,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = "Switch to Detective Mode to map clues, pin evidence, and link ideas across an infinite board.",
      style = MaterialTheme.typography.bodyMedium,
      color = colors.mutedText,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun PreviewDetectiveCard(
  title: String,
  subtitle: String,
  pinColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = InkoraTheme.colors
  Column(
    modifier =
      modifier
        .width(118.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(colors.subtleSurface)
        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
        .padding(10.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(pinColor))
      Text(title, style = MaterialTheme.typography.labelMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(2.dp))
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
  }
}

@Composable
private fun WelcomePageFour() {
  val colors = InkoraTheme.colors
  Column(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.inkora_nib_emblem),
      contentDescription = "Inkora",
      modifier = Modifier.size(90.dp),
    )
    Spacer(Modifier.height(24.dp))
    Text(
      text = "Your Thoughts.\nYour Space.\nYour Connections.",
      style = MaterialTheme.typography.headlineLarge,
      color = colors.primaryText,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(14.dp))
    Text(
      text = "Everything stays safely stored on your device. Ready whenever an idea strikes.",
      style = MaterialTheme.typography.bodyLarge,
      color = colors.mutedText,
      textAlign = TextAlign.Center,
    )
  }
}
