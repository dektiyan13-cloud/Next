package com.pijar.assistant

import org.json.JSONException
import org.json.JSONObject

/**
 * Logika murni (tanpa Android Context) untuk:
 * - memilih instruksi tingkat detail berdasarkan nilai slider, dan
 * - membaca teks jawaban dari respons backend.
 * Dipisahkan dari CaptureService agar bisa diuji dengan unit test JVM biasa.
 */
object AnswerFormatter {
    const val MIN_DETAIL = 10
    const val MAX_DETAIL = 100
    const val MAX_RAW_LENGTH = 4000

    const val INSTRUCTION_SHORT = "Jawab singkat dan langsung pada inti."
    const val INSTRUCTION_STEPS = "Berikan jawaban dengan langkah penyelesaian terstruktur."
    const val INSTRUCTION_DEEP =
        "Berikan penjelasan konsep mendalam, rumus atau alasan, serta verifikasi langkah demi langkah."

    const val EMPTY_RESPONSE = "Server tidak mengirim jawaban."

    /** Nilai di luar 10–100 dijepit ke batas terdekat. */
    fun clampDetail(detail: Int): Int = detail.coerceIn(MIN_DETAIL, MAX_DETAIL)

    /** 10–30 → singkat, 31–70 → langkah terstruktur, 71–100 → penjelasan mendalam. */
    fun instructionFor(detail: Int): String {
        val d = clampDetail(detail)
        return when {
            d <= 30 -> INSTRUCTION_SHORT
            d <= 70 -> INSTRUCTION_STEPS
            else -> INSTRUCTION_DEEP
        }
    }

    /**
     * Mengambil field "answer", lalu "text", dari objek JSON.
     * Jika body bukan objek JSON, body mentah dikembalikan (dipotong ke 4000 karakter).
     * Nilai null / kosong pada field dianggap tidak ada.
     */
    fun parseAnswer(body: String): String {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return EMPTY_RESPONSE
        return try {
            val json = JSONObject(trimmed)
            textField(json, "answer") ?: textField(json, "text") ?: trimmed.take(MAX_RAW_LENGTH)
        } catch (_: JSONException) {
            trimmed.take(MAX_RAW_LENGTH)
        }
    }

    private fun textField(json: JSONObject, key: String): String? {
        if (!json.has(key) || json.isNull(key)) return null
        return json.optString(key, "").trim().takeIf { it.isNotEmpty() }
    }
}
