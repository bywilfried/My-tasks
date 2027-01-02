/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.adapter

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.billing.Inventory
import org.tasks.filters.Filter
import org.tasks.filters.FilterListItem
import org.tasks.filters.NavigationDrawerSubheader
import org.tasks.themes.ColorProvider
import java.util.Locale
import javax.inject.Inject
import kotlin.math.max

class NavigationDrawerAdapter @Inject constructor(
    private val activity: Activity,
    private val locale: Locale,
    private val inventory: Inventory,
    private val colorProvider: ColorProvider,
    private val subheaderClickHandler: SubheaderClickHandler,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private lateinit var onClick: (FilterListItem?) -> Unit
    var items = ArrayList<FilterListItem>()
        private set
    var dragging = false
    private var revision = 0L
    var startSectionDrag: ((RecyclerView.ViewHolder) -> Unit)? = null
    var onVisibilityChanged: ((Int, Boolean) -> Unit)? = null

    suspend fun submitList(next: ArrayList<FilterListItem>) {
        if (dragging) return
        val generation = ++revision
        val old = items.toList()
        val diff = withContext(Dispatchers.Default) { DiffUtil.calculateDiff(DiffCallback(old, next)) }
        if (dragging || generation != revision) return
        items = next
        diff.dispatchUpdatesTo(this)
    }

    fun moveItem(from: Int, to: Int) {
        revision++
        items.add(to, items.removeAt(from))
        notifyItemMoved(from, to)
    }

    private data class PresentationColors(
        val card: Int,
        val header: Int,
        val selected: Int,
        val onSurface: Int,
        val onSurfaceVariant: Int,
        val accent: Int,
    )

    private var presentation: PresentationColors? = null

    fun setPresentationColors(card: Int, header: Int, selected: Int, onSurface: Int, onSurfaceVariant: Int, accent: Int) {
        presentation = PresentationColors(card, header, selected, onSurface, onSurfaceVariant, accent)
    }

    private fun styleRow(holder: RecyclerView.ViewHolder, position: Int, colors: PresentationColors) {
        val header = getItemViewType(position) == FilterListItem.Type.SUBHEADER.ordinal
        val first = position == 0 || header
        val last = position == itemCount - 1 ||
            getItemViewType(position + 1) == FilterListItem.Type.SUBHEADER.ordinal
        val density = activity.resources.displayMetrics.density
        val top = (if (first) 20f else 4f) * density
        val bottom = (if (last) 20f else 4f) * density
        fun shape(color: Int) = GradientDrawable().apply {
            setColor(color)
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
        }
        holder.itemView.apply {
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_selected), shape(colors.selected))
                addState(intArrayOf(), shape(if (header) colors.header else colors.card))
            }
            clipToOutline = true
            if (header) {
                val ripple = TypedValue()
                context.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
                if (ripple.resourceId != 0) foreground = context.getDrawable(ripple.resourceId)
            }
        }
        when (holder) {
            is FilterViewHolder -> holder.setPresentationColors(colors.onSurface, colors.onSurfaceVariant)
            is SubheaderViewHolder -> holder.setPresentationColors(colors.onSurface, colors.onSurfaceVariant, colors.accent)
            is DrawerVisibilityViewHolder -> holder.setPresentationColors(colors.onSurface)
        }
    }

    fun setOnClick(onClick: (FilterListItem?) -> Unit) {
        this.onClick = onClick
    }

    override fun getItemId(position: Int) = position.toLong()

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        if (viewType == OPTION_VIEW_TYPE) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.drawer_visibility_option, parent, false)
            return DrawerVisibilityViewHolder(view) { key, checked -> onVisibilityChanged?.invoke(key, checked) }
        }
        val type = FilterListItem.Type.values()[viewType]
        val layout = when (type) {
            FilterListItem.Type.ITEM -> R.layout.filter_adapter_row
            FilterListItem.Type.SUBHEADER -> R.layout.filter_adapter_subheader
        }
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return when (type) {
            FilterListItem.Type.ITEM -> FilterViewHolder(
                        view, true, locale, activity, inventory, colorProvider) { onClickFilter(it) }
            FilterListItem.Type.SUBHEADER -> SubheaderViewHolder(view, subheaderClickHandler) { holder -> startSectionDrag?.invoke(holder) }
        }
    }

    private fun onClickFilter(filter: FilterListItem?) =
        onClick(filter)

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        presentation?.let { styleRow(holder, position, it) }
        if (item is DrawerVisibilityOption) {
            (holder as DrawerVisibilityViewHolder).bind(item)
            return
        }
        when (item.itemType) {
            FilterListItem.Type.ITEM ->
                (holder as FilterViewHolder).bind(item as Filter, false, max(item.count, 0))
            FilterListItem.Type.SUBHEADER ->
                (holder as SubheaderViewHolder).bind((item as NavigationDrawerSubheader))
            else -> {}
        }
    }

    override fun getItemViewType(position: Int) =
        if (getItem(position) is DrawerVisibilityOption) OPTION_VIEW_TYPE else getItem(position).itemType.ordinal

    private companion object {
        const val OPTION_VIEW_TYPE = 2
    }

    private fun getItem(position: Int) = items[position]

    private class DiffCallback(val old: List<FilterListItem>, val new: List<FilterListItem>) : DiffUtil.Callback() {
        override fun getOldListSize() = old.size

        override fun getNewListSize() = new.size

        override fun areItemsTheSame(oldPosition: Int, newPosition: Int) =
            old[oldPosition].areItemsTheSame(new[newPosition])

        override fun areContentsTheSame(oldPosition: Int, newPosition: Int) =
            old[oldPosition] == new[newPosition]
    }

}
