package org.schabi.parakeetype.inference

import java.io.File
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue

class BilingualTest {
    @Test fun classificationFallback() {
        assertEquals("sv", chooseLanguage("Hej, vad ska vi göra?", null, null))
        assertEquals("en", chooseLanguage("Send the message to Anna", null, "sv"))
        assertEquals("sv", chooseLanguage("Lars", null, "sv"))
    }

    @Test fun streamingBothModels() = runBlocking {
        val root = System.getenv("BILINGUAL_TEST_ROOT")
        assumeTrue(root != null)
        val pack = File(root, "pack")
        val mode = MutableStateFlow<String?>("auto")
        val engine = DualEngine(null, 2, 0)
        val repo = InferenceRepository(engine, modeFlow = mode)
        try {
            engine.load(pack)
            for ((setting, expected) in listOf("sv" to "sv", "en" to "en", "auto" to "sv",
                "auto" to "en", "keyboard" to "sv", "keyboard" to "en")) {
                mode.value = setting
                val chunks = File(root,"fixtures/$expected.wav").inputStream().use { WavReader().loadAsChunks(it) }
                var used = ""
                val results = repo.transcribe(chunks.asFlow(), languageHint = if (setting=="keyboard") expected else null,
                    languageChanged = { used = it }).toList()
                results.filterIsInstance<TranscriptResult.Failure>().firstOrNull()?.let { throw it.cause }
                val partials = results.filterIsInstance<TranscriptResult.Partial>().map { it.text }
                val text = results.filterIsInstance<TranscriptResult.Final>().joinToString(" ") { it.text }
                println("$setting/$expected selected=$used previews=$partials final=$text")
                assertEquals(expected, used)
                assertTrue(partials.any { it.isNotBlank() })
                assertTrue(text.contains(if (expected == "sv") "Stockholm" else "London", ignoreCase = true))
            }
        } finally { engine.close() }
        Unit
    }
}
