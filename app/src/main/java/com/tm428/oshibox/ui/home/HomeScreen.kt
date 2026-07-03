package com.tm428.oshibox.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tm428.oshibox.R
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.navigation.ItemEditRoute
import com.tm428.oshibox.ui.components.EmptyState
import com.tm428.oshibox.ui.components.ItemThumbnail
import com.tm428.oshibox.ui.transfer.TransferState
import com.tm428.oshibox.ui.transfer.TransferViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onNavigateToEdit: (ItemEditRoute) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
    transferViewModel: TransferViewModel = viewModel(factory = TransferViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchInput by viewModel.searchInput.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val tagFilter by viewModel.tagFilter.collectAsStateWithLifecycle()
    val tagsByType by viewModel.tagsByType.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val lookupFailedMessage = stringResource(R.string.scan_lookup_failed)
    val context = LocalContext.current

    // ---- エクスポート / インポート ----
    var showMenu by remember { mutableStateOf(false) }
    var showImportConfirm by remember { mutableStateOf(false) }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(transferViewModel::exportCsv) }
    val zipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> uri?.let(transferViewModel::exportZip) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(transferViewModel::importZip) }

    val transferState = transferViewModel.state
    LaunchedEffect(transferState) {
        val message = when (transferState) {
            is TransferState.Done -> when (transferState.kind) {
                TransferState.Kind.CSV ->
                    context.getString(R.string.transfer_done_csv, transferState.count)
                TransferState.Kind.ZIP_EXPORT ->
                    context.getString(R.string.transfer_done_zip_export, transferState.count)
                TransferState.Kind.ZIP_IMPORT ->
                    context.getString(R.string.transfer_done_zip_import, transferState.count)
            }
            is TransferState.Failed -> context.getString(
                if (transferState.kind == TransferState.Kind.ZIP_IMPORT) {
                    R.string.transfer_failed_import
                } else {
                    R.string.transfer_failed_export
                }
            )
            else -> null
        }
        if (message != null) {
            transferViewModel.reset()
            snackbarHostState.showSnackbar(message)
        }
    }

    val scanState = viewModel.scanState
    LaunchedEffect(scanState) {
        if (scanState is ScanUiState.ReadyToRegister) {
            val metadata = scanState.metadata
            viewModel.resetScan()
            if (metadata == null) {
                snackbarHostState.showSnackbar(lookupFailedMessage)
                onNavigateToEdit(ItemEditRoute(isbn = scanState.isbn, wish = scanState.asWish))
            } else {
                onNavigateToEdit(
                    ItemEditRoute(
                        isbn = metadata.isbn,
                        title = metadata.title,
                        authors = metadata.authors.joinToString(";").takeIf { it.isNotEmpty() },
                        publisher = metadata.publisher,
                        coverUrl = metadata.coverUrl,
                        wish = scanState.asWish,
                    )
                )
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = viewModel::startScan) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = stringResource(R.string.home_scan),
                        )
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.menu_more),
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        val today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.transfer_export_csv)) },
                            onClick = {
                                showMenu = false
                                csvLauncher.launch("oshibox_$today.csv")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.transfer_export_zip)) },
                            onClick = {
                                showMenu = false
                                zipLauncher.launch("oshibox_backup_$today.zip")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.transfer_import_zip)) },
                            onClick = {
                                showMenu = false
                                showImportConfirm = true
                            },
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.home_add),
                )
            }
        },
    ) { innerPadding ->
        val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            PrimaryTabRow(selectedTabIndex = if (statusFilter == ItemStatus.OWNED) 0 else 1) {
                Tab(
                    selected = statusFilter == ItemStatus.OWNED,
                    onClick = { viewModel.onStatusFilterChange(ItemStatus.OWNED) },
                    text = { Text(stringResource(R.string.tab_owned)) },
                )
                Tab(
                    selected = statusFilter == ItemStatus.WISH,
                    onClick = { viewModel.onStatusFilterChange(ItemStatus.WISH) },
                    text = { Text(stringResource(R.string.tab_wish)) },
                )
            }
            SearchBar(
                value = searchInput,
                onValueChange = viewModel::onSearchInputChange,
            )
            CategoryFilterRow(
                selected = categoryFilter,
                onSelect = viewModel::onCategoryFilterChange,
                onFilterClick = { showFilterSheet = true },
            )
            tagFilter?.let { tag ->
                InputChip(
                    selected = true,
                    onClick = { viewModel.onTagFilterChange(null) },
                    label = { Text("${stringResource(tag.type.labelRes)}: ${tag.name}") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.filter_tag_clear),
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            when (val state = uiState) {
                HomeUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is HomeUiState.Content -> {
                    if (state.items.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val isFiltered =
                                searchInput.isNotEmpty() || categoryFilter != null || tagFilter != null
                            val isWishTab = statusFilter == ItemStatus.WISH
                            EmptyState(
                                message = stringResource(
                                    when {
                                        isFiltered -> R.string.home_no_results
                                        isWishTab -> R.string.wish_empty
                                        else -> R.string.home_empty
                                    }
                                ),
                                hint = when {
                                    isFiltered -> null
                                    isWishTab -> stringResource(R.string.wish_empty_hint)
                                    else -> stringResource(R.string.home_empty_hint)
                                },
                            )
                        }
                    } else {
                        ItemGrid(items = state.items, onItemClick = onItemClick)
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        TagFilterSheet(
            tagsByType = tagsByType,
            selectedTag = tagFilter,
            onSelect = viewModel::onTagFilterChange,
            onDismiss = { showFilterSheet = false },
        )
    }

    ScanResultDialog(
        state = scanState,
        onDismiss = viewModel::resetScan,
        onScanAgain = viewModel::scanAgain,
        onViewDetail = { itemId ->
            viewModel.resetScan()
            onItemClick(itemId)
        },
        onRegister = { viewModel.registerScanned(asWish = false) },
        onRegisterAsWish = { viewModel.registerScanned(asWish = true) },
        onMarkOwned = viewModel::markScannedOwned,
    )

    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false },
            title = { Text(stringResource(R.string.transfer_import_confirm_title)) },
            text = { Text(stringResource(R.string.transfer_import_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImportConfirm = false
                        importLauncher.launch(arrayOf("application/zip"))
                    }
                ) {
                    Text(stringResource(R.string.transfer_import_confirm_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirm = false }) {
                    Text(stringResource(R.string.transfer_import_confirm_cancel))
                }
            },
        )
    }

    if (transferState == TransferState.Exporting || transferState == TransferState.Importing) {
        AlertDialog(
            onDismissRequest = {},
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        stringResource(
                            if (transferState == TransferState.Importing) {
                                R.string.transfer_importing
                            } else {
                                R.string.transfer_exporting
                            }
                        )
                    )
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(R.string.home_search_placeholder)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.home_search_clear),
                    )
                }
            }
        },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    )
}

@Composable
private fun CategoryFilterRow(
    selected: Category?,
    onSelect: (Category?) -> Unit,
    onFilterClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.filter_all)) },
        )
        Category.entries.forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(if (selected == category) null else category) },
                label = { Text(stringResource(category.labelRes)) },
            )
        }
        IconButton(onClick = onFilterClick) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = stringResource(R.string.filter_by_tag),
            )
        }
    }
}

@Composable
private fun ItemGrid(
    items: List<ItemWithDetails>,
    onItemClick: (Long) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(items, key = { it.item.id }) { item ->
            ItemCard(item = item, onClick = { onItemClick(item.item.id) })
        }
    }
}

@Composable
private fun ItemCard(
    item: ItemWithDetails,
    onClick: () -> Unit,
) {
    OutlinedCard(modifier = Modifier.clickable(onClick = onClick)) {
        Column {
            ItemThumbnail(
                photo = item.thumbnail,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f),
            )
            Column(Modifier.padding(8.dp)) {
                Text(
                    text = item.item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(item.item.category.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
