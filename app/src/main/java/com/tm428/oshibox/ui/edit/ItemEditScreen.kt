package com.tm428.oshibox.ui.edit

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tm428.oshibox.R
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.GoodsType
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.TagType
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ItemEditViewModel = viewModel(factory = ItemEditViewModel.Factory),
) {
    val context = LocalContext.current
    val draft = viewModel.draft

    LaunchedEffect(viewModel.savedItemId) {
        if (viewModel.savedItemId != null) onSaved()
    }

    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraUri
        if (success && uri != null) viewModel.addPhoto(uri)
    }
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(viewModel::addPhoto)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coverFailedMessage = stringResource(R.string.edit_download_cover_failed)

    LaunchedEffect(viewModel.coverDownloadFailed) {
        if (viewModel.coverDownloadFailed) {
            snackbarHostState.showSnackbar(coverFailedMessage)
            viewModel.clearCoverError()
        }
    }

    val isbnLookupFailedMessage = stringResource(R.string.scan_lookup_failed)
    LaunchedEffect(viewModel.isbnAutoFillFailed) {
        if (viewModel.isbnAutoFillFailed) {
            snackbarHostState.showSnackbar(isbnLookupFailedMessage)
            viewModel.clearIsbnAutoFillError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (viewModel.isNewItem) R.string.edit_title_add
                            else R.string.edit_title_edit
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.edit_back),
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = viewModel::save,
                        enabled = !viewModel.saving && !viewModel.loading,
                    ) {
                        Text(stringResource(R.string.edit_save))
                    }
                },
            )
        },
    ) { innerPadding ->
        if (viewModel.loading) {
            Box(
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PhotoRow(
                photos = draft.photos,
                onRemove = viewModel::removePhoto,
                onCameraClick = {
                    val uri = createCameraTempUri(context)
                    cameraUri = uri
                    takePicture.launch(uri)
                },
                onGalleryClick = {
                    pickImage.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            )

            // 自動取得に失敗した（写真がない）場合のみ手動リトライボタンを出す
            if (viewModel.coverUrl != null && draft.photos.isEmpty()) {
                OutlinedButton(
                    onClick = viewModel::downloadCover,
                    enabled = !viewModel.coverDownloading,
                ) {
                    if (viewModel.coverDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = stringResource(R.string.edit_download_cover),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { value -> viewModel.update { it.copy(title = value) } },
                label = { Text(stringResource(R.string.edit_field_title)) },
                isError = viewModel.titleError,
                supportingText = if (viewModel.titleError) {
                    { Text(stringResource(R.string.edit_title_required)) }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                Category.entries.forEachIndexed { index, category ->
                    SegmentedButton(
                        selected = draft.category == category,
                        onClick = {
                            viewModel.update {
                                it.copy(
                                    category = category,
                                    goodsType = if (category == Category.GOODS) it.goodsType else null,
                                )
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = Category.entries.size,
                        ),
                    ) {
                        Text(stringResource(category.labelRes))
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.edit_field_wish))
                Switch(
                    checked = draft.status == ItemStatus.WISH,
                    onCheckedChange = { checked ->
                        viewModel.update {
                            it.copy(status = if (checked) ItemStatus.WISH else ItemStatus.OWNED)
                        }
                    },
                )
            }

            if (draft.category == Category.GOODS) {
                GoodsTypeDropdown(
                    selected = draft.goodsType,
                    onSelect = { type -> viewModel.update { it.copy(goodsType = type) } },
                )
            }

            if (draft.category == Category.BOOK) {
                var isbnFieldFocused by remember { mutableStateOf(false) }
                OutlinedTextField(
                    value = draft.isbn.orEmpty(),
                    onValueChange = { value ->
                        viewModel.update { it.copy(isbn = value.filter { c -> c.isDigit() || c == '-' }) }
                    },
                    label = { Text(stringResource(R.string.edit_field_isbn)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            // 手入力ISBNを確定した（フォーカスが外れた）タイミングで補完を提案する
                            if (isbnFieldFocused && !focusState.isFocused) {
                                viewModel.onIsbnFieldCommitted()
                            }
                            isbnFieldFocused = focusState.isFocused
                        },
                )
            }

            TagType.entries.forEach { type ->
                TagInputField(
                    type = type,
                    selected = draft.tags[type].orEmpty(),
                    onAdd = { name -> viewModel.addTag(type, name) },
                    onRemove = { name -> viewModel.removeTag(type, name) },
                    suggest = { query -> viewModel.suggestTags(type, query) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null)
                    Text(
                        text = draft.purchaseDate?.format(dateFormatter)
                            ?: stringResource(R.string.edit_field_purchase_date),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (draft.purchaseDate != null) {
                    TextButton(
                        onClick = { viewModel.update { it.copy(purchaseDate = null) } }
                    ) {
                        Text(stringResource(R.string.edit_date_clear))
                    }
                }
            }

            OutlinedTextField(
                value = draft.price?.toString().orEmpty(),
                onValueChange = { value ->
                    val digits = value.filter(Char::isDigit).take(8)
                    viewModel.update { it.copy(price = digits.toIntOrNull()) }
                },
                label = { Text(stringResource(R.string.edit_field_price)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = draft.eventOrShop.orEmpty(),
                onValueChange = { value -> viewModel.update { it.copy(eventOrShop = value) } },
                label = { Text(stringResource(R.string.edit_field_event)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = draft.memo.orEmpty(),
                onValueChange = { value -> viewModel.update { it.copy(memo = value) } },
                label = { Text(stringResource(R.string.edit_field_memo)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = draft.purchaseDate
                ?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        viewModel.update {
                            it.copy(
                                purchaseDate = millis?.let { m ->
                                    Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate()
                                }
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.edit_date_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.edit_date_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val isbnAutoFillPrompt = viewModel.isbnAutoFillPrompt
    if (isbnAutoFillPrompt != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissIsbnAutoFill,
            title = { Text(stringResource(R.string.edit_isbn_autofill_title)) },
            text = { Text(stringResource(R.string.edit_isbn_autofill_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmIsbnAutoFill) {
                    Text(stringResource(R.string.edit_isbn_autofill_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissIsbnAutoFill) {
                    Text(stringResource(R.string.edit_isbn_autofill_cancel))
                }
            },
        )
    }

    if (viewModel.isbnAutoFillLoading) {
        AlertDialog(
            onDismissRequest = {},
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        text = stringResource(R.string.scan_looking_up),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            },
            confirmButton = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoodsTypeDropdown(
    selected: GoodsType?,
    onSelect: (GoodsType) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selected?.let { stringResource(it.labelRes) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.edit_field_goods_type)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            GoodsType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(stringResource(type.labelRes)) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun createCameraTempUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File.createTempFile("shot_", ".jpg", dir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
