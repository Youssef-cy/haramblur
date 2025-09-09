package com.example.haramblur

import android.app.*
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.IBinder
import android.util.Log
import android.view.Surface
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

class MediaStreamService : Service() {

    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    private var mediaProjection: MediaProjection? = null
    private var imageReader: ImageReader? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundService()
    }

    private fun startForegroundService() {
        val channelId = "HaramBlurChannel"
        val notificationChannel = NotificationChannel(
            channelId,
            "HaramBlur Streaming Service",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(notificationChannel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("HaramBlur Running")
            .setContentText("Streaming screen to AI API")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = intent?.getParcelableExtra<Intent>("data")

        if (resultCode == Activity.RESULT_OK && data != null) {
            val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(resultCode, data)
            startStreaming()
        } else {
            Log.e("HaramBlurService", "Invalid MediaProjection intent or resultCode")
        }

        return START_STICKY
    }

    private fun startStreaming() {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels

        imageReader = ImageReader.newInstance(width, height, ImageFormat.RGB_565, 2)
        val surface: Surface = imageReader!!.surface

        mediaProjection?.createVirtualDisplay(
            "HaramBlurDisplay",
            width, height, metrics.densityDpi,
            0, surface, null, null
        )

        scope.launch {
            while (isActive) {
                val frameBytes = captureFrameJPEG() ?: continue
                sendFrameToApi(frameBytes)
                delay(1000) // إرسال فريم كل ثانية
            }
        }
    }

    private fun captureFrameJPEG(): ByteArray? {
        val image = imageReader?.acquireLatestImage() ?: return null
        return try {
            val buffer: ByteBuffer = image.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.RGB_565)
            bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(bytes))

            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, baos)
            baos.toByteArray()
        } catch (e: Exception) {
            Log.e("HaramBlurService", "Error capturing frame: ${e.message}")
            null
        } finally {
            image.close()
        }
    }

    private fun sendFrameToApi(frame: ByteArray) {
        try {
            val url = URL("https://api.mediaproduction.example.com/channel/my_channel/frame")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/octet-stream")
            connection.doOutput = true
            connection.outputStream.use { it.write(frame) }
            val responseCode = connection.responseCode
            Log.d("HaramBlurService", "Frame sent, response: $responseCode")
            connection.disconnect()
        } catch (e: Exception) {
            Log.e("HaramBlurService", "Error sending frame: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
        mediaProjection?.stop()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
