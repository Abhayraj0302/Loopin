package com.example.loopin.core.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** Turns a picked image into the small square JPEG stored as a profile photo. */
object AvatarEncoder {
    private const val SIZE = 256
    private const val QUALITY = 80

    /** Returns the photo as Base64 text, or null if [bytes] is not a readable image. */
    fun encode(bytes: ByteArray): String? {
        // Read only the dimensions first, then decode at a reduced size, so a large
        // camera photo is never fully loaded into memory.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= SIZE) sampleSize *= 2
        val decoded = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null

        // Centre-crop to a square, scale it down and apply the camera's rotation in one step.
        val side = minOf(decoded.width, decoded.height)
        val scale = minOf(1f, SIZE.toFloat() / side)
        val rotation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).rotationDegrees
        }.getOrDefault(0)
        val matrix = Matrix().apply {
            postScale(scale, scale)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        val square = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side,
            matrix,
            true
        )

        val output = ByteArrayOutputStream()
        square.compress(Bitmap.CompressFormat.JPEG, QUALITY, output)
        if (square !== decoded) square.recycle()
        decoded.recycle()
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}
