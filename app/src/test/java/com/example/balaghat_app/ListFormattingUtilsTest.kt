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
    fun toggleChecklist_addsAndTogglesChecklist() {
        val initial = TextFieldValue(text = "مهمة أولى", selection = TextRange(9))
        val checked = ListFormattingUtils.toggleChecklist(initial)
        assertEquals("- [ ] مهمة أولى", checked.text)

        val completed = ListFormattingUtils.toggleChecklist(checked)
        assertEquals("- [x] مهمة أولى", completed.text)

        val removed = ListFormattingUtils.toggleChecklist(completed)
        assertEquals("مهمة أولى", removed.text)
    }

    @Test
    fun toggleBold_wrapsAndUnwrapsSelectedText() {
        val initial = TextFieldValue(text = "نص تجريبي مهم", selection = TextRange(10, 13))
        val bolded = ListFormattingUtils.toggleBold(initial)
        assertEquals("نص تجريبي **مهم**", bolded.text)

        val unbolded = ListFormattingUtils.toggleBold(bolded)
        assertEquals("نص تجريبي مهم", unbolded.text)
    }

    @Test
    fun toggleItalic_wrapsAndUnwrapsSelectedText() {
        val initial = TextFieldValue(text = "نص تجريبي مهم", selection = TextRange(10, 13))
        val italiced = ListFormattingUtils.toggleItalic(initial)
        assertEquals("نص تجريبي *مهم*", italiced.text)

        val unitalic = ListFormattingUtils.toggleItalic(italiced)
        assertEquals("نص تجريبي مهم", unitalic.text)
    }

    @Test
    fun toggleHeading_prependsAndCyclesHeadings() {
        val initial = TextFieldValue(text = "عنوان البلاغ", selection = TextRange(6))
        val h1 = ListFormattingUtils.toggleHeading(initial)
        assertEquals("# عنوان البلاغ", h1.text)

        val h2 = ListFormattingUtils.toggleHeading(h1)
        assertEquals("## عنوان البلاغ", h2.text)

        val h3 = ListFormattingUtils.toggleHeading(h2)
        assertEquals("### عنوان البلاغ", h3.text)

        val plain = ListFormattingUtils.toggleHeading(h3)
        assertEquals("عنوان البلاغ", plain.text)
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

        val checklistBefore = TextFieldValue(text = "- [ ] فحص", selection = TextRange(9))
        val checklistEnter = TextFieldValue(text = "- [ ] فحص\n", selection = TextRange(10))
        val checklistContinued = ListFormattingUtils.handleTextChangeWithAutoList(checklistBefore, checklistEnter)
        assertEquals("- [ ] فحص\n- [ ] ", checklistContinued.text)
    }

    @Test
    fun insertTextAtCursor_insertsAtSelectionAndAdvancesCursor() {
        val initial = TextFieldValue(text = "تم الوصول الساعة  مساء", selection = TextRange(17))
        val updated = ListFormattingUtils.insertTextAtCursor(initial, "14:30")
        assertEquals("تم الوصول الساعة 14:30 مساء", updated.text)
        assertEquals(TextRange(22), updated.selection)
    }
}
