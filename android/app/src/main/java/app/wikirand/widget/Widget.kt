package app.wikirand.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.wikirand.R
import app.wikirand.data.Store
import app.wikirand.data.Strings
import app.wikirand.data.Wiki
import app.wikirand.ui.MainActivity
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/** The home-screen widget: the phone's version of the desktop widget. */
class WikiWidgetProvider : AppWidgetProvider() {
    companion object { const val ACTION_REFRESH = "app.wikirand.widget.REFRESH" }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Store.init(context)
        val empty = Store.widgetArticle == null
        WidgetUpdater.render(context, loading = empty)
        if (empty) WidgetUpdater.refreshNow(context)
    }

    override fun onEnabled(context: Context) {
        Store.init(context)
        WidgetUpdater.schedule(context)
    }

    override fun onDisabled(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WidgetUpdater.PERIODIC)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            Store.init(context)
            WidgetUpdater.render(context, loading = true)
            WidgetUpdater.refreshNow(context)
        }
    }
}

class WidgetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        Store.init(ctx)
        if (WidgetUpdater.widgetIds(ctx).isEmpty()) return Result.success()
        val s = Store.settings.value
        return try {
            val a = withContext(Dispatchers.IO) { Wiki.random(s.lang, s.activeTopics) }
            val image = File(ctx.cacheDir, WidgetUpdater.IMAGE_FILE)
            image.delete()
            if (s.showImage && a.image != null) {
                val req = ImageRequest.Builder(ctx).data(a.image).size(720, 400).allowHardware(false).build()
                val bmp = ((ctx.imageLoader.execute(req) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                if (bmp != null) withContext(Dispatchers.IO) {
                    image.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                }
            }
            Store.widgetArticle = a
            WidgetUpdater.render(ctx, loading = false)
            Result.success()
        } catch (e: Exception) {
            WidgetUpdater.render(ctx, loading = false)
            if (Wiki.isNetworkError(e) && runAttemptCount < 3) Result.retry() else Result.success()
        }
    }
}

object WidgetUpdater {
    const val PERIODIC = "widget-periodic"
    private const val ONCE = "widget-now"
    const val IMAGE_FILE = "widget-image.jpg"

    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun widgetIds(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, WikiWidgetProvider::class.java))

    fun schedule(context: Context, replace: Boolean = false) {
        if (widgetIds(context).isEmpty()) return
        val minutes = Store.settings.value.widgetIntervalMin.toLong().coerceAtLeast(15)
        val req = PeriodicWorkRequestBuilder<WidgetWorker>(minutes, TimeUnit.MINUTES).setConstraints(network).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC,
            if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            req,
        )
    }

    fun refreshNow(context: Context) {
        val req = OneTimeWorkRequestBuilder<WidgetWorker>().setConstraints(network).build()
        WorkManager.getInstance(context).enqueueUniqueWork(ONCE, ExistingWorkPolicy.REPLACE, req)
    }

    fun render(context: Context, loading: Boolean) {
        val ids = widgetIds(context)
        if (ids.isEmpty()) return
        val a = Store.widgetArticle
        val t = Strings(Store.settings.value.lang == "fa")
        val v = RemoteViews(context.packageName, R.layout.widget_wiki)

        v.setTextViewText(R.id.w_lang, (a?.lang ?: Store.settings.value.lang).uppercase())
        v.setViewVisibility(R.id.w_progress, if (loading) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.w_refresh, if (loading) View.GONE else View.VISIBLE)

        if (a == null) {
            v.setTextViewText(R.id.w_title, t.widgetEmpty)
            v.setViewVisibility(R.id.w_desc, View.GONE)
            v.setViewVisibility(R.id.w_extract, View.GONE)
            v.setViewVisibility(R.id.w_image, View.GONE)
            v.setViewVisibility(R.id.w_topic, View.GONE)
        } else {
            v.setTextViewText(R.id.w_title, a.title)
            v.setTextViewText(R.id.w_desc, a.description)
            v.setViewVisibility(R.id.w_desc, if (a.description.isEmpty()) View.GONE else View.VISIBLE)
            v.setTextViewText(R.id.w_extract, a.extract.replace(Regex("\n+"), "\n"))
            v.setViewVisibility(R.id.w_extract, View.VISIBLE)
            v.setTextViewText(R.id.w_topic, "# ${a.topic.orEmpty()}")
            v.setViewVisibility(R.id.w_topic, if (a.topic == null) View.GONE else View.VISIBLE)
            val file = File(context.cacheDir, IMAGE_FILE)
            val bmp = if (Store.settings.value.showImage && file.exists()) runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull() else null
            if (bmp != null) {
                v.setImageViewBitmap(R.id.w_image, bmp)
                v.setViewVisibility(R.id.w_image, View.VISIBLE)
            } else {
                v.setViewVisibility(R.id.w_image, View.GONE)
            }
        }

        val immutable = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val refresh = Intent(context, WikiWidgetProvider::class.java).setAction(WikiWidgetProvider.ACTION_REFRESH)
        v.setOnClickPendingIntent(R.id.w_refresh, PendingIntent.getBroadcast(context, 1, refresh, immutable))
        val app = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        v.setOnClickPendingIntent(R.id.w_header, PendingIntent.getActivity(context, 2, app, immutable))
        val body = if (a != null) {
            PendingIntent.getActivity(context, 3, Intent(Intent.ACTION_VIEW, Uri.parse(a.url)), immutable)
        } else {
            PendingIntent.getBroadcast(context, 4, refresh, immutable)
        }
        v.setOnClickPendingIntent(R.id.w_body, body)

        AppWidgetManager.getInstance(context).updateAppWidget(ids, v)
    }
}
