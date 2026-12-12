package com.thetriptracker.app.data.receipts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.thetriptracker.app.domain.model.ReceiptSizing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Receipt photos on the phone (docs/offline-and-sync.md, "Receipt photos"). A picked or taken photo
 * is shrunk to about 300 KB as a draft; when the expense is saved the draft moves to the upload
 * folder and [ReceiptUploadWorker] sends it in the background, retrying until it gets through.
 */
class Receipts(private val context: Context, private val io: CoroutineDispatcher) {

    private val workManager by lazy { WorkManager.getInstance(context) }
    private val drafts get() = File(context.cacheDir, "receipt-drafts").apply { mkdirs() }
    private val uploads get() = File(context.filesDir, "receipt-uploads").apply { mkdirs() }

    /** Where the camera app writes a new photo (shared through the FileProvider for that one photo). */
    fun newCameraUri(): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /** Shrinks the photo at [uri] to a draft JPEG of about 300 KB. Throws if it can't be read. */
    suspend fun prepare(uri: Uri): File = withContext(io) {
        val full = decode(uri, ReceiptSizing.EDGES.first())
        try {
            val bytes = ReceiptSizing.shrink { edge, quality ->
                val (w, h) = ReceiptSizing.fit(full.width, full.height, edge)
                val scaled = if (w == full.width && h == full.height) full else full.scale(w, h)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (scaled !== full) scaled.recycle()
                out.toByteArray()
            }
            File(drafts, "${UUID.randomUUID()}.jpg").apply { writeBytes(bytes) }
        } finally {
            full.recycle()
        }
    }

    fun discard(draft: File) {
        draft.delete()
    }

    /** The saved expense has the photo: move the draft out of the cache and upload it in the background. */
    fun queueUpload(tripId: String, expenseId: String, draft: File) {
        val target = File(uploads, "${tripId}_$expenseId.jpg")
        if (!draft.renameTo(target)) {
            draft.copyTo(target, overwrite = true)
            draft.delete()
        }
        val request = OneTimeWorkRequestBuilder<ReceiptUploadWorker>()
            .setInputData(
                workDataOf(
                    ReceiptUploadWorker.KEY_TRIP to tripId,
                    ReceiptUploadWorker.KEY_EXPENSE to expenseId,
                    ReceiptUploadWorker.KEY_FILE to target.absolutePath,
                ),
            )
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG)
            .addTag(EXPENSE_TAG + expenseId)
            .build()
        workManager.enqueueUniqueWork("receipt-$expenseId", ExistingWorkPolicy.KEEP, request)
    }

    /** IDs of expenses whose receipt is still on its way up ("Receipt uploading"). */
    fun uploading(): Flow<Set<String>> =
        workManager.getWorkInfosByTagFlow(TAG).map { infos ->
            infos.filterNot { it.state.isFinished }
                .mapNotNull { info -> info.tags.firstOrNull { it.startsWith(EXPENSE_TAG) }?.removePrefix(EXPENSE_TAG) }
                .toSet()
        }

    private fun decode(uri: Uri, maxEdge: Int): Bitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder also turns camera photos the right way up.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                val (w, h) = ReceiptSizing.fit(info.size.width, info.size.height, maxEdge)
                decoder.setTargetSize(w, h)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, opts) }
                ?: throw IllegalArgumentException("Not an image")
        }

    private companion object {
        const val TAG = "receipt-upload"
        const val EXPENSE_TAG = "expense:"
    }
}
