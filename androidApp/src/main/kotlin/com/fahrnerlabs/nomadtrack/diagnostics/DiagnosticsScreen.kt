package com.fahrnerlabs.nomadtrack.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.ui.platform.LocalContext
import com.fahrnerlabs.nomadtrack.logging.FileLogWriter
import org.koin.compose.koinInject
import java.io.File
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.Radar
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonthTime
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.ui.components.InlineEmptyState
import com.fahrnerlabs.nomadtrack.viewmodel.DiagnosticsViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.diag_accuracy_meters
import com.fahrnerlabs.nomadtrack.ui.resources.diag_empty_pings
import com.fahrnerlabs.nomadtrack.ui.resources.diag_pings_recorded
import com.fahrnerlabs.nomadtrack.ui.resources.diag_recent_pings_title
import com.fahrnerlabs.nomadtrack.ui.resources.diag_share_logs
import com.fahrnerlabs.nomadtrack.ui.resources.diag_no_logs
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_back
import org.koin.compose.viewmodel.koinViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: DiagnosticsViewModel = koinViewModel()
    val pings by viewModel.pings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val fileLogWriter = koinInject<FileLogWriter>()
    val noLogsMessage = stringResource(Res.string.diag_no_logs)

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.diag_recent_pings_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.staydetail_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { shareLogs(context, fileLogWriter.currentLogFile(), noLogsMessage) }) {
                        Icon(
                            imageVector = Icons.Filled.IosShare,
                            contentDescription = stringResource(Res.string.diag_share_logs),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            item {
                Text(
                    text = pluralStringResource(Res.plurals.diag_pings_recorded, pings.size, pings.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            if (pings.isEmpty()) {
                item { EmptyState() }
            } else {
                items(pings, key = { it.id }) { ping ->
                    PingRow(ping)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

/**
 * Shares the on-device diagnostic log via the system share sheet. The file is
 * served through the app's FileProvider; nothing leaves the device until the
 * user picks a target here.
 */
private fun shareLogs(context: Context, logFile: File?, noLogsMessage: String) {
    if (logFile == null) {
        Toast.makeText(context, noLogsMessage, Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", logFile)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "NomadTrack diagnostics")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

@Composable
private fun EmptyState() {
    InlineEmptyState(
        icon = Icons.Outlined.Radar,
        text = stringResource(Res.string.diag_empty_pings),
    )
}

@Composable
private fun PingRow(ping: LocationPing) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDayMonthTime(ping.timestamp.toEpochMilliseconds(), withSeconds = true),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = "%.4f, %.4f".format(ping.latitude, ping.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = ping.countryCode ?: "—",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = ping.accuracyMeters?.let {
                    stringResource(Res.string.diag_accuracy_meters, it.toInt())
                } ?: "—",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
