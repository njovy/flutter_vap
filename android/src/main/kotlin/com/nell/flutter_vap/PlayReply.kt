package com.nell.flutter_vap

import io.flutter.plugin.common.MethodChannel

/**
 * Owns the one pending result of a play call (`playPath` or `playAsset`) and
 * replies to it at most once.
 *
 * Flutter's `DartMessenger` throws `IllegalStateException: Reply already submitted`
 * on a second reply to the same call, so every reply here first takes the result
 * out of [pending].
 *
 * Main thread only: the platform channel handler and the posted VAP callbacks
 * all run on the Android main thread, so this class has no locking.
 */
internal class PlayReply {
    private var pending: MethodChannel.Result? = null

    /**
     * Makes [result] the pending play result. A result that is still pending
     * gets a failure reply now, because a new play call replaces its playback.
     */
    fun start(result: MethodChannel.Result) {
        val replaced = pending
        pending = result
        replaced?.success(REPLACED_PAYLOAD)
    }

    /** Replies [payload] to the pending result and clears it. Does nothing when none is pending. */
    fun finish(payload: Map<String, String>) {
        val result = pending ?: return
        pending = null
        result.success(payload)
    }

    private companion object {
        val REPLACED_PAYLOAD: Map<String, String> =
            mapOf("status" to "failure", "errorMsg" to "replaced by a new play call")
    }
}
