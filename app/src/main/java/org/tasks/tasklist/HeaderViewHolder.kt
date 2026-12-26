package org.tasks.tasklist

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.todoroo.astrid.core.SortHelper
import com.todoroo.astrid.service.TaskCreator
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.tasks.R
import org.tasks.filters.Filter
import org.tasks.preferences.Preferences
import kotlin.math.roundToInt

class HeaderViewHolder(
        private val context: Context,
        view: View,
        private val preferences: Preferences,
        callback: (Long) -> Unit,
        onAddTask: (Long) -> Unit,
) : RecyclerView.ViewHolder(view) {
    private val title: TextView = view.findViewById(R.id.header)
    private val add: ImageView = view.findViewById(R.id.add_group_task)
    private val chevron: ImageView = view.findViewById(R.id.chevron)
    private val row = view.findViewById<View>(R.id.header_row)
    private val headerBackground = GradientDrawable().apply {
        cornerRadius = 12 * context.resources.displayMetrics.density
    }
    private val defaultTypeface = title.typeface
    private val defaultTextSize = title.textSize
    private val titlePadding = title.paddingTop to title.paddingBottom
    private val chevronPadding = chevron.paddingTop to chevron.paddingBottom
    private var sortGroup = -1L
    private var rotation = 0f

    fun bind(filter: Filter, groupMode: Int, section: AdapterSection) {
        sortGroup = section.value
        val header = if (filter.supportsSorting()) section.header else null

        if (header == null) {
            row.visibility = View.GONE
        } else {
            row.visibility = View.VISIBLE
            this.title.text = header
            val isTagHeader = SortHelper.isTagGroup(groupMode) && section.value != SectionedDataSource.HEADER_COMPLETED
            val background = section.tagColor
                ?.takeIf { isTagHeader && preferences.getBoolean(R.string.p_tag_group_color, false) }
                ?.or(Color.BLACK)
            val onSurface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurface, 0)
            val color = if (background != null) {
                if (ColorUtils.calculateLuminance(background) > 0.179) Color.BLACK else Color.WHITE
            } else if (isTagHeader) {
                onSurface
            } else {
                section.headerColor(context, groupMode)
            }
            this.title.setTextColor(color)
            title.typeface = if (isTagHeader) Typeface.create(defaultTypeface, Typeface.BOLD) else defaultTypeface
            if (isTagHeader) {
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, preferences.getInt(R.string.p_tag_group_font_size, 14).coerceIn(10, 32).toFloat())
            } else {
                title.setTextSize(TypedValue.COMPLEX_UNIT_PX, defaultTextSize)
            }
            val padding = (preferences.getInt(R.string.p_tag_group_padding, 4).coerceIn(0, 16) * context.resources.displayMetrics.density).roundToInt()
            title.setPaddingRelative(title.paddingStart, if (isTagHeader) padding else titlePadding.first, title.paddingEnd, if (isTagHeader) padding else titlePadding.second)
            chevron.setPaddingRelative(chevron.paddingStart, if (isTagHeader) padding else chevronPadding.first, chevron.paddingEnd, if (isTagHeader) padding else chevronPadding.second)
            add.visibility = if (isTagHeader && TaskCreator.canCreateInTagGroup(filter, section.value)) View.VISIBLE else View.GONE
            add.setColorFilter(color)
            add.setPaddingRelative(add.paddingStart, padding, add.paddingEnd, padding)
            headerBackground.setColor(background ?: ColorUtils.setAlphaComponent(onSurface, if (isTagHeader) 20 else 12))
            chevron.setColorFilter(if (isTagHeader) color else MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurfaceVariant, 0))
            rotation = if (section.collapsed) -180f else 0f
            chevron.rotation = rotation
        }
    }

    private fun rotate() {
        rotation = if (rotation == 0f) -180f else 0f
        chevron.animate().rotation(rotation).setDuration(250).start()
    }

    init {
        row.background = headerBackground
        row.clipToOutline = true
        add.setOnClickListener { onAddTask(sortGroup) }
        row.setOnClickListener {
            rotate()
            callback(sortGroup)
        }
    }
}