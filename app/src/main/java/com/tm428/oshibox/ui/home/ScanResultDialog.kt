package com.tm428.oshibox.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tm428.oshibox.R

/** スキャン結果に応じたダイアログ群。Idle / ReadyToRegister では何も表示しない */
@Composable
fun ScanResultDialog(
    state: ScanUiState,
    onDismiss: () -> Unit,
    onScanAgain: () -> Unit,
    onViewDetail: (Long) -> Unit,
    onRegister: () -> Unit,
    onRegisterAsWish: () -> Unit,
    onMarkOwned: () -> Unit,
) {
    when (state) {
        ScanUiState.Idle, is ScanUiState.ReadyToRegister -> Unit

        ScanUiState.Checking -> ProgressDialog(stringResource(R.string.scan_checking))
        is ScanUiState.LookingUp -> ProgressDialog(stringResource(R.string.scan_looking_up))

        is ScanUiState.Owned -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(40.dp),
                )
            },
            title = { Text(stringResource(R.string.scan_owned_title)) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.scan_owned_text))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.tm428.oshibox.ui.components.ItemThumbnail(
                            photo = state.item.thumbnail,
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Text(
                            text = state.item.item.title,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onViewDetail(state.item.item.id) }) {
                    Text(stringResource(R.string.scan_view_detail))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onScanAgain) {
                        Text(stringResource(R.string.scan_again))
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.scan_close))
                    }
                }
            },
        )

        is ScanUiState.InWishlist -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            },
            title = { Text(stringResource(R.string.scan_in_wishlist_title)) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.scan_in_wishlist_text))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.tm428.oshibox.ui.components.ItemThumbnail(
                            photo = state.item.thumbnail,
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Text(
                            text = state.item.item.title,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onMarkOwned) {
                    Text(stringResource(R.string.scan_mark_owned))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onViewDetail(state.item.item.id) }) {
                        Text(stringResource(R.string.scan_view_detail))
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.scan_close))
                    }
                }
            },
        )

        is ScanUiState.NotOwned -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            },
            title = { Text(stringResource(R.string.scan_not_owned_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.scan_not_owned_text))
                    Text(
                        text = "ISBN: ${state.isbn}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = onRegisterAsWish) {
                        Text(stringResource(R.string.scan_add_wish))
                    }
                    TextButton(onClick = onRegister) {
                        Text(stringResource(R.string.scan_register))
                    }
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onScanAgain) {
                        Text(stringResource(R.string.scan_again))
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.scan_close))
                    }
                }
            },
        )

        ScanUiState.NotBook -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp),
                )
            },
            text = { Text(stringResource(R.string.scan_not_book)) },
            confirmButton = {
                TextButton(onClick = onScanAgain) {
                    Text(stringResource(R.string.scan_again))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.scan_close))
                }
            },
        )

        ScanUiState.ScanFailed -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp),
                )
            },
            text = { Text(stringResource(R.string.scan_failed_text)) },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.scan_close))
                }
            },
        )
    }
}

@Composable
private fun ProgressDialog(message: String) {
    AlertDialog(
        onDismissRequest = {},
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                Text(message, modifier = Modifier.padding(start = 4.dp))
            }
        },
        confirmButton = {},
    )
}
