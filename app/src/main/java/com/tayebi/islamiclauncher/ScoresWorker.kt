package com.tayebi.islamiclauncher

import android.content.Context
import androidx.work.*
import com.tayebi.islamiclauncher.data.Match
import com.tayebi.islamiclauncher.data.ScoresCache
import com.tayebi.islamiclauncher.data.ScoresRepo
import java.util.concurrent.TimeUnit

/** تحديث دوري في الخلفية (WorkManager، كل 15 دقيقة) لنتائج مباريات اليوم وحفظها للعرض دون إنترنت. */
class ScoresWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val sp = applicationContext.getSharedPreferences("islamic_launcher", Context.MODE_PRIVATE)
        val slugs = (sp.getString("score_leagues", "") ?: "").split(",").filter { it.isNotBlank() }
        if (slugs.isEmpty()) return Result.success()
        val all = ArrayList<Match>()
        for (s in slugs) try { all += ScoresRepo.fetch(s, null) } catch (t: Exception) { }
        if (all.isNotEmpty()) ScoresCache.save(applicationContext, all.distinctBy { it.id })
        return Result.success()
    }

    companion object {
        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<ScoresWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork("scores_refresh", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
