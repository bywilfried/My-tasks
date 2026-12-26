package org.tasks.compose.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tasks.compose.TasksAlertDialog
import org.tasks.feed.BlogFeedMode
import org.tasks.themes.TasksIcons
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.blog_feed_all
import tasks.kmp.generated.resources.blog_feed_announcements
import tasks.kmp.generated.resources.blog_feed_none
import tasks.kmp.generated.resources.blog_notifications
import tasks.kmp.generated.resources.documentation
import tasks.kmp.generated.resources.ic_octocat
import tasks.kmp.generated.resources.issue_tracker
import tasks.kmp.generated.resources.open_source
import tasks.kmp.generated.resources.send_anonymous_statistics
import tasks.kmp.generated.resources.send_anonymous_statistics_summary
import tasks.kmp.generated.resources.source_code
import tasks.kmp.generated.resources.support
import tasks.kmp.generated.resources.third_party_licenses
import tasks.kmp.generated.resources.version_string
import tasks.kmp.generated.resources.whats_new
import tasks.kmp.generated.resources.works_with_tasks
import tasks.kmp.generated.resources.works_with_tasks_description

import tasks.kmp.generated.resources.fork_about_build
import tasks.kmp.generated.resources.fork_about_developer_site
import tasks.kmp.generated.resources.fork_about_donate
import tasks.kmp.generated.resources.fork_about_credits
import tasks.kmp.generated.resources.fork_about_credits_summary
import tasks.kmp.generated.resources.fork_about_license
import tasks.kmp.generated.resources.fork_about_license_summary
import tasks.kmp.generated.resources.fork_about_export_logs
import tasks.kmp.generated.resources.fork_about_upstream_services
import tasks.kmp.generated.resources.fork_about_upstream_blog
import tasks.kmp.generated.resources.fork_about_upstream_privacy
import tasks.kmp.generated.resources.fork_about_upstream_terms

@Composable
fun HelpAndFeedbackScreen(
    versionName: String,
    versionCode: Int,
    editionName: String,
    showThirdPartyLicenses: Boolean,
    showTermsOfService: Boolean,
    showSendLogs: Boolean,
    showCollectStatistics: Boolean,
    collectStatistics: Boolean,
    onWhatsNew: () -> Unit,
    onDocumentation: () -> Unit,
    onIssueTracker: () -> Unit,
    onSendLogs: () -> Unit,
    onDeveloperWebsite: () -> Unit,
    onDonate: () -> Unit,
    onCredits: () -> Unit,
    onLicense: () -> Unit,
    onSourceCode: () -> Unit,
    onThirdPartyLicenses: () -> Unit,
    onTermsOfService: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    blogFeedMode: BlogFeedMode,
    onBlogFeedModeClick: () -> Unit,
    onCollectStatisticsChanged: (Boolean) -> Unit,
    onWorksWithClick: (() -> Unit)? = null,
    bottomInsets: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(modifier = Modifier.height(SettingsContentPadding))
        SettingsItemCard(
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("My Tasks", style = MaterialTheme.typography.headlineSmall)
                Text("by Wilfried", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$editionName · ${stringResource(Res.string.version_string, versionName)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(Res.string.fork_about_build, versionCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(SettingsContentPadding))
        Column(
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
        ) {
            SettingsItemCard(position = if (onWorksWithClick != null) CardPosition.First else CardPosition.Only) {
                PreferenceRow(
                    title = stringResource(Res.string.whats_new),
                    icon = TasksIcons.NEW_RELEASES,
                    onClick = onWhatsNew,
                )
            }
            if (onWorksWithClick != null) {
                SettingsItemCard(position = CardPosition.Last) {
                    PreferenceRow(
                        title = stringResource(Res.string.works_with_tasks),
                        titleMaxLines = 2,
                        summary = stringResource(Res.string.works_with_tasks_description),
                        icon = TasksIcons.EXTENSION,
                        onClick = onWorksWithClick,
                    )
                }
            }
        }

        SectionHeader(
            stringResource(Res.string.support),
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
        )
        Column(
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
        ) {
            SettingsItemCard(position = CardPosition.First) {
                PreferenceRow(
                    title = stringResource(Res.string.documentation),
                    icon = TasksIcons.HELP,
                    onClick = onDocumentation,
                )
            }
            SettingsItemCard(position = if (showSendLogs) CardPosition.Middle else CardPosition.Last) {
                PreferenceRow(
                    title = stringResource(Res.string.issue_tracker),
                    icon = TasksIcons.BUG_REPORT,
                    onClick = onIssueTracker,
                )
            }
            if (showSendLogs) {
                SettingsItemCard(position = CardPosition.Last) {
                    PreferenceRow(
                        title = stringResource(Res.string.fork_about_export_logs),
                        icon = TasksIcons.ATTACHMENT,
                        onClick = onSendLogs,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(SettingsContentPadding))
        Column(
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
        ) {
            SettingsItemCard(position = CardPosition.First) {
                PreferenceRow(
                    title = stringResource(Res.string.fork_about_developer_site),
                    icon = TasksIcons.OPEN_IN_NEW,
                    summary = "apps.bywilfried.fr",
                    onClick = onDeveloperWebsite,
                )
            }
            SettingsItemCard(position = CardPosition.Last) {
                PreferenceRow(
                    title = stringResource(Res.string.fork_about_donate),
                    icon = TasksIcons.COFFEE,
                    onClick = onDonate,
                )
            }
        }

        SectionHeader(
            stringResource(Res.string.open_source),
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
        )
        Column(
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
        ) {
            SettingsItemCard(position = CardPosition.First) {
                PreferenceRow(
                    title = stringResource(Res.string.source_code),
                    iconDrawable = Res.drawable.ic_octocat,
                    summary = "bywilfried/My-tasks",
                    onClick = onSourceCode,
                )
            }
            SettingsItemCard(position = CardPosition.Middle) {
                PreferenceRow(
                    title = stringResource(Res.string.fork_about_license),
                    icon = TasksIcons.GAVEL,
                    summary = stringResource(Res.string.fork_about_license_summary),
                    onClick = onLicense,
                )
            }
            if (showThirdPartyLicenses) {
                SettingsItemCard(position = CardPosition.Middle) {
                    PreferenceRow(
                        title = stringResource(Res.string.third_party_licenses),
                        icon = TasksIcons.GAVEL,
                        onClick = onThirdPartyLicenses,
                    )
                }
            }
            SettingsItemCard(position = CardPosition.Last) {
                PreferenceRow(
                    title = stringResource(Res.string.fork_about_credits),
                    icon = TasksIcons.INFO,
                    summary = stringResource(Res.string.fork_about_credits_summary),
                    summaryMaxLines = 4,
                    onClick = onCredits,
                )
            }
        }

        // These are upstream services, not terms or policies authored by the fork.
        SectionHeader(
            stringResource(Res.string.fork_about_upstream_services),
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
        )
        Column(
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
        ) {
            val total = 2 + (if (showTermsOfService) 1 else 0) + (if (showCollectStatistics) 1 else 0)
            var position = 0
            SettingsItemCard(position = CardPosition.forIndex(position++, total)) {
                PreferenceRow(
                    title = stringResource(Res.string.fork_about_upstream_blog),
                    icon = TasksIcons.RSS_FEED,
                    summary = stringResource(
                        when (blogFeedMode) {
                            BlogFeedMode.NONE -> Res.string.blog_feed_none
                            BlogFeedMode.ANNOUNCEMENTS -> Res.string.blog_feed_announcements
                            BlogFeedMode.ALL -> Res.string.blog_feed_all
                        },
                    ),
                    onClick = onBlogFeedModeClick,
                )
            }
            if (showTermsOfService) {
                SettingsItemCard(position = CardPosition.forIndex(position++, total)) {
                    PreferenceRow(
                        title = stringResource(Res.string.fork_about_upstream_terms),
                        icon = TasksIcons.GAVEL,
                        onClick = onTermsOfService,
                    )
                }
            }
            SettingsItemCard(position = CardPosition.forIndex(position++, total)) {
                PreferenceRow(
                    title = stringResource(Res.string.fork_about_upstream_privacy),
                    icon = TasksIcons.PERM_IDENTITY,
                    onClick = onPrivacyPolicy,
                )
            }
            if (showCollectStatistics) {
                SettingsItemCard(position = CardPosition.forIndex(position, total)) {
                    SwitchPreferenceRow(
                        title = stringResource(Res.string.send_anonymous_statistics),
                        icon = TasksIcons.BUG_REPORT,
                        summary = stringResource(Res.string.send_anonymous_statistics_summary),
                        checked = collectStatistics,
                        onCheckedChange = onCollectStatisticsChanged,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(SettingsContentPadding))
        bottomInsets()
    }
}

@Composable
fun BlogFeedModeDialog(
    selected: BlogFeedMode,
    onSelect: (BlogFeedMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(
        BlogFeedMode.NONE to stringResource(Res.string.blog_feed_none),
        BlogFeedMode.ANNOUNCEMENTS to stringResource(Res.string.blog_feed_announcements),
        BlogFeedMode.ALL to stringResource(Res.string.blog_feed_all),
    )
    TasksAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.blog_notifications)) },
        text = {
            Column {
                options.forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(mode) },
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = mode == selected,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {},
    )
}
