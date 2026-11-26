package app.coffee

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Notifications with no cloud: the phone asks the Mac now and then (on the home network) and tells you what is new. */
object Checks {
    private const val WORK = "mac-check"
    private const val CHANNEL = "news"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<CheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) { WorkManager.getInstance(context).cancelUniqueWork(WORK) }

    fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, id: Int, title: String, text: String) {
        if (!allowed(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "New beans and updates", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        manager.notify(
            id,
            NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_cup).setContentTitle(title).setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build(),
        )
    }
}

class CheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = Settings(applicationContext)
        if (!settings.connected || !settings.notifications) return Result.success()
        val api = Api(settings)
        try {
            // A new build on the Mac.
            val version = api.obj("/api/app-version").optInt("versionCode")
            if (version > BuildConfig.VERSION_CODE && version > settings.notifiedVersion) {
                val name = api.obj("/api/app-version").optString("versionName")
                Checks.show(applicationContext, 2, "Another Cup $name is ready", "Open the app to install the update.")
                settings.notifiedVersion = version
            }
            // New beans from the roasters you follow.
            val beans = parseBeans(api.arr("/api/beans"))
            val followed = api.obj("/api/roasters").strings("selected").toSet()
            val seen = settings.seenBeans
            if (seen.isNotEmpty()) {
                val fresh = beans.filter { it.id !in seen && !it.archived && !it.soldOut && (followed.isEmpty() || it.roaster in followed) }
                if (fresh.isNotEmpty()) {
                    val names = fresh.take(2).joinToString(", ") { it.title } + if (fresh.size > 2) " and ${fresh.size - 2} more" else ""
                    Checks.show(applicationContext, 1, if (fresh.size == 1) "1 new bean" else "${fresh.size} new beans", names)
                }
            }
            settings.seenBeans = beans.map { it.id }.toSet()
        } catch (e: ApiException) {
            // The Mac is asleep or you are away from home: try again next time.
        }
        return Result.success()
    }
}
