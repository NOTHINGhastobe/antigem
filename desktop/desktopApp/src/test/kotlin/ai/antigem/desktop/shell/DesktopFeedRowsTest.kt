package ai.antigem.desktop.shell

import ai.antigem.domain.model.ChatMessage
import ai.antigem.domain.model.MessageRole
import ai.antigem.domain.model.ToolCall
import ai.antigem.ui.chat.FeedWindowState
import org.junit.Assert.*
import org.junit.Test

class DesktopFeedRowsTest {
    private fun history(count: Int, id: String = "A") = List(count) {
        ChatMessage("id$it", id, if (it % 2 == 0) MessageRole.USER else MessageRole.ASSISTANT, "text $it")
    }

    @Test fun tenThousandMessagesBuildOnlyThePromptAlignedWindowAndReuseAcrossTwoThousandDeltas() {
        val messages = history(10_000).toMutableList()
        val top = FeedWindowState("A").topFor(messages)
        var rows = DesktopFeedRows.build(messages, top, older = true)
        assertEquals(31, rows.size)
        assertSame(DesktopOlderLoader, rows.first())
        assertEquals("message_id9970", rows[1].key)
        val prefix = rows.prefix
        repeat(2_000) { token ->
            messages[messages.lastIndex] = messages.last().copy(content = "token $token", isStreaming = true)
            rows = DesktopFeedRows.build(messages, top, true, rows)
            assertSame(prefix, rows.prefix)
            assertEquals("token $token", rows.last.text)
        }
        assertEquals("message_id9999", rows.last.key)
        messages[messages.lastIndex - 2] = messages[messages.lastIndex - 2].copy(content = "late detail")
        val changed = DesktopFeedRows.build(messages, top, true, rows)
        assertSame(rows[1], changed[1])
        assertEquals("late detail", (changed[changed.lastIndex - 2] as DesktopMessageRow).text)
    }

    @Test fun overlappingPagesKeepNewerCopyAndStableKeysUntilTrim() {
        val all = history(120)
        val recent = DesktopFeedRows.build(all.takeLast(30), null, true)
        val overlap = all.take(91) + all.drop(90).map { it.copy(content = "latest ${it.id}") }
        val rows = DesktopFeedRows.build(overlap, null, false, recent)
        assertEquals(120, rows.size)
        assertEquals(120, rows.map { it.key }.distinct().size)
        assertEquals("latest id90", (rows[90] as DesktopMessageRow).text)
        val trimmed = DesktopFeedRows.build(overlap, "id90", true, rows)
        assertEquals(31, trimmed.size)
        assertSame(rows[90], trimmed[1])
        assertSame(rows.last, trimmed.last)
    }

    @Test fun reentryOnlyKeepsBoundedSettledRowsAndReconcilesChanges() {
        val tails = DesktopFeedTails()
        val all = history(200)
        val rows = DesktopFeedRows.build(all, null, false)
        tails.keep("A", rows)
        val kept = requireNotNull(tails.take("A"))
        assertEquals(30, kept.size)
        assertSame(rows.last, kept.last)
        assertNull(tails.take("A"))
        val changed = all.dropLast(1) + all.last().copy(content = "authoritative")
        val fresh = DesktopFeedRows.build(changed, "id170", false, kept)
        assertEquals("authoritative", fresh.last.text)
        assertSame(kept.first(), fresh[1])
        for (m in listOf(
            all.last().copy(isStreaming = true),
            all.last().copy(content = "a".repeat(1_048_577)),
            all.last().copy(toolCalls = listOf(ToolCall(command = "test", status = "PENDING_APPROVAL"))),
            all.last().copy(toolCalls = listOf(ToolCall(command = "test", status = "AWAITING_CHOICE"))),
        )) {
            tails.keep("A", DesktopFeedRows.build(listOf(m), null, false))
            assertNull(tails.take("A"))
        }
        for (id in listOf("A", "B", "C", "D")) tails.keep(id, DesktopFeedRows.build(history(2, id), null, false))
        assertNull(tails.take("A"))
        assertNotNull(tails.take("B"))
    }
}
