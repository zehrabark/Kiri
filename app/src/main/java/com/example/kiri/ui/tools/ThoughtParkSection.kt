package com.example.kiri.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.data.local.KiriDao
import com.example.kiri.data.local.TaskEntity
import com.example.kiri.data.local.ThoughtParkEntity
import com.example.kiri.ui.KiriViewModel
import kotlinx.coroutines.launch

@Composable
fun ThoughtParkSection(
    dao: KiriDao,
    viewModel: KiriViewModel = viewModel(),
    onOpenTaskBreakdown: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val parkedThoughts by dao.getAllThoughtParkItems().collectAsState(initial = emptyList())
    var thoughtInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Düşünce Parkı",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Aklına takılan düşünceleri buraya bırakabilirsin; tamamladıklarının üstünü çizebilir veya Görev Böl'e aktarabilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = thoughtInput,
                        onValueChange = { thoughtInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Sonra bakılacak bir düşünce yaz...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val clean = thoughtInput.trim()
                                if (clean.isNotEmpty()) {
                                    thoughtInput = ""
                                    scope.launch {
                                        dao.insertThoughtParkItem(ThoughtParkEntity(text = clean))
                                    }
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Park Et",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                if (feedbackMessage != null) {
                    Text(
                        text = feedbackMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (parkedThoughts.isEmpty()) {
                    Text(
                        text = "Park edilmiş düşünce yok; şu an tek bir şeye odaklanabilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        parkedThoughts.forEach { item ->
                            val isDone = item.text.startsWith("[DONE]")
                            val displayText = item.text.removePrefix("[DONE]")

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Checkbox(
                                        checked = isDone,
                                        onCheckedChange = {
                                            val updatedText = if (isDone) displayText else "[DONE]$displayText"
                                            scope.launch {
                                                dao.insertThoughtParkItem(item.copy(text = updatedText))
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    )

                                    Text(
                                        text = displayText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (isDone) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.onBackground
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                // Otomatik uydurma alt adım eklenmeden doğrudan görev olarak aktarılır
                                                dao.insertTask(TaskEntity(title = displayText))
                                                dao.deleteThoughtParkItem(item)
                                                feedbackMessage = "\"$displayText\" Görev Böl listesine aktarıldı."
                                                onOpenTaskBreakdown()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlaylistAdd,
                                            contentDescription = "Göreve Aktar",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                dao.deleteThoughtParkItem(item)
                                                viewModel.earnCatFood(1)
                                                feedbackMessage = "Zihninden bırakıldı (+1 mama)."
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Zihinden Bırak",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}