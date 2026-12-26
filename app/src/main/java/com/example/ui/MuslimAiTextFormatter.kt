package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal sealed class AiTextBlock {
    data class Heading(val text: String) : AiTextBlock()
    data class Bullet(val text: String) : AiTextBlock()
    data class Numbered(val number: String, val text: String) : AiTextBlock()
    data class Quote(val text: String) : AiTextBlock()
    data class Paragraph(val text: String) : AiTextBlock()
}

internal enum class InlineAiStyleKind {
    BOLD,
    ITALIC,
    CODE
}

internal data class InlineAiSpan(
    val start: Int,
    val end: Int,
    val kind: InlineAiStyleKind
)

internal data class StyledAiText(
    val plainText: String,
    val spans: List<InlineAiSpan>
)

private val DIVIDER_LINE_REGEX = Regex("^[\\s\\-*_=÷~•·>│┃─━]{2,}$")
private val HEADING_PREFIX_REGEX = Regex("^\\s*#{1,6}\\s+(.+?)\\s*#*$")
private val QUOTE_PREFIX_REGEX = Regex("^\\s*>+\\s?(.*)$")
private val BULLET_PREFIX_REGEX = Regex("^\\s*(?:[-*+•–—])\\s+(.+)$")
private val NUMBERED_PREFIX_REGEX = Regex("^\\s*(\\d{1,3})[.)]\\s+(.+)$")
private val LONE_BOLD_HEADER_REGEX = Regex("^\\s*\\*\\*(.+?)\\*\\*:?\\s*$")
private val INLINE_TOKEN_REGEX = Regex("(\\*\\*(.+?)\\*\\*|__(.+?)__|`([^`]+)`|\\*(?!\\s)([^*]+?)(?<!\\s)\\*)")
private val STRAY_SYMBOLS_REGEX = Regex("(?<!\\w)[#*]{2,}(?!\\w)|^#{1,6}\\s*|>{2,}")
private val DECORATIVE_DIVIDERS_REGEX = Regex("[=÷]{2,}|-{3,}|_{3,}")

/**
 * Parses model output into clean modern typography blocks while discarding
 * raw decorative markdown symbols (##, ***, ---, ===, ÷, >, etc.).
 */
internal fun parseAiResponseBlocks(rawText: String): List<AiTextBlock> {
    if (rawText.isBlank()) return emptyList()

    val lines = rawText
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .split("\n")

    val blocks = mutableListOf<AiTextBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            val joined = paragraphBuffer.joinToString(" ").trim()
            if (joined.isNotEmpty()) {
                blocks.add(AiTextBlock.Paragraph(joined))
            }
            paragraphBuffer.clear()
        }
    }

    for (rawLine in lines) {
        val cleanedLine = rawLine
            .replace(DECORATIVE_DIVIDERS_REGEX, "")
            .trimEnd()
        val trimmed = cleanedLine.trim()

        if (trimmed.isEmpty() || DIVIDER_LINE_REGEX.matches(trimmed)) {
            flushParagraph()
            continue
        }

        // Heading (#, ##, ###)
        val headingMatch = HEADING_PREFIX_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            val title = headingMatch.groupValues[1]
                .replace("**", "")
                .replace("*", "")
                .trim()
            if (title.isNotEmpty()) {
                blocks.add(AiTextBlock.Heading(title))
            }
            continue
        }

        // Standalone bold line promoted to clean section header
        val boldHeaderMatch = LONE_BOLD_HEADER_REGEX.matchEntire(trimmed)
        if (boldHeaderMatch != null && boldHeaderMatch.groupValues[1].length <= 68) {
            flushParagraph()
            val title = boldHeaderMatch.groupValues[1].trim().removeSuffix(":")
            if (title.isNotEmpty()) {
                blocks.add(AiTextBlock.Heading(title))
            }
            continue
        }

        // Blockquote (> quote)
        val quoteMatch = QUOTE_PREFIX_REGEX.matchEntire(trimmed)
        if (quoteMatch != null) {
            flushParagraph()
            val q = quoteMatch.groupValues[1].trim()
            if (q.isNotEmpty() && !DIVIDER_LINE_REGEX.matches(q)) {
                blocks.add(AiTextBlock.Quote(q))
            }
            continue
        }

        // Numbered list item (1. step)
        val numMatch = NUMBERED_PREFIX_REGEX.matchEntire(trimmed)
        if (numMatch != null) {
            flushParagraph()
            blocks.add(
                AiTextBlock.Numbered(
                    number = numMatch.groupValues[1],
                    text = numMatch.groupValues[2].trim()
                )
            )
            continue
        }

        // Bullet item (- item / * item / • item)
        val bulletMatch = BULLET_PREFIX_REGEX.matchEntire(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            blocks.add(AiTextBlock.Bullet(bulletMatch.groupValues[1].trim()))
            continue
        }

        paragraphBuffer.add(trimmed)
    }

    flushParagraph()
    return blocks
}

/**
 * Strips inline markdown syntax (**bold**, *italic*, __bold__, `code`) into
 * plain display text plus styling ranges, removing any stray raw tokens.
 */
internal fun parseInlineFormatting(raw: String): StyledAiText {
    val sanitizedInput = raw
        .replace(DECORATIVE_DIVIDERS_REGEX, "")
        .replace(STRAY_SYMBOLS_REGEX, "")
        .replace(" ÷ ", " / ")
        .trim()

    val sb = StringBuilder()
    val spans = mutableListOf<InlineAiSpan>()
    var cursor = 0

    for (match in INLINE_TOKEN_REGEX.findAll(sanitizedInput)) {
        if (match.range.first > cursor) {
            sb.append(sanitizedInput.substring(cursor, match.range.first))
        }
        val boldDoubleStar = match.groupValues[2]
        val boldUnderscore = match.groupValues[3]
        val codeToken = match.groupValues[4]
        val italicSingleStar = match.groupValues[5]

        val (content, kind) = when {
            boldDoubleStar.isNotEmpty() -> boldDoubleStar to InlineAiStyleKind.BOLD
            boldUnderscore.isNotEmpty() -> boldUnderscore to InlineAiStyleKind.BOLD
            codeToken.isNotEmpty() -> codeToken to InlineAiStyleKind.CODE
            else -> italicSingleStar to InlineAiStyleKind.ITALIC
        }

        val startIdx = sb.length
        sb.append(content)
        val endIdx = sb.length
        if (endIdx > startIdx) {
            spans.add(InlineAiSpan(start = startIdx, end = endIdx, kind = kind))
        }
        cursor = match.range.last + 1
    }

    if (cursor < sanitizedInput.length) {
        sb.append(sanitizedInput.substring(cursor))
    }

    // Final sweep removing any leftover unpaired formatting asterisks/hashes/backticks
    val finalText = sb.toString()
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .replace(Regex("(?<=\\s)\\*(?=\\s|$)|^\\*+"), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

    // Adjust spans safely to stay inside finalText bounds if minor cleanup shortened string
    val clampedSpans = if (finalText.length == sb.length) {
        spans
    } else {
        spans.mapNotNull { span ->
            val s = span.start.coerceIn(0, finalText.length)
            val e = span.end.coerceIn(s, finalText.length)
            if (e > s) span.copy(start = s, end = e) else null
        }
    }

    return StyledAiText(plainText = finalText, spans = clampedSpans)
}

private fun StyledAiText.toAnnotatedString(accentColor: Color): AnnotatedString = buildAnnotatedString {
    append(plainText)
    spans.forEach { span ->
        if (span.start in 0..plainText.length && span.end in span.start..plainText.length) {
            when (span.kind) {
                InlineAiStyleKind.BOLD -> addStyle(
                    style = SpanStyle(fontWeight = FontWeight.SemiBold),
                    start = span.start,
                    end = span.end
                )
                InlineAiStyleKind.ITALIC -> addStyle(
                    style = SpanStyle(fontStyle = FontStyle.Italic),
                    start = span.start,
                    end = span.end
                )
                InlineAiStyleKind.CODE -> addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Medium,
                        color = accentColor
                    ),
                    start = span.start,
                    end = span.end
                )
            }
        }
    }
}

/**
 * Clean, modern conversational typography renderer for Muslim AI replies.
 * Zero raw markdown characters (##, ***, >, ===, ÷) are ever displayed.
 */
@Composable
fun ModernAiRichText(
    text: String,
    textColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val blocks = remember(text) { parseAiResponseBlocks(text) }
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.5.sp,
        lineHeight = 22.5.sp
    )

    if (blocks.isEmpty()) {
        val fallback = remember(text) { parseInlineFormatting(text) }
        Text(
            text = fallback.toAnnotatedString(accentColor),
            style = bodyStyle,
            color = textColor,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is AiTextBlock.Heading -> {
                    if (index > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    val styled = remember(block.text) { parseInlineFormatting(block.text) }
                    Text(
                        text = styled.plainText,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = textColor
                    )
                }

                is AiTextBlock.Bullet -> {
                    val styled = remember(block.text) { parseInlineFormatting(block.text) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, start = 2.dp, end = 9.dp)
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = styled.toAnnotatedString(accentColor),
                            style = bodyStyle,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiTextBlock.Numbered -> {
                    val styled = remember(block.text) { parseInlineFormatting(block.text) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(top = 2.dp, end = 8.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = block.number,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = accentColor
                            )
                        }
                        Text(
                            text = styled.toAnnotatedString(accentColor),
                            style = bodyStyle,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiTextBlock.Quote -> {
                    val styled = remember(block.text) { parseInlineFormatting(block.text) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(28.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = styled.toAnnotatedString(accentColor),
                            style = bodyStyle.copy(fontStyle = FontStyle.Italic),
                            color = textColor.copy(alpha = 0.90f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiTextBlock.Paragraph -> {
                    val styled = remember(block.text) { parseInlineFormatting(block.text) }
                    Text(
                        text = styled.toAnnotatedString(accentColor),
                        style = bodyStyle,
                        color = textColor
                    )
                }
            }
        }
    }
}
