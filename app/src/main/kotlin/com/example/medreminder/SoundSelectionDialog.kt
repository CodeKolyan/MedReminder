package com.example.medreminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSelectionDialog(
    currentSound: String?,
    onSoundSelected: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val soundManager = remember { SoundManager(context) }
    var playingSound by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            soundManager.stopSound()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colorResource(id = R.color.primaryLight)) },
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Звук уведомления",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = colorResource(id = R.color.textPrimary)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = null)
                }
            }
            
            Text(
                text = "Выберите мелодию для ваших напоминаний",
                fontSize = 15.sp,
                color = colorResource(id = R.color.textSecondary),
                modifier = Modifier.padding(bottom = 24.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(soundList) { (soundName, displayName) ->
                    val isSelected = currentSound == soundName
                    val isPlaying = playingSound == soundName

                    Surface(
                        onClick = { 
                            onSoundSelected(soundName)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = if (isSelected) colorResource(id = R.color.primaryLight).copy(alpha = 0.4f) else colorResource(id = R.color.surfaceLight),
                        border = if (isSelected) BorderStroke(2.dp, colorResource(id = R.color.primaryMain)) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) colorResource(id = R.color.primaryMain) else Color.White)
                                    .clickable {
                                        if (isPlaying) {
                                            soundManager.stopSound()
                                            playingSound = null
                                        } else {
                                            soundManager.stopSound()
                                            soundManager.playSound(soundName, volume = 0.25f) // Queter preview as requested
                                            playingSound = soundName
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Check else Icons.Default.PlayArrow,
                                    contentDescription = "Preview",
                                    tint = if (isPlaying) Color.White else colorResource(id = R.color.primaryMain),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(Modifier.width(16.dp))
                            
                            Text(
                                text = displayName,
                                fontSize = 17.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = colorResource(id = R.color.textPrimary),
                                modifier = Modifier.weight(1f)
                            )

                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colorResource(id = R.color.primaryMain),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
