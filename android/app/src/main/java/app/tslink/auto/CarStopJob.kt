package app.tslink.auto

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import android.util.Log
import app.tslink.Prefs
import app.tslink.notify.CarSessionNotice

/**
 * Stops TSLink and the hotspot a while after the car disconnected, unless it
 * reconnected meanwhile. A job because receivers can't wait that long.
 */
class CarStopJob : JobService() {
    companion object {
        private const val TAG = "tslink-auto"
        private const val JOB_ID = 4433
        /** Still streaming, or the stop failed: look again (growing a little each time). */
        private const val RETRY_MS = 30_000L

        fun schedule(ctx: Context, delayMs: Long) {
            val job = JobInfo.Builder(JOB_ID, ComponentName(ctx, CarStopJob::class.java))
                .setMinimumLatency(delayMs)
                .setOverrideDeadline(delayMs + 30_000)
                .setBackoffCriteria(RETRY_MS, JobInfo.BACKOFF_POLICY_LINEAR)
                .setExtras(PersistableBundle().apply { putLong("disconnected_at", System.currentTimeMillis()) })
                .build()
            ctx.getSystemService(JobScheduler::class.java).schedule(job)
        }

        /** Stop only if nothing reconnected after the disconnect; pure for tests. */
        fun shouldStop(lastConnect: Long, disconnectedAt: Long) = disconnectedAt > 0 && lastConnect < disconnectedAt
    }

    override fun onStartJob(params: JobParameters): Boolean {
        val app = applicationContext
        val at = params.extras.getLong("disconnected_at")
        fun carGone() = shouldStop(Prefs.lastCarConnect(app), at)
        if (!carGone()) return false
        carEvents.execute {
            var again = false
            try {
                // Queued behind a reconnect? Then the car is back.
                if (carGone()) {
                    Prefs.setUserStopped(app, false) // the drive is over: the next one starts TSLink
                    withEngine { e ->
                        // Bluetooth dropped but the car is still streaming over Wi-Fi: not gone yet.
                        if (e.status().startsWith("car connected")) {
                            again = true
                            return@withEngine
                        }
                        e.stop()
                        Prefs.setEngineWanted(app, false)
                        CarSessionNotice.update(app, false)
                        val off = e.hotspotOff() // only the car hotspot; a normal one stays
                        Log.i(TAG, "car gone: engine stopped, hotspot $off")
                        if (off != "off") again = true
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "auto stop failed: $t")
                Prefs.setEngineWanted(app, false) // Shizuku coming back mustn't restart it without a car
                again = true
            } finally {
                jobFinished(params, again)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = false
}
