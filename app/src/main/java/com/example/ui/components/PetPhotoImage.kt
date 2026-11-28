package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.data.media.PetPhotoHelper
import com.example.data.model.PetAvatarCatalog

@Composable
fun PetPhotoImage(
    avatarKey: String,
    photoUri: String?,
    photoData: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val decodedBitmap = remember(photoData) {
        PetPhotoHelper.decodeBase64Bitmap(photoData)?.asImageBitmap()
    }

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }

        !photoUri.isNullOrBlank() -> {
            AsyncImage(
                model = photoUri,
                contentDescription = contentDescription,
                contentScale = contentScale,
                placeholder = painterResource(PetAvatarCatalog.drawableForKey(avatarKey)),
                error = painterResource(PetAvatarCatalog.drawableForKey(avatarKey)),
                modifier = modifier
            )
        }

        else -> {
            Image(
                painter = painterResource(PetAvatarCatalog.drawableForKey(avatarKey)),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}
