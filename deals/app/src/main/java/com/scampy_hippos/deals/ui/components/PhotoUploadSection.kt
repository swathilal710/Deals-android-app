package com.scampy_hippos.deals.ui.components

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.PhotoItem
import com.scampy_hippos.deals.data.model.UploadStatus
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.PhotoUploadViewModel

import androidx.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoUploadSection(
    modifier: Modifier = Modifier,
    viewModel: PhotoUploadViewModel = hiltViewModel(),
    title: String = "Upload Photos"
) {
    val photos by viewModel.photos.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    // Android Photo Picker Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addPhotoUris(uris)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = White.copy(alpha = 0.5f),
                shape = RoundedCornerShape(30.dp)
            ),
        shape = RoundedCornerShape(30.dp),
        color = White.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "Photo Upload",
                        tint = Navy,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Navy
                        )
                    )
                }

                if (photos.isNotEmpty()) {
                    Text(
                        text = "${photos.size} photo(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Photos Grid
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                photos.forEach { photoItem ->
                    PhotoThumbnailItem(
                        photoItem = photoItem,
                        onRemove = { viewModel.removePhoto(photoItem) }
                    )
                }

                // Add Photo Tile
                AddPhotoTile(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            // Overall Progress Indicator
            AnimatedVisibility(visible = uiState.isUploading) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    LinearProgressIndicator(
                        progress = { uiState.overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Navy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Uploading... ${(uiState.overallProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy
                    )
                }
            }

            // Status Message
            uiState.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (uiState.isError) {
                        Color(0xFFFFEBEE)
                    } else {
                        PaleLavenderCard.copy(alpha = 0.9f)
                    },
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isError) Color(0xFFD32F2F) else Navy
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (photos.isNotEmpty() && !uiState.isUploading) {
                    OutlinedButton(
                        onClick = { viewModel.clearAll() },
                        modifier = Modifier.padding(end = 8.dp),
                        border = BorderStroke(1.dp, Navy),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Text("Clear All", color = Navy)
                    }
                }

                Button(
                    onClick = { viewModel.uploadPhotos() },
                    enabled = photos.isNotEmpty() && !uiState.isUploading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy,
                        contentColor = White
                    ),
                    shape = RoundedCornerShape(35.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Upload Photos",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (uiState.isUploading) "Uploading..." else "Upload Photos")
                }
            }
        }
    }
}

@Composable
fun PhotoThumbnailItem(
    photoItem: PhotoItem,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(15.dp))
            .border(
                width = 1.dp,
                color = White.copy(alpha = 0.8f),
                shape = RoundedCornerShape(15.dp)
            )
    ) {
        AsyncImage(
            model = photoItem.uri,
            contentDescription = "Selected Photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Status Overlay
        when (photoItem.status) {
            UploadStatus.UPLOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { photoItem.progress },
                        modifier = Modifier.size(32.dp),
                        color = Color.White,
                        strokeWidth = 3.dp
                    )
                }
            }
            UploadStatus.SUCCESS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier
                            .padding(4.dp)
                            .size(22.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            }
            UploadStatus.ERROR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Red.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            UploadStatus.IDLE -> {}
        }

        // Close / Delete Button
        if (photoItem.status != UploadStatus.UPLOADING) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(24.dp)
                        .background(Navy.copy(alpha = 0.8f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Remove Photo",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AddPhotoTile(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(White.copy(alpha = 0.6f))
            .border(
                width = 1.dp,
                color = Navy.copy(alpha = 0.4f),
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Photos",
                tint = Navy,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Add Photo",
                style = MaterialTheme.typography.labelSmall,
                color = Navy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}