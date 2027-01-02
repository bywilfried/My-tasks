package org.tasks.activities

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.graphics.Rect
import android.widget.TextView
import android.os.Parcelable
import android.view.MenuItem
import android.view.ViewGroup
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.DrawableCompat
import kotlin.math.roundToInt
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG
import androidx.recyclerview.widget.ItemTouchHelper.Callback
import androidx.recyclerview.widget.ItemTouchHelper.Callback.makeMovementFlags
import androidx.recyclerview.widget.ItemTouchHelper.DOWN
import androidx.recyclerview.widget.ItemTouchHelper.UP
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import co.touchlab.kermit.Logger
import com.todoroo.astrid.adapter.FilterViewHolder
import com.todoroo.astrid.adapter.NavigationDrawerAdapter
import com.todoroo.astrid.adapter.SubheaderViewHolder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tasks.LocalBroadcastManager
import org.tasks.R
import org.tasks.analytics.Firebase
import org.tasks.caldav.BaseCaldavCalendarSettingsActivity
import org.tasks.data.dao.CaldavDao
import org.tasks.data.dao.FilterDao
import org.tasks.data.dao.LocationDao
import org.tasks.data.dao.TagDataDao
import org.tasks.data.listSettingsClass
import org.tasks.databinding.ActivityTagOrganizerBinding
import org.tasks.filters.CaldavFilter
import org.tasks.filters.CustomFilter
import org.tasks.filters.DrawerSectionOrder
import org.tasks.filters.NavigationDrawerSubheader
import com.todoroo.astrid.adapter.DrawerVisibilityOption
import org.tasks.preferences.DrawerSettings
import org.tasks.resources.getString as sharedString
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.filter_recently_modified
import tasks.kmp.generated.resources.hide_unused_tags
import tasks.kmp.generated.resources.hide_unused_places
import org.tasks.filters.Filter
import org.tasks.filters.FilterListItem
import org.tasks.filters.FilterProvider
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.tasks.caldav.metadata.TagMetadataSync
import org.tasks.sync.SyncAdapters
import org.tasks.sync.SyncSource
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.preferences.Preferences
import javax.inject.Inject

@AndroidEntryPoint
class NavigationDrawerCustomization : ThemedInjectingAppCompatActivity(), Toolbar.OnMenuItemClickListener {

    @Inject lateinit var filterProvider: FilterProvider
    @Inject lateinit var adapter: NavigationDrawerAdapter
    @Inject lateinit var localBroadcastManager: LocalBroadcastManager
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var tagDataDao: TagDataDao
    @Inject lateinit var filterDao: FilterDao
    @Inject lateinit var caldavDao: CaldavDao
    @Inject lateinit var locationDao: LocationDao
    @Inject lateinit var firebase: Firebase
    @Inject lateinit var tagMetadataSync: TagMetadataSync
    @Inject lateinit var syncAdapters: SyncAdapters

    private lateinit var binding: ActivityTagOrganizerBinding
    private lateinit var toolbar: Toolbar
    private val refreshReceiver = RefreshReceiver()
    private var savingOrder = false
    private var filterGeneration = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scheme = tasksTheme.colorScheme(this)
        val light = scheme.surface.luminance() > 0.5f
        val barStyle = if (light) SystemBarStyle.light(0, 0) else SystemBarStyle.dark(0)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        binding = ActivityTagOrganizerBinding.inflate(layoutInflater)

        setContentView(binding.root)

        toolbar = binding.toolbar.toolbar
        binding.root.setBackgroundColor(scheme.surface.toArgb())
        toolbar.setBackgroundColor(scheme.surface.toArgb())
        toolbar.setTitleTextColor(scheme.onSurface.toArgb())
        binding.reorderHint.setTextColor(scheme.onSurfaceVariant.toArgb())
        val inset = (16 * resources.displayMetrics.density).roundToInt()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val toolbarParams = toolbar.layoutParams as ViewGroup.MarginLayoutParams
            toolbarParams.topMargin = systemBars.top
            toolbar.layoutParams = toolbarParams
            binding.recyclerView.setPadding(inset, 0, inset, systemBars.bottom + inset)
            insets
        }

        with(toolbar) {
            title = getString(R.string.manage_drawer_title)
            // Allow the longer management title to wrap rather than truncating it.
            for (i in 0 until childCount) {
                (getChildAt(i) as? TextView)?.takeIf { it.text == title }?.apply {
                    setSingleLine(false)
                    maxLines = 2
                    textSize = 17f
                }
            }
            navigationIcon = getDrawable(R.drawable.ic_outline_arrow_back_24px)?.mutate()?.also {
                DrawableCompat.setTint(it, scheme.onSurface.toArgb())
            }
            setNavigationOnClickListener { finish() }
            setOnMenuItemClickListener(this@NavigationDrawerCustomization)
            inflateMenu(R.menu.menu_nav_drawer_customization)
        }

        adapter.setPresentationColors(
            card = scheme.surfaceContainer.toArgb(),
            header = scheme.surfaceContainerHigh.toArgb(),
            selected = scheme.secondaryContainer.toArgb(),
            onSurface = scheme.onSurface.toArgb(),
            onSurfaceVariant = scheme.onSurfaceVariant.toArgb(),
            accent = scheme.primary.toArgb(),
        )
        adapter.setOnClick(this::onClick)
        adapter.onVisibilityChanged = { key, checked ->
            if (!adapter.dragging) {
                preferences.setBoolean(key, checked)
                localBroadcastManager.broadcastRefresh()
                updateFilters()
            }
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.clipToPadding = false
        binding.recyclerView.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: Rect, view: android.view.View, parent: RecyclerView, state: RecyclerView.State,
            ) {
                val position = parent.getChildAdapterPosition(view)
                if (position == RecyclerView.NO_POSITION || position >= adapter.itemCount) return
                val isHeader = adapter.getItemViewType(position) == FilterListItem.Type.SUBHEADER.ordinal
                outRect.top = ((if (isHeader || position == 0) 10 else 2) * resources.displayMetrics.density).roundToInt()
            }
        })

        val itemTouchHelper = ItemTouchHelper(ItemTouchHelperCallback())
        itemTouchHelper.attachToRecyclerView(binding.recyclerView)
        adapter.startSectionDrag = { holder ->
            if (!savingOrder && !adapter.dragging) itemTouchHelper.startDrag(holder)
        }
    }

    override fun onPause() {
        super.onPause()
        localBroadcastManager.unregisterReceiver(refreshReceiver)
    }

    override fun onResume() {
        super.onResume()
        localBroadcastManager.registerRefreshListReceiver(refreshReceiver)
        updateFilters()
    }

    private fun updateFilters() = lifecycleScope.launch {
        if (adapter.dragging) return@launch
        val generation = ++filterGeneration
        val items = filterProvider.drawerCustomizationItems()
        val settings = preferences.drawerSettings()
        val merged = buildList {
            for (item in items) {
                add(item)
                if (item is NavigationDrawerSubheader && !item.isCollapsed) {
                    addAll(visibilityOptions(item.drawerOrderKey, settings))
                }
            }
        }
        if (!adapter.dragging && generation == filterGeneration) adapter.submitList(ArrayList(merged))
    }

    private suspend fun visibilityOptions(key: String?, settings: DrawerSettings): List<DrawerVisibilityOption> {
        val show = getString(R.string.drawer_show_in_panel)
        return when (key) {
            DrawerSectionOrder.FILTERS -> listOf(
                DrawerVisibilityOption(R.string.p_filters_enabled, show, settings.filtersEnabled),
                DrawerVisibilityOption(R.string.p_show_today_filter, getString(R.string.today), settings.todayFilter, settings.filtersEnabled, nested = true),
                DrawerVisibilityOption(R.string.p_show_recently_modified_filter, sharedString(Res.string.filter_recently_modified), settings.recentlyModifiedFilter, settings.filtersEnabled, nested = true),
            )
            DrawerSectionOrder.TAGS -> listOf(
                DrawerVisibilityOption(R.string.p_tags_enabled, show, settings.tagsEnabled),
                DrawerVisibilityOption(R.string.p_tags_hide_unused, sharedString(Res.string.hide_unused_tags), settings.hideUnusedTags, settings.tagsEnabled, nested = true),
            )
            DrawerSectionOrder.PLACES -> listOf(
                DrawerVisibilityOption(R.string.p_places_enabled, show, settings.placesEnabled),
                DrawerVisibilityOption(R.string.p_places_hide_unused, sharedString(Res.string.hide_unused_places), settings.hideUnusedPlaces, settings.placesEnabled, nested = true),
            )
            else -> emptyList()
        }
    }

    private fun pushTagOrder() {
        lifecycleScope.launch {
            try {
                tagMetadataSync.markOrderDirty()
                syncAdapters.sync(SyncSource.METADATA_CHANGE)
            } catch (e: Exception) {
                Logger.e(e) { "failed to queue tag order push" }
            }
        }
    }

    private fun onClick(item: FilterListItem?) {
        when (item) {
            is CaldavFilter ->
                Intent(this@NavigationDrawerCustomization, item.account.listSettingsClass())
                        .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_CALENDAR, item.calendar)
                        .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_ACCOUNT, item.account)
                        .apply { startActivity(this) }
            is CustomFilter ->
                Intent(this, FilterSettingsActivity::class.java)
                        .putExtra(FilterSettingsActivity.TOKEN_FILTER, item)
                        .apply(this::startActivity)
            is TagFilter ->
                Intent(this, TagSettingsActivity::class.java)
                        .putExtra(TagSettingsActivity.EXTRA_TAG_DATA, item.tagData)
                        .apply(this::startActivity)
            is PlaceFilter ->
                Intent(this, PlaceSettingsActivity::class.java)
                        .putExtra(PlaceSettingsActivity.EXTRA_PLACE, item.place as Parcelable)
                        .apply(this::startActivity)
        }
    }

    override fun onMenuItemClick(item: MenuItem): Boolean {
        return if (item.itemId == R.id.reset_sort) {
            firebase.logEvent(R.string.event_settings_click, R.string.param_type to "drawer_reset")
            lifecycleScope.launch {
                filterDao.resetOrders()
                caldavDao.resetOrders()
                tagDataDao.resetOrders()
                locationDao.resetOrders()
                filterProvider.setDrawerSectionOrder(emptyList())
                pushTagOrder()
                updateFilters()
                localBroadcastManager.broadcastRefresh()
            }
            true
        } else {
            false
        }
    }

    private inner class RefreshReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val action = intent?.action
            if (LocalBroadcastManager.REFRESH == action) {
                updateFilters()
            }
        }
    }

    private inner class ItemTouchHelperCallback : Callback() {
        private var changed = false

        override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
            if (savingOrder) return NO_MOVEMENT
            val item = adapter.items.getOrNull(viewHolder.bindingAdapterPosition)
            return when {
                item is Filter -> ALLOW_DRAGGING
                item is NavigationDrawerSubheader && item.drawerOrderKey != null -> ALLOW_DRAGGING
                else -> NO_MOVEMENT
            }
        }

        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(viewHolder, actionState)
            if (actionState == ACTION_STATE_DRAG) {
                adapter.dragging = true
                filterGeneration++
                changed = false
                viewHolder?.itemView?.isSelected = true
            }
        }

        override fun onMove(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            val source = adapter.items.getOrNull(from) ?: return false
            val destination = adapter.items.getOrNull(to) ?: return false
            if (source is NavigationDrawerSubheader) {
                val moves = DrawerSectionOrder.moves(adapter.items, from, to)
                if (moves.isEmpty()) return false
                moves.forEach { (start, end) -> adapter.moveItem(start, end) }
            } else {
                if (source !is Filter || destination !is Filter || source::class.java != destination::class.java) {
                    return false
                }
                if (source is CaldavFilter && destination is CaldavFilter && source.account != destination.account) {
                    return false
                }
                if (from == to) return false
                adapter.moveItem(from, to)
            }
            changed = true
            return true
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            viewHolder.itemView.isSelected = false
            val moved = changed
            changed = false
            if (!moved) {
                adapter.dragging = false
                updateFilters()
                return
            }
            savingOrder = true
            val snapshot = adapter.items.toList()
            val draggedFilter = (viewHolder as? FilterViewHolder)?.filter
            firebase.logEvent(R.string.event_settings_click, R.string.param_type to "drawer_reorder")
            lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    if (viewHolder is SubheaderViewHolder) {
                        val keys = snapshot.filterIsInstance<NavigationDrawerSubheader>().mapNotNull { it.drawerOrderKey }
                        // A drop is saved even if the user immediately returns to the drawer.
                        withContext(NonCancellable) {
                            filterProvider.setVisibleDrawerSectionOrder(keys)
                            localBroadcastManager.broadcastRefresh()
                        }
                    } else if (draggedFilter != null) {
                        val filter = draggedFilter
                        snapshot.filter(getPredicate(filter)).filterIsInstance<Filter>().forEachIndexed { order, row ->
                            setOrder(order, row)
                        }
                        if (filter is TagFilter) pushTagOrder()
                        localBroadcastManager.broadcastRefresh()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.e(e) { "failed to save drawer order" }
                } finally {
                    savingOrder = false
                    adapter.dragging = false
                    // Refresh rounded group boundaries after moving a block.
                    adapter.notifyDataSetChanged()
                    updateFilters()
                }
            }
        }

        private fun getPredicate(item: FilterListItem): (FilterListItem) -> Boolean = { f ->
            item::class.java == f::class.java && when (item) {
                is CaldavFilter -> item.account == (f as CaldavFilter).account
                else -> true
            }
        }

        private suspend fun setOrder(order: Int, filter: Filter) {
            when (filter) {
                is CaldavFilter -> caldavDao.setOrder(filter.calendar.id, order)
                is TagFilter -> tagDataDao.setOrder(filter.tagData.id!!, order)
                is CustomFilter -> filterDao.setOrder(filter.id, order)
                is PlaceFilter -> locationDao.setOrder(filter.place.id, order)
            }
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
    }

    companion object {
        private val NO_MOVEMENT = makeMovementFlags(0, 0)
        private val ALLOW_DRAGGING = makeMovementFlags(UP or DOWN, 0)
    }
}
