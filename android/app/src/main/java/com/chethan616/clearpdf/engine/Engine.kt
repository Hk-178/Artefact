package com.chethan616.clearpdf.engine

import android.graphics.Bitmap
import com.chethan616.clearpdf.R
import com.chethan616.clearpdf.core.MobileException
import com.chethan616.clearpdf.core.MobileSession
import com.chethan616.clearpdf.core.RenderedImage
import com.chethan616.clearpdf.core.initLogging
import com.chethan616.clearpdf.text
import java.nio.ByteBuffer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The engine (Rust: `engine/mobile`) as the app uses it: one [MobileSession]
 * and the threads its blocking calls run on. Never call the session from the main thread: tools
 * are quick, renders and saves are not.
 */
class Engine private constructor(val session: MobileSession) {
    /** Tools run one at a time, in the order the UI issued them. */
    val commands: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)

    /** Page renders: the view's pages and tiles. */
    val renders: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(2)

    /** Thumbnails (page grids, recent files). */
    val thumbnails: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

    /** Run [block] on the session, after the commands issued before it. */
    suspend fun <T> command(block: MobileSession.() -> T): T = withContext(commands) { session.block() }

    /**
     * Run the engine tool [name] (the tools of `pdfcraft-cli run` and MCP; pages are 1-based)
     * with [args], after the commands issued before it. Throws [MobileException] with a message
     * for the user when the tool refuses or fails.
     */
    suspend fun tool(name: String, args: Map<String, Any?> = emptyMap()): JSONObject = command {
        val out = execute(name, toJson(args).toString())
        if (out.trimStart().startsWith("{")) JSONObject(out) else JSONObject().put("result", out)
    }

    fun trimMemory() = session.releaseMemory()

    companion object {
        fun open(): Engine {
            initLogging()
            // the paper of documents that give none (plain text, Markdown) follows the reader's region
            return Engine(MobileSession().apply { setLocale(java.util.Locale.getDefault().toLanguageTag()) })
        }

        /** Maps, lists, arrays and plain values as JSON (nulls are left out of objects). */
        fun toJson(value: Any?): Any = when (value) {
            null -> JSONObject.NULL
            is Map<*, *> -> JSONObject().apply { for ((k, v) in value) if (v != null) put(k.toString(), toJson(v)) }
            is Iterable<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
            is IntArray -> JSONArray().apply { value.forEach { put(it) } }
            is DoubleArray -> JSONArray().apply { value.forEach { put(it) } }
            is FloatArray -> JSONArray().apply { value.forEach { put(it.toDouble()) } }
            is Array<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
            is Float -> value.toDouble()
            is UInt -> value.toLong()
            is ULong -> value.toLong()
            else -> value
        }
    }
}

/** The pixels as a bitmap: the engine's premultiplied RGBA bytes are the `ARGB_8888` memory layout. */
fun RenderedImage.toBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    if (rgba.size >= bitmap.byteCount) bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(rgba))
    return bitmap
}

/** The user-facing message of an engine failure. */
val Throwable.userMessage: String
    get() = when (this) {
        is MobileException.NeedsPassword -> text(R.string.files_error_needs_password)
        is MobileException.WrongPassword -> text(R.string.common_wrong_password)
        else -> message?.takeIf { it.isNotBlank() } ?: text(R.string.files_error_generic)
    }
