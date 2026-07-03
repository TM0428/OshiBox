package com.tm428.oshibox.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tm428.oshibox.R
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.data.db.entity.TagEntity
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.TagType
import com.tm428.oshibox.ui.components.EmptyState
import com.tm428.oshibox.ui.components.ItemThumbnail
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onTagClick: (TagEntity) -> Unit,
    viewModel: ItemDetailViewModel = viewModel(factory = ItemDetailViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.deleted) {
        if (viewModel.deleted) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.edit_back),
                        )
                    }
                },
                actions = {
                    val state = uiState
                    if (state is DetailUiState.Content) {
                        IconButton(onClick = { onEdit(state.item.item.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.detail_edit),
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.detail_delete),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when (val state = uiState) {
            DetailUiState.Loading -> {
                Box(
                    modifier = Modifier.padding(innerPadding).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            DetailUiState.NotFound -> {
                if (!viewModel.deleted) {
                    Box(
                        modifier = Modifier.padding(innerPadding).fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(message = stringResource(R.string.detail_not_found))
                    }
                }
            }
            is DetailUiState.Content -> {
                DetailContent(
                    item = state.item,
                    onMarkOwned = viewModel::markOwned,
                    onTagClick = onTagClick,
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.detail_delete_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.delete()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.detail_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.detail_delete_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    item: ItemWithDetails,
    onMarkOwned: () -> Unit,
    onTagClick: (TagEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        PhotoPager(item)

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = item.item.title,
                style = MaterialTheme.typography.headlineSmall,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.item.status == ItemStatus.WISH) {
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(R.string.detail_badge_wish)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
                AssistChip(
                    onClick = {},
                    label = { Text(stringResource(item.item.category.labelRes)) },
                )
                item.item.goodsType?.let { goodsType ->
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(goodsType.labelRes)) },
                    )
                }
            }

            if (item.item.status == ItemStatus.WISH) {
                Button(
                    onClick = onMarkOwned,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.detail_mark_owned))
                }
            }

            TagType.entries.forEach { type ->
                val tags = item.tags.filter { it.type == type }
                if (tags.isEmpty()) return@forEach
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(type.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tags.forEach { tag ->
                            // タップでホームに戻り、このタグで絞り込む
                            AssistChip(
                                onClick = { onTagClick(tag) },
                                label = { Text(tag.name) },
                            )
                        }
                    }
                }
            }

            val hasPurchaseInfo = item.item.purchaseDate != null ||
                item.item.price != null || item.item.eventOrShop != null
            if (hasPurchaseInfo) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.detail_section_purchase),
                    style = MaterialTheme.typography.titleSmall,
                )
                item.item.purchaseDate?.let { epochDay ->
                    LabeledValue(
                        label = stringResource(R.string.detail_label_purchase_date),
                        value = LocalDate.ofEpochDay(epochDay).format(dateFormatter),
                    )
                }
                item.item.price?.let { price ->
                    LabeledValue(
                        label = stringResource(R.string.detail_label_price),
                        value = "¥" + NumberFormat.getNumberInstance(Locale.JAPAN).format(price),
                    )
                }
                item.item.eventOrShop?.let { event ->
                    LabeledValue(
                        label = stringResource(R.string.detail_label_event),
                        value = event,
                    )
                }
            }

            item.item.isbn?.let { isbn ->
                LabeledValue(label = stringResource(R.string.detail_label_isbn), value = isbn)
            }

            item.item.memo?.let { memo ->
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.detail_label_memo),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(text = memo, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun PhotoPager(item: ItemWithDetails) {
    val photos = item.sortedPhotos
    if (photos.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { photos.size })
    Box {
        HorizontalPager(state = pagerState) { page ->
            ItemThumbnail(
                photo = photos[page],
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f),
            )
        }
        if (photos.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp),
            ) {
                repeat(photos.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledValue(label: String, value: String) {
    Row {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
