package org.schabi.parakeetype.inference

import ai.onnxruntime.OnnxTensor
import org.schabi.parakeetype.audio.AudioChunk
import org.schabi.parakeetype.recognition.LanguageDetector
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.*

/** A session owns its model until the last partial or final. Concurrent IME and
 * recognition clients must never exchange LSTM states or evict an in-use session. */
internal class DualEngine(
    private val detector: LanguageDetector?,
    private val threads: Int = 2,
    private val residency: Int = 0, // 0 on demand, 1 last used, 2 both
    private val preferred: String = "auto",
) : SpeechEngine {
    private lateinit var root: File
    private val closed = AtomicBoolean()
    private val loaded = LinkedHashMap<String, ParakeetEngine>()
    private val users = mutableMapOf<String, Int>()
    private var last = "en"
    override val isLoaded get() = ::root.isInitialized && !closed.get()
    override fun load(modelDir: File) {
        root = modelDir
        if (residency == 2) {
            acquire("en")
            release("en")
            acquire("sv")
            release("sv")
        } else if (residency == 1) {
            val first = if (preferred == "sv") "sv" else "en"
            acquire(first)
            release(first)
        }
    }

    @Synchronized private fun trim() {
        for (key in loaded.keys.toList()) {
            if ((users[key] ?: 0) > 0) continue
            if (closed.get() || residency == 0 || (residency == 1 && key != last))
                loaded.remove(key)?.close()
        }
    }

    @Synchronized private fun acquire(lang: String): ParakeetEngine {
        check(isLoaded)
        last = lang
        trim()
        val instance = loaded.getOrPut(lang) {
            val model = ParakeetEngine(threads)
            try {
                model.load(if (lang == "sv") File(root, "sv") else root)
                model.setLanguage(lang)
                model
            } catch (e: Throwable) {
                model.close()
                throw e
            }
        }
        users[lang] = (users[lang] ?: 0) + 1
        return instance
    }

    @Synchronized private fun release(lang: String) {
        users[lang] = users.getValue(lang) - 1
        trim()
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            // A service may be destroyed on the main thread during a slow native load.
            CoroutineScope(Dispatchers.IO).launch { trim() }
        }
    }

    override fun transcribe(chunk: AudioChunk): TranscriptResult {
        val lang = if (preferred == "sv") "sv" else "en"
        val engine = acquire(lang)
        return try { engine.transcribe(chunk) } finally { release(lang) }
    }

    // Open a separate stream per collector. No native weights are needed before speech.
    inner class Stream(private val mode: String, hint: String?, val changed: (String) -> Unit) :
        ChunkStreamingEngine, AutoCloseable {
        private val locale = hint?.take(2)?.lowercase()?.takeIf { it == "sv" || it == "en" }
        private val fixed = when (mode) {
            "sv", "en" -> mode
            "keyboard" -> locale
            else -> null
        }
        var language = fixed ?: "en"
            private set
        private var delegate: ParakeetEngine? = null
        private var selected = false

        private fun useModel(lang: String): ParakeetEngine {
            if (lang != language) {
                close()
                language = lang
            }
            return delegate ?: acquire(language).also { delegate = it }
        }

        // Both models have two 640-unit predictor layers and the identical blank ID.
        override fun initialTdtState() = TdtState(FloatArray(1280), FloatArray(1280), 8192)

        override fun encodeBuffer(samples: FloatArray): Pair<OnnxTensor, Int> {
            if (!selected) {
                if (fixed == null) {
                    // Decode one preview with Ultra. Reuse its features for English.
                    // Decide before emitting tokens so no cross-model state is carried.
                    val ultra = useModel("en")
                    val encoded = ultra.encodeBuffer(samples)
                    var handOff = false
                    try {
                        val scan = ultra.decodeChunk(encoded.first, encoded.second, 0,
                            encoded.second, ultra.initialTdtState())
                        val txt = ultra.detokenizeTokens(scan.tokens)
                        val lang = chooseLanguage(txt, detector, locale)
                        if (lang == "en") {
                            selected = true
                            changed("en")
                            handOff = true
                            return encoded
                        }
                    } finally {
                        if (!handOff) encoded.first.close()
                    }
                    useModel("sv")
                } else useModel(fixed)
                selected = true
                changed(language)
            }
            return checkNotNull(delegate).encodeBuffer(samples)
        }
        override fun decodeChunk(encoderOut: OnnxTensor, totalLength: Int, frameStart: Int,
                                 frameEnd: Int, state: TdtState) =
            checkNotNull(delegate).decodeChunk(encoderOut, totalLength, frameStart, frameEnd, state)
        override fun detokenizeTokens(tokens: List<Int>) = delegate?.detokenizeTokens(tokens).orEmpty()
        override fun wordTokenRanges(tokens: List<Int>) = delegate?.wordTokenRanges(tokens).orEmpty()
        override fun close() {
            if (delegate != null) {
                delegate = null
                release(language)
            }
        }
    }
}

private val svWords = ("hej tack och jag du det den vi ni ett en på till är att har för kan inte med " +
    "från eller ska som min mitt din idag nu vill bra god morgon klockan var vad hur också " +
    "om ja nej kommer han hon men den här detta heter stockholm idag imorgon hemma efter innan " +
    "snälla skriv skicka ring köpa boka möte meddelande tid skulle finns hade gick mycket").split(' ').toSet()
private val enWords = ("hi hello thanks the this and is are i you it we they my for can to a an with " +
    "from what when how why would like want today now yes no he she please will good morning " +
    "meeting tomorrow send write time message call test of in that have not do there was name").split(' ').toSet()

internal fun chooseLanguage(text: String, detector: LanguageDetector?, hint: String?): String {
    val lower = text.lowercase()
    if (lower.any { it in "åäö" }) return "sv"
    val words = lower.split(Regex("[^a-z]+"))
    val margin = words.count { it in svWords } - words.count { it in enWords }
    if (kotlin.math.abs(margin) < 2 && text.isNotBlank()) {
        val top = detector?.detect(text)?.firstOrNull()
        if (top != null && top.score >= 0.65f) {
            val tag = top.languageTag.take(2).lowercase()
            if (tag == "sv" || tag == "en") return tag
        }
    }
    return when {
        margin > 0 -> "sv"
        margin < 0 -> "en"
        hint == "sv" -> "sv"
        else -> "en"
    }
}
