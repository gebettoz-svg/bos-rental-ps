package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GameState
import com.example.ui.components.StatusPill
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LoungeBorder
import com.example.ui.theme.LoungeSurface
import com.example.ui.theme.LoungeSurfaceElevated
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.BangBudiViewModel
import com.example.viewmodel.ChatMessage
import com.example.viewmodel.VoiceStatus

@Composable
fun BangBudiScreen(
    gameState: GameState,
    viewModel: BangBudiViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val shopContext = remember(gameState) { gameState.buildShopContextForAi() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            viewModel.startVoiceConversation(shopContext)
        } else {
            permissionDeniedNote = true
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val isLive = uiState.voiceStatus == VoiceStatus.LIVE
    val isConnecting = uiState.voiceStatus == VoiceStatus.CONNECTING

    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")
    val orbScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isLive) 1.18f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    val quickPrompts = listOf(
        "Mending upgrade PS atau tempat dulu?",
        "Strategi biar cepat beli PS5",
        "Snack apa yang paling untung?",
        "Evaluasi kondisi tokoku sekarang"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Voice Hero Header Card
        Surface(
            color = LoungeSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = if (isLive) 2.dp else 1.dp,
                color = if (isLive) NeonEmerald else LoungeBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bang Budi",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Asisten Suara Real-Time Rental PS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = uiState.voiceStatus.label,
                        color = when (uiState.voiceStatus) {
                            VoiceStatus.LIVE -> NeonEmerald
                            VoiceStatus.CONNECTING -> WarmAmber
                            VoiceStatus.ERROR -> CoralAlert
                            VoiceStatus.IDLE -> NeonCyan
                        },
                        containerColor = when (uiState.voiceStatus) {
                            VoiceStatus.LIVE -> ColorTokens.EmeraldContainer
                            VoiceStatus.CONNECTING -> ColorTokens.AmberContainer
                            VoiceStatus.ERROR -> ColorTokens.CoralContainer
                            VoiceStatus.IDLE -> LoungeSurfaceElevated
                        }
                    )
                }

                // Pulsing Avatar Orb
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                    if (isLive || isConnecting) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(orbScale)
                                .clip(CircleShape)
                                .background(
                                    (if (isLive) NeonEmerald else WarmAmber).copy(alpha = 0.22f)
                                )
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_bang_budi),
                        contentDescription = "Avatar Bang Budi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.5.dp,
                                color = if (isLive) NeonEmerald else NeonCyan,
                                shape = CircleShape
                            )
                    )
                }

                if (permissionDeniedNote) {
                    Text(
                        text = "Izin mikrofon diperlukan untuk ngobrol suara. Kamu tetap bisa chat teks di bawah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmAmber
                    )
                }

                Button(
                    onClick = {
                        if (isLive || isConnecting) {
                            viewModel.stopVoiceConversation()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                viewModel.startVoiceConversation(shopContext)
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLive || isConnecting) CoralAlert else NeonCyan,
                        contentColor = MidnightBg
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("toggle_voice_button")
                ) {
                    when {
                        isConnecting -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MidnightBg,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Hentikan Koneksi", style = MaterialTheme.typography.labelLarge)
                        }
                        isLive -> {
                            Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Akhiri Obrolan Suara", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        else -> {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Mulai Ngobrol Suara Live", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        if (uiState.errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = ColorTokens.CoralContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text("Tutup", color = CoralAlert)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Transcript / Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(uiState.messages, key = { it.id }) { msg ->
                ChatBubble(msg)
            }
            if (uiState.isTextLoading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = NeonCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Bang Budi sedang berpikir...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick question chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            items(quickPrompts) { prompt ->
                SuggestionChip(
                    onClick = { viewModel.askTextQuestion(prompt, shopContext) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = LoungeSurfaceElevated,
                        labelColor = Color.White
                    ),
                    border = BorderStroke(1.dp, LoungeBorder)
                )
            }
        }

        // Text input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Tanya strategi ke Bang Budi...", style = MaterialTheme.typography.bodyMedium) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = LoungeBorder,
                    focusedContainerColor = LoungeSurface,
                    unfocusedContainerColor = LoungeSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("bang_budi_text_input")
            )
            Surface(
                color = if (textInput.isNotBlank() && !uiState.isTextLoading) NeonCyan else LoungeSurfaceElevated,
                shape = CircleShape,
                modifier = Modifier.size(50.dp)
            ) {
                IconButton(
                    onClick = {
                        val q = textInput
                        textInput = ""
                        viewModel.askTextQuestion(q, shopContext)
                    },
                    enabled = textInput.isNotBlank() && !uiState.isTextLoading,
                    modifier = Modifier.testTag("bang_budi_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Kirim pertanyaan",
                        tint = if (textInput.isNotBlank() && !uiState.isTextLoading) MidnightBg else Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (message.isUser) NeonCyan.copy(alpha = 0.22f) else LoungeSurfaceElevated,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
            ),
            border = BorderStroke(
                1.dp,
                if (message.isUser) NeonCyan.copy(alpha = 0.45f) else LoungeBorder
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (message.isVoice) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Pesan suara",
                            tint = if (message.isUser) NeonCyan else NeonEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = if (message.isUser) "Bos" else "Bang Budi",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (message.isUser) NeonCyan else WarmAmber
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
    }
}
