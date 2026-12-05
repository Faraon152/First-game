package com.example.ui.sanctuary

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AvatarPreset
import com.example.data.WardenAvatarState
import com.example.ui.theme.BorderRune
import com.example.ui.theme.CharcoalStone
import com.example.ui.theme.ChronoViolet
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.JadeSoul
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentIvory
import com.example.ui.theme.SpectralCyan
import java.io.File

@Composable
internal fun WardenAvatarImage(
    avatar: WardenAvatarState,
    displayName: String,
    size: Dp,
    shape: Shape = CircleShape,
    borderColor: Color = MoltenAmber.copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    val photoFile = avatar.customPhotoPath?.let { File(it) }?.takeIf { it.exists() }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.5.dp, borderColor, shape)
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        if (photoFile != null) {
            AsyncImage(
                model = photoFile,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (avatar.preset == AvatarPreset.CREST) {
            Image(
                painter = painterResource(id = R.drawable.img_warden_crest_1796322518121),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val (bgTop, bgBot, accent, icon) = when (avatar.preset) {
                AvatarPreset.REAPER_MASK -> AvatarVisualTuple(Color(0xFF330D16), ObsidianVoid, CrimsonEmber, Icons.Filled.LocalFireDepartment)
                AvatarPreset.CHRONO_EYE -> AvatarVisualTuple(Color(0xFF0A2633), ObsidianVoid, SpectralCyan, Icons.Filled.Visibility)
                AvatarPreset.ASH_PHOENIX -> AvatarVisualTuple(Color(0xFF361F09), ObsidianVoid, MoltenAmber, Icons.Filled.AutoAwesome)
                AvatarPreset.VOID_CROWN -> AvatarVisualTuple(Color(0xFF23113A), ObsidianVoid, ChronoViolet, Icons.Filled.Timelapse)
                AvatarPreset.GATE_TITAN -> AvatarVisualTuple(Color(0xFF0E2B22), ObsidianVoid, JadeSoul, Icons.Filled.Shield)
                AvatarPreset.CREST -> AvatarVisualTuple(CharcoalStone, ObsidianVoid, MoltenAmber, Icons.Filled.Shield)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBot)))
                drawCircle(
                    color = accent.copy(alpha = 0.25f),
                    radius = this.size.minDimension * 0.36f,
                    center = Offset(this.size.width / 2f, this.size.height / 2f)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.65f),
                    radius = this.size.minDimension * 0.40f,
                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                    style = Stroke(width = 2.5f)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = avatar.preset.titleRu,
                tint = accent,
                modifier = Modifier.size(size * 0.50f)
            )
        }
    }
}

private data class AvatarVisualTuple(
    val top: Color,
    val bottom: Color,
    val accent: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
internal fun AvatarPickerDialog(
    currentAvatar: WardenAvatarState,
    displayName: String,
    onSelectPreset: (AvatarPreset) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickGalleryUri(uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalStone,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WardenAvatarImage(
                    avatar = currentAvatar,
                    displayName = displayName,
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Аватар Хранителя",
                        style = MaterialTheme.typography.titleLarge,
                        color = ParchmentIvory
                    )
                    Text(
                        text = if (currentAvatar.customPhotoPath != null) "Фото из галереи" else currentAvatar.preset.titleRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = SpectralCyan
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpectralCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_gallery_avatar_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ВЫБРАТЬ ИЗ ГАЛЕРЕИ", fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "ИЛИ ГОТОВЫЕ ГЕРБЫ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray
                )

                val rows = AvatarPreset.entries.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val isSelected = currentAvatar.customPhotoPath == null && currentAvatar.preset == preset
                                Surface(
                                    color = if (isSelected) MoltenAmber.copy(alpha = 0.16f) else ObsidianSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MoltenAmber else BorderRune
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectPreset(preset) }
                                        .testTag("avatar_preset_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box {
                                            WardenAvatarImage(
                                                avatar = WardenAvatarState(preset = preset),
                                                displayName = preset.titleRu,
                                                size = 46.dp,
                                                borderColor = if (isSelected) MoltenAmber else BorderRune
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Выбран",
                                                    tint = MoltenAmber,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .align(Alignment.BottomEnd)
                                                        .background(ObsidianVoid, CircleShape)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = preset.titleRu,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) ParchmentIvory else MistGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_avatar_picker_button")
            ) {
                Text("ГОТОВО", color = MoltenAmber, fontWeight = FontWeight.Bold)
            }
        }
    )
}
