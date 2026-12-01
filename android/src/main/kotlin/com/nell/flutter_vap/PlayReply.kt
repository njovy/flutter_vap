package com.nell.flutter_vap

import io.flutter.plugin.common.MethodChannel

/**
 * Owns the one pending result of a play call (`playPath` or `playAsset`).
 *
 * Main thread only: the platform channel handler and the posted VAP callbacks
 * all run on the Android main thread, so this class has no locking.
 */
internal class PlayReply {
    private var pending: MethodChannel.Result? = null

    fun start(result: MethodChannel.Result) {
        pending = result
    }

    fun finish(payload: Map<String, String>) {
        pending?.success(payload)
    }
}
