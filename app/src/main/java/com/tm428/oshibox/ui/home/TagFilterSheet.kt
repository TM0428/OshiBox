package com.tm428.oshibox.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tm428.oshibox.R
import com.tm428.oshibox.data.db.dao.TagWithUsage
import com.tm428.oshibox.data.db.entity.TagEntity
import com.tm428.oshibox.model.TagType
import com.tm428.oshibox.ui.components.EmptyState

/** タグで絞り込むボトムシート。種別ごとに使用中タグをチップで表示 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TagFilterSheet(
    tagsByType: Map<TagType, List<TagWithUsage>>,
    selectedTag: TagEntity?,
    onSelect: (TagEntity?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.filter_by_tag),
                style = MaterialTheme.typography.titleMedium,
            )
            val hasAnyTag = tagsByType.values.any { it.isNotEmpty() }
            if (!hasAnyTag) {
                EmptyState(message = stringResource(R.string.filter_no_tags))
            }
            TagType.entries.forEach { type ->
                val tags = tagsByType[type].orEmpty()
                if (tags.isEmpty()) return@forEach
                Text(
                    text = stringResource(type.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { tagWithUsage ->
                        val tag = tagWithUsage.tag
                        val isSelected = selectedTag?.id == tag.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSelect(if (isSelected) null else tag)
                                onDismiss()
                            },
                            label = { Text("${tag.name} (${tagWithUsage.usageCount})") },
                        )
                    }
                }
            }
        }
    }
}
