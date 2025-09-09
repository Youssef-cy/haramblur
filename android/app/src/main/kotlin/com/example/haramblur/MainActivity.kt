package com.example.haramblur

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import io.flutter.embedding.android.FlutterActivity
import io.flutter.plugin.common.MethodChannel

class MainActivity: FlutterActivity() {
    private val CHANNEL = "com.example.haramblur/foreground"
    private val REQUEST_CODE_CAPTURE = 1001
    private var pendingResult: MethodChannel.Result? = null
    private var projectionIntent: Intent? = null

    override fun configureFlutterEngine(flutterEngine: io.flutter.embedding.engine.FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            if (call.method == "startMediaStreamService") {
                pendingResult = result
                val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val intent = projectionManager.createScreenCaptureIntent()
                startActivityForResult(intent, REQUEST_CODE_CAPTURE)
            } else {
                result.notImplemented()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            projectionIntent = data
            val serviceIntent = Intent(this, MediaStreamService::class.java)
            serviceIntent.putExtra("resultCode", resultCode)
            serviceIntent.putExtra("data", data)
            startForegroundService(serviceIntent)
            pendingResult?.success("Service started")
        } else {
            pendingResult?.error("CANCELLED", "User denied screen capture", null)
        }
    }
}
