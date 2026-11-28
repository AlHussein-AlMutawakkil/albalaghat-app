package com.example.balaghat_app.ui.screens.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Text formatting helpers for bullet (`• `) and numbered (`1. `) lists inside the report editor.
 */
object ListFormattingUtils {

    private const val BULLET_PREFIX = "• "
    private val NUMBERED_LINE_REGEX = Regex("^(\\d+)\\.\\s+(.*)$")
    private val NUMBERED_PREFIX_ONLY_REGEX = Regex("^(\\d+)\\.\\s*$")

    fun toggleBulletList(value: TextFieldValue): TextFieldValue =
        transformCurrentLines(value) { lines ->
            val allBulleted = lines.all { it.startsWith(BULLET_PREFIX) }
            lines.map { line ->
                when {
                    allBulleted -> line.removePrefix(BULLET_PREFIX)
                    NUMBERED_LINE_REGEX.matches(line) -> {
                        val content = NUMBERED_LINE_REGEX.find(line)?.groupValues?.get(2).orEmpty()
                        "$BULLET_PREFIX$content"
                    }
                    NUMBERED_PREFIX_ONLY_REGEX.matches(line) -> BULLET_PREFIX
                    else -> "$BULLET_PREFIX$line"
                }
            }
        }

    fun toggleNumberedList(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val startOffset = value.selection.min.coerceIn(0, text.length)
        val blockStart = text.lastIndexOf('\n', (startOffset - 1).coerceAtLeast(0))
            .let { if (it < 0) 0 else it + 1 }

        // Detect previous line number when inserting onto a plain line after a numbered line
        val previousLineNumber = if (blockStart > 0) {
            val prevLineEnd = blockStart - 1
            val prevLineStart = text.lastIndexOf('\n', (prevLineEnd - 1).coerceAtLeast(0))
                .let { if (it < 0) 0 else it + 1 }
            val prevLine = text.substring(prevLineStart, prevLineEnd)
            NUMBERED_LINE_REGEX.find(prevLine)?.groupValues?.get(1)?.toIntOrNull()
                ?: NUMBERED_PREFIX_ONLY_REGEX.find(prevLine)?.groupValues?.get(1)?.toIntOrNull()
        } else {
            null
        }

        return transformCurrentLines(value) { lines ->
            val allNumbered = lines.all {
                NUMBERED_LINE_REGEX.matches(it) || NUMBERED_PREFIX_ONLY_REGEX.matches(it)
            }
            if (allNumbered) {
                lines.map { line ->
                    NUMBERED_LINE_REGEX.find(line)?.groupValues?.get(2)
                        ?: if (NUMBERED_PREFIX_ONLY_REGEX.matches(line)) "" else line
                }
            } else {
                val startNum = (previousLineNumber ?: 0) + 1
                lines.mapIndexed { idx, line ->
                    val cleaned = line.removePrefix(BULLET_PREFIX)
                        .let { NUMBERED_LINE_REGEX.find(it)?.groupValues?.get(2) ?: it }
                    "${startNum + idx}. $cleaned"
                }
            }
        }
    }

    /**
     * Continues bullet/numbered lists automatically when the user presses Enter,
     * or exits list mode if the current list item is empty.
     */
    fun handleTextChangeWithAutoList(
        previous: TextFieldValue,
        incoming: TextFieldValue
    ): TextFieldValue {
        val prevText = previous.text
        val newText = incoming.text
        if (newText.length != prevText.length + 1) return incoming

        val cursor = incoming.selection.start
        if (!incoming.selection.collapsed || cursor <= 0 || newText[cursor - 1] != '\n') {
            return incoming
        }

        val lineEnd = cursor - 1
        val lineStart = newText.lastIndexOf('\n', (lineEnd - 1).coerceAtLeast(0))
            .let { if (it < 0) 0 else it + 1 }
        val currentLine = newText.substring(lineStart, lineEnd)

        return when {
            currentLine == BULLET_PREFIX || currentLine == "-" || currentLine == "- " -> {
                val updated = newText.removeRange(lineStart, lineEnd)
                TextFieldValue(
                    text = updated,
                    selection = TextRange((lineStart + 1).coerceAtMost(updated.length))
                )
            }
            currentLine.startsWith(BULLET_PREFIX) -> {
                val updated = buildString {
                    append(newText, 0, cursor)
                    append(BULLET_PREFIX)
                    append(newText, cursor, newText.length)
                }
                TextFieldValue(
                    text = updated,
                    selection = TextRange(cursor + BULLET_PREFIX.length)
                )
            }
            NUMBERED_PREFIX_ONLY_REGEX.matches(currentLine) -> {
                val updated = newText.removeRange(lineStart, lineEnd)
                TextFieldValue(
                    text = updated,
                    selection = TextRange((lineStart + 1).coerceAtMost(updated.length))
                )
            }
            else -> {
                val match = NUMBERED_LINE_REGEX.find(currentLine) ?: return incoming
                val num = match.groupValues[1].toIntOrNull() ?: return incoming
                val nextPrefix = "${num + 1}. "
                val updated = buildString {
                    append(newText, 0, cursor)
                    append(nextPrefix)
                    append(newText, cursor, newText.length)
                }
                TextFieldValue(
                    text = updated,
                    selection = TextRange(cursor + nextPrefix.length)
                )
            }
        }
    }

    fun insertTextAtCursor(value: TextFieldValue, snippet: String): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val updated = buildString {
            append(text, 0, start)
            append(snippet)
            append(text, end, text.length)
        }
        val cursor = (start + snippet.length).coerceIn(0, updated.length)
        return TextFieldValue(
            text = updated,
            selection = TextRange(cursor)
        )
    }

    private inline fun transformCurrentLines(
        value: TextFieldValue,
        transform: (List<String>) -> List<String>
    ): TextFieldValue {
        val text = value.text
        val selStart = value.selection.min.coerceIn(0, text.length)
        val selEnd = value.selection.max.coerceIn(0, text.length)

        val blockStart = if (selStart == 0) 0 else {
            val prevNl = text.lastIndexOf('\n', selStart - 1)
            if (prevNl < 0) 0 else prevNl + 1
        }
        val blockEnd = run {
            val nextNl = text.indexOf('\n', selEnd)
            if (nextNl < 0) text.length else nextNl
        }

        val segment = text.substring(blockStart, blockEnd)
        val lines = segment.split('\n')
        val transformed = transform(lines).joinToString("\n")

        val newText = buildString {
            append(text, 0, blockStart)
            append(transformed)
            append(text, blockEnd, text.length)
        }
        val newCursor = (blockStart + transformed.length).coerceIn(0, newText.length)
        return TextFieldValue(
            text = newText,
            selection = TextRange(newCursor)
        )
    }
}
