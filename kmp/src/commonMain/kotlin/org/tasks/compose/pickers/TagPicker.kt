package org.tasks.compose.pickers

import org.tasks.compose.components.SymbolIcon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.tasks.compose.components.TasksIcon
import org.tasks.compose.settings.CardPosition
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.data.entity.TagData
import org.tasks.tags.TagPickerViewModel
import org.tasks.themes.TasksIcons
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.enter_tag_name
import tasks.kmp.generated.resources.new_tag
import tasks.kmp.generated.resources.tag_settings

@Composable
fun TagPicker(
    viewModel: TagPickerViewModel,
    onBackClicked: () -> Unit,
    getTagIcon: (TagData) -> String,
    getTagColor: (TagData) -> Color,
    manageItemsTitle: String? = null,
    onManageItems: () -> Unit = {},
    standalonePage: Boolean = false,
    onEditTag: ((TagData) -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (standalonePage) Modifier else Modifier.windowInsetsPadding(WindowInsets.systemBars))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TagSearchBar(viewModel, onBackClicked, showBack = !standalonePage)
            }
            Box(modifier = Modifier.weight(1f).padding(top = 12.dp)) {
                PickerBox(
                    viewModel = viewModel,
                    getTagIcon = getTagIcon,
                    getTagColor = getTagColor,
                    onEditTag = onEditTag,
                )
            }
            if (manageItemsTitle != null) {
                FilledTonalButton(
                    onClick = onManageItems,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Text(manageItemsTitle)
                }
            }
        }
    }
}

@Composable
private fun TagSearchBar(
    viewModel: TagPickerViewModel,
    onBack: () -> Unit,
    showBack: Boolean,
) {
    val searchPattern = remember { viewModel.searchText }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (showBack) {
            IconButton(onClick = onBack) {
                SymbolIcon(
                    name = TasksIcons.ARROW_BACK,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        TextField(
            value = searchPattern.value,
            onValueChange = { viewModel.search(it) },
            placeholder = {
                Text(
                    text = stringResource(Res.string.enter_tag_name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            textStyle = TextStyle(
                textDirection = TextDirection.Content
            ),
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
            )
        )
    }
}

@Composable
private fun PickerBox(
    viewModel: TagPickerViewModel,
    getTagIcon: (TagData) -> String,
    getTagColor: (TagData) -> Color,
    onEditTag: ((TagData) -> Unit)?,
) {
    val newItem: (String) -> Unit = {
        viewModel.viewModelScope.launch { viewModel.createNew(it); viewModel.search("") }
    }

    val tags = viewModel.tags.value
    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (viewModel.tagToCreate.value != "") {
            item(key = -1) {
                SettingsItemCard {
                    TagRow(
                        icon = TasksIcons.ADD,
                        iconColor = MaterialTheme.colorScheme.primary,
                        text = "${stringResource(Res.string.new_tag)} \"${viewModel.tagToCreate.value}\"",
                        onClick = { newItem(viewModel.searchText.value) },
                    )
                }
            }
        }

        itemsIndexed(tags, key = { _, tag -> tag.id!! }) { index, tag ->
            val initial = viewModel.getState(tag)
            val checked = remember(tag, initial) { mutableStateOf(initial) }
            val clickChecked: () -> Unit = {
                viewModel.viewModelScope.launch {
                    checked.value = viewModel.toggle(tag, checked.value != ToggleableState.On)
                }
            }
            SettingsItemCard(position = CardPosition.forIndex(index, tags.size)) {
                TagRow(
                    icon = getTagIcon(tag),
                    iconColor = getTagColor(tag),
                    text = tag.name!!,
                    onClick = clickChecked
                ) {
                    if (onEditTag != null) {
                        IconButton(onClick = { onEditTag(tag) }) {
                            SymbolIcon(
                                name = TasksIcons.EDIT,
                                contentDescription = stringResource(Res.string.tag_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TriStateCheckbox(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        state = checked.value,
                        onClick = clickChecked,
                    )
                }
            }
        }
    }
}

@Composable
private fun TagRow(
    icon: String,
    iconColor: Color,
    text: String,
    onClick: () -> Unit,
    checkBox: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TasksIcon(
            modifier = Modifier.padding(6.dp),
            label = icon,
            tint = iconColor.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant }
        )
        Text(
            text,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        checkBox()
    }
}
