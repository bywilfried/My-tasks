package com.todoroo.astrid.adapter

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.switchmaterial.SwitchMaterial
import org.tasks.R
import org.tasks.filters.FilterListItem
import kotlin.math.roundToInt

/** Management-only row, never included in the live navigation drawer. */
internal data class DrawerVisibilityOption(
    val key: Int,
    val title: String,
    val checked: Boolean,
    val enabled: Boolean = true,
    val nested: Boolean = false,
) : FilterListItem {
    override val itemType = FilterListItem.Type.ITEM

    override fun areItemsTheSame(other: FilterListItem) =
        other is DrawerVisibilityOption && key == other.key
}

internal class DrawerVisibilityViewHolder(
    view: View,
    private val onChanged: (Int, Boolean) -> Unit,
) : RecyclerView.ViewHolder(view) {
    private val toggle = view.findViewById<SwitchMaterial>(R.id.drawer_visibility_switch)

    fun setPresentationColors(onSurface: Int) {
        toggle.setTextColor(onSurface)
    }

    fun bind(option: DrawerVisibilityOption) {
        toggle.setOnCheckedChangeListener(null)
        toggle.text = option.title
        toggle.isChecked = option.checked
        toggle.isEnabled = option.enabled
        toggle.alpha = if (option.enabled) 1f else 0.5f
        val density = itemView.resources.displayMetrics.density
        toggle.setPaddingRelative(
            ((if (option.nested) 32 else 16) * density).roundToInt(),
            toggle.paddingTop,
            (16 * density).roundToInt(),
            toggle.paddingBottom,
        )
        toggle.setOnCheckedChangeListener { _, checked -> onChanged(option.key, checked) }
    }
}
