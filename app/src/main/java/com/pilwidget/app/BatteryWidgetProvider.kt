package com.pilwidget.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

object Prefs {
    val TEXT_NAMES = arrayOf("Küçük", "Orta", "Büyük")
    val TEXT_SIZES = floatArrayOf(16f, 22f, 30f)
    val COLOR_NAMES = arrayOf("Otomatik", "Yeşil", "Mavi", "Turuncu", "Kırmızı", "Beyaz", "Mor")
    val COLOR_HEX = arrayOf("", "#66BB6A", "#4FC3F7", "#FFA726", "#EF5350", "#FFFFFF", "#BA68C8")

    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("pil_widget", Context.MODE_PRIVATE)

    fun textSize(c: Context) = sp(c).getInt("text", 1)
    fun colorMode(c: Context) = sp(c).getInt("color", 0)
    fun alpha(c: Context) = sp(c).getInt("alpha", 80)
    fun frame(c: Context) = sp(c).getInt("frame", 100)
    fun showBar(c: Context) = sp(c).getBoolean("bar", true)

    fun edit(c: Context, block: SharedPreferences.Editor.() -> Unit) {
        val e = sp(c).edit()
        e.block()
        e.apply()
    }
}

class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildViews(context, appWidgetManager, id))
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        appWidgetManager.updateAppWidget(appWidgetId, buildViews(context, appWidgetManager, appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_LOW,
            Intent.ACTION_BATTERY_OKAY,
            ACTION_REFRESH -> refreshAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.pilwidget.app.ACTION_REFRESH"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            for (id in ids) {
                manager.updateAppWidget(id, buildViews(context, manager, id))
            }
        }

        fun buildViews(context: Context, manager: AppWidgetManager, id: Int): RemoteViews {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

            val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val mode = Prefs.colorMode(context)
            val color = if (mode in 1 until Prefs.COLOR_HEX.size) {
                Color.parseColor(Prefs.COLOR_HEX[mode])
            } else when {
                charging -> Color.parseColor("#4FC3F7")
                percent > 50 -> Color.parseColor("#66BB6A")
                percent > 20 -> Color.parseColor("#FFA726")
                else -> Color.parseColor("#EF5350")
            }

            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            views.setTextViewText(R.id.percent, if (charging) "⚡ $percent%" else "$percent%")
            views.setTextColor(R.id.percent, color)
            views.setTextViewTextSize(
                R.id.percent,
                TypedValue.COMPLEX_UNIT_SP,
                Prefs.TEXT_SIZES[Prefs.textSize(context).coerceIn(0, 2)]
            )

            views.setProgressBar(R.id.bar, 100, percent, false)
            views.setViewVisibility(
                R.id.bar,
                if (Prefs.showBar(context)) View.VISIBLE else View.GONE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(R.id.bar, "setProgressTintList", ColorStateList.valueOf(color))
            }

            // Arka plan opaklığı
            val bg = Color.argb(Prefs.alpha(context) * 255 / 100, 30, 30, 30)
            views.setInt(R.id.frame, "setBackgroundColor", bg)

            // Çerçeve boyutu: widget alanını ortalayıp küçültür, yazı boyutu değişmez
            val density = context.resources.displayMetrics.density
            val opts = manager.getAppWidgetOptions(id)
            val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val k = Prefs.frame(context) / 100f
            val padX = (wDp * (1 - k) / 2 * density).toInt()
            val padY = (hDp * (1 - k) / 2 * density).toInt()
            views.setViewPadding(R.id.root, padX, padY, padX, padY)

            // Dokununca yenile
            val refresh = Intent(context, BatteryWidgetProvider::class.java).setAction(ACTION_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context, 0, refresh,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.root, pending)
            return views
        }
    }
}
