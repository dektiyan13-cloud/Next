package com.pijar.assistant

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class CaptureService : Service() {
    companion object {
        const val ACTION_RESULT="com.pijar.assistant.RESULT"
        const val EXTRA_RESULT="result"
        const val EXTRA_STATUS="status"
        const val EXTRA_RESULT_CODE="resultCode"
        const val EXTRA_DATA="data"
        const val EXTRA_DETAIL="detail"
        const val EXTRA_ENDPOINT="endpoint"
        const val EXTRA_KEY="key"
        private const val CHANNEL="pijar_capture"
    }
    private var projection: MediaProjection?=null
    private var reader: ImageReader?=null
    private var display: VirtualDisplay?=null
    private val handler=Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?)=null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification=Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("Pijar Assistant aktif").setContentText("Pemindaian satu frame sedang berlangsung").setOngoing(true).build()
        startForeground(7,notification)
        val code=intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data=intent?.getParcelableExtra<Intent>(EXTRA_DATA)
        if (code != Activity.RESULT_OK || data == null) { finish("Izin layar tidak valid."); return START_NOT_STICKY }
        try {
            val mgr=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection=mgr.getMediaProjection(code,data)
            val metrics=resources.displayMetrics
            val width=metrics.widthPixels.coerceAtLeast(1); val height=metrics.heightPixels.coerceAtLeast(1); val density=metrics.densityDpi
            reader=ImageReader.newInstance(width,height,android.graphics.PixelFormat.RGBA_8888,2)
            projection?.registerCallback(object: MediaProjection.Callback(){ override fun onStop(){ cleanup() } },handler)
            display=projection?.createVirtualDisplay("PijarSingleFrame",width,height,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,handler)
            val detail=intent.getIntExtra(EXTRA_DETAIL,50)
            val endpoint=intent.getStringExtra(EXTRA_ENDPOINT).orEmpty(); val key=intent.getStringExtra(EXTRA_KEY).orEmpty()
            reader?.setOnImageAvailableListener({ source ->
                val image=source.acquireLatestImage() ?: return@setOnImageAvailableListener
                val plane=image.planes[0]; val buffer=plane.buffer; val pixelStride=plane.pixelStride; val rowStride=plane.rowStride
                val rowPadding=rowStride-pixelStride*width
                val raw=Bitmap.createBitmap(width+rowPadding/pixelStride,height,Bitmap.Config.ARGB_8888)
                raw.copyPixelsFromBuffer(buffer)
                val bitmap=Bitmap.createBitmap(raw,0,0,width,height); raw.recycle(); image.close()
                cleanup()
                runOcr(bitmap,detail,endpoint,key)
            },handler)
            handler.postDelayed({ if (reader != null) finish("Waktu pengambilan layar habis. Coba pindai lagi.") },5000)
        } catch (e: Exception) { finish("Gagal memulai pemindaian: ${e.localizedMessage ?: "kesalahan Android"}") }
        return START_NOT_STICKY
    }

    private fun runOcr(bitmap: Bitmap, detail: Int, endpoint: String, key: String) {
        val recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(InputImage.fromBitmap(bitmap,0)).addOnSuccessListener { result ->
            val text=result.text
            bitmap.recycle(); recognizer.close()
            if (text.isBlank()) { finish("Tidak ada teks yang terbaca pada layar."); return@addOnSuccessListener }
            if (endpoint.isBlank()) { finish("Teks terbaca:\n$text\n\nIsi URL Backend Proxy untuk meminta penjelasan AI."); return@addOnSuccessListener }
            thread {
                val answer=askBackend(endpoint,key,text,detail)
                finish("Teks terbaca:\n$text\n\nJawaban AI:\n$answer")
            }
        }.addOnFailureListener { e -> bitmap.recycle(); recognizer.close(); finish("OCR gagal: ${e.localizedMessage ?: "kesalahan tidak diketahui"}") }
    }

    private fun askBackend(endpoint: String,key: String,question: String,detail: Int): String {
        var conn: HttpURLConnection?=null
        return try {
            val level=AnswerFormatter.instructionFor(detail)
            conn=(URL(endpoint).openConnection() as HttpURLConnection).apply { requestMethod="POST"; connectTimeout=12000; readTimeout=20000; doOutput=true; setRequestProperty("Content-Type","application/json; charset=utf-8"); if(key.isNotBlank()) setRequestProperty("Authorization","Bearer $key") }
            val payload=JSONObject().put("question",question).put("detail",detail).put("instruction",level)
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code=conn.responseCode; val stream=if(code in 200..299) conn.inputStream else conn.errorStream
            val body=stream?.bufferedReader()?.use{it.readText()}.orEmpty()
            if(code !in 200..299) "Server menolak permintaan (HTTP $code): ${body.take(300)}" else parseAnswer(body)
        } catch (_: java.net.SocketTimeoutException) { "Koneksi ke AI timeout. Coba lagi." }
          catch (_: java.net.UnknownHostException) { "Tidak ada koneksi internet atau alamat server tidak ditemukan." }
          catch (e: Exception) { "Gagal menghubungi AI: ${e.localizedMessage ?: "kesalahan jaringan"}" }
        finally { conn?.disconnect() }
    }
    private fun parseAnswer(body:String):String = AnswerFormatter.parseAnswer(body)
    private fun finish(message:String) { sendBroadcast(Intent(ACTION_RESULT).setPackage(packageName).putExtra(EXTRA_RESULT,message).putExtra(EXTRA_STATUS,"Pemindaian selesai")); cleanup(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
    private fun cleanup() { try { display?.release() } catch (_:Exception) {}; display=null; try { reader?.close() } catch (_:Exception) {}; reader=null; try { projection?.stop() } catch (_:Exception) {}; projection=null }
    private fun createChannel() { if(Build.VERSION.SDK_INT>=26) { val c=NotificationChannel(CHANNEL,"Pemindaian Pijar",NotificationManager.IMPORTANCE_LOW); getSystemService(NotificationManager::class.java).createNotificationChannel(c) } }
    override fun onDestroy() { cleanup(); super.onDestroy() }
}
