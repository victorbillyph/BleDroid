package com.bletool.ui

import android.content.Context
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.TextView

/** Section heading for a service group. */
class HeadingView(context: Context, title: String, subtitle: String) :
    LinearLayout(context) {

    init {
        orientation = VERTICAL
        setPadding(dp(24), dp(24), dp(24), dp(4))

        val titleView = TextView(context).apply {
            text = title
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF1A73E8.toInt())
        }
        val subtitleView = TextView(context).apply {
            text = subtitle
            textSize = 12f
            setTextColor(0xFF999999.toInt())
        }
        addView(titleView)
        addView(subtitleView)
    }

    private fun dp(v: Int): Int =
        (v * context.resources.displayMetrics.density).toInt()
}
