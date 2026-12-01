package com.sou.pijarassistant

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {
    private lateinit var backend: EditText
    private lateinit var prompt: EditText
    private lateinit var output: TextView
    private lateinit var depth: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF081B2D.toInt())
        }
        fun label(s: String, size: Float = 16f) = TextView(this).apply {
            text = s; textSize = size; setTextColor(0xFFEAF5FF.toInt())
            setPadding(0, 10, 0, 8)
        }
        fun field(hintText: String, multiline: Boolean = false) = EditText(this).apply {
            hint = hintText; setHintTextColor(0xFF8CA9C2.toInt())
            setTextColor(0xFFFFFFFF.toInt()); setPadding(14, 12, 14, 12)
            setBackgroundColor(0xFF15334D.toInt())
            if (multiline) { minLines = 4; gravity = Gravity.TOP; }
        }
        root.addView(label("PIJAR ASSISTANT", 26f))
        root.addView(label("Asisten belajar AI • Minimal Blue"))
        backend = field("URL backend HTTPS, contoh: https://alamat-worker.workers.dev")
        backend.setText(getPreferences(0).getString("backend", ""))
        root.addView(label("Backend AI"))
        root.addView(backend, ViewGroup.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(label("Tingkat detail penjelasan: 10–100"))
        depth = SeekBar(this).apply { max = 90; progress = 40 }
        root.addView(depth)
        root.addView(label("Teks atau soal latihan"))
        prompt = field("Tempel teks latihan di sini…", true)
        root.addView(prompt, LinearLayout.LayoutParams(-1, 0, 1f))
        val send = Button(this).apply { text = "Jelaskan untuk belajar" }
        root.addView(send)
        val overlay = Button(this).apply { text = "Aktifkan Floating Orb" }
        root.addView(overlay)
        output = label("Hasil penjelasan akan muncul di sini.")
        root.addView(output)
        setContentView(root)

        send.setOnClickListener {
            getPreferences(0).edit().putString("backend", backend.text.toString().trim()).apply()
            val url = backend.text.toString().trim()
            val question = prompt.text.toString().trim()
            if (url.isBlank() || question.isBlank()) {
                output.text = "Isi URL backend dan teks latihan terlebih dahulu."; return@setOnClickListener
            }
            output.text = "Menghubungi AI…"
            CoroutineScope(Dispatchers.IO).launch {
                val result = runCatching { callBackend(url, question, depth.progress + 10) }
                    .getOrElse { "Gagal: ${it.message}" }
                withContext(Dispatchers.Main) { output.text = result }
            }
        }
        overlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            } else {
                startService(Intent(this, FloatingService::class.java))
                Toast.makeText(this, "Floating Orb aktif", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun callBackend(endpoint: String, question: String, detail: Int): String {
        if (!endpoint.startsWith("https://")) error("URL backend harus diawali https://")
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 30000
            instanceFollowRedirects = false
            doOutput = true; setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            val body = JSONObject().put("text", question)
                .put("detail", detail).put("purpose", "learning_explanation").toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code in 300..399) error("Alamat itu mengalihkan ke halaman lain (HTTP $code). Pakai URL backend API, bukan halaman web.")
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code: ${response.take(300)}")
            return runCatching { JSONObject(response).optString("text", response) }.getOrDefault(response)
        } finally {
            conn.disconnect()
        }
    }
}
