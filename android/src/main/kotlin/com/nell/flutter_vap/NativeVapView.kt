package com.nell.flutter_vap

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Environment
import android.util.Log
import android.view.View
import android.widget.TextView
import kotlinx.coroutines.GlobalScope
import com.tencent.qgame.animplayer.AnimConfig
import com.tencent.qgame.animplayer.AnimView
import com.tencent.qgame.animplayer.inter.IAnimListener
import com.tencent.qgame.animplayer.inter.IFetchResource
import com.tencent.qgame.animplayer.mix.Resource
import com.tencent.qgame.animplayer.util.ScaleType
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.platform.PlatformView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File


internal class NativeVapView(binaryMessenger: BinaryMessenger, context: Context?, id: Int, creationParams: Map<String?, Any?>?) : MethodChannel.MethodCallHandler, PlatformView {
    private val mContext: Context = context!!

    private val vapView: AnimView = AnimView(context!!)
    private var channel: MethodChannel
    private val playReply = PlayReply()

    init {
        vapView.setScaleType(ScaleType.FIT_CENTER)
        vapView.setAnimListener(object : IAnimListener {
            override fun onFailed(errorType: Int, errorMsg: String?) {
                GlobalScope.launch(Dispatchers.Main) {
                    playReply.finish(HashMap<String, String>().apply {
                        put("status", "failure")
                        put("errorMsg", errorMsg ?: "unknown error")
                    })

                }
            }

            override fun onVideoComplete() {

                GlobalScope.launch(Dispatchers.Main) {
                    Log.d("VAP", "onVideoComplete: ")
                    playReply.finish(HashMap<String, String>().apply {
                        put("status", "complete")
                    })
                }
            }

            override fun onVideoDestroy() {

            }

            override fun onVideoRender(frameIndex: Int, config: AnimConfig?) {
            }

            override fun onVideoStart() {
            }

        })
        channel = MethodChannel(binaryMessenger, "flutter_vap_controller")
        channel.setMethodCallHandler(this)
    }

    override fun getView(): View {
        return vapView
    }

    override fun dispose() {
        playReply.finish(HashMap<String, String>().apply {
            put("status", "failure")
            put("errorMsg", "view disposed")
        })
        channel.setMethodCallHandler(null)

    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "playPath" -> {
                val path = call.argument<String>("path")
                if (path == null) {
                    result.error("bad_args", "path is required", null)
                    return
                }
                playReply.start(result)
                vapView.startPlay(File(path))
            }
            "setLoop" -> {
                call.argument<Int>("loop")?.let {
                    vapView.setLoop(it)
                }
                result.success(null)
            }
            "playAsset" -> {
                val asset = call.argument<String>("asset")
                if (asset == null) {
                    result.error("bad_args", "asset is required", null)
                    return
                }
                playReply.start(result)
                vapView.startPlay(mContext.assets, "flutter_assets/$asset")
                vapView.setLoop(9999)
            }
            "stop" -> {
                vapView.stopPlay()
                result.success(null)
            }
            else -> result.notImplemented()
        }
    }


}
