package com.example.kiri.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.ui.KiriViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CalmAndGroundSection(
    viewModel: KiriViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Nefes Egzersizi, 1 = 5-4-3-2-1 Topraklanma

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Üst Seçici: Nefes Egzersizi / 5-4-3-2-1 Topraklanma
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Nefes Egzersizi", "5-4-3-2-1 Topraklanma").forEachIndexed { idx, label ->
                val active = selectedMode == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedMode = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (selectedMode == 0) {
            BreathingExerciseCard(viewModel = viewModel)
        } else {
            Grounding54321Card(viewModel = viewModel)
        }
    }
}

@Composable
private fun BreathingExerciseCard(viewModel: KiriViewModel) {
    val durationOptions = listOf(1, 2, 3, 5)
    var selectedMinutes by remember { mutableIntStateOf(1) } // Varsayılan otomatik 1 dk
    var secondsLeft by remember { mutableIntStateOf(60) }
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }

    // 4 sn Nefes Al -> 2 sn Tut -> 4 sn Yavaşça Ver (10 sn döngü)
    val elapsed = (selectedMinutes * 60) - secondsLeft
    val cyclePos = elapsed % 10
    val phaseLabel = when {
        !isRunning && !isFinished -> "Başlamaya hazır"
        isFinished -> "Tamamlandı (+1 mama)"
        cyclePos < 4 -> "Burnundan nefes al..."
        cyclePos < 6 -> "Nazikçe tut..."
        else -> "Ağzından yavaşça ver..."
    }
    val targetScale = when {
        !isRunning -> 0.72f
        cyclePos < 4 -> 1.0f
        cyclePos < 6 -> 1.0f
        else -> 0.68f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1200),
        label = "breath_scale"
    )

    LaunchedEffect(isRunning, secondsLeft) {
        if (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft == 0) {
                isRunning = false
                isFinished = true
                viewModel.earnCatFood(1)
            }
        }
    }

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
                    text = "Ritimli Nefes Egzersizi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Varsayılan 1 dakika ayarlıdır; istersen süreyi değiştirebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                durationOptions.forEach { mins ->
                    val active = selectedMinutes == mins && !isRunning
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isRunning) {
                                selectedMinutes = mins
                                secondsLeft = mins * 60
                                isFinished = false
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$mins dk",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(animatedScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", secondsLeft / 60, secondsLeft % 60),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!isRunning) {
                            if (secondsLeft == 0) secondsLeft = selectedMinutes * 60
                            isFinished = false
                            isRunning = true
                        } else {
                            isRunning = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (isRunning) "Duraklat" else "Nefes Egzersizini Başlat")
                }

                OutlinedButton(
                    onClick = {
                        isRunning = false
                        isFinished = false
                        secondsLeft = selectedMinutes * 60
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Sıfırla")
                }
            }
        }
    }
}

@Composable
private fun Grounding54321Card(viewModel: KiriViewModel) {
    val steps = listOf(
        "5 — Etrafında gördüğün 5 nesneyi fark et" to "Sadece bak ve isimlendir; örn: masa, pencere, kalem...",
        "4 — Dokunabildiğin 4 şeyi hisset" to "Kıyafetinin dokusunu, masanın serinliğini veya ayaklarının yere temasını hisset.",
        "3 — Duyabildiğin 3 sesi dinle" to "En uzaktaki ve en yakındaki 3 farklı sese kulak ver.",
        "2 — Koklayabildiğin 2 kokuyu fark et" to "Ortamın havasını veya yakındaki bir nesnenin kokusunu al.",
        "1 — Ağzındaki 1 tadı fark et veya bir yudum su iç" to "Şu an buradasın ve güvendesin. Kavanoza +1 mama eklendi."
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    var completed by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "5-4-3-2-1 Duyusal Topraklanma",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Zihnin geçmişe veya geleceğe dağıldığında duyularınla şu ana dön.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Adım ${stepIndex + 1} / 5",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = steps[stepIndex].first,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = steps[stepIndex].second,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (stepIndex > 0) {
                    OutlinedButton(
                        onClick = { stepIndex -= 1 },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Önceki")
                    }
                }

                Button(
                    onClick = {
                        if (stepIndex < steps.lastIndex) {
                            stepIndex += 1
                        } else if (!completed) {
                            completed = true
                            viewModel.earnCatFood(1)
                        } else {
                            stepIndex = 0
                            completed = false
                        }
                    },
                    modifier = Modifier.weight(1.5f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        when {
                            stepIndex < steps.lastIndex -> "Fark Ettim, Sonraki"
                            !completed -> "Tamamla (+1 Mama)"
                            else -> "Baştan Başla"
                        }
                    )
                }
            }
        }
    }
}