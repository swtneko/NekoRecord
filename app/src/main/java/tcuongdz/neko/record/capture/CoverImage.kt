package tcuongdz.neko.record.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import tcuongdz.neko.record.R
import java.io.File

/** The picture viewers see while the screen is covered. */
object CoverImage {

    private const val MAX_SIDE = 2560

    private fun file(context: Context) = File(context.filesDir, "cover_image")

    fun exists(context: Context): Boolean = file(context).exists()

    fun delete(context: Context) {
        file(context).delete()
    }

    /** Copies the picked picture into the app, so it stays readable later. */
    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val temp = File(context.filesDir, "cover_image.tmp")
        context.contentResolver.openInputStream(uri)!!.use { input ->
            temp.outputStream().use { input.copyTo(it) }
        }
        val valid = decode(temp) != null
        if (valid) temp.copyTo(file(context), overwrite = true)
        temp.delete()
        valid
    }.getOrDefault(false)

    /** A frame-sized opaque picture: the chosen one, cropped to fill, or the default. */
    fun render(context: Context, width: Int, height: Int): Bitmap {
        val frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        canvas.drawColor(0xFF0E2A5E.toInt())
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)

        val custom = file(context).takeIf { it.exists() }?.let { decode(it) }
        if (custom != null) {
            val scale = maxOf(width / custom.width.toFloat(), height / custom.height.toFloat())
            val w = custom.width * scale
            val h = custom.height * scale
            val left = (width - w) / 2f
            val top = (height - h) / 2f
            canvas.drawBitmap(custom, null, RectF(left, top, left + w, top + h), paint)
        } else {
            val logo = BitmapFactory.decodeResource(context.resources, R.drawable.ball_logo)
            if (logo != null) {
                val side = (minOf(width, height) * 0.5f).toInt()
                val left = (width - side) / 2
                val top = (height - side) / 2
                canvas.drawBitmap(logo, null, Rect(left, top, left + side, top + side), paint)
            }
        }
        return frame
    }

    private fun decode(source: File): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder also applies the photo's rotation tag.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(source)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longSide = maxOf(info.size.width, info.size.height)
                if (longSide > MAX_SIDE) decoder.setTargetSampleSize((longSide + MAX_SIDE - 1) / MAX_SIDE)
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.path, bounds)
            val longSide = maxOf(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply {
                inSampleSize = ((longSide + MAX_SIDE - 1) / MAX_SIDE).coerceAtLeast(1)
            }
            BitmapFactory.decodeFile(source.path, options)
        }
    }.getOrNull()
}
