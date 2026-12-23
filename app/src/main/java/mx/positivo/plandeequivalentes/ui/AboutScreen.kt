package mx.positivo.plandeequivalentes.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import mx.positivo.plandeequivalentes.R
import mx.positivo.plandeequivalentes.data.backup.BackupErrorReason
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    backupBusy: Boolean = false,
    backupMessage: BackupMessage? = null,
    pendingRestore: PendingRestorePreview? = null,
    onExportBackup: () -> Unit = {},
    onPrepareRestore: (Uri) -> Unit = {},
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    onClearBackupMessage: () -> Unit = {},
) {
    val context = LocalContext.current
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onPrepareRestore(uri)
    }
    // On API < 29 exporting to public Downloads needs this runtime permission.
    // If it is denied we still call the export path: the repository re-checks
    // the permission and reports PERMISSION_DENIED without writing anything.
    val exportPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        onExportBackup()
    }
    val onExportClicked = {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            exportPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            onExportBackup()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = backupMessageText(backupMessage)
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onClearBackupMessage()
        }
    }

    val pendingExportDate = pendingRestore?.let { preview ->
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(preview.exportedAt))
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.about_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.backup_title), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.backup_body), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Button(onClick = onExportClicked, enabled = !backupBusy) {
                            Text(stringResource(R.string.backup_export))
                        }
                        Spacer(Modifier.size(12.dp))
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            enabled = !backupBusy,
                        ) {
                            Text(stringResource(R.string.backup_restore))
                        }
                    }
                    if (backupBusy) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.backup_busy), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.about_body), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.disclaimer_title), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.disclaimer_body), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (pendingRestore != null && pendingExportDate != null) {
            AlertDialog(
                onDismissRequest = onCancelRestore,
                title = { Text(stringResource(R.string.backup_restore_confirm_title)) },
                text = { Text(stringResource(R.string.backup_restore_confirm_body, pendingExportDate)) },
                confirmButton = {
                    TextButton(onClick = onConfirmRestore) {
                        Text(stringResource(R.string.backup_restore_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancelRestore) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun backupMessageText(message: BackupMessage?): String? = when (message) {
    null -> null
    is BackupMessage.Exported -> stringResource(R.string.backup_exported, message.fileName)
    BackupMessage.Restored -> stringResource(R.string.backup_restored)
    is BackupMessage.Failed -> stringResource(
        when (message.reason) {
            BackupErrorReason.MALFORMED,
            BackupErrorReason.UNSUPPORTED_FORMAT,
            BackupErrorReason.UNSUPPORTED_VERSION,
            BackupErrorReason.INVALID_STRUCTURE,
            BackupErrorReason.UNKNOWN_REFERENCE,
            BackupErrorReason.INCONSISTENT_DISABLED,
            -> R.string.backup_invalid_error
            BackupErrorReason.EXPORT_FAILED -> R.string.backup_export_error
            BackupErrorReason.PERMISSION_DENIED -> R.string.backup_permission_denied
            BackupErrorReason.RESTORE_FAILED -> R.string.backup_restore_error
        },
    )
}
