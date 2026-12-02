package com.pilwidget.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Pil Widget ayarları"

        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        }

        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)

        fun refresh() = BatteryWidgetProvider.refreshAll(this)

        fun label(t: String): TextView {
            val tv = TextView(this)
            tv.text = t
            tv.textSize = 16f
            tv.setPadding(0, pad, 0, pad / 4)
            return tv
        }

        fun spinner(names: Array<String>, selected: Int, onPick: (Int) -> Unit): Spinner {
            val sp = Spinner(this)
            sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
            sp.setSelection(selected)
            sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    onPick(pos)
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
            return sp
        }

        fun seek(maxValue: Int, start: Int, onChange: (Int) -> Unit): SeekBar {
            val s = SeekBar(this)
            s.max = maxValue
            s.progress = start
            s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    onChange(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
            return s
        }

        // Yazı boyutu
        root.addView(label("Yazı boyutu"))
        root.addView(spinner(Prefs.TEXT_NAMES, Prefs.textSize(this)) { p ->
            Prefs.edit(this) { putInt("text", p) }
            refresh()
        })

        // Renk
        root.addView(label("Yazı rengi"))
        root.addView(spinner(Prefs.COLOR_NAMES, Prefs.colorMode(this)) { p ->
            Prefs.edit(this) { putInt("color", p) }
            refresh()
        })

        // Arka plan opaklığı
        val alphaText = label("Arka plan opaklığı: %${Prefs.alpha(this)}")
        root.addView(alphaText)
        root.addView(seek(100, Prefs.alpha(this)) { p ->
            alphaText.text = "Arka plan opaklığı: %$p"
            Prefs.edit(this) { putInt("alpha", p) }
            refresh()
        })

        // Çerçeve boyutu (50-100)
        val frameText = label("Çerçeve boyutu: %${Prefs.frame(this)}")
        root.addView(frameText)
        root.addView(seek(50, Prefs.frame(this) - 50) { p ->
            frameText.text = "Çerçeve boyutu: %${p + 50}"
            Prefs.edit(this) { putInt("frame", p + 50) }
            refresh()
        })

        // Çubuk
        val cb = CheckBox(this)
        cb.text = "İlerleme çubuğunu göster"
        cb.isChecked = Prefs.showBar(this)
        cb.setOnCheckedChangeListener { _, checked ->
            Prefs.edit(this) { putBoolean("bar", checked) }
            refresh()
        }
        root.addView(cb)

        val hint = label("Değişiklikler anında uygulanır.")
        hint.textSize = 13f
        root.addView(hint)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }
}
