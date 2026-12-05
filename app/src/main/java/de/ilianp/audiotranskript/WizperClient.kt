package de.ilianp.audiotranskript

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

/** Raised for any user-facing transcription failure. */
class WizperException(message: String) : Exception(message)

/**
 * Orchestrates transcription: every message goes to OpenRouter (MAI-Transcribe-2.5). There used
 * to be fallbacks (Groq, Soniox); they were dropped once MAI-Transcribe had proven reliable, which
 * keeps the app to one provider - one key to enter, one privacy policy to point at.
 */
object WizperClient {

    suspend fun transcribe(
        context: Context,
        audioUri: Uri,
        openRouterApiKey: String,
        languageCode: String,
    ): String {
        // Checked before the file is touched, so a missing key reports itself as such rather
        // than as whatever reading the audio happens to run into.
        requireKey(openRouterApiKey)
        return transcribe(readAudio(context, audioUri), openRouterApiKey, languageCode)
    }

    /**
     * Transcribes audio that has already been read.
     *
     * The caller keeps the [AudioPayload] because the bytes are needed twice: once for the
     * upload, and once for the copy [TranscriptHistory] keeps so the message stays playable
     * after the shared URI's grant is gone.
     *
     * A cancellation (the user pressing "Abbrechen") stays a cancellation: the blocking HTTP call
     * only notices that the job is gone once it returns - often with an I/O error of its own, which
     * is why the job is checked before any failure is reported. Turning it into a transcription
     * error would show "Abbrechen" as a failure and let the abandoned run write its state over a
     * newer one.
     */
    suspend fun transcribe(
        payload: AudioPayload,
        openRouterApiKey: String,
        languageCode: String,
    ): String {
        requireKey(openRouterApiKey)
        return try {
            OpenRouterClient.transcribe(payload, openRouterApiKey, languageCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            throw WizperException("Transkription fehlgeschlagen: ${e.message}")
        }
    }

    /**
     * Transcribes a batch of messages - several voice messages in a row from the same chat - and
     * returns one transcript per message, in the order given.
     *
     * One request per message rather than one for stitched-together audio: the files may not
     * even share a codec, and cutting audio on the device buys nothing the caller cannot get by
     * joining the texts. The requests run side by side (at most [MAX_PARALLEL] at a time, to
     * stay clear of provider rate limits). One message failing fails the batch, naming the
     * message, and cancels the rest.
     *
     * [onProgress] reports how many messages are done so far.
     */
    suspend fun transcribeAll(
        payloads: List<AudioPayload>,
        openRouterApiKey: String,
        languageCode: String,
        onProgress: (done: Int) -> Unit = {},
    ): List<String> {
        requireKey(openRouterApiKey)
        val done = AtomicInteger(0)
        val permits = Semaphore(MAX_PARALLEL)
        return coroutineScope {
            payloads.mapIndexed { index, payload ->
                async {
                    val text = permits.withPermit {
                        try {
                            transcribe(payload, openRouterApiKey, languageCode)
                        } catch (e: WizperException) {
                            if (payloads.size == 1) throw e
                            throw WizperException("Nachricht ${index + 1} von ${payloads.size}:\n${e.message}")
                        }
                    }
                    onProgress(done.incrementAndGet())
                    text
                }
            }.awaitAll()
        }
    }

    /** Joins a batch's transcripts into the one text that is copied or shared. */
    fun joinTranscripts(texts: List<String>): String = texts.joinToString("\n\n")

    /** A single message as it is; a batch with its messages numbered, like on screen. */
    fun numberedTranscripts(texts: List<String>): String =
        if (texts.size == 1) {
            texts.single()
        } else {
            texts.mapIndexed { i, s -> "Nachricht ${i + 1}:\n$s" }.joinToString("\n\n")
        }

    /** How many messages of a batch are sent to a provider at the same time. */
    private const val MAX_PARALLEL = 3

    private fun requireKey(openRouterApiKey: String) {
        if (openRouterApiKey.isBlank()) {
            throw WizperException("Kein OpenRouter-API-Key gesetzt. Bitte in den Einstellungen eintragen.")
        }
    }
}
