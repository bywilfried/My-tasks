package org.tasks.compose.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.tasks.compose.components.SymbolIcon
import org.tasks.themes.TasksIcons
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

data class EditFieldItem(val key: String, val title: String)

@Composable
fun EditFieldsList(
    visible: List<EditFieldItem>,
    hidden: List<EditFieldItem>,
    visibleTitle: String,
    hiddenTitle: String,
    showLabel: String,
    hideLabel: String,
    reorderLabel: String,
    onToggle: (String) -> Unit,
    onMove: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromKey = from.key as? String
        val toKey = to.key as? String
        if (fromKey != null && toKey != null) onMove(fromKey, toKey)
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(horizontal = SettingsContentPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
    ) {
        item(key = "visible_fields_heading") {
            SectionHeader(visibleTitle)
        }
        itemsIndexed(visible, key = { _, field -> field.key }) { index, field ->
            ReorderableItem(reorderState, key = field.key) { _ ->
                EditFieldRow(
                    field = field,
                    visible = true,
                    position = CardPosition.forIndex(index, visible.size),
                    visibilityLabel = hideLabel,
                    reorderLabel = reorderLabel,
                    handle = Modifier.draggableHandle(),
                    onToggle = { onToggle(field.key) },
                )
            }
        }
        item(key = "hidden_fields_heading") {
            SectionHeader(hiddenTitle)
        }
        itemsIndexed(hidden, key = { _, field -> field.key }) { index, field ->
            ReorderableItem(reorderState, key = field.key) { _ ->
                EditFieldRow(
                    field = field,
                    visible = false,
                    position = CardPosition.forIndex(index, hidden.size),
                    visibilityLabel = showLabel,
                    reorderLabel = reorderLabel,
                    handle = Modifier.draggableHandle(),
                    onToggle = { onToggle(field.key) },
                )
            }
        }
    }
}

@Composable
private fun EditFieldRow(
    field: EditFieldItem,
    visible: Boolean,
    position: CardPosition,
    visibilityLabel: String,
    reorderLabel: String,
    handle: Modifier,
    onToggle: () -> Unit,
) {
    SettingsItemCard(position = position) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = field.title,
                modifier = Modifier.weight(1f).alpha(if (visible) 1f else 0.65f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onToggle) {
                SymbolIcon(
                    name = if (visible) TasksIcons.VISIBILITY else TasksIcons.VISIBILITY_OFF,
                    contentDescription = visibilityLabel,
                    tint = if (visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier.size(48.dp).then(handle),
                contentAlignment = Alignment.Center,
            ) {
                SymbolIcon(
                    name = TasksIcons.DRAG_INDICATOR,
                    contentDescription = reorderLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
