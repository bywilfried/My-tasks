package org.tasks.preferences.fragments

import android.app.Activity.RESULT_OK
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.tasks.backup.PortableBackup
import org.tasks.backup.PortableBackupService
import java.text.DateFormat
import java.util.Date
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.fragment.compose.content
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.compose.settings.BackupsScreen
import org.tasks.dialogs.ExportTasksDialog
import org.tasks.dialogs.ImportTasksDialog
import org.tasks.drive.DriveLoginActivity
import org.tasks.extensions.Context.openUri
import org.tasks.extensions.Context.takePersistableUriPermission
import org.tasks.extensions.Context.toast
import org.tasks.files.FileHelper
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.PreferencesViewModel
import org.tasks.themes.Theme
import javax.inject.Inject

private const val FRAG_TAG_EXPORT_TASKS = "frag_tag_export_tasks"
private const val FRAG_TAG_IMPORT_TASKS = "frag_tag_import_tasks"

@AndroidEntryPoint
class Backups : Fragment() {

    @Inject lateinit var theme: Theme
    @Inject internal lateinit var portableBackup: PortableBackupService

    private var exportMode = 2
    private val portableExportLauncher = registerForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) performPortable {
            portableBackup.export(uri, data = exportMode != 1, settings = exportMode != 0)
            getString(R.string.portable_export_success)
        }
    }
    private val recoveryExportLauncher = registerForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) performPortable {
            portableBackup.exportRecovery(uri)
            getString(R.string.portable_export_success)
        }
    }
    private val portableImportLauncher = registerForActivityResult(OpenDocument()) { uri ->
        if (uri != null) lifecycleScope.launch {
            try {
                val backup = portableBackup.read(uri)
                val targets = portableBackup.targetWidgetLabels()
                if (isAdded) choosePortableImport(backup, targets)
            } catch (e: Exception) {
                if (isAdded) showPortableError(e)
            }
        }
    }

    private fun choosePortableExport() {
        val choices = arrayOf(
            getString(R.string.portable_data),
            getString(R.string.portable_settings),
            getString(R.string.portable_complete),
        )
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.portable_export)
            .setItems(choices) { _, selected ->
                exportMode = selected
                portableExportLauncher.launch("my-tasks-${listOf("data", "settings", "complete")[selected]}.json")
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun choosePortableImport(backup: PortableBackup, targets: Map<Int, String>) {
        val labels = mutableListOf<String>()
        val kinds = mutableListOf<Int>()
        if (backup.data != null) {
            labels += getString(R.string.portable_count, getString(R.string.portable_data), backup.taskCount)
            kinds += 0
        }
        if (backup.settings != null) {
            labels += getString(R.string.portable_count, getString(R.string.portable_settings),
                backup.settings.shared.values().size + backup.settings.dataStore.values().size)
            kinds += 1
        }
        if (!backup.settings?.widgets.isNullOrEmpty()) {
            labels += getString(R.string.portable_count, getString(R.string.portable_widgets), backup.settings!!.widgets.size)
            kinds += 2
        }
        val selected = BooleanArray(labels.size) { kinds[it] != 2 }
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.portable_select) + "\n" + DateFormat.getDateTimeInstance().format(Date(backup.timestamp)))
            .setMultiChoiceItems(labels.toTypedArray(), selected) { _, index, value -> selected[index] = value }
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val enabled = kinds.filterIndexed { index, _ -> selected[index] }
                if (enabled.isEmpty()) return@setPositiveButton
                val templates = if (2 in enabled) backup.settings!!.widgets.keys.sorted() else emptyList()
                mapWidgets(backup, templates, targets, mutableMapOf()) { mapping ->
                    if (0 in enabled || 1 in enabled || mapping.isNotEmpty()) {
                        confirmPortableImport(backup, 0 in enabled, 1 in enabled, mapping)
                    }
                }
            }
            .show()
    }

    private fun mapWidgets(
        backup: PortableBackup,
        sources: List<Int>,
        targetLabels: Map<Int, String>,
        mapping: MutableMap<Int, Int>,
        done: (Map<Int, Int>) -> Unit,
    ) {
        if (sources.isEmpty()) {
            done(mapping.toMap())
            return
        }
        val source = sources.first()
        val targets = targetLabels.keys.filter { it !in mapping.values }.sorted()
        val choices = listOf(getString(R.string.portable_skip)) +
            targets.map { getString(R.string.portable_widget_id, it) + " — " + targetLabels.getValue(it) }
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.portable_map_widget, backup.settings!!.widgets.getValue(source).label, source))
            .setItems(choices.toTypedArray()) { _, index ->
                if (index > 0) mapping[source] = targets[index - 1]
                mapWidgets(backup, sources.drop(1), targetLabels, mapping, done)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmPortableImport(backup: PortableBackup, data: Boolean, settings: Boolean, mapping: Map<Int, Int>) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.portable_import)
            .setMessage(R.string.portable_confirm)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                performPortable {
                    val result = portableBackup.restore(backup, data, settings, mapping)
                    getString(R.string.portable_result, result.imported, result.skippedTasks,
                        result.settings, result.widgets, result.skippedSettings)
                }
            }.show()
    }

    private fun performPortable(block: suspend () -> String) {
        val progress = AlertDialog.Builder(requireContext())
            .setMessage(R.string.portable_working)
            .setCancelable(false)
            .create()
        progress.show()
        lifecycleScope.launch {
            try {
                val message = block()
                if (isAdded) AlertDialog.Builder(requireContext())
                    .setMessage(message).setPositiveButton(android.R.string.ok, null).show()
            } catch (e: Exception) {
                if (isAdded) showPortableError(e)
            } finally {
                progress.dismiss()
            }
        }
    }

    private fun showPortableError(error: Exception) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.import_failed)
            .setMessage(getString(R.string.portable_error, error.javaClass.simpleName) +
                if (error.suppressed.isNotEmpty()) "\n\n" + getString(R.string.portable_rollback_incomplete) else "")
            .setPositiveButton(android.R.string.ok, null).show()
    }

    override fun onSaveInstanceState(outState: android.os.Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("portable_export_mode", exportMode)
    }

    private val preferencesViewModel: PreferencesViewModel by activityViewModels()
    private val viewModel: BackupsViewModel by viewModels()

    private val backupDirLauncher = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                requireContext().takePersistableUriPermission(uri)
                viewModel.handleBackupDirResult(uri, preferencesViewModel)
            }
        }
    }

    private val importPickerLauncher = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                val extension = FileHelper.getExtension(requireContext(), uri)
                if (!"json".equals(extension, ignoreCase = true)) {
                    context?.toast(R.string.invalid_backup_file)
                } else {
                    ImportTasksDialog.newImportTasksDialog(uri)
                        .show(parentFragmentManager, FRAG_TAG_IMPORT_TASKS)
                }
            }
        }
    }

    private val driveLauncher = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            preferencesViewModel.updateDriveBackup()
        } else {
            result.data?.getStringExtra(DriveLoginActivity.EXTRA_ERROR)
                ?.let { context?.toast(it) }
        }
        viewModel.refreshDriveState(preferencesViewModel)
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        exportMode = savedInstanceState?.getInt("portable_export_mode", 2) ?: 2
        preferencesViewModel.lastBackup.observe(this) {
            viewModel.refreshLocalBackupSummary(it, preferencesViewModel)
        }
        preferencesViewModel.lastDriveBackup.observe(this) {
            viewModel.refreshDriveBackupSummary(it, preferencesViewModel)
        }
        preferencesViewModel.lastAndroidBackup.observe(this) {
            viewModel.refreshAndroidBackupSummary(it, preferencesViewModel)
        }
        parentFragmentManager.setFragmentResultListener(
            ExportTasksDialog.REQUEST_KEY, this
        ) { _, _ ->
            preferencesViewModel.updateLocalBackup()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: android.os.Bundle?
    ) = content {
        SettingsTheme(theme) {
            BackupsScreen(
                backupDirSummary = viewModel.backupDirSummary,
                showBackupDirWarning = viewModel.showBackupDirWarning,
                lastBackupSummary = viewModel.lastBackupSummary,
                showLocalBackupWarning = viewModel.showLocalBackupWarning,
                backupsEnabled = viewModel.backupsEnabled,
                driveBackupEnabled = viewModel.driveBackupEnabled,
                driveAccountSummary = viewModel.driveAccountSummary,
                driveAccountEnabled = viewModel.driveAccountEnabled,
                lastDriveBackupSummary = viewModel.lastDriveBackupSummary,
                showDriveBackupWarning = viewModel.showDriveBackupWarning,
                androidBackupEnabled = viewModel.androidBackupEnabled,
                lastAndroidBackupSummary = viewModel.lastAndroidBackupSummary,
                showAndroidBackupWarning = viewModel.showAndroidBackupWarning,
                ignoreWarnings = viewModel.ignoreWarnings,
                onDocumentation = {
                    requireContext().openUri(R.string.url_backups)
                },
                onBackupDir = {
                    backupDirLauncher.launch(
                        FileHelper.newDirectoryPickerIntent(
                            context,
                            viewModel.backupDirectory,
                        )
                    )
                },
                onBackupNow = {
                    viewModel.logEvent("backup_now")
                    ExportTasksDialog.newExportTasksDialog()
                        .show(parentFragmentManager, FRAG_TAG_EXPORT_TASKS)
                },
                onImportBackup = {
                    viewModel.logEvent("import_backup")
                    importPickerLauncher.launch(
                        FileHelper.newFilePickerIntent(activity, viewModel.backupDirectory),
                    )
                },
                onPortableExport = { choosePortableExport() },
                onPortableImport = { portableImportLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                onRecoveryExport = { recoveryExportLauncher.launch("my-tasks-recovery.json") },
                onBackupsEnabled = { viewModel.updateBackupsEnabled(it) },
                onDriveBackup = { enabled ->
                    if (enabled) {
                        requestGoogleDriveLogin()
                    } else {
                        viewModel.disableDriveBackup(preferencesViewModel)
                    }
                },
                onDriveAccount = {
                    requestGoogleDriveLogin()
                },
                onAndroidBackup = { enabled ->
                    viewModel.updateAndroidBackup(enabled, preferencesViewModel)
                },
                onDeviceSettings = {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                },
                onIgnoreWarnings = { enabled ->
                    viewModel.updateIgnoreWarnings(enabled, preferencesViewModel)
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState(preferencesViewModel)
        val surfaceColor = theme.getSettingsSurfaceColor(requireActivity())
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(surfaceColor)
            (toolbar.parent as? View)?.setBackgroundColor(surfaceColor)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        val defaultColor = ContextCompat.getColor(requireContext(), R.color.content_background)
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(defaultColor)
            (toolbar.parent as? View)?.setBackgroundColor(defaultColor)
        }
    }

    private fun requestGoogleDriveLogin() {
        driveLauncher.launch(
            Intent(context, DriveLoginActivity::class.java),
        )
    }
}
