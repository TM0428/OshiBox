package com.tm428.oshibox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tm428.oshibox.OshiBoxApplication
import com.tm428.oshibox.data.db.entity.PhotoEntity

/** 保存済み写真のサムネイル。写真なしはプレースホルダーアイコン */
@Composable
fun ItemThumbnail(
    photo: PhotoEntity?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    if (photo != null) {
        val context = LocalContext.current
        val photoStore = (context.applicationContext as OshiBoxApplication).container.photoStore
        AsyncImage(
            model = photoStore.fileFor(photo.fileName),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}
