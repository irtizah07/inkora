package com.example.data.local

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class RichStyleType {
  BOLD,
  ITALIC,
  UNDERLINE,
  H1,
  H2,
}

@JsonClass(generateAdapter = true)
data class RichStyleSpan(
  val start: Int,
  val end: Int,
  val style: RichStyleType,
)

object RichFormattingCodec {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val listType = Types.newParameterizedType(List::class.java, RichStyleSpan::class.java)
  private val adapter = moshi.adapter<List<RichStyleSpan>>(listType)

  fun encode(spans: List<RichStyleSpan>): String =
    try {
      adapter.toJson(spans)
    } catch (_: Exception) {
      "[]"
    }

  fun decode(json: String?): List<RichStyleSpan> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
      adapter.fromJson(json).orEmpty()
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun buildStyledText(text: String, spans: List<RichStyleSpan>, baseFontSizeSp: Float): AnnotatedString {
    return buildAnnotatedString {
      append(text)
      for (span in spans) {
        val safeStart = span.start.coerceIn(0, text.length)
        val safeEnd = span.end.coerceIn(0, text.length)
        if (safeStart < safeEnd) {
          val spanStyle =
            when (span.style) {
              RichStyleType.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
              RichStyleType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
              RichStyleType.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
              RichStyleType.H1 ->
                SpanStyle(
                  fontWeight = FontWeight.Bold,
                  fontSize = (baseFontSizeSp * 1.45f).sp,
                )
              RichStyleType.H2 ->
                SpanStyle(
                  fontWeight = FontWeight.SemiBold,
                  fontSize = (baseFontSizeSp * 1.22f).sp,
                )
            }
          addStyle(spanStyle, safeStart, safeEnd)
        }
      }
    }
  }

  /** Adjust spans smoothly after a single text edit between oldText and newText. */
  fun adjustSpansForTextChange(
    oldText: String,
    newText: String,
    spans: List<RichStyleSpan>,
  ): List<RichStyleSpan> {
    if (oldText == newText || spans.isEmpty()) return spans
    var prefix = 0
    val minLen = minOf(oldText.length, newText.length)
    while (prefix < minLen && oldText[prefix] == newText[prefix]) {
      prefix++
    }
    var oldSuffix = oldText.length
    var newSuffix = newText.length
    while (
      oldSuffix > prefix &&
        newSuffix > prefix &&
        oldText[oldSuffix - 1] == newText[newSuffix - 1]
    ) {
      oldSuffix--
      newSuffix--
    }
    val delta = newText.length - oldText.length
    return spans
      .mapNotNull { span ->
        val s = span.start
        val e = span.end
        val newS =
          when {
            e <= prefix -> s
            s >= oldSuffix -> s + delta
            s <= prefix -> s
            else -> prefix
          }
        val newE =
          when {
            e <= prefix -> e
            e >= oldSuffix -> e + delta
            else -> maxOf(newS, newSuffix)
          }
        val clampedS = newS.coerceIn(0, newText.length)
        val clampedE = newE.coerceIn(0, newText.length)
        if (clampedS < clampedE) span.copy(start = clampedS, end = clampedE) else null
      }
  }

  /** Clean pasted HTML or raw text so website styling is stripped while readable structure stays intact. */
  fun sanitizePastedContent(rawText: String?, htmlText: String?): String {
    val cleaned =
      if (!htmlText.isNullOrBlank()) {
        HtmlCompat.fromHtml(htmlText, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
      } else {
        rawText.orEmpty()
      }
    return cleaned
      .replace("\r\n", "\n")
      .replace("\u00A0", " ")
      .replace(Regex("\n{3,}"), "\n\n")
      .trimEnd()
  }
}
