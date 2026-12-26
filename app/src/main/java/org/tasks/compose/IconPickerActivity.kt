package org.tasks.compose

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.billing.Inventory
import org.tasks.billing.PurchaseActivity
import org.tasks.compose.pickers.IconPicker
import org.tasks.compose.pickers.IconPickerViewModel
import org.tasks.themes.TasksTheme
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class IconPickerActivity : AppCompatActivity() {
    @Inject lateinit var inventory: Inventory
    @Inject lateinit var theme: Theme

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TasksTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                var hasPro by remember { mutableStateOf(false) }
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    hasPro = inventory.hasPro
                }
                val viewModel: IconPickerViewModel = viewModel()
                val searchResults = viewModel.searchResults.collectAsStateWithLifecycle().value
                val state = viewModel.viewState.collectAsStateWithLifecycle().value
                val goBack: () -> Unit = {
                    if (state.query.isNotBlank()) viewModel.onQueryChange("") else finish()
                }
                BackHandler(onBack = goBack)
                FullScreenPage(
                    title = stringResource(R.string.icon),
                    onBack = goBack,
                ) {
                    IconPicker(
                        icons = state.icons,
                        query = state.query,
                        searchResults = searchResults,
                        collapsed = state.collapsed,
                        onQueryChange = { viewModel.onQueryChange(it) },
                        onSelected = {
                            setResult(RESULT_OK, Intent().putExtra(EXTRA_SELECTED, it.name))
                            finish()
                        },
                        toggleCollapsed = { category, collapsed ->
                            viewModel.setCollapsed(category, collapsed)
                        },
                        hasPro = hasPro,
                        subscribe = {
                            startActivity(
                                Intent(this, PurchaseActivity::class.java)
                                    .putExtra(PurchaseActivity.EXTRA_SOURCE, "icons")
                            )
                        },
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_SELECTED = "extra_selected"

        fun ComponentActivity.registerForIconPickerResult(callback: (String) -> Unit): ActivityResultLauncher<Intent> {
            return registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                it.data?.getStringExtra(EXTRA_SELECTED)?.let(callback)
            }
        }

        fun ActivityResultLauncher<Intent>.launchIconPicker(
            context: Context,
            selected: String? = null,
        ) {
            launch(
                Intent(context, IconPickerActivity::class.java)
                    .putExtra(EXTRA_SELECTED, selected)
            )
        }
    }
}