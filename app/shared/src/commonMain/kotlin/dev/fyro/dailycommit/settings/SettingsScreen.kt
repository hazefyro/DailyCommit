package dev.fyro.dailycommit.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.AnimatedScreens
import dev.fyro.dailycommit.components.AppSnackbarHost
import dev.fyro.dailycommit.components.BackButton
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.form.SegmentedChoice
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

private val SETTINGS_MAX_WIDTH = 640.dp

private val ThemeChoice.label: String
    get() =
        when (this) {
            ThemeChoice.SYSTEM -> "System"
            ThemeChoice.TRUE_BLACK -> "True Black"
            ThemeChoice.WHITE -> "White"
        }

private val SettingsPage?.title: String
    get() =
        when (this) {
            null -> "Today"
            SettingsPage.Main -> "Settings"
            SettingsPage.Archive -> "Archived habits"
            SettingsPage.Licenses -> "Licenses"
            is SettingsPage.LicenseText -> license.title
        }

@Composable
fun SettingsScreen(
    page: SettingsPage,
    uiState: SettingsUiState,
    /** Null hides the version. */
    appVersion: String?,
    onBack: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onSelectTheme: (ThemeChoice) -> Unit,
    onRestoreHabit: (Uuid) -> Unit,
    onDeleteHabit: (Uuid) -> Unit,
    modifier: Modifier = Modifier,
    /** Null hides the section, for platforms without a file picker. */
    dataActions: DataActions? = null,
    backupState: BackupUiState = BackupUiState(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val openLink = { link: AboutLink ->
        if (!uriHandler.tryOpen(link)) {
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch { snackbarHostState.showSnackbar(link.failureMessage, duration = SnackbarDuration.Long) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedScreens(
            screen = page,
            previous = page.parent,
            depth = { generateSequence(it.parent) { parent -> parent.parent }.count() },
            onBack = onBack,
        ) { shown ->
            SettingsPageFrame(page = shown, onBack = onBack) {
                when (shown) {
                    SettingsPage.Main -> {
                        PageTitle(shown.title)
                        MainSettings(uiState, appVersion, onSelectTheme, onOpenPage, openLink, dataActions)
                    }

                    SettingsPage.Archive -> {
                        ArchivedHabitsPage(
                            title = shown.title,
                            habits = uiState.archivedHabits,
                            onRestore = onRestoreHabit,
                            onDelete = onDeleteHabit,
                        )
                    }

                    SettingsPage.Licenses -> {
                        PageTitle(shown.title)
                        LicenseList(onOpenLicense = { onOpenPage(SettingsPage.LicenseText(it)) })
                    }

                    is SettingsPage.LicenseText -> {
                        PageTitle(shown.title, description = shown.license.licenseName)
                        LicenseTextContent(shown.license)
                    }
                }
            }
        }
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding(),
        )
    }

    if (dataActions != null) {
        BackupFeedback(backupState, dataActions, snackbarHostState)
    }
}

@Composable
private fun SettingsPageFrame(
    page: SettingsPage,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = SETTINGS_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(horizontal = DailyCommitTokens.Layout.pageInset),
            ) {
                BackButton(
                    destination = page.parent.title,
                    onClick = onBack,
                    modifier = Modifier.padding(top = if (DailyCommitTheme.isWide) 20.dp else 12.dp, bottom = 8.dp),
                )
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun PageTitle(
    title: String,
    description: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style =
                if (DailyCommitTheme.isWide) {
                    DailyCommitTheme.typography.pageTitleWide
                } else {
                    DailyCommitTheme.typography.pageTitle
                },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (description != null) {
            Text(
                text = description,
                style = DailyCommitTheme.typography.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MainSettings(
    uiState: SettingsUiState,
    appVersion: String?,
    onSelectTheme: (ThemeChoice) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onOpenLink: (AboutLink) -> Unit,
    dataActions: DataActions?,
) {
    SettingsSection(title = "Theme") {
        SegmentedChoice(
            options = ThemeChoice.entries,
            selected = uiState.theme,
            label = { it.label },
            onSelect = onSelectTheme,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SettingsSection(title = "Habits") {
        SettingsGroup {
            SettingsRow(
                icon = DailyCommitIcons.Archive,
                label = "Archived habits",
                value = uiState.archivedHabits.size.toString(),
                onClick = { onOpenPage(SettingsPage.Archive) },
            )
        }
    }
    if (dataActions != null) {
        SettingsSection(title = "Data") {
            SettingsGroup {
                SettingsRow(icon = DailyCommitIcons.Upload, label = "Export data", onClick = dataActions.onExport)
                SettingsDivider()
                SettingsRow(icon = DailyCommitIcons.Download, label = "Import data", onClick = dataActions.onImport)
            }
        }
    }
    SettingsSection(title = "About") {
        SettingsGroup {
            if (appVersion != null) {
                SettingsRow(icon = DailyCommitIcons.Info, label = "Version", value = appVersion)
                SettingsDivider()
            }
            for (link in AboutLink.entries) {
                SettingsRow(
                    icon = link.icon,
                    label = link.label,
                    value = link.value,
                    opensBrowser = true,
                    onClick = { onOpenLink(link) },
                )
                SettingsDivider()
            }
            SettingsRow(
                icon = DailyCommitIcons.FileText,
                label = "Licenses",
                onClick = { onOpenPage(SettingsPage.Licenses) },
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = DailyCommitTheme.typography.action,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(DailyCommitTokens.Radius.card)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant, shape),
        content = content,
    )
}

@Composable
internal fun SettingsDivider() {
    HorizontalDivider(
        thickness = DailyCommitTokens.Layout.borderWidth,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    value: String? = null,
    opensBrowser: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            onClickLabel = if (opensBrowser) "Open in the browser" else null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                ).heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = DailyCommitTheme.typography.option,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                style = DailyCommitTheme.typography.date,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            RowChevron(if (opensBrowser) DailyCommitIcons.ArrowUpRight else DailyCommitIcons.ChevronRight)
        }
    }
}

@Composable
internal fun RowChevron(icon: ImageVector = DailyCommitIcons.ChevronRight) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(DailyCommitTokens.IconSize.action),
    )
}
