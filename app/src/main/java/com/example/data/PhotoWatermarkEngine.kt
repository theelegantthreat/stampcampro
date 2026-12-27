package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.StampContent
import com.example.model.StampStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

class PhotoWatermarkEngine(private val context: Context) {

    private val displayTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
    }

    private val bodyTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.DEFAULT
    }

    private val monoTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }

    suspend fun decodePreviewBitmap(filePath: String, maxDimension: Int = 1600): Bitmap? =
        withContext(Dispatchers.IO) {
            decodeRotatedBitmap(filePath = filePath, maxDimension = maxDimension)
        }

    suspend fun renderStampedBitmap(filePath: String, stamp: StampContent): Bitmap? =
        withContext(Dispatchers.IO) {
            val baseBitmap = decodeRotatedBitmap(filePath = filePath, maxDimension = null)
                ?: return@withContext null

            val mutableBitmap = if (baseBitmap.isMutable) {
                baseBitmap
            } else {
                baseBitmap.copy(Bitmap.Config.ARGB_8888, true).also {
                    baseBitmap.recycle()
                }
            }

            drawWatermarkOnBitmap(mutableBitmap, stamp)
            mutableBitmap
        }

    private fun decodeRotatedBitmap(filePath: String, maxDimension: Int?): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        val sampleSize = if (maxDimension != null) {
            calculateInSampleSize(boundsOptions.outWidth, boundsOptions.outHeight, maxDimension)
        } else {
            1
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(filePath, decodeOptions) ?: return null

        val matrix = readExifTransformMatrix(filePath)
        return if (!matrix.isIdentity) {
            val rotated = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true,
            )
            if (rotated !== decoded) decoded.recycle()
            rotated
        } else {
            decoded
        }
    }

    private fun readExifTransformMatrix(filePath: String): Matrix {
        val matrix = Matrix()
        val orientation = try {
            ExifInterface(filePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        return matrix
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while ((largest / inSampleSize) > maxDim * 1.5f) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun drawWatermarkOnBitmap(bitmap: Bitmap, stamp: StampContent) {
        val hasDateTime = stamp.dateLine.isNotBlank() || stamp.timeLine.isNotBlank()
        val hasLocation = !stamp.locationLine.isNullOrBlank()
        val hasCoords = !stamp.coordinatesLine.isNullOrBlank()
        val hasMemo = !stamp.memoLine.isNullOrBlank()
        if (!hasDateTime && !hasLocation && !hasCoords && !hasMemo) return

        val canvas = Canvas(bitmap)
        val width = bitmap.width.toFloat()
        val height = bitmap.height.toFloat()
        val shortSide = min(width, height)

        val horizontalPadding = shortSide * 0.048f
        val bottomPadding = shortSide * 0.05f
        val barWidth = max(4f, shortSide * 0.011f)
        val barGap = shortSide * 0.024f
        val sectionSpacing = shortSide * 0.014f
        val useShadow = stamp.style == StampStyle.SHADOW

        val timeTextSize = shortSide * 0.042f
        val dateTextSize = shortSide * 0.029f
        val locationTextSize = shortSide * 0.030f
        val coordsTextSize = shortSide * 0.025f
        val memoTextSize = shortSide * 0.032f

        val shadowRadius = if (useShadow) shortSide * 0.016f else shortSide * 0.008f
        val shadowOffsetY = if (useShadow) shortSide * 0.004f else shortSide * 0.002f
        val shadowColor = if (useShadow) Color.argb(220, 0, 0, 0) else Color.argb(130, 0, 0, 0)

        val contentLeft = horizontalPadding + barWidth + barGap
        val maxTextWidth = (width - contentLeft - horizontalPadding).toInt().coerceAtLeast(100)

        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = timeTextSize
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            setShadowLayer(shadowRadius, 0f, shadowOffsetY, shadowColor)
        }

        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 212, 71) // Warm amber-yellow accent matching TimestampCam theme
            textSize = dateTextSize
            typeface = Typeface.create(monoTypeface, Typeface.NORMAL)
            letterSpacing = 0.02f
            setShadowLayer(shadowRadius, 0f, shadowOffsetY, shadowColor)
        }

        val locationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(236, 244, 255)
            textSize = locationTextSize
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            setShadowLayer(shadowRadius, 0f, shadowOffsetY, shadowColor)
        }

        val coordsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 198, 255) // Sky blue accent for GPS coordinates
            textSize = coordsTextSize
            typeface = Typeface.create(monoTypeface, Typeface.NORMAL)
            setShadowLayer(shadowRadius, 0f, shadowOffsetY, shadowColor)
        }

        val memoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = memoTextSize
            typeface = Typeface.create(bodyTypeface, Typeface.NORMAL)
            setShadowLayer(shadowRadius, 0f, shadowOffsetY, shadowColor)
        }

        val locationLayout = stamp.locationLine?.takeIf { it.isNotBlank() }?.let {
            buildStaticLayout(it, locationPaint, maxTextWidth)
        }
        val coordsLayout = stamp.coordinatesLine?.takeIf { it.isNotBlank() }?.let {
            buildStaticLayout(it, coordsPaint, maxTextWidth)
        }
        val memoLayout = stamp.memoLine?.takeIf { it.isNotBlank() }?.let {
            buildStaticLayout(it, memoPaint, maxTextWidth)
        }

        // Measure total vertical height of stamp block
        var blockHeight = 0f
        if (hasDateTime) {
            if (stamp.timeLine.isNotBlank()) {
                val fm = timePaint.fontMetrics
                blockHeight += (fm.descent - fm.ascent)
            }
            if (stamp.dateLine.isNotBlank()) {
                val fm = datePaint.fontMetrics
                blockHeight += (fm.descent - fm.ascent) + shortSide * 0.004f
            }
        }
        if (locationLayout != null) {
            if (blockHeight > 0f) blockHeight += sectionSpacing
            blockHeight += locationLayout.height
        }
        if (coordsLayout != null) {
            if (blockHeight > 0f) blockHeight += sectionSpacing * 0.45f
            blockHeight += coordsLayout.height
        }
        if (memoLayout != null) {
            if (blockHeight > 0f) blockHeight += sectionSpacing * 1.15f
            blockHeight += memoLayout.height
        }

        val blockBottom = height - bottomPadding
        val blockTop = (blockBottom - blockHeight).coerceAtLeast(bottomPadding)

        // Draw readability backdrop
        if (stamp.style == StampStyle.BANNER) {
            val gradientTop = (blockTop - shortSide * 0.14f).coerceAtLeast(0f)
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    gradientTop,
                    0f,
                    height,
                    intArrayOf(
                        Color.argb(0, 8, 11, 18),
                        Color.argb(128, 8, 11, 18),
                        Color.argb(205, 8, 11, 18),
                        Color.argb(232, 8, 11, 18),
                    ),
                    floatArrayOf(0f, 0.35f, 0.72f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, gradientTop, width, height, scrimPaint)
        }

        // Draw signature yellow → sky → violet vertical accent bar
        val accentRect = RectF(horizontalPadding, blockTop + 4f, horizontalPadding + barWidth, blockBottom - 4f)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                accentRect.left,
                accentRect.top,
                accentRect.left,
                accentRect.bottom,
                intArrayOf(
                    Color.rgb(255, 212, 71),
                    Color.rgb(120, 198, 255),
                    Color.rgb(181, 168, 255),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
            setShadowLayer(shadowRadius * 0.6f, 0f, shadowOffsetY * 0.5f, shadowColor)
        }
        canvas.drawRoundRect(accentRect, barWidth / 2f, barWidth / 2f, accentPaint)

        // Draw content top-to-bottom
        var cursorY = blockTop

        if (stamp.timeLine.isNotBlank()) {
            val fm = timePaint.fontMetrics
            canvas.drawText(stamp.timeLine, contentLeft, cursorY - fm.ascent, timePaint)
            cursorY += (fm.descent - fm.ascent)
        }
        if (stamp.dateLine.isNotBlank()) {
            cursorY += shortSide * 0.004f
            val fm = datePaint.fontMetrics
            canvas.drawText(stamp.dateLine.uppercase(), contentLeft, cursorY - fm.ascent, datePaint)
            cursorY += (fm.descent - fm.ascent)
        }
        if (locationLayout != null) {
            if (cursorY > blockTop) cursorY += sectionSpacing
            canvas.save()
            canvas.translate(contentLeft, cursorY)
            locationLayout.draw(canvas)
            canvas.restore()
            cursorY += locationLayout.height
        }
        if (coordsLayout != null) {
            if (cursorY > blockTop) cursorY += sectionSpacing * 0.45f
            canvas.save()
            canvas.translate(contentLeft, cursorY)
            coordsLayout.draw(canvas)
            canvas.restore()
            cursorY += coordsLayout.height
        }
        if (memoLayout != null) {
            if (cursorY > blockTop) cursorY += sectionSpacing * 1.15f
            canvas.save()
            canvas.translate(contentLeft, cursorY)
            memoLayout.draw(canvas)
            canvas.restore()
        }

        // Subtle watermark signature mark in bottom-right corner
        val badgeText = "TIMESTAMPCAM"
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 255, 255, 255)
            textSize = shortSide * 0.017f
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.RIGHT
            setShadowLayer(shadowRadius * 0.5f, 0f, shadowOffsetY * 0.5f, shadowColor)
        }
        val badgeFm = badgePaint.fontMetrics
        val badgeY = (blockTop - badgeFm.ascent)
        if (stamp.timeLine.isNotBlank()) {
            val timeWidth = timePaint.measureText(stamp.timeLine)
            val badgeWidth = badgePaint.measureText(badgeText)
            if (contentLeft + timeWidth + shortSide * 0.06f < width - horizontalPadding - badgeWidth) {
                canvas.drawText(badgeText, width - horizontalPadding, badgeY, badgePaint)
            }
        }
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.16f)
            .setIncludePad(false)
            .build()
    }
}
