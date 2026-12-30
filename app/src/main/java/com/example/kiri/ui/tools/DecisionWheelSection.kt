package com.example.kiri.ui.tools

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.ui.KiriViewModel
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecisionWheelSection(
    viewModel: KiriViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val allOptions = remember {
        mutableStateListOf(
            "Bir bardak su iç",
            "Masayı 2 dk topla",
            "Kısa bir yürüyüş yap",
            "Tek bir mesajı yanıtla"
        )
    }

    val skippedTodayOptions = remember { mutableStateListOf<String>() }
    val activeOptions = allOptions.filterNot { skippedTodayOptions.contains(it) }

    var newOptionText by remember { mutableStateOf("") }
    var targetRotation by remember { mutableFloatStateOf(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var selectedResult by remember { mutableStateOf<String?>(null) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    val sliceColors = listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
    )
    val pointerColor = MaterialTheme.colorScheme.primary

    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        finishedListener = { finalAngle ->
            isSpinning = false
            if (activeOptions.isNotEmpty()) {
                val sliceAngle = 360f / activeOptions.size
                val normalized = ((270f - (finalAngle % 360f)) + 360f) % 360f
                val winnerIndex = (normalized / sliceAngle).toInt() % activeOptions.size
                selectedResult = activeOptions[winnerIndex]
            }
        },
        label = "wheel_rotation"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Karar Çarkı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hangisinden başlayacağını seçemiyorsan çarkı çevirebilirsin; içine sinmeyen çıkarsa bugünlük pas geçebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier.size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(200.dp)
                            .rotate(animatedRotation)
                    ) {
                        val count = activeOptions.size.coerceAtLeast(1)
                        val sweep = 360f / count
                        for (i in 0 until count) {
                            drawArc(
                                color = sliceColors[i % sliceColors.size],
                                startAngle = i * sweep,
                                sweepAngle = sweep,
                                useCenter = true
                            )
                        }
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = size.minDimension * 0.14f
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(24.dp)
                    ) {
                        val triangle = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(path = triangle, color = pointerColor)
                    }
                }

                if (selectedResult != null && !isSpinning) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Şu anki adımın:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = selectedResult!!,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        val chosen = selectedResult!!
                                        viewModel.earnCatFood(1)
                                        statusFeedback = "\"$chosen\" seçildi, kavanoza +1 mama eklendi."
                                        selectedResult = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Yapalım (+1)",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val skipped = selectedResult!!
                                        if (activeOptions.size > 2) {
                                            skippedTodayOptions.add(skipped)
                                            statusFeedback = "\"$skipped\" bugünlük çarktan çıkarıldı."
                                        } else {
                                            statusFeedback = "Çarkta en az 2 seçenek kalmalı."
                                        }
                                        selectedResult = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Pas Geç",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (statusFeedback != null) {
                    Text(
                        text = statusFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Button(
                    onClick = {
                        if (activeOptions.size >= 2 && !isSpinning) {
                            isSpinning = true
                            selectedResult = null
                            statusFeedback = null
                            val extraSpins = 360f * Random.nextInt(4, 7)
                            val randomOffset = Random.nextFloat() * 360f
                            targetRotation += extraSpins + randomOffset
                        }
                    },
                    enabled = activeOptions.size >= 2 && !isSpinning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (isSpinning) "Dönüyor..." else "Çarkı Çevir")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newOptionText,
                        onValueChange = { newOptionText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Yeni seçenek ekle...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val clean = newOptionText.trim()
                                if (clean.isNotEmpty() && allOptions.size < 10) {
                                    allOptions.add(clean)
                                    skippedTodayOptions.remove(clean)
                                    newOptionText = ""
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Seçenek Ekle",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeOptions.forEachIndexed { idx, option ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = sliceColors[idx % sliceColors.size]
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (activeOptions.size > 2) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Kaldır",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { allOptions.remove(option) },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (skippedTodayOptions.isNotEmpty()) {
                    TextButton(
                        onClick = { skippedTodayOptions.clear() }
                    ) {
                        Text("Bugünlük pas geçilenleri geri getir (${skippedTodayOptions.size})")
                    }
                }
            }
        }
    }
}