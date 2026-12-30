package org.schabi.parakeetype.settings.model

import android.content.Context
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Copy signed assets once. Do not expose a half-written pack after a kill or rotation. */
internal object Bundled {
    private val lock = Mutex()
    suspend fun install(context: Context, progress: (Float) -> Unit = {}) = withContext(Dispatchers.IO) {
        lock.withLock {
            if (ModelStorageManager.isModelReady(context)) return@withLock
            val target = ModelStorageManager.getModelDir(context)
            val stage = File(target.parentFile, ".dual-staging")
            stage.deleteRecursively()
            check(stage.mkdirs())
            val files = ModelRegistry[ModelId.DEFAULT].files
            val buffer = ByteArray(256 * 1024)
            var copied = 0L
            var last = 0L
            try {
                for (entry in files) {
                    val hash = MessageDigest.getInstance("SHA-256")
                    val dest = File(stage, entry.filename)
                    dest.parentFile!!.mkdirs()
                    context.assets.open("dictation/" + entry.filename).use { input ->
                        dest.outputStream().use { out ->
                            while (true) {
                                ensureActive()
                                val n = input.read(buffer)
                                if (n < 0) break
                                out.write(buffer, 0, n)
                                hash.update(buffer, 0, n)
                                copied += n
                                if (copied - last >= 4_000_000L) {
                                    progress((copied / 1_293_000_000f).coerceAtMost(0.99f))
                                    last = copied
                                }
                            }
                            out.fd.sync()
                        }
                    }
                    check(hash.digest().joinToString("") { "%02x".format(it) } == entry.sha256) {
                        "Incorrect bundled asset: " + entry.filename
                    }
                }
                if (target.exists()) check(target.deleteRecursively())
                check(stage.renameTo(target))
                progress(1f)
            } finally {
                stage.deleteRecursively()
            }
        }
        Unit
    }
}
