package com.example.balaghat_app

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.balaghat_app.ui.screens.editor.ListFormattingUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ListFormattingUtilsTest {

    @Test
    fun toggleBulletList_addsAndRemovesPrefixOnCurrentLine() {
        val initial = TextFieldValue(text = "بند أول", selection = TextRange(7))
        val bulleted = ListFormattingUtils.toggleBulletList(initial)
        assertEquals("• بند أول", bulleted.text)

        val toggledOff = ListFormattingUtils.toggleBulletList(bulleted)
        assertEquals("بند أول", toggledOff.text)
    }

    @Test
    fun toggleNumberedList_incrementsFromPreviousNumberedLine() {
        val initial = TextFieldValue(text = "1. الأول\nالثاني", selection = TextRange(15))
        val numbered = ListFormattingUtils.toggleNumberedList(initial)
        assertEquals("1. الأول\n2. الثاني", numbered.text)
    }

    @Test
    fun handleTextChangeWithAutoList_continuesAndExitsOnEmptyLine() {
        val before = TextFieldValue(text = "1. بند", selection = TextRange(6))
        val afterEnter = TextFieldValue(text = "1. بند\n", selection = TextRange(7))
        val continued = ListFormattingUtils.handleTextChangeWithAutoList(before, afterEnter)
        assertEquals("1. بند\n2. ", continued.text)
        assertEquals(TextRange(10), continued.selection)

        val emptyItemBefore = TextFieldValue(text = "1. بند\n2. ", selection = TextRange(10))
        val emptyItemEnter = TextFieldValue(text = "1. بند\n2. \n", selection = TextRange(11))
        val exited = ListFormattingUtils.handleTextChangeWithAutoList(emptyItemBefore, emptyItemEnter)
        assertEquals("1. بند\n\n", exited.text)
    }

    @Test
    fun insertTextAtCursor_insertsAtSelectionAndAdvancesCursor() {
        val initial = TextFieldValue(text = "تم الوصول الساعة  مساء", selection = TextRange(17))
        val updated = ListFormattingUtils.insertTextAtCursor(initial, "14:30")
        assertEquals("تم الوصول الساعة 14:30 مساء", updated.text)
        assertEquals(TextRange(22), updated.selection)
    }
}
