package com.pijar.assistant

import com.pijar.assistant.AnswerFormatter.EMPTY_RESPONSE
import com.pijar.assistant.AnswerFormatter.INSTRUCTION_DEEP
import com.pijar.assistant.AnswerFormatter.INSTRUCTION_SHORT
import com.pijar.assistant.AnswerFormatter.INSTRUCTION_STEPS
import com.pijar.assistant.AnswerFormatter.MAX_RAW_LENGTH
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerFormatterTest {

    // ---------- instructionFor: happy path ----------

    @Test fun `nilai rendah memberi instruksi singkat`() =
        assertEquals(INSTRUCTION_SHORT, AnswerFormatter.instructionFor(20))

    @Test fun `nilai tengah memberi instruksi langkah`() =
        assertEquals(INSTRUCTION_STEPS, AnswerFormatter.instructionFor(50))

    @Test fun `nilai tinggi memberi instruksi mendalam`() =
        assertEquals(INSTRUCTION_DEEP, AnswerFormatter.instructionFor(90))

    // ---------- instructionFor: batas antar-tingkat ----------

    @Test fun `batas bawah dan atas tiap tingkat`() {
        assertEquals(INSTRUCTION_SHORT, AnswerFormatter.instructionFor(10))
        assertEquals(INSTRUCTION_SHORT, AnswerFormatter.instructionFor(30))
        assertEquals(INSTRUCTION_STEPS, AnswerFormatter.instructionFor(31))
        assertEquals(INSTRUCTION_STEPS, AnswerFormatter.instructionFor(70))
        assertEquals(INSTRUCTION_DEEP, AnswerFormatter.instructionFor(71))
        assertEquals(INSTRUCTION_DEEP, AnswerFormatter.instructionFor(100))
    }

    // ---------- instructionFor: di luar rentang ----------

    @Test fun `nilai di bawah 10 dijepit ke singkat`() {
        assertEquals(INSTRUCTION_SHORT, AnswerFormatter.instructionFor(0))
        assertEquals(INSTRUCTION_SHORT, AnswerFormatter.instructionFor(-5))
        assertEquals(INSTRUCTION_SHORT, AnswerFormatter.instructionFor(Int.MIN_VALUE))
    }

    @Test fun `nilai di atas 100 dijepit ke mendalam`() {
        assertEquals(INSTRUCTION_DEEP, AnswerFormatter.instructionFor(150))
        assertEquals(INSTRUCTION_DEEP, AnswerFormatter.instructionFor(Int.MAX_VALUE))
    }

    @Test fun `clampDetail menjaga rentang 10 sampai 100`() {
        assertEquals(10, AnswerFormatter.clampDetail(3))
        assertEquals(55, AnswerFormatter.clampDetail(55))
        assertEquals(100, AnswerFormatter.clampDetail(101))
    }

    // ---------- parseAnswer: happy path ----------

    @Test fun `membaca field answer`() =
        assertEquals("x = 4", AnswerFormatter.parseAnswer("""{"answer":"x = 4"}"""))

    @Test fun `answer diutamakan dibanding text`() =
        assertEquals("A", AnswerFormatter.parseAnswer("""{"answer":"A","text":"B"}"""))

    @Test fun `memakai field text jika answer tidak ada`() =
        assertEquals("B", AnswerFormatter.parseAnswer("""{"text":"B"}"""))

    @Test fun `mempertahankan baris baru dan unicode`() =
        assertEquals(
            "Langkah 1: 2x = 8\nLangkah 2: x = 4 ✓",
            AnswerFormatter.parseAnswer("""{"answer":"Langkah 1: 2x = 8\nLangkah 2: x = 4 ✓"}""")
        )

    // ---------- parseAnswer: field null / kosong ----------

    @Test fun `answer null tidak menjadi teks null`() =
        assertEquals("B", AnswerFormatter.parseAnswer("""{"answer":null,"text":"B"}"""))

    @Test fun `answer kosong jatuh ke text`() =
        assertEquals("B", AnswerFormatter.parseAnswer("""{"answer":"   ","text":"B"}"""))

    @Test fun `objek tanpa answer dan text mengembalikan body`() =
        assertEquals("""{"result":"ok"}""", AnswerFormatter.parseAnswer("""{"result":"ok"}"""))

    @Test fun `answer berupa angka diubah ke string`() =
        assertEquals("42", AnswerFormatter.parseAnswer("""{"answer":42}"""))

    // ---------- parseAnswer: body bukan objek JSON ----------

    @Test fun `teks biasa dikembalikan apa adanya`() =
        assertEquals("Jawabannya 4", AnswerFormatter.parseAnswer("Jawabannya 4"))

    @Test fun `array JSON dikembalikan mentah`() =
        assertEquals("""["a","b"]""", AnswerFormatter.parseAnswer("""["a","b"]"""))

    @Test fun `JSON rusak dikembalikan mentah`() =
        assertEquals("""{"answer":""", AnswerFormatter.parseAnswer("""{"answer":"""))

    @Test fun `body kosong atau spasi memberi pesan jelas`() {
        assertEquals(EMPTY_RESPONSE, AnswerFormatter.parseAnswer(""))
        assertEquals(EMPTY_RESPONSE, AnswerFormatter.parseAnswer("  \n\t "))
    }

    @Test fun `body panjang dipotong ke batas maksimum`() {
        val long = "a".repeat(MAX_RAW_LENGTH + 500)
        assertEquals(MAX_RAW_LENGTH, AnswerFormatter.parseAnswer(long).length)
    }

    @Test fun `body tepat di batas tidak dipotong`() {
        val exact = "b".repeat(MAX_RAW_LENGTH)
        assertEquals(exact, AnswerFormatter.parseAnswer(exact))
    }

    @Test fun `spasi di sekitar body dan answer dibuang`() =
        assertEquals("C", AnswerFormatter.parseAnswer("""   {"answer":"  C  "}  """))
}
