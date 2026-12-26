package org.tasks.compose.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.tasks.BuildConfig
import org.tasks.data.entity.CaldavAccount

@Composable
fun AndroidMainSettingsScreen(
    accounts: List<CaldavAccount>,
    proCardState: ProCardState?,
    environmentLabel: String? = null,
    showBackupWarning: Boolean,
    showWidgets: Boolean,
    isDebug: Boolean = BuildConfig.DEBUG,
    onAccountClick: (CaldavAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onSettingsClick: (SettingsDestination) -> Unit,
    onProCardClick: () -> Unit,
    showDesktopLinking: Boolean = false,
    onLinkDesktopClick: () -> Unit = {},
    onManageTags: (() -> Unit)? = null,
    onSynchronizationClick: (() -> Unit)? = null,
    synchronizationOnly: Boolean = false,
) {
    // Do not advertise the upstream paid upgrade in the fork's settings.
    val visibleProCard = proCardState.takeUnless { it is ProCardState.Upgrade }
    if (synchronizationOnly) {
        SynchronizationSettingsScreen(
            accounts = accounts,
            proCardState = visibleProCard,
            environmentLabel = environmentLabel,
            onAccountClick = onAccountClick,
            onAddAccountClick = onAddAccountClick,
            onProCardClick = onProCardClick,
            showDesktopLinking = showDesktopLinking,
            onLinkDesktopClick = onLinkDesktopClick,
            bottomContent = {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            },
        )
        return
    }

    MainSettingsScreen(
        accounts = accounts,
        proCardState = visibleProCard,
        environmentLabel = environmentLabel,
        showBackupWarning = showBackupWarning,
        showWidgets = showWidgets,
        isDebug = isDebug,
        onAccountClick = onAccountClick,
        onAddAccountClick = onAddAccountClick,
        onSettingsClick = onSettingsClick,
        onProCardClick = onProCardClick,
        showDesktopLinking = showDesktopLinking,
        onLinkDesktopClick = onLinkDesktopClick,
        manageTagsTitle = if (onManageTags != null) androidx.compose.ui.res.stringResource(org.tasks.R.string.manage_drawer_items) else null,
        manageTagsSummary = androidx.compose.ui.res.stringResource(org.tasks.R.string.manage_drawer_items_summary),
        onManageTags = { onManageTags?.invoke() },
        onSynchronizationClick = onSynchronizationClick,
        bottomContent = {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        },
    )
}
