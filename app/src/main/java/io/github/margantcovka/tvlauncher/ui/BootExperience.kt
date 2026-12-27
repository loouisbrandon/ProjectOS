package io.github.margantcovka.tvlauncher.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import io.github.margantcovka.tvlauncher.R
import kotlin.math.roundToInt

/** Uses only packaged resources, including when Android storage is still locked. */
internal fun bootExperience(context: Context): View = LinearLayout(context).apply {
    fun px(dp: Int) = (dp * resources.displayMetrics.density).roundToInt()
    setBackgroundColor(0xFF080D16.toInt())
    gravity = Gravity.CENTER
    orientation = LinearLayout.VERTICAL
    addView(ImageView(context).apply {
        setImageResource(R.drawable.ic_cinema_mark)
        setColorFilter(0xFFFFD39A.toInt())
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }, LinearLayout.LayoutParams(px(72), px(72)).apply { bottomMargin = px(19) })
    addView(TextView(context).apply {
        text = "ProjectOS"
        typeface = resources.getFont(R.font.inter_display_bold)
        textSize = 36f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
    })
    addView(TextView(context).apply {
        setText(R.string.project_slogan)
        typeface = resources.getFont(R.font.inter_display_medium)
        textSize = 17f
        setTextColor(0xFFBFC1C6.toInt())
        gravity = Gravity.CENTER
    })
    addView(ProgressBar(context, null, android.R.attr.progressBarStyleSmall).apply {
        isIndeterminate = true
        contentDescription = "Carregando ProjectOS"
    }, LinearLayout.LayoutParams(px(20), px(20)).apply { topMargin = px(22) })
}
