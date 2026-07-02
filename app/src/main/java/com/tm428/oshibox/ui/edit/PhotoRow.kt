package com.tm428.oshibox.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tm428.oshibox.OshiBoxApplication
import com.tm428.oshibox.R
import com.tm428.oshibox.model.PhotoRef

/** 選択済み写真の横並び + 追加ボタン */
@Composable
fun PhotoRow(
    photos: List<PhotoRef>,
    onRemove: (PhotoRef) -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val photoStore = (context.applicationContext as OshiBoxApplication).container.photoStore

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (photos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(photos) { ref ->
                    Box {
                        AsyncImage(
                            model = when (ref) {
                                is PhotoRef.Existing -> photoStore.fileFor(ref.fileName)
                                is PhotoRef.New -> ref.uri
                            },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        IconButton(
                            onClick = { onRemove(ref) },
                            modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = stringResource(R.string.edit_remove_photo),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCameraClick) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                Text(
                    text = stringResource(R.string.edit_add_photo_camera),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            OutlinedButton(onClick = onGalleryClick) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Text(
                    text = stringResource(R.string.edit_add_photo_gallery),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}
