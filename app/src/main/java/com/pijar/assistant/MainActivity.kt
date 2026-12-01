package com.pijar.assistant

import android.app.Activity
import android.content.*
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val captureRequest = 4102
    private lateinit var status: TextView
    private lateinit var result: TextView
    private lateinit var endpoint: EditText
    private lateinit var apiKey: EditText
    private lateinit var detailLabel: TextView
    private var detail = 50

    private val resultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            result.text = intent?.getStringExtra(CaptureService.EXTRA_RESULT) ?: "Tidak ada hasil."
            status.text = intent?.getStringExtra(CaptureService.EXTRA_STATUS) ?: "Selesai"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        ContextCompat.registerReceiver(this, resultReceiver, IntentFilter(CaptureService.ACTION_RESULT), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 26, 22, 20); setBackgroundColor(0xFF071426.toInt()) }
        fun label(value: String, size: Float = 14f, color: Int = 0xFFF4F8FF.toInt()) = TextView(this).apply { text=value; textSize=size; setTextColor(color); setPadding(0,8,0,8) }
        root.addView(label("PIJAR ASSISTANT", 25f).apply { setTypeface(null, 1) })
        root.addView(label("AI Core • Asisten belajar pribadi", 14f, 0xFF9CB4D0.toInt()))
        detailLabel = label("Detail penjelasan: 50", 14f)
        root.addView(detailLabel)
        root.addView(SeekBar(this).apply { max=90; progress=40; setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { detail=p+10; detailLabel.text="Detail penjelasan: $detail" }
            override fun onStartTrackingTouch(s: SeekBar?) {}; override fun onStopTrackingTouch(s: SeekBar?) {}
        }) })
        root.addView(label("URL Backend Proxy (endpoint JSON)", 12f, 0xFF9CB4D0.toInt()))
        endpoint = EditText(this).apply { hint="https://server-anda/ask"; setSingleLine(); setTextColor(-1); setHintTextColor(0xFF718096.toInt()); setPadding(12,8,12,8); setBackgroundColor(0xFF10233B.toInt()) }
        root.addView(endpoint)
        root.addView(label("API Key (opsional, disimpan lokal)", 12f, 0xFF9CB4D0.toInt()))
        apiKey = EditText(this).apply { hint="API key"; inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD; setSingleLine(); setTextColor(-1); setHintTextColor(0xFF718096.toInt()); setPadding(12,8,12,8); setBackgroundColor(0xFF10233B.toInt()) }
        root.addView(apiKey)
        val prefs=getSharedPreferences("pijar_config", MODE_PRIVATE)
        endpoint.setText(prefs.getString("endpoint", "")); apiKey.setText(prefs.getString("key", ""))
        root.addView(Button(this).apply { text="Simpan Pengaturan"; setOnClickListener { prefs.edit().putString("endpoint",endpoint.text.toString().trim()).putString("key",apiKey.text.toString()).apply(); status.text="Pengaturan disimpan di perangkat." } })
        root.addView(Button(this).apply { text="Pindai Layar"; setOnClickListener { requestCapture() } })
        root.addView(Button(this).apply { text="Aktifkan Orb"; setOnClickListener { enableOrb() } })
        root.addView(Button(this).apply { text="Hentikan Orb"; setOnClickListener { stopService(Intent(this@MainActivity, OrbService::class.java)); status.text="Orb dihentikan." } })
        status=label("Status: Siap", 13f, 0xFFFFB74D.toInt())
        root.addView(status)
        root.addView(label("Hasil OCR dan jawaban", 17f).apply { setTypeface(null,1) })
        result=label("Belum ada pemindaian.", 14f, 0xFFD6E4F5.toInt()).apply { setPadding(14,14,14,14); setBackgroundColor(0xFF10233B.toInt()) }
        root.addView(ScrollView(this).apply { addView(result) }, LinearLayout.LayoutParams(-1,0,1f))
        root.addView(label("Pemindaian hanya berjalan setelah izin layar disetujui Android. Hindari memasukkan informasi pribadi.", 11f, 0xFF91A9C4.toInt()))
        setContentView(root)
    }

    private fun requestCapture() {
        val manager=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        status.text="Menunggu izin pemindaian layar…"
        startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
    }

    private fun enableOrb() {
        if (!Settings.canDrawOverlays(this)) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); status.text="Izinkan tampil di atas aplikasi lain, lalu aktifkan Orb lagi."; return }
        startService(Intent(this, OrbService::class.java)); status.text="Orb aktif. Ketuk Orb untuk membuka pemindaian dengan persetujuan Android."
    }

    @Deprecated("Activity result retained for broad Android 11 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode != captureRequest) return
        if (resultCode != Activity.RESULT_OK || data == null) { status.text="Izin pemindaian tidak diberikan."; return }
        val prefs=getSharedPreferences("pijar_config", MODE_PRIVATE)
        val intent=Intent(this,CaptureService::class.java).apply {
            putExtra(CaptureService.EXTRA_RESULT_CODE,resultCode); putExtra(CaptureService.EXTRA_DATA,data)
            putExtra(CaptureService.EXTRA_DETAIL,detail); putExtra(CaptureService.EXTRA_ENDPOINT,prefs.getString("endpoint", ""))
            putExtra(CaptureService.EXTRA_KEY,prefs.getString("key", ""))
        }
        startForegroundService(intent); status.text="Mengambil satu frame layar dan membaca teks…"
    }

    override fun onDestroy() { try { unregisterReceiver(resultReceiver) } catch (_: Exception) {}; super.onDestroy() }
}
