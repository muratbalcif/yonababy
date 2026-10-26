package com.yonababy.app
import com.yonababy.app.feature.journal.model.JournalTextHistory
import com.yonababy.app.feature.journal.model.journalDraftCanSave
import org.junit.Assert.*
import org.junit.Test
class JournalEditorHistoryTest {
 @Test fun undoRedoAndBranchKeepWholeText() {
  val first = JournalTextHistory("account:entry", "", "a").edit("Title", "ab").edit("Title", "abc")
  assertEquals("ab", first.undo().body)
  assertEquals("abc", first.undo().redo().body)
  val branch = first.undo().edit("Changed", "new branch")
  assertFalse(branch.canRedo)
  assertEquals("Title", branch.undo().title)
  assertEquals("ab", branch.undo().body)
 }
 @Test fun historyIsBoundedAndNoOpDoesNotLoseRedo() {
  var history = JournalTextHistory("a", "", "")
  repeat(100) { history = history.edit("", "$it") }
  var undos = 0
  while (history.canUndo) { history = history.undo(); undos++ }
  assertEquals(59, undos)
  assertTrue(history.edit(history.title, history.body).canRedo)
 }
 @Test fun identityChangeResetsHistoryEvenWhenTextMatches() {
  val changed = JournalTextHistory("account1:new:1", "", "").edit("", "draft")
  val reset = changed.reset("account2:new:1", "", "draft")
  assertFalse(reset.canUndo)
  assertFalse(reset.canRedo)
  assertEquals("draft", reset.body)
  assertFalse(changed.reset("account1:new:2", "", "").canUndo)
 }
 @Test fun validationCountsUtf16AndPreservesMoodOnlyFeeling() {
  val today = "2026-10-26"
  assertTrue(journalDraftCanSave("note", "😀".repeat(2000), null, today, today))
  assertFalse(journalDraftCanSave("note", "😀".repeat(2000) + "x", null, today, today))
  assertTrue(journalDraftCanSave("feeling", "", "tired", today, today))
  assertFalse(journalDraftCanSave("feeling", "", null, today, today))
  assertFalse(journalDraftCanSave("note", "text", null, "2026-10-27", today))
  assertFalse(journalDraftCanSave("note", "text", null, "2026-02-30", today))
  assertFalse(journalDraftCanSave("note", "text", null, "1899-12-31", today))
 }
}
