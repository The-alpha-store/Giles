package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class ThumbnailResult(
    val bitmap: Bitmap? = null,
    val videoDurationLabel: String? = null,
    val textSnippet: String? = null,
)

/**
 * Memory-bounded native thumbnail generator for Images, Videos, Audio album art,
 * PDF page-1 previews, APK app icons, and short text/code previews.
 */
object OrbynThumbnailCache {

    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(8 * 1024, 32 * 1024)

    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val durationCache = ConcurrentHashMap<String, String>()
    private val snippetCache = ConcurrentHashMap<String, String>()

    fun cacheKey(item: OrbynItem, targetPx: Int): String = "${item.id}:${item.modifiedMillis}:$targetPx"

    fun peekBitmap(item: OrbynItem, targetPx: Int): Bitmap? = bitmapCache.get(cacheKey(item, targetPx))

    fun peekDuration(item: OrbynItem): String? = durationCache[item.id]

    fun peekSnippet(item: OrbynItem): String? = snippetCache[item.id]

    suspend fun load(
        context: Context,
        item: OrbynItem,
        targetPx: Int = 256,
        includeTextSnippet: Boolean = false,
    ): ThumbnailResult = withContext(Dispatchers.IO) {
        if (item.isFolder) return@withContext ThumbnailResult()

        val key = cacheKey(item, targetPx)
        val cachedBmp = bitmapCache.get(key)
        val cachedDur = durationCache[item.id]
        val cachedSnip = if (includeTextSnippet) snippetCache[item.id] else null

        if (cachedBmp != null || (includeTextSnippet && item.previewKind == PreviewKind.CODE && cachedSnip != null)) {
            return@withContext ThumbnailResult(cachedBmp, cachedDur, cachedSnip)
        }

        var bmp: Bitmap? = null
        var durLabel: String? = cachedDur
        var snippet: String? = cachedSnip

        runCatching {
            when (item.previewKind) {
                PreviewKind.IMAGE -> bmp = decodeImageThumbnail(context, item, targetPx)
                PreviewKind.VIDEO -> {
                    val (frame, dur) = decodeVideoThumbnail(context, item, targetPx)
                    bmp = frame
                    if (dur != null) {
                        durLabel = dur
                        durationCache[item.id] = dur
                    }
                }
                PreviewKind.AUDIO -> bmp = decodeAudioArt(context, item, targetPx)
                PreviewKind.PDF -> bmp = decodePdfThumbnail(context, item, targetPx)
                PreviewKind.APK -> bmp = decodeApkIcon(context, item, targetPx)
                PreviewKind.CODE -> if (includeTextSnippet) {
                    snippet = readMiniSnippet(context, item)
                    if (!snippet.isNullOrBlank()) snippetCache[item.id] = snippet!!
                }
                else -> Unit
            }
        }

        if (bmp != null) {
            bitmapCache.put(key, bmp)
        }
        ThumbnailResult(bitmap = bmp, videoDurationLabel = durLabel, textSnippet = snippet)
    }

    private fun decodeImageThumbnail(context: Context, item: OrbynItem, targetPx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = when {
                item.absolutePath != null -> {
                    val f = File(item.absolutePath)
                    if (!f.exists()) return null
                    ImageDecoder.createSource(f)
                }
                item.contentUriString != null -> ImageDecoder.createSource(context.contentResolver, Uri.parse(item.contentUriString))
                else -> return null
            }
            return runCatching {
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
                    if (maxDim > targetPx) {
                        val scale = targetPx.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1),
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
        }

        fun open() = when {
            item.absolutePath != null -> File(item.absolutePath).inputStream()
            item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
            else -> null
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while ((bounds.outWidth / 2) / sample >= targetPx && (bounds.outHeight / 2) / sample >= targetPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return open()?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun decodeVideoThumbnail(context: Context, item: OrbynItem, targetPx: Int): Pair<Bitmap?, String?> {
        val retriever = MediaMetadataRetriever()
        return try {
            when {
                item.absolutePath != null -> retriever.setDataSource(item.absolutePath)
                item.contentUriString != null -> retriever.setDataSource(context, Uri.parse(item.contentUriString))
                else -> return null to null
            }
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val durLabel = durMs?.takeIf { it > 0 }?.let { formatDurationShort(it) }
            val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, targetPx, targetPx)
                    ?: retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, targetPx, targetPx)
            } else {
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?.let { scaleDown(it, targetPx) }
            }
            frame to durLabel
        } catch (_: Throwable) {
            null to null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeAudioArt(context: Context, item: OrbynItem, targetPx: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            when {
                item.absolutePath != null -> retriever.setDataSource(item.absolutePath)
                item.contentUriString != null -> retriever.setDataSource(context, Uri.parse(item.contentUriString))
                else -> return null
            }
            val art = retriever.embeddedPicture ?: return null
            val raw = BitmapFactory.decodeByteArray(art, 0, art.size) ?: return null
            scaleDown(raw, targetPx)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodePdfThumbnail(context: Context, item: OrbynItem, targetPx: Int): Bitmap? {
        val pfd: ParcelFileDescriptor = when {
            item.absolutePath != null -> ParcelFileDescriptor.open(File(item.absolutePath), ParcelFileDescriptor.MODE_READ_ONLY)
            item.contentUriString != null -> context.contentResolver.openFileDescriptor(Uri.parse(item.contentUriString), "r")
            else -> null
        } ?: return null

        return pfd.use { d ->
            PdfRenderer(d).use { renderer ->
                if (renderer.pageCount <= 0) return@use null
                renderer.openPage(0).use { page ->
                    val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val w = targetPx.coerceIn(96, 360)
                    val h = (w * aspect).toInt().coerceIn(96, 480)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }

    private fun decodeApkIcon(context: Context, item: OrbynItem, targetPx: Int): Bitmap? {
        val path = item.absolutePath ?: return null
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(path, 0)
        } ?: return null
        val appInfo = info.applicationInfo ?: return null
        appInfo.sourceDir = path
        appInfo.publicSourceDir = path
        val drawable = runCatching { appInfo.loadIcon(pm) }.getOrNull() ?: return null
        return drawableToBitmap(drawable, targetPx.coerceAtMost(192))
    }

    private fun readMiniSnippet(context: Context, item: OrbynItem): String? {
        val stream = when {
            item.absolutePath != null -> File(item.absolutePath).inputStream()
            item.contentUriString != null -> context.contentResolver.openInputStream(Uri.parse(item.contentUriString))
            else -> null
        } ?: return null
        return stream.use { input ->
            val buf = ByteArray(480)
            val n = input.read(buf)
            if (n <= 0) return@use null
            String(buf, 0, n, Charsets.UTF_8)
                .replace("\r\n", "\n")
                .lines()
                .take(5)
                .joinToString("\n")
                .take(180)
        }
    }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val curMax = maxOf(src.width, src.height)
        if (curMax <= maxDim) return src
        val ratio = maxDim.toFloat() / curMax.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (src.width * ratio).toInt().coerceAtLeast(1),
            (src.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = 128): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return scaleDown(drawable.bitmap, sizePx)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }

    fun formatDurationShort(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
