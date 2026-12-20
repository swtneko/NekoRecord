package tcuongdz.neko.record.capture

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Reads the text of the picture that the encoder sends, and calls [onMatch]
 * when one of the end markers is on it.
 *
 * Frames come from the running encoder (GL takePhoto), so the app does not
 * need a second screen capture session.
 */
class ScreenTextDetector(
    private val markers: List<String>,
    private val intervalMs: Long,
    private val onMatch: (String) -> Unit,
    private val onLog: (String) -> Unit
) {

    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    private var job: Job? = null
    private var running = false

    fun start(scope: CoroutineScope, frame: (onFrame: (Bitmap?) -> Unit) -> Unit) {
        if (markers.isEmpty()) {
            onLog("No end markers set, text detection is skipped")
            return
        }
        if (running) return
        running = true
        job = scope.launch {
            while (isActive) {
                delay(intervalMs)
                val bitmap = grab(frame)
                if (bitmap == null) {
                    onLog("Cannot read a frame for text detection")
                    continue
                }
                val text = readText(bitmap)
                bitmap.recycle()
                if (text.isNullOrBlank()) continue
                val lower = text.lowercase()
                val hit = markers.firstOrNull { lower.contains(it.lowercase()) }
                if (hit != null) onMatch(hit)
            }
        }
        onLog("Text detection is on (${markers.size} markers)")
    }

    private suspend fun grab(frame: (onFrame: (Bitmap?) -> Unit) -> Unit): Bitmap? {
        val deferred = CompletableDeferred<Bitmap?>()
        frame { bitmap ->
            if (!deferred.isCompleted) deferred.complete(bitmap)
        }
        return withTimeoutOrNull(3000) { deferred.await() }
    }

    private suspend fun readText(bitmap: Bitmap): String? = withTimeoutOrNull(5000) {
        suspendCancellableCoroutine<String?> { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { result -> if (cont.isActive) cont.resume(result.text) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        running = false
    }
}
