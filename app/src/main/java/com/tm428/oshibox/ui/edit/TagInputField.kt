package com.tm428.oshibox.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.tm428.oshibox.R
import com.tm428.oshibox.model.TagType

/**
 * タグ種別1つ分の入力フィールド。
 * 選択済みタグをチップで表示し、テキスト入力+Enterで追加、候補チップをタップでも追加。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagInputField(
    type: TagType,
    selected: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    suggest: suspend (String) -> List<String>,
    modifier: Modifier = Modifier,
) {
    var input by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(input, selected) {
        suggestions = suggest(input)
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (selected.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                selected.forEach { name ->
                    InputChip(
                        selected = true,
                        onClick = { onRemove(name) },
                        label = { Text(name) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, contentDescription = null)
                        },
                    )
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(stringResource(type.labelRes)) },
            placeholder = { Text(stringResource(R.string.edit_tag_input_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (input.isNotBlank()) {
                        onAdd(input)
                        input = ""
                    }
                }
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { name ->
                    AssistChip(
                        onClick = {
                            onAdd(name)
                            input = ""
                        },
                        label = { Text(name) },
                    )
                }
            }
        }
    }
}
