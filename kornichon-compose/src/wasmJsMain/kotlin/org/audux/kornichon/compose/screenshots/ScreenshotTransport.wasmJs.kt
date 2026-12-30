package org.audux.kornichon.compose.screenshots

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.Promise
import kotlinx.coroutines.suspendCancellableCoroutine

public actual fun defaultScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport = HttpScreenshotTransport()

internal actual fun createFileScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport =
    error("File screenshots are not supported on wasmJs; use the Karma middleware transport.")

/**
 * A [ScreenshotTransport] that talks to the Kornichon Karma middleware.
 *
 * The middleware serves golden screenshots under [goldenBaseUrl] and diagnostic output under
 * [outputBaseUrl]. Bodies are base64-encoded text so the transport does not need binary JS interop.
 */
@OptIn(ExperimentalWasmJsInterop::class)
public class HttpScreenshotTransport(
    private val goldenBaseUrl: String = "/kornichon-screenshots",
    private val outputBaseUrl: String = "/kornichon-screenshots-output",
) : ScreenshotTransport {
    override suspend fun read(path: String): ByteArray? {
        val text =
            fetchText("$goldenBaseUrl/$path").awaitJs { value ->
                value?.let(::jsStringToKotlin)
            }
        return text?.let { Base64.Default.decode(it) }
    }

    override suspend fun write(path: String, bytes: ByteArray) {
        postText("$goldenBaseUrl/$path", Base64.Default.encode(bytes)).awaitJs { null }
    }

    override suspend fun writeOutput(path: String, bytes: ByteArray) {
        postText("$outputBaseUrl/$path", Base64.Default.encode(bytes)).awaitJs { null }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun fetchText(url: String): Promise<JsAny?> =
    js("fetch(url).then(r => r.ok ? r.text() : null)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun postText(url: String, body: String): Promise<JsAny?> =
    js(
        "fetch(url, { method: 'POST', headers: { 'Content-Type': 'text/plain' }, body: body })" +
            ".then(r => r.ok ? null : Promise.reject(new Error('HTTP ' + r.status)))",
    )

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsStringToKotlin(value: JsAny): String = js("value")

@OptIn(ExperimentalWasmJsInterop::class)
private suspend fun <T> Promise<JsAny?>.awaitJs(transform: (JsAny?) -> T): T =
    suspendCancellableCoroutine { continuation ->
        then(
            onFulfilled = { value ->
                continuation.resume(transform(value))
                null
            },
            onRejected = { error ->
                continuation.resumeWithException(
                    IllegalStateException("Screenshot transport request failed: $error"),
                )
                null
            },
        )
    }
