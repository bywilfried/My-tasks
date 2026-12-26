package org.tasks.preferences.fragments

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.fragment.compose.content
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import org.tasks.compose.settings.LauncherIconPickerDialog
import org.tasks.compose.settings.LauncherIconPreview
import com.todoroo.andlib.utility.AndroidUtilities.atLeastTiramisu
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.billing.PurchaseActivity
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.FilterSelectionActivity.Companion.registerForFilterPickerResult
import org.jetbrains.compose.resources.stringResource
import org.tasks.compose.settings.LookAndFeelScreen
import org.tasks.compose.settings.baseThemeName
import org.tasks.dialogs.ThemePickerDialog
import org.tasks.dialogs.ThemePickerDialog.Companion.newThemePickerDialog
import org.tasks.extensions.Context.openUri
import org.tasks.locale.LocalePickerDialog
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.Preferences
import org.tasks.themes.PaletteSettingsActivity
import org.tasks.themes.Theme
import org.tasks.themes.ThemeBase
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.url_translations
import org.tasks.themes.ThemeBase.EXTRA_THEME_OVERRIDE
import javax.inject.Inject

@AndroidEntryPoint
class LookAndFeel : Fragment() {

    @Inject lateinit var theme: Theme
    @Inject lateinit var preferences: Preferences

    private val viewModel: LookAndFeelHiltViewModel by viewModels()

    private val listPickerLauncher = registerForFilterPickerResult {
        viewModel.setDefaultOpenFilter(it)
    }

    private val paletteLauncher = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            requireActivity().recreate()
        }
    }

    private fun openPalette() {
        paletteLauncher.launch(Intent(requireContext(), PaletteSettingsActivity::class.java))
    }

    private val purchaseLauncher = registerForActivityResult(StartActivityForResult()) { result ->
        val index = viewModel.handlePurchaseResult(result.data)
        applyBaseTheme(index)
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)

        parentFragmentManager.setFragmentResultListener(
            ThemePickerDialog.REQUEST_KEY, this
        ) { _, bundle ->
            val selectedIndex = bundle.getInt(
                ThemePickerDialog.EXTRA_SELECTED,
                ThemeBase.DEFAULT_BASE_THEME
            )
            when (val result = viewModel.handleThemePickerResult(selectedIndex)) {
                is LookAndFeelHiltViewModel.ThemePickerResult.ApplyTheme -> {
                    applyBaseTheme(result.index)
                }
                is LookAndFeelHiltViewModel.ThemePickerResult.PurchaseRequired -> {
                    purchaseLauncher.launch(
                        Intent(context, PurchaseActivity::class.java)
                            .putExtra(PurchaseActivity.EXTRA_SOURCE, "themes"),
                    )
                }
            }
        }
        parentFragmentManager.setFragmentResultListener(
            LocalePickerDialog.REQUEST_KEY, this
        ) { _, bundle ->
            val languageTag = bundle.getString(LocalePickerDialog.EXTRA_LOCALE)
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(languageTag)
            )
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: android.os.Bundle?
    ) = content {
        SettingsTheme(theme) {
            val translationsUrl = stringResource(Res.string.url_translations)
            var showLauncherPicker by rememberSaveable { mutableStateOf(false) }
            LookAndFeelScreen(
                themeName = baseThemeName(viewModel.themeIndex),
                dynamicColorAvailable = viewModel.dynamicColorAvailable,
                dynamicColorEnabled = viewModel.dynamicColorEnabled,
                dynamicColorProOnly = viewModel.dynamicColorProOnly,
                themeColor = viewModel.themeColor,
                launcherColor = viewModel.launcherColor,
                markdownEnabled = viewModel.settings.markdown,
                openLastViewedList = viewModel.settings.openLastViewedList,
                defaultFilterName = viewModel.defaultFilterName,
                localeName = viewModel.localeName,
                onTheme = {
                    newThemePickerDialog(theme.themeBase.index)
                        .show(parentFragmentManager, FRAG_TAG_THEME_PICKER)
                },
                onDynamicColor = { enabled ->
                    viewModel.updateDynamicColor(enabled)
                },
                onColor = ::openPalette,
                paletteTitle = getString(R.string.app_palette),
                paletteSummary = getString(
                    when {
                        viewModel.dynamicColorEnabled -> R.string.app_palette_system
                        preferences.appPaletteSettings.sameDayNight -> R.string.app_palette_linked
                        else -> R.string.app_palette_separate
                    }
                ),
                onPaletteClick = ::openPalette,
                onLauncher = { showLauncherPicker = true },
                launcherIconPreview = {
                    LauncherIconPreview(viewModel.launcherIndex, size = 32.dp)
                },
                onMarkdown = { enabled ->
                    viewModel.setMarkdown(enabled)
                },
                onOpenLastViewedList = { enabled ->
                    viewModel.setOpenLastViewedList(enabled)
                },
                onDefaultFilter = {
                    listPickerLauncher.launch(
                        context = requireContext(),
                        selectedFilter = viewModel.defaultFilter,
                    )
                },
                onLanguage = {
                    if (atLeastTiramisu()) {
                        startActivity(
                            Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
                                .setData(
                                    Uri.fromParts(
                                        "package",
                                        requireContext().packageName,
                                        null,
                                    )
                                )
                        )
                    } else {
                        LocalePickerDialog.newLocalePickerDialog()
                            .show(parentFragmentManager, FRAG_TAG_LOCALE_PICKER)
                    }
                },
                onTranslations = {
                    context?.openUri(translationsUrl)
                },
            )
            if (showLauncherPicker) {
                LauncherIconPickerDialog(
                    selectedIndex = viewModel.launcherIndex,
                    isAvailable = viewModel::canSelectLauncher,
                    onSelect = { index ->
                        showLauncherPicker = false
                        viewModel.handleLauncherPickerResult(requireContext(), index)
                    },
                    onDismiss = { showLauncherPicker = false },
                    onUpgrade = {
                        showLauncherPicker = false
                        startActivity(
                            Intent(context, PurchaseActivity::class.java)
                                .putExtra(PurchaseActivity.EXTRA_SOURCE, "colors"),
                        )
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState(
            themeBaseIndex = theme.themeBase.index,
            themeColorPickerColor = theme.themeColor.pickerColor,
        )
        val surfaceColor = theme.getSettingsSurfaceColor(requireActivity())
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(surfaceColor)
            (toolbar.parent as? View)?.setBackgroundColor(surfaceColor)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        val defaultColor = androidx.core.content.ContextCompat.getColor(
            requireContext(),
            R.color.content_background,
        )
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(defaultColor)
            (toolbar.parent as? View)?.setBackgroundColor(defaultColor)
        }
    }

    private fun applyBaseTheme(index: Int) {
        activity?.intent?.removeExtra(EXTRA_THEME_OVERRIDE)
        val needsRecreate = viewModel.setBaseTheme(index)
        if (needsRecreate) {
            Handler().post {
                ThemeBase(index).setDefaultNightMode()
                requireActivity().recreate()
            }
        }
    }

    companion object {
        private const val FRAG_TAG_LOCALE_PICKER = "frag_tag_locale_picker"
        private const val FRAG_TAG_THEME_PICKER = "frag_tag_theme_picker"
    }
}
