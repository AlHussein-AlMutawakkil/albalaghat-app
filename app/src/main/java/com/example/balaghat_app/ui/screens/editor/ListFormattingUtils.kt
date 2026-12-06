package com.example.balaghat_app.ui.screens.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Text formatting helpers for bullet (`• `), numbered (`1. `), checklist (`- [ ] `),
 * bold (`**`), italic (`*`), and heading (`# `) inside the report editor.
 */
object ListFormattingUtils {

    private const val BULLET_PREFIX = "• "
    private const val CHECKBOX_UNCHECKED = "- [ ] "
    private const val CHECKBOX_CHECKED = "- [x] "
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
                    line.startsWith(CHECKBOX_UNCHECKED) -> "$BULLET_PREFIX${line.removePrefix(CHECKBOX_UNCHECKED)}"
                    line.startsWith(CHECKBOX_CHECKED) -> "$BULLET_PREFIX${line.removePrefix(CHECKBOX_CHECKED)}"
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
                        .removePrefix(CHECKBOX_UNCHECKED)
                        .removePrefix(CHECKBOX_CHECKED)
                        .let { NUMBERED_LINE_REGEX.find(it)?.groupValues?.get(2) ?: it }
                    "${startNum + idx}. $cleaned"
                }
            }
        }
    }

    fun toggleChecklist(value: TextFieldValue): TextFieldValue =
        transformCurrentLines(value) { lines ->
            lines.map { line ->
                when {
                    line.startsWith(CHECKBOX_UNCHECKED) -> CHECKBOX_CHECKED + line.removePrefix(CHECKBOX_UNCHECKED)
                    line.startsWith(CHECKBOX_CHECKED) -> line.removePrefix(CHECKBOX_CHECKED)
                    line.startsWith(BULLET_PREFIX) -> CHECKBOX_UNCHECKED + line.removePrefix(BULLET_PREFIX)
                    NUMBERED_LINE_REGEX.matches(line) -> {
                        val content = NUMBERED_LINE_REGEX.find(line)?.groupValues?.get(2).orEmpty()
                        CHECKBOX_UNCHECKED + content
                    }
                    else -> CHECKBOX_UNCHECKED + line
                }
            }
        }

    fun toggleBold(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)

        if (start == end) {
            val updated = buildString {
                append(text, 0, start)
                append("****")
                append(text, start, text.length)
            }
            return TextFieldValue(
                text = updated,
                selection = TextRange(start + 2)
            )
        }

        val selected = text.substring(start, end)
        return if (selected.startsWith("**") && selected.endsWith("**") && selected.length >= 4) {
            val unwrapped = selected.substring(2, selected.length - 2)
            val updated = text.replaceRange(start, end, unwrapped)
            TextFieldValue(
                text = updated,
                selection = TextRange(start, start + unwrapped.length)
            )
        } else {
            val hasOuter = start >= 2 && end <= text.length - 2 &&
                    text.substring(start - 2, start) == "**" &&
                    text.substring(end, end + 2) == "**"
            if (hasOuter) {
                val updated = buildString {
                    append(text, 0, start - 2)
                    append(selected)
                    append(text, end + 2, text.length)
                }
                TextFieldValue(
                    text = updated,
                    selection = TextRange(start - 2, start - 2 + selected.length)
                )
            } else {
                val wrapped = "**$selected**"
                val updated = text.replaceRange(start, end, wrapped)
                TextFieldValue(
                    text = updated,
                    selection = TextRange(start, start + wrapped.length)
                )
            }
        }
    }

    fun toggleItalic(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)

        if (start == end) {
            val updated = buildString {
                append(text, 0, start)
                append("**")
                append(text, start, text.length)
            }
            return TextFieldValue(
                text = updated,
                selection = TextRange(start + 1)
            )
        }

        val selected = text.substring(start, end)
        val isWrapped = selected.startsWith("*") && selected.endsWith("*") &&
                selected.length >= 2 && (!selected.startsWith("**") || selected == "**")
        return if (isWrapped) {
            val unwrapped = selected.substring(1, selected.length - 1)
            val updated = text.replaceRange(start, end, unwrapped)
            TextFieldValue(
                text = updated,
                selection = TextRange(start, start + unwrapped.length)
            )
        } else {
            val hasOuter = start >= 1 && end <= text.length - 1 &&
                    text[start - 1] == '*' && text[end] == '*' &&
                    (start < 2 || text[start - 2] != '*') &&
                    (end > text.length - 2 || text[end + 1] != '*')
            if (hasOuter) {
                val updated = buildString {
                    append(text, 0, start - 1)
                    append(selected)
                    append(text, end + 1, text.length)
                }
                TextFieldValue(
                    text = updated,
                    selection = TextRange(start - 1, start - 1 + selected.length)
                )
            } else {
                val wrapped = "*$selected*"
                val updated = text.replaceRange(start, end, wrapped)
                TextFieldValue(
                    text = updated,
                    selection = TextRange(start, start + wrapped.length)
                )
            }
        }
    }

    fun toggleHeading(value: TextFieldValue): TextFieldValue =
        transformCurrentLines(value) { lines ->
            lines.map { line ->
                when {
                    line.startsWith("### ") -> line.removePrefix("### ")
                    line.startsWith("## ") -> "### " + line.removePrefix("## ")
                    line.startsWith("# ") -> "## " + line.removePrefix("# ")
                    else -> "# $line"
                }
            }
        }

    /**
     * Continues bullet/numbered/checklist lists automatically when the user presses Enter,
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
            currentLine == BULLET_PREFIX || currentLine == "-" || currentLine == "- " ||
            currentLine == CHECKBOX_UNCHECKED || currentLine == "- [ ]" ||
            currentLine == CHECKBOX_CHECKED || currentLine == "- [x]" -> {
                val updated = newText.removeRange(lineStart, lineEnd)
                TextFieldValue(
                    text = updated,
                    selection = TextRange((lineStart + 1).coerceAtMost(updated.length))
                )
            }
            currentLine.startsWith(CHECKBOX_UNCHECKED) || currentLine.startsWith(CHECKBOX_CHECKED) -> {
                val updated = buildString {
                    append(newText, 0, cursor)
                    append(CHECKBOX_UNCHECKED)
                    append(newText, cursor, newText.length)
                }
                TextFieldValue(
                    text = updated,
                    selection = TextRange(cursor + CHECKBOX_UNCHECKED.length)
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
