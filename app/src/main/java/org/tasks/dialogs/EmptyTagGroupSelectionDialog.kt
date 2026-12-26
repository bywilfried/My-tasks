package org.tasks.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.compose.FullScreenPage
import org.tasks.compose.settings.CardPosition
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.data.entity.TagData
import org.tasks.preferences.EmptyTagGroupSelection

/** A draft selection: Back cancels; Save or Manage persists the user's choice. */
@Composable
fun EmptyTagGroupSelectionPage(
    tags: List<TagData>?,
    selection: Set<String>?,
    onSelectionChange: (Set<String>?) -> Unit,
    onBack: () -> Unit,
    onSave: (Set<String>?) -> Unit,
    onManage: (Set<String>?) -> Unit,
) {
    val untagged = stringResource(R.string.filter_no_tags)
    val choices = remember(tags, untagged) {
        tags.orEmpty().mapNotNull { tag ->
            val uid = tag.remoteId ?: return@mapNotNull null
            val name = tag.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            uid to name
        }.distinctBy { it.first } + (EmptyTagGroupSelection.UNTAGGED to untagged)
    }
    val choiceIds = remember(choices) { choices.map { it.first }.toSet() }
    // Null also includes future tags, while an explicit set does not.
    val selectedIds = selection?.intersect(choiceIds) ?: choiceIds
    val currentSelection = if (selection == null) null else selectedIds
    val allState = when {
        selection == null -> ToggleableState.On
        selectedIds.isEmpty() -> ToggleableState.Off
        else -> ToggleableState.Indeterminate
    }

    FullScreenPage(
        title = stringResource(R.string.show_empty_tag_groups),
        onBack = onBack,
        actions = {
            TextButton(
                enabled = tags != null,
                onClick = { onSave(currentSelection) },
            ) {
                Text(stringResource(R.string.save))
            }
        },
    ) {
        if (tags == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item(key = "select_all") {
                        SettingsItemCard(position = CardPosition.First) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .triStateToggleable(
                                        state = allState,
                                        role = Role.Checkbox,
                                        onClick = {
                                            onSelectionChange(if (allState == ToggleableState.On) emptySet() else null)
                                        },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TriStateCheckbox(state = allState, onClick = null)
                                Text(
                                    text = stringResource(R.string.select_all),
                                    modifier = Modifier.padding(start = 16.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                    itemsIndexed(choices, key = { _, choice -> "tag_${choice.first}" }) { index, (uid, name) ->
                        val checked = uid in selectedIds
                        SettingsItemCard(
                            position = if (index == choices.lastIndex) CardPosition.Last else CardPosition.Middle,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { enabled ->
                                            val next = if (enabled) selectedIds + uid else selectedIds - uid
                                            onSelectionChange(if (next == choiceIds) null else next)
                                        },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(
                                    text = name,
                                    modifier = Modifier.padding(start = 16.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()
                TextButton(
                    onClick = { onManage(currentSelection) },
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                ) {
                    Text(stringResource(R.string.manage_drawer_items))
                }
            }
        }
    }
}
