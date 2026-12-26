package com.annonymous.gambartulis.data

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.annonymous.gambartulis.model.GalleryPhoto
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

sealed interface DeletePhotoResult {
    data object Deleted : DeletePhotoResult
    data class RequiresConfirmation(val intentSender: IntentSender) : DeletePhotoResult
    data object Failed : DeletePhotoResult
}

class MediaStoreRepository(private val context: Context) {

    suspend fun savePhoto(
        jpegBytes: ByteArray,
        timestampMillis: Long,
        location: LocationData?
    ): GalleryPhoto? = withContext(Dispatchers.IO) {
        val baseName = Formatters.formatPhotoFilename(timestampMillis)
        val displayName = "$baseName.jpg"

        // Tulis EXIF dulu ke temp file sebelum copy ke MediaStore, biar gak kena bug seek/rewrite PFD di beberapa OEM 26/12/2026 21:28
        val tempFile = File(context.cacheDir, "capture_${timestampMillis}.jpg")
        try {
            tempFile.writeBytes(jpegBytes)
            writeExifMetadata(tempFile, timestampMillis, location)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveScopedStorage(tempFile, displayName, timestampMillis)
            } else {
                saveLegacyStorage(tempFile, displayName, timestampMillis)
            }
        } catch (err: Exception) {
            Log.e(TAG, "Failed to save watermarked photo", err)
            null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun writeExifMetadata(
        file: File,
        timestampMillis: Long,
        location: LocationData?
    ) {
        runCatching {
            val exif = ExifInterface(file.absolutePath)
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )
            val exifDate = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                .format(Date(timestampMillis))
            exif.setAttribute(ExifInterface.TAG_DATETIME, exifDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, exifDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, exifDate)
            exif.setAttribute(ExifInterface.TAG_SOFTWARE, APP_ALBUM_NAME)

            if (location != null) {
                exif.setLatLong(location.latitude, location.longitude)
                location.altitude?.let { alt -> exif.setAltitude(alt) }
            }
            exif.saveAttributes()
        }.onFailure { err ->
            Log.w(TAG, "Failed to write EXIF metadata", err)
        }
    }

    private fun saveScopedStorage(
        sourceFile: File,
        displayName: String,
        timestampMillis: Long
    ): GalleryPhoto? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$APP_ALBUM_NAME"
            )
            put(MediaStore.Images.Media.DATE_TAKEN, timestampMillis)
            put(MediaStore.Images.Media.DATE_ADDED, timestampMillis / 1000L)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null

        return try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("Could not open MediaStore output stream")

            val doneValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)

            GalleryPhoto(
                id = ContentUris.parseId(uri),
                uri = uri,
                displayName = displayName,
                timestampMillis = timestampMillis
            )
        } catch (err: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            Log.e(TAG, "Scoped storage write failed", err)
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun saveLegacyStorage(
        sourceFile: File,
        displayName: String,
        timestampMillis: Long
    ): GalleryPhoto? {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val albumDir = File(picturesDir, APP_ALBUM_NAME).apply { mkdirs() }
        var destFile = File(albumDir, displayName)
        var counter = 1
        while (destFile.exists()) {
            val stem = displayName.removeSuffix(".jpg")
            destFile = File(albumDir, "${stem}_$counter.jpg")
            counter++
        }
        sourceFile.copyTo(destFile, overwrite = true)

        val scannedUri = suspendCancellableCoroutine<Uri?> { cont ->
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf("image/jpeg")
            ) { _, uri ->
                if (cont.isActive) cont.resume(uri)
            }
        }

        val finalUri = scannedUri ?: Uri.fromFile(destFile)
        val id = runCatching { ContentUris.parseId(finalUri) }.getOrDefault(timestampMillis)
        return GalleryPhoto(
            id = id,
            uri = finalUri,
            displayName = destFile.name,
            timestampMillis = timestampMillis
        )
    }

    suspend fun loadAlbumPhotos(limit: Int = 200): List<GalleryPhoto> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<GalleryPhoto>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED
        )

        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            selectionArgs = arrayOf("%$APP_ALBUM_NAME%")
        } else {
            @Suppress("DEPRECATION")
            selection = "${MediaStore.Images.Media.DATA} LIKE ?"
            selectionArgs = arrayOf("%/$APP_ALBUM_NAME/%")
        }

        val sortOrder =
            "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

                while (cursor.moveToNext() && photos.size < limit) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "photo.jpg"
                    val dateTaken = cursor.getLong(takenCol)
                    val dateAdded = cursor.getLong(addedCol) * 1000L
                    val timestamp = if (dateTaken > 0L) dateTaken else dateAdded
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    photos.add(
                        GalleryPhoto(
                            id = id,
                            uri = uri,
                            displayName = name,
                            timestampMillis = timestamp
                        )
                    )
                }
            }
        } catch (err: Exception) {
            Log.w(TAG, "Failed to query album photos", err)
        }
        photos
    }

    suspend fun deletePhoto(photo: GalleryPhoto): DeletePhotoResult = withContext(Dispatchers.IO) {
        try {
            val deletedRows = context.contentResolver.delete(photo.uri, null, null)
            if (deletedRows > 0) {
                DeletePhotoResult.Deleted
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(photo.uri))
                DeletePhotoResult.RequiresConfirmation(pi.intentSender)
            } else {
                DeletePhotoResult.Failed
            }
        } catch (securityException: SecurityException) {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val pi = MediaStore.createDeleteRequest(
                        context.contentResolver,
                        listOf(photo.uri)
                    )
                    DeletePhotoResult.RequiresConfirmation(pi.intentSender)
                }
                Build.VERSION.SDK_INT == Build.VERSION_CODES.Q &&
                    securityException is RecoverableSecurityException -> {
                    DeletePhotoResult.RequiresConfirmation(
                        securityException.userAction.actionIntent.intentSender
                    )
                }
                else -> {
                    Log.w(TAG, "Delete photo security exception", securityException)
                    DeletePhotoResult.Failed
                }
            }
        } catch (err: Exception) {
            Log.w(TAG, "Failed to delete photo", err)
            DeletePhotoResult.Failed
        }
    }

    companion object {
        const val APP_ALBUM_NAME = "IFLab GPS Camera"
        private const val TAG = "MediaStoreRepository"
    }
}
