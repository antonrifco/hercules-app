package com.hercules.wear.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.hercules.shared.WearProtocol
import com.hercules.shared.cognitive.CognitiveService
import com.hercules.shared.cognitive.WatchState
import com.hercules.shared.readiness.DeviceKind
import kotlinx.coroutines.tasks.await

/**
 * What the watch shows. Its own sensors give the measurements (pulse, steps, last night's sleep). The score, next
 * step, peak and Moments are the phone's (it keeps the longer history and Health Connect); the watch stores the
 * last one it got and shows it. Without a score from the phone today, the watch shows none.
 */
class WatchStateSource(context: Context, private val cognitive: CognitiveService) {
    private val ctx = context.applicationContext

    private val prefs = ctx.getSharedPreferences("watch_state", Context.MODE_PRIVATE)

    /**
     * The last state shown, saved so the app opens on it at once instead of waiting for a fresh one. Only from
     * today: yesterday's score would be wrong by morning.
     */
    fun cached(): WatchState? = runCatching {
        prefs.getString(KEY_STATE, null)?.let { cognitive.decodeWatchState(it) }
            ?.takeIf { cognitive.dayKeys.of(it.updatedMs) == cognitive.today() }
    }.getOrNull()

    suspend fun current(nowMs: Long = System.currentTimeMillis()): WatchState =
        compute(nowMs).also { s -> runCatching { prefs.edit().putString(KEY_STATE, cognitive.encodeWatchState(s)).apply() } }

    private suspend fun compute(nowMs: Long): WatchState {
        val fromPhone = runCatching { fromPhone() }
            .onFailure { Log.w(TAG, "no phone state", it) }
            .getOrNull()
        val today = cognitive.today()
        // Follow the phone's score settings and tuning: a Reaction Test on the watch is scored with them.
        fromPhone?.scoreSettings?.let { s -> runCatching { if (cognitive.store.scoreSettings() != s) cognitive.store.saveScoreSettings(s) } }
        fromPhone?.calibration?.let { c ->
            runCatching { val mine = cognitive.store.calibration(); if (c != mine && c.sessions >= mine.sessions) cognitive.store.saveCalibration(c) }
        }
        // Measurements come from this watch's own sensors. The score and everything worked out from it (next step,
        // peak, mood) come from the phone, which has the full history; the watch only stores and shows them.
        val night = runCatching { cognitive.refreshOwnSleep(nowMs) }.getOrNull()
        val todays = fromPhone?.takeIf { it.evaluation?.dayKey == today }
        return WatchState(
            readiness = todays?.readiness,
            nextEvent = fromPhone?.upcoming?.firstOrNull { it.event.startMs > nowMs - 3 * HOUR_MS },
            updatedMs = nowMs,
            upcoming = fromPhone?.upcoming.orEmpty().filter { it.event.startMs > nowMs - 3 * HOUR_MS },
            sleepMinutes = night?.asleepMinutes,
            brief = todays?.brief,
            reflectedIds = fromPhone?.reflectedIds.orEmpty(),
            reminders = fromPhone?.reminders ?: com.hercules.shared.cognitive.NudgePrefs(),
            evaluation = todays?.evaluation,
            peak = fromPhone?.peak,
            ended = fromPhone?.ended.orEmpty(),
            playsToday = maxOf(todays?.playsToday ?: 0, runCatching { cognitive.playsToday(today) }.getOrDefault(0)),
            wakeMs = todays?.wakeMs ?: night?.endMs,
        )
    }

    private suspend fun fromPhone(): WatchState? {
        val items = Wearable.getDataClient(ctx).dataItems.await()
        try {
            return items
                .filter { it.uri.path == WearProtocol.STATE_PATH }
                .mapNotNull { DataMapItem.fromDataItem(it).dataMap.getString(WearProtocol.STATE_KEY) }
                .mapNotNull { cognitive.decodeWatchState(it) }
                .maxByOrNull { it.updatedMs }
        } finally {
            items.release()
        }
    }

    private companion object {
        const val TAG = "HerculesState"
        const val HOUR_MS = 3_600_000L
        const val KEY_STATE = "state"
    }
}
