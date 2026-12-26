package org.tasks.compose.settings

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.tasks.TasksUrls
import org.tasks.TasksBuildConfig
import org.tasks.analytics.AnalyticsEvents.SettingsClick
import org.tasks.viewmodel.HelpAndFeedbackViewModel
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.restart_later
import tasks.kmp.generated.resources.restart_now
import tasks.kmp.generated.resources.restart_required

private const val FORK_REPOSITORY = "https://github.com/bywilfried/My-tasks"

@Composable
fun HelpAndFeedbackContent(
    viewModel: HelpAndFeedbackViewModel,
    openUri: (String) -> Unit,
    onRestartApplication: () -> Unit,
    editionName: String = "My Tasks",
    versionName: String = viewModel.versionName,
    versionCode: Int = TasksBuildConfig.VERSION_CODE,
    onSendLogs: (() -> Unit)? = null,
    onThirdPartyLicenses: (() -> Unit)? = null,
    onCollectStatisticsChanged: ((Boolean) -> Unit)? = null,
    onWorksWithClick: (() -> Unit)? = null,
    bottomInsets: @Composable () -> Unit = {},
) {
    HelpAndFeedbackScreen(
        versionName = versionName,
        versionCode = versionCode,
        editionName = editionName,
        showThirdPartyLicenses = viewModel.isGooglePlay && onThirdPartyLicenses != null,
        showTermsOfService = viewModel.showTermsOfService,
        showSendLogs = viewModel.showSendLogs && onSendLogs != null,
        showCollectStatistics = viewModel.showCollectStatistics,
        collectStatistics = viewModel.collectStatistics,
        onWhatsNew = {
            viewModel.logEvent(SettingsClick.WHATS_NEW)
            openUri("$FORK_REPOSITORY/releases")
        },
        onDocumentation = {
            viewModel.logEvent(SettingsClick.DOCUMENTATION)
            openUri("$FORK_REPOSITORY#readme")
        },
        onIssueTracker = {
            viewModel.logEvent(SettingsClick.ISSUE_TRACKER)
            openUri("$FORK_REPOSITORY/issues")
        },
        onSendLogs = {
            viewModel.logEvent(SettingsClick.SEND_LOGS)
            onSendLogs?.invoke()
        },
        onDeveloperWebsite = { openUri("https://apps.bywilfried.fr") },
        onDonate = { openUri("https://buymeacoffee.com/bywilfried") },
        onCredits = { openUri("$FORK_REPOSITORY#acknowledgements") },
        onLicense = { openUri("$FORK_REPOSITORY/blob/main/LICENSE") },
        onSourceCode = {
            viewModel.logEvent(SettingsClick.SOURCE_CODE)
            openUri(FORK_REPOSITORY)
        },
        onThirdPartyLicenses = {
            viewModel.logEvent(SettingsClick.THIRD_PARTY_LICENSES)
            onThirdPartyLicenses?.invoke()
        },
        onTermsOfService = {
            viewModel.logEvent(SettingsClick.TOS)
            openUri(TasksUrls.TOS)
        },
        onPrivacyPolicy = {
            viewModel.logEvent(SettingsClick.PRIVACY_POLICY)
            openUri(TasksUrls.PRIVACY_POLICY)
        },
        blogFeedMode = viewModel.blogFeedMode,
        onBlogFeedModeClick = { viewModel.showBlogFeedModeDialog() },
        onCollectStatisticsChanged = { enabled ->
            viewModel.updateCollectStatistics(enabled)
            onCollectStatisticsChanged?.invoke(enabled)
        },
        onWorksWithClick = onWorksWithClick,
        bottomInsets = bottomInsets,
    )

    if (viewModel.showRestartDialog) {
        ConfirmDialog(
            text = stringResource(Res.string.restart_required),
            confirmText = stringResource(Res.string.restart_now),
            dismissText = stringResource(Res.string.restart_later),
            onConfirm = onRestartApplication,
            onDismiss = { viewModel.dismissRestartDialog() },
        )
    }

    if (viewModel.showBlogFeedModeDialog) {
        BlogFeedModeDialog(
            selected = viewModel.blogFeedMode,
            onSelect = { viewModel.updateBlogFeedMode(it) },
            onDismiss = { viewModel.dismissBlogFeedModeDialog() },
        )
    }
}
