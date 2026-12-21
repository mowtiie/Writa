package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_cloud_done
import com.mowtiie.writa.shared.generated.resources.ic_cloud_off
import com.mowtiie.writa.shared.generated.resources.ic_cloud_upload
import com.mowtiie.writa.shared.generated.resources.ic_sync
import com.mowtiie.writa.shared.generated.resources.settings_sync_now
import com.mowtiie.writa.shared.generated.resources.settings_title
import com.mowtiie.writa.shared.generated.resources.sync_card_at
import com.mowtiie.writa.shared.generated.resources.sync_card_changes
import com.mowtiie.writa.shared.generated.resources.sync_card_just_now
import com.mowtiie.writa.shared.generated.resources.sync_card_local
import com.mowtiie.writa.shared.generated.resources.sync_card_local_phone
import com.mowtiie.writa.shared.generated.resources.sync_card_local_short
import com.mowtiie.writa.shared.generated.resources.sync_card_local_summary
import com.mowtiie.writa.shared.generated.resources.sync_card_minutes_ago
import com.mowtiie.writa.shared.generated.resources.sync_card_offline
import com.mowtiie.writa.shared.generated.resources.sync_card_offline_changes
import com.mowtiie.writa.shared.generated.resources.sync_card_offline_summary
import com.mowtiie.writa.shared.generated.resources.sync_card_problem
import com.mowtiie.writa.shared.generated.resources.sync_card_problem_short
import com.mowtiie.writa.shared.generated.resources.sync_card_problem_summary
import com.mowtiie.writa.shared.generated.resources.sync_card_signed_out
import com.mowtiie.writa.shared.generated.resources.sync_card_signed_out_short
import com.mowtiie.writa.shared.generated.resources.sync_card_signed_out_summary
import com.mowtiie.writa.shared.generated.resources.sync_card_synced
import com.mowtiie.writa.shared.generated.resources.sync_card_syncing
import com.mowtiie.writa.shared.generated.resources.sync_card_syncing_short
import com.mowtiie.writa.shared.generated.resources.sync_card_waiting
import com.mowtiie.writa.shared.generated.resources.sync_card_waiting_short
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The sync card at the foot of the desktop's rail, under Settings (frames 01 and 04): whether the notes are synced,
 * kept on this computer only, or waiting to upload. In the expanded rail it says so in two lines; in the icon-only
 * rail it is an icon with a word under it, the rest read out. A click syncs now ([syncCardAction]), or opens the
 * settings when there is no account to sync with yet; screen readers are told which. Changes are announced politely.
 */
@Composable
fun SyncCard(
    status: SyncStatus,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = syncCardText(status)
    val description = listOfNotNull(text.title, text.summary).joinToString(", ")
    val clickLabel =
        when (syncCardAction(status)) {
            SyncCardAction.Sync -> stringResource(Res.string.settings_sync_now)
            SyncCardAction.OpenSettings -> stringResource(Res.string.settings_title)
        }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        // A card of its own in the expanded rail; in the icon-only one, part of the rail like its items.
        color =
            if (expanded) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            modifier.semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
                onClick(label = clickLabel) {
                    onClick()
                    true
                }
            },
    ) {
        if (expanded) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(painterResource(text.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    text.summary?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(CollapsedCardWidth).padding(vertical = 8.dp),
            ) {
                Icon(painterResource(text.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text.short,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

private class SyncCardText(
    val icon: DrawableResource,
    val title: String,
    val summary: String?,
    /** The word under the icon in the icon-only rail. */
    val short: String,
)

@Composable
private fun syncCardText(status: SyncStatus): SyncCardText =
    when (status) {
        SyncStatus.LocalOnly -> {
            SyncCardText(
                Res.drawable.ic_cloud_off,
                stringResource(
                    if (LocalShortcuts.current !=
                        null
                    ) {
                        Res.string.sync_card_local
                    } else {
                        Res.string.sync_card_local_phone
                    },
                ),
                stringResource(Res.string.sync_card_local_summary),
                stringResource(Res.string.sync_card_local_short),
            )
        }

        SyncStatus.SignedOut -> {
            SyncCardText(
                Res.drawable.ic_cloud_off,
                stringResource(Res.string.sync_card_signed_out),
                stringResource(Res.string.sync_card_signed_out_summary),
                stringResource(Res.string.sync_card_signed_out_short),
            )
        }

        SyncStatus.Syncing -> {
            SyncCardText(
                Res.drawable.ic_sync,
                stringResource(Res.string.sync_card_syncing),
                null,
                stringResource(Res.string.sync_card_syncing_short),
            )
        }

        is SyncStatus.Offline -> {
            SyncCardText(
                Res.drawable.ic_cloud_off,
                stringResource(Res.string.sync_card_offline),
                if (status.changes > 0) {
                    pluralStringResource(Res.plurals.sync_card_offline_changes, status.changes, status.changes)
                } else {
                    stringResource(Res.string.sync_card_offline_summary)
                },
                stringResource(Res.string.sync_card_offline),
            )
        }

        is SyncStatus.Waiting -> {
            SyncCardText(
                Res.drawable.ic_cloud_upload,
                stringResource(Res.string.sync_card_waiting),
                pluralStringResource(Res.plurals.sync_card_changes, status.changes, status.changes),
                stringResource(Res.string.sync_card_waiting_short),
            )
        }

        SyncStatus.Problem -> {
            SyncCardText(
                Res.drawable.ic_cloud_off,
                stringResource(Res.string.sync_card_problem),
                stringResource(Res.string.sync_card_problem_summary),
                stringResource(Res.string.sync_card_problem_short),
            )
        }

        is SyncStatus.Synced -> {
            val synced = stringResource(Res.string.sync_card_synced)
            SyncCardText(
                Res.drawable.ic_cloud_done,
                synced,
                status.at?.let { syncedWhen(it) },
                synced,
            )
        }
    }

/** "just now", "5 min ago", or the time of day; kept current while shown. */
@Composable
private fun syncedWhen(at: Instant): String {
    val now by produceState(Instant.now(), at) {
        while (true) {
            value = Instant.now()
            delay(TICK_MS)
        }
    }
    val minutes = Duration.between(at, now).toMinutes()
    return when {
        minutes < 1 -> stringResource(Res.string.sync_card_just_now)
        minutes < MINUTES_SHOWN -> stringResource(Res.string.sync_card_minutes_ago, minutes.toInt())
        else -> stringResource(Res.string.sync_card_at, TimeFormat.format(at.atZone(ZoneId.systemDefault())))
    }
}

private val TimeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private const val TICK_MS = 30_000L
private const val MINUTES_SHOWN = 60
private val CollapsedCardWidth: Dp = 72.dp
