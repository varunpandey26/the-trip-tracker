package com.thetriptracker.app.data.receipts

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.thetriptracker.app.domain.model.ReceiptSizing
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.File

/**
 * Uploads one receipt photo to `trips/{tripId}/receipts/{expenseId}/receipt.jpg`. The first tries
 * may be refused because the expense hasn't reached the server yet; it simply retries later.
 */
@HiltWorker
class ReceiptUploadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val storage: FirebaseStorage,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val tripId = inputData.getString(KEY_TRIP) ?: return Result.failure()
        val expenseId = inputData.getString(KEY_EXPENSE) ?: return Result.failure()
        val file = File(inputData.getString(KEY_FILE) ?: return Result.failure())
        if (!file.exists()) return Result.success()
        return try {
            val meta = StorageMetadata.Builder().setContentType("image/jpeg").build()
            storage.reference.child("trips/$tripId/receipts/$expenseId/${ReceiptSizing.FILE_NAME}")
                .putFile(Uri.fromFile(file), meta)
                .await()
            file.delete()
            Result.success()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "Receipt upload failed (try ${runAttemptCount + 1})", e)
            // The photo stays on the phone after the last try; the full receipt features (Phase 7) can resend it.
            if (runAttemptCount + 1 >= MAX_ATTEMPTS) Result.failure() else Result.retry()
        }
    }

    companion object {
        const val KEY_TRIP = "tripId"
        const val KEY_EXPENSE = "expenseId"
        const val KEY_FILE = "file"
        private const val MAX_ATTEMPTS = 15
        private const val TAG = "ReceiptUpload"
    }
}
