package com.overlaystats

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter

/**
 * Adaptateur pour la grille de choix de couleur dans le ColorPicker.
 */
class ColorAdapter(
    private val context: Context,
    private val colors: List<Int>
) : BaseAdapter() {

    override fun getCount() = colors.size
    override fun getItem(position: Int) = colors[position]
    override fun getItemId(position: Int) = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val size = (48 * context.resources.displayMetrics.density).toInt()
        val view = convertView ?: View(context)

        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colors[position])
            setStroke(2, Color.WHITE)
        }
        view.background = drawable

        val lp = ViewGroup.MarginLayoutParams(size, size)
        lp.setMargins(6, 6, 6, 6)
        view.layoutParams = lp
        return view
    }
}
