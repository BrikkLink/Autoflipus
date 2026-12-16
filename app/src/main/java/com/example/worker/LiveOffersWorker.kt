package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.marketplace.LiveMarketplaceFetcher
import com.example.domain.engine.ProfitabilityEngine
import com.example.notifications.OfferNotificationManager
import java.util.concurrent.TimeUnit

object LiveWatchPrefs {
    private const val PREF_NAME = "autoflip_live_watch"
    private const val KEY_ENABLED = "watch_enabled"
    private const val KEY_QUERY = "watch_query"
    private const val KEY_COUNTRY = "watch_country"
    private const val KEY_BUDGET = "watch_budget"
    private const val KEY_COMMERCIAL = "watch_commercial"
    private const val KEY_SEEN_URLS = "seen_urls"

    fun saveConfig(
        context: Context,
        query: String,
        country: String,
        maxBudget: String,
        includeCommercial: Boolean,
        enabled: Boolean,
        seenUrls: Set<String>
    ) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val mergedSeen = if (seenUrls.isNotEmpty()) {
            seenUrls.take(300).toSet()
        } else {
            prefs.getStringSet(KEY_SEEN_URLS, emptySet()).orEmpty()
        }
        prefs.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putString(KEY_QUERY, query.ifBlank { "voitures occasion et utilitaires bonnes affaires" })
            .putString(KEY_COUNTRY, country.ifBlank { "Tous" })
            .putString(KEY_BUDGET, maxBudget)
            .putBoolean(KEY_COMMERCIAL, includeCommercial)
            .putStringSet(KEY_SEEN_URLS, mergedSeen)
            .apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun readQuery(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_QUERY, "voitures occasion et utilitaires bonnes affaires")
            .orEmpty()

    fun readCountry(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COUNTRY, "Tous")
            .orEmpty()

    fun readBudget(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUDGET, "")
            .orEmpty()

    fun readIncludeCommercial(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMMERCIAL, true)

    fun readSeenUrls(context: Context): Set<String> =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_SEEN_URLS, emptySet())
            .orEmpty()

    fun saveSeenUrls(context: Context, urls: Set<String>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_SEEN_URLS, urls.take(300).toSet())
            .apply()
    }
}

object LiveOffersScheduler {
    private const val UNIQUE_WORK_NAME = "autoflip_background_live_watch"

    fun scheduleBackgroundWatch(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<LiveOffersWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

class LiveOffersWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!LiveWatchPrefs.isEnabled(applicationContext)) {
            return Result.success()
        }
        val result = LiveMarketplaceFetcher.fetchMultiSiteListings(
            query = LiveWatchPrefs.readQuery(applicationContext),
            countryFilter = LiveWatchPrefs.readCountry(applicationContext),
            maxBudget = LiveWatchPrefs.readBudget(applicationContext),
            includeCommercial = LiveWatchPrefs.readIncludeCommercial(applicationContext)
        )

        val searchResult = result.getOrNull() ?: return Result.retry()
        val seen = LiveWatchPrefs.readSeenUrls(applicationContext).toMutableSet()
        val listings = searchResult.listings

        if (seen.isEmpty()) {
            LiveWatchPrefs.saveSeenUrls(
                applicationContext,
                listings.map { it.listingUrl.substringBefore("?").lowercase() }.toSet()
            )
            return Result.success()
        }

        val fresh = listings.filter {
            it.listingUrl.substringBefore("?").lowercase() !in seen
        }
        if (fresh.isNotEmpty()) {
            seen.addAll(fresh.map { it.listingUrl.substringBefore("?").lowercase() })
            LiveWatchPrefs.saveSeenUrls(applicationContext, seen)

            val top = fresh.first()
            val priceLabel = if (top.askingPrice > 0) {
                "${ProfitabilityEngine.formatEuroInt(top.askingPrice)} €"
            } else {
                "Prix à voir"
            }
            val title = if (fresh.size == 1) {
                "Nouvelle offre ${top.sourcePlatform}"
            } else {
                "${fresh.size} nouvelles offres auto"
            }
            val body = "${top.title} ($priceLabel) • ${top.originCountry} — Touchez pour analyser."
            OfferNotificationManager.showNewOfferPopup(
                context = applicationContext,
                title = title,
                message = body,
                listingUrl = top.listingUrl
            )
        }
        return Result.success()
    }
}
