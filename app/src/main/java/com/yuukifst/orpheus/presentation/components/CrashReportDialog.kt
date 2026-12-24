package com.yuukifst.orpheus.presentation.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.utils.CrashLogData

@Composable
fun CrashReportDialog(
    crashLog: CrashLogData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val quietText = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.crash_report_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
            ) {
                Text(
                    text = stringResource(R.string.crash_report_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.crash_report_error_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = OrpheusSpacing.sm)
                )
                Text(
                    text = crashLog.exceptionMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.crash_report_date_line, crashLog.formattedDate),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            OrpheusButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.crash_report_share_subject))
                        putExtra(Intent.EXTRA_TEXT, crashLog.getFullLog())
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, context.getString(R.string.crash_report_share_chooser)),
                    )
                }
            ) {
                Text(stringResource(R.string.action_share), maxLines = 1)
            }
        },
        dismissButton = {
            Row {
                OrpheusTextButton(onClick = onDismiss, colors = quietText) {
                    Text(stringResource(R.string.dismiss), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OrpheusTextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText(
                            context.getString(R.string.crash_report_clipboard_label),
                            crashLog.getFullLog(),
                        )
                        clipboard.setPrimaryClip(clip)
                        OrpheusToast.show(context, context.getString(R.string.toast_crash_log_copied))
                    },
                    colors = quietText
                ) {
                    Text(stringResource(R.string.action_copy), maxLines = 1)
                }
            }
        }
    )
}
