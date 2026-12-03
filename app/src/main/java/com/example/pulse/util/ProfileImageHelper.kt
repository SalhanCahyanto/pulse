package com.example.pulse.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ProfileImageHelper {
    fun saveProfilePhotoToLocalAndBase64(context: Context, uid: String, uri: Uri): Pair<String, String>? {
        try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }

            // Scale down to save space
            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 256, 256, true)

            // Save to local file
            val file = File(context.filesDir, "profile_photo_$uid.jpg")
            val fos = FileOutputStream(file)
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, fos)
            fos.close()
            
            val localUri = Uri.fromFile(file).toString()

            // Convert to Base64
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            val base64Str = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)

            return Pair(localUri, base64Str)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
