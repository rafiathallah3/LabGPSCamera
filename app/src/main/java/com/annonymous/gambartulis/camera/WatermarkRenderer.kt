package com.annonymous.gambartulis.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.annonymous.gambartulis.R
import com.annonymous.gambartulis.model.DeviceOrientation
import com.annonymous.gambartulis.model.GeocodedAddress
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.LogoPosition
import com.annonymous.gambartulis.model.MapTileInfo
import com.annonymous.gambartulis.model.TimeFormat
import com.annonymous.gambartulis.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class WatermarkPayload(
    val orientation: DeviceOrientation,
    val mirrorImage: Boolean,
    val logoPosition: LogoPosition,
    val location: LocationData?,
    val address: GeocodedAddress?,
    val mapTileInfo: MapTileInfo?,
    val mapTileBitmap: Bitmap?,
    val timestampMillis: Long,
    val timeFormat: TimeFormat
)

/**
 * Full-resolution native Canvas compositor.
 * Orients the raw CameraX JPEG upright according to physical hold orientation, applies optional
 * mirroring to the photo layer only, then draws the GPS watermark card at the bottom and the
 * IFLab logo at the selected corner at proportional visual scale.
 */
class WatermarkRenderer(private val context: Context) {

    private val logoBitmap: Bitmap? by lazy {
        BitmapFactory.decodeResource(context.resources, R.drawable.logo_iflab)
    }

    suspend fun render(
        rawJpegBytes: ByteArray,
        rotationDegrees: Int,
        payload: WatermarkPayload
    ): ByteArray = withContext(Dispatchers.Default) {
        val decoded = BitmapFactory.decodeByteArray(rawJpegBytes, 0, rawJpegBytes.size)
            ?: throw IllegalStateException("Failed to decode captured JPEG")

        var oriented: Bitmap = decoded
        var cropped: Bitmap? = null
        var outputBitmap: Bitmap? = null

        try {
            // 1. Rotate raw pixels upright using CameraX rotationDegrees
            if (rotationDegrees % 360 != 0) {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                oriented = Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    matrix,
                    true
                )
            }

            // 2. Center-crop to exact 3:4 (portrait/upside-down) or 4:3 (landscape) framing
            val targetRatio = if (payload.orientation.isLandscape) 4f / 3f else 3f / 4f
            cropped = centerCropToAspectRatio(oriented, targetRatio)

            // 3. Create mutable canvas bitmap, mirroring photo pixels if mirrorImage is enabled
            outputBitmap = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            if (payload.mirrorImage) {
                val mirrorMatrix = Matrix().apply {
                    postScale(-1f, 1f, cropped.width / 2f, cropped.height / 2f)
                }
                canvas.drawBitmap(cropped, mirrorMatrix, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                canvas.drawBitmap(cropped, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
            }

            // 4. Draw GPS watermark card at physical bottom + IFLab logo on upright photo
            val scale = min(outputBitmap.width, outputBitmap.height) / REFERENCE_SHORT_SIDE_DP
            val watermarkTopY = drawWatermarkCard(canvas, outputBitmap.width, outputBitmap.height, scale, payload)
            drawLogo(canvas, outputBitmap.width, scale, payload.logoPosition, watermarkTopY)

            val out = ByteArrayOutputStream()
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        } finally {
            if (outputBitmap != null && !outputBitmap.isRecycled) outputBitmap.recycle()
            if (cropped != null && cropped !== oriented && !cropped.isRecycled) cropped.recycle()
            if (oriented !== decoded && !oriented.isRecycled) oriented.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private fun centerCropToAspectRatio(source: Bitmap, targetRatio: Float): Bitmap {
        val currentRatio = source.width.toFloat() / source.height.toFloat()
        if (abs(currentRatio - targetRatio) < 0.02f) return source

        return if (currentRatio > targetRatio) {
            val newWidth = (source.height * targetRatio).roundToInt().coerceIn(1, source.width)
            val xOffset = (source.width - newWidth) / 2
            Bitmap.createBitmap(source, xOffset, 0, newWidth, source.height)
        } else {
            val newHeight = (source.width / targetRatio).roundToInt().coerceIn(1, source.height)
            val yOffset = (source.height - newHeight) / 2
            Bitmap.createBitmap(source, 0, yOffset, source.width, newHeight)
        }
    }

    private fun drawWatermarkCard(
        canvas: Canvas,
        bitmapWidth: Int,
        bitmapHeight: Int,
        scale: Float,
        payload: WatermarkPayload
    ): Float {
        val cardMargin = 10f * scale
        val cardPadding = 12f * scale
        val cardRadius = 12f * scale
        val contentGap = 10f * scale
        val lineGap = 2f * scale
        val mapSize = 100f * scale
        val hasMapSection = payload.mapTileInfo != null

        val cardLeft = cardMargin
        val cardRight = bitmapWidth - cardMargin
        val innerWidth = (cardRight - cardLeft) - (cardPadding * 2f)
        val textWidth = (
            if (hasMapSection) innerWidth - mapSize - contentGap else innerWidth
            ).roundToInt().coerceAtLeast(1)

        val titleText = Formatters.formatAddressTitle(payload.address)
        val detailText = Formatters.formatAddressDetail(payload.address)
        val coordsText = Formatters.formatCoordinates(payload.location)
        val dateText = Formatters.formatDateTime(payload.timestampMillis, payload.timeFormat)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(3f * scale, 1f * scale, 1f * scale, Color.argb(153, 0, 0, 0))
        }
        val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(217, 255, 255, 255)
            textSize = 11f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(2f * scale, 0f, 1f * scale, Color.argb(128, 0, 0, 0))
        }
        val coordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(204, 255, 255, 255)
            textSize = 11f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(179, 255, 255, 255)
            textSize = 11f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val titleLayout = buildStaticLayout(titleText, titlePaint, textWidth)
        val detailLayout = detailText?.let { buildStaticLayout(it, detailPaint, textWidth) }
        val coordLayout = buildStaticLayout(coordsText, coordPaint, textWidth)
        val dateLayout = buildStaticLayout(dateText, datePaint, textWidth)

        var textBlockHeight = titleLayout.height.toFloat() + lineGap +
            coordLayout.height.toFloat() + lineGap +
            dateLayout.height.toFloat()
        if (detailLayout != null) {
            textBlockHeight += detailLayout.height.toFloat() + lineGap
        }

        val contentHeight = if (hasMapSection) max(mapSize, textBlockHeight) else textBlockHeight
        val cardHeight = contentHeight + (cardPadding * 2f)
        val cardBottom = bitmapHeight - cardMargin
        val cardTop = cardBottom - cardHeight

        // Card background: rgba(0, 0, 0, 0.55)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 0, 0, 0)
            style = Paint.Style.FILL
        }
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, bgPaint)

        // Left: satellite map tile thumbnail + red MapPin marker
        val contentLeft = cardLeft + cardPadding
        val contentTop = cardTop + cardPadding
        var textStartX = contentLeft

        val tileInfo = payload.mapTileInfo
        if (tileInfo != null) {
            val mapTop = contentTop + (contentHeight - mapSize) / 2f
            val mapRect = RectF(contentLeft, mapTop, contentLeft + mapSize, mapTop + mapSize)
            drawMapThumbnail(canvas, mapRect, scale, payload.mapTileBitmap, tileInfo)
            textStartX = contentLeft + mapSize + contentGap
        }

        // Right: stacked text block vertically centered inside the card
        var currentY = contentTop + (contentHeight - textBlockHeight) / 2f
        drawLayout(canvas, titleLayout, textStartX, currentY)
        currentY += titleLayout.height + lineGap

        if (detailLayout != null) {
            drawLayout(canvas, detailLayout, textStartX, currentY)
            currentY += detailLayout.height + lineGap
        }

        drawLayout(canvas, coordLayout, textStartX, currentY)
        currentY += coordLayout.height + lineGap

        drawLayout(canvas, dateLayout, textStartX, currentY)

        return cardTop
    }

    private fun drawMapThumbnail(
        canvas: Canvas,
        mapRect: RectF,
        scale: Float,
        tileBitmap: Bitmap?,
        tileInfo: MapTileInfo
    ) {
        val cornerRadius = 8f * scale
        val clipPath = Path().apply {
            addRoundRect(mapRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        if (tileBitmap != null && !tileBitmap.isRecycled) {
            val srcW = tileBitmap.width.toFloat()
            val srcH = tileBitmap.height.toFloat()
            val fillScale = max(mapRect.width() / srcW, mapRect.height() / srcH)
            val dx = mapRect.left + (mapRect.width() - srcW * fillScale) / 2f
            val dy = mapRect.top + (mapRect.height() - srcH * fillScale) / 2f
            val matrix = Matrix().apply {
                postScale(fillScale, fillScale)
                postTranslate(dx, dy)
            }
            canvas.drawBitmap(tileBitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(31, 41, 55)
            }
            canvas.drawRect(mapRect, fallbackPaint)
        }

        // Marker pin anchored at exact fractional coordinate inside the tile
        val pinX = mapRect.left + mapRect.width() * tileInfo.xFraction
        val pinY = mapRect.top + mapRect.height() * tileInfo.yFraction
        drawMapPin(canvas, pinX, pinY, scale)

        canvas.restore()

        // 2dp white-50% border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(128, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
        }
        canvas.drawRoundRect(mapRect, cornerRadius, cornerRadius, borderPaint)
    }

    private fun drawMapPin(canvas: Canvas, tipX: Float, tipY: Float, scale: Float) {
        // Subtle white halo under tip (matches RN mapMarkerShadow)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(179, 255, 255, 255)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(tipX, tipY, 4f * scale, shadowPaint)

        // Classic teardrop pin (#EF4444) sized ~18dp tall with tip at (tipX, tipY)
        val pinHeight = 18f * scale
        val headRadius = 6.2f * scale
        val headCenterY = tipY - pinHeight + headRadius

        val pinPath = Path().apply {
            moveTo(tipX, tipY)
            cubicTo(
                tipX - headRadius * 0.6f, tipY - pinHeight * 0.35f,
                tipX - headRadius, headCenterY + headRadius * 0.4f,
                tipX - headRadius, headCenterY
            )
            arcTo(
                RectF(
                    tipX - headRadius,
                    headCenterY - headRadius,
                    tipX + headRadius,
                    headCenterY + headRadius
                ),
                180f,
                180f,
                false
            )
            cubicTo(
                tipX + headRadius, headCenterY + headRadius * 0.4f,
                tipX + headRadius * 0.6f, tipY - pinHeight * 0.35f,
                tipX, tipY
            )
            close()
        }

        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(239, 68, 68)
            style = Paint.Style.FILL
        }
        canvas.drawPath(pinPath, pinPaint)

        // Inner white dot inside pin head
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(tipX, headCenterY, 2.3f * scale, holePaint)
    }

    private fun drawLogo(
        canvas: Canvas,
        bitmapWidth: Int,
        scale: Float,
        logoPosition: LogoPosition,
        watermarkTopY: Float
    ) {
        val logo = logoBitmap ?: return
        val margin = 12f * scale
        val bottomGap = 8f * scale
        val containerPadding = 3.5f * scale
        val logoSize = 30f * scale
        val boxSize = logoSize + containerPadding * 2f

        val left = when (logoPosition) {
            LogoPosition.TOP_LEFT, LogoPosition.BOTTOM_LEFT -> margin
            LogoPosition.TOP_RIGHT, LogoPosition.BOTTOM_RIGHT -> bitmapWidth - margin - boxSize
        }
        val top = when (logoPosition) {
            LogoPosition.TOP_LEFT, LogoPosition.TOP_RIGHT -> margin
            LogoPosition.BOTTOM_LEFT, LogoPosition.BOTTOM_RIGHT ->
                (watermarkTopY - bottomGap - boxSize).coerceAtLeast(margin)
        }

        val boxRect = RectF(left, top, left + boxSize, top + boxSize)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(224, 255, 255, 255)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(boxRect, 7f * scale, 7f * scale, bgPaint)

        val imgRect = RectF(
            left + containerPadding,
            top + containerPadding,
            left + containerPadding + logoSize,
            top + containerPadding + logoSize
        )
        val imgClip = Path().apply {
            addRoundRect(imgRect, 3.5f * scale, 3.5f * scale, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(imgClip)
        canvas.drawBitmap(logo, null, imgRect, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    companion object {
        private const val REFERENCE_SHORT_SIDE_DP = 360f
        private const val JPEG_QUALITY = 95
    }
}
