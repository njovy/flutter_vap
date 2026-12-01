package com.nell.flutter_vap

import io.flutter.plugin.common.MethodChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** One reply that reached the fake result, kept as data so `println` shows every field. */
private data class Reply(val kind: String, val payload: Any?)

/**
 * Records each reply and throws on a second one, as Flutter's `DartMessenger` does
 * (`IllegalStateException: Reply already submitted`).
 */
private class RecordingResult(private val name: String) : MethodChannel.Result {
    val replies = mutableListOf<Reply>()

    private fun record(reply: Reply) {
        if (replies.isNotEmpty()) {
            throw IllegalStateException("Reply already submitted")
        }
        replies.add(reply)
    }

    override fun success(result: Any?) = record(Reply("success", result))

    override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) =
        record(Reply("error", listOf(errorCode, errorMessage, errorDetails)))

    override fun notImplemented() = record(Reply("notImplemented", null))

    override fun toString(): String = "$name$replies"
}

class PlayReplyTest {
    private val complete: Map<String, String> = mapOf("status" to "complete")
    private val failure: Map<String, String> =
        mapOf("status" to "failure", "errorMsg" to "decode error")
    private val replaced: Map<String, String> =
        mapOf("status" to "failure", "errorMsg" to "replaced by a new play call")
    private val disposed: Map<String, String> =
        mapOf("status" to "failure", "errorMsg" to "view disposed")

    @Test
    fun `failure then complete replies once`() {
        val playReply = PlayReply()
        val result = RecordingResult("play")

        try {
            playReply.start(result)
            playReply.finish(failure)
            playReply.finish(complete)
        } finally {
            println("replies=${result.replies}")
        }

        assertEquals(listOf(Reply("success", failure)), result.replies)
    }

    @Test
    fun `new play call replaces the pending one`() {
        val playReply = PlayReply()
        val first = RecordingResult("first")
        val second = RecordingResult("second")

        playReply.start(first)
        playReply.start(second)
        playReply.finish(complete)

        println("replies=$first $second")
        assertEquals(listOf(Reply("success", replaced)), first.replies)
        assertEquals(listOf(Reply("success", complete)), second.replies)
    }

    @Test
    fun `finish with nothing pending does not reply`() {
        val playReply = PlayReply()

        playReply.finish(complete)

        val later = RecordingResult("later")
        playReply.start(later)
        println("replies=$later")
        assertTrue(later.replies.isEmpty())
    }

    @Test
    fun `late complete after dispose replies once`() {
        val playReply = PlayReply()
        val result = RecordingResult("play")

        try {
            playReply.start(result)
            playReply.finish(disposed)
            playReply.finish(complete)
        } finally {
            println("replies=${result.replies}")
        }

        assertEquals(listOf(Reply("success", disposed)), result.replies)
    }
}
