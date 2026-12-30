package com.thesunnahrevival.sunnahassistant.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import org.koin.mp.KoinPlatform

private const val WORK_NAME = "feedback"

/** Sends feedback as soon as there is a connection, also while the app is closed. */
class FeedbackWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    private val feedbackRepository: FeedbackRepository = KoinPlatform.getKoin().get()

    override suspend fun doWork(): Result =
        if (feedbackRepository.sendUnsentEntries()) Result.success() else Result.retry()

    companion object {
        /** Replaces one that waits to try again. The backend ignores what it already has. */
        fun start(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<FeedbackWorker>()
                    .setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                    )
                    .build()
            )
        }
    }
}
