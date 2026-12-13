package com.example.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import androidx.core.net.toUri
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Extracts vibrant, contrast-safe dominant accent colors from user-selected wallet images
 * using purely in-memory quantized pixel clustering with zero external dependencies.
 */
object WalletImageColorExtractor {

    private data class ColorBucket(
        var weightedCount: Double = 0.0,
        var sumR: Double = 0.0,
        var sumG: Double = 0.0,
        var sumB: Double = 0.0
    )

    fun extractPaletteFromUri(
        context: Context,
        uriString: String,
        maxColors: Int = 5
    ): List<Long> {
        if (uriString.isBlank()) return emptyList()
        return runCatching {
            val uri = uriString.toUri()
            val bytes = when (uri.scheme) {
                "file" -> uri.path?.let { path -> File(path).takeIf { it.exists() }?.readBytes() }
                else -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return@runCatching emptyList()
            extractPaletteHexColors(bytes, maxColors = maxColors)
        }.getOrDefault(emptyList())
    }

    fun extractPaletteHexColors(
        bytes: ByteArray,
        maxColors: Int = 5
    ): List<Long> {
        if (bytes.isEmpty()) return emptyList()
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching emptyList()

            val targetMaxDim = 72
            var sampleSize = 1
            var w = boundsOpts.outWidth
            var h = boundsOpts.outHeight
            while (w / 2 >= targetMaxDim && h / 2 >= targetMaxDim) {
                sampleSize *= 2
                w /= 2
                h /= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@runCatching emptyList()

            val scaled = if (bitmap.width > targetMaxDim || bitmap.height > targetMaxDim) {
                val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                val outW = if (aspect >= 1f) targetMaxDim else (targetMaxDim * aspect).roundToInt().coerceAtLeast(1)
                val outH = if (aspect < 1f) targetMaxDim else (targetMaxDim / aspect).roundToInt().coerceAtLeast(1)
                bitmap.scale(outW, outH, true).also {
                    if (it !== bitmap) bitmap.recycle()
                }
            } else {
                bitmap
            }

            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            scaled.recycle()

            extractDominantColorsFromPixels(pixels = pixels, maxColors = maxColors)
        }.getOrDefault(emptyList())
    }

    /**
     * Pure-Kotlin pixel color quantizer tested on the JVM without requiring an Android runtime.
     */
    fun extractDominantColorsFromPixels(
        pixels: IntArray,
        maxColors: Int = 5
    ): List<Long> {
        if (pixels.isEmpty() || maxColors <= 0) return emptyList()
        val buckets = HashMap<Int, ColorBucket>()

        for (argb in pixels) {
            val alpha = (argb ushr 24) and 0xFF
            if (alpha < 140) continue

            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF

            val rf = r / 255f
            val gf = g / 255f
            val bf = b / 255f
            val maxC = max(rf, max(gf, bf))
            val minC = min(rf, min(gf, bf))
            val delta = maxC - minC
            val saturation = if (maxC == 0f) 0f else delta / maxC
            val value = maxC

            val isNearWhiteBg = value > 0.93f && saturation < 0.14f
            val isNearBlackBg = value < 0.11f
            val weight = when {
                isNearWhiteBg || isNearBlackBg -> 0.12
                else -> (1.0 + saturation * 4.5) * (if (value in 0.18f..0.90f) 1.25 else 0.7)
            }

            val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
            val bucket = buckets.getOrPut(key) { ColorBucket() }
            bucket.weightedCount += weight
            bucket.sumR += r * weight
            bucket.sumG += g * weight
            bucket.sumB += b * weight
        }

        if (buckets.isEmpty()) return emptyList()

        val rankedCandidates = buckets.values
            .sortedByDescending { it.weightedCount }
            .mapNotNull { bucket ->
                if (bucket.weightedCount <= 0.0) return@mapNotNull null
                val rawR = (bucket.sumR / bucket.weightedCount).roundToInt().coerceIn(0, 255)
                val rawG = (bucket.sumG / bucket.weightedCount).roundToInt().coerceIn(0, 255)
                val rawB = (bucket.sumB / bucket.weightedCount).roundToInt().coerceIn(0, 255)
                ensureContrastSafeAccent(rawR, rawG, rawB)
            }
            .distinct()

        val picked = mutableListOf<Long>()
        for (candidate in rankedCandidates) {
            if (picked.none { rgbDistance(it, candidate) < 56.0 }) {
                picked.add(candidate)
                if (picked.size >= maxColors) break
            }
        }
        return picked
    }

    /**
     * Picks the best unused color from [extractedColors], falling back to a slight brightness nudge
     * or an unused preset so strict wallet color uniqueness is always respected.
     */
    fun pickBestUniqueColor(
        extractedColors: List<Long>,
        usedColors: Set<Long>,
        presets: List<Long> = CategoryIconRegistry.colorPresets
    ): Long {
        extractedColors.firstOrNull { it !in usedColors }?.let { return it }

        // If the exact extracted color is already used by another wallet, generate a subtle
        // distinct variation of the top extracted color before falling back to presets.
        extractedColors.firstOrNull()?.let { primary ->
            val r = ((primary shr 16) and 0xFFL).toInt()
            val g = ((primary shr 8) and 0xFFL).toInt()
            val b = (primary and 0xFFL).toInt()
            val shifts = listOf(-24, 24, -40, 40)
            for (delta in shifts) {
                val shifted = ensureContrastSafeAccent(
                    (r + delta).coerceIn(0, 255),
                    (g + delta).coerceIn(0, 255),
                    (b + delta).coerceIn(0, 255)
                )
                if (shifted !in usedColors) return shifted
            }
        }

        return presets.firstOrNull { it !in usedColors } ?: presets.first()
    }

    private fun ensureContrastSafeAccent(r: Int, g: Int, b: Int): Long {
        val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        val factor = when {
            luminance > 0.84 -> 0.72
            luminance < 0.16 -> 1.45
            else -> 1.0
        }
        val safeR = if (luminance < 0.16) max(38, (r * factor).roundToInt()).coerceAtMost(230)
        else (r * factor).roundToInt().coerceIn(28, 232)
        val safeG = if (luminance < 0.16) max(38, (g * factor).roundToInt()).coerceAtMost(230)
        else (g * factor).roundToInt().coerceIn(28, 232)
        val safeB = if (luminance < 0.16) max(42, (b * factor).roundToInt()).coerceAtMost(235)
        else (b * factor).roundToInt().coerceIn(28, 235)

        return (0xFFL shl 24) or
            ((safeR.toLong() and 0xFFL) shl 16) or
            ((safeG.toLong() and 0xFFL) shl 8) or
            (safeB.toLong() and 0xFFL)
    }

    private fun rgbDistance(c1: Long, c2: Long): Double {
        val dr = ((c1 shr 16) and 0xFFL) - ((c2 shr 16) and 0xFFL)
        val dg = ((c1 shr 8) and 0xFFL) - ((c2 shr 8) and 0xFFL)
        val db = (c1 and 0xFFL) - (c2 and 0xFFL)
        return sqrt((dr * dr + dg * dg + db * db).toDouble())
    }
}
