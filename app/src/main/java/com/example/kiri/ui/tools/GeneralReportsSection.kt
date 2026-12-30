package com.example.kiri.ui.tools

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.data.local.KiriDao
import com.example.kiri.ui.KiriViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun GeneralReportsSection(
    dao: KiriDao,
    viewModel: KiriViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val preferences by viewModel.preferences.collectAsState()
    val moodEntries by viewModel.moodEntries.collectAsState()
    val brainDumpItems by viewModel.brainDumpItems.collectAsState()
    val tasks by dao.getAllTasks().collectAsState(initial = emptyList())
    val parkedThoughts by dao.getAllThoughtParkItems().collectAsState(initial = emptyList())
    val jarNotes by dao.getAllJarNotes().collectAsState(initial = emptyList())

    val periods = listOf("Günlük", "Haftalık", "Aylık")
    var selectedPeriod by remember { mutableIntStateOf(0) } // 0 = Günlük, 1 = Haftalık, 2 = Aylık

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val totalDaysInPeriod = when (selectedPeriod) {
        0 -> 1
        1 -> 7
        else -> 30
    }

    val validDateKeys = remember(selectedPeriod) {
        val set = mutableSetOf<String>()
        val cal = Calendar.getInstance()
        for (i in 0 until totalDaysInPeriod) {
            set.add(dateFormatter.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        set
    }

    val filteredMoods = remember(moodEntries, validDateKeys) {
        moodEntries.filter { validDateKeys.contains(it.dateKey) }
    }

    val dominantMoodLabel = remember(filteredMoods) {
        if (filteredMoods.isEmpty()) {
            "Henüz seçilmedi"
        } else {
            val topCode = filteredMoods.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
            when (topCode) {
                "VERY_GOOD" -> "Çok İyi"
                "GOOD" -> "İyi"
                "OKAY", "BORED" -> "Fena Değil"
                "BAD", "CONFUSED" -> "Kötü"
                "VERY_BAD", "OVERWHELMED" -> "Çok Kötü"
                else -> "Dengeli"
            }
        }
    }

    val goodMomentsCount = remember(brainDumpItems, jarNotes, validDateKeys, selectedPeriod) {
        val uniqueGoodTexts = mutableSetOf<String>()

        brainDumpItems.forEach { item ->
            val matchesPeriod = validDateKeys.any { item.text.contains(it) } || selectedPeriod == 0
            if (item.text.contains("[Güzel An]") && matchesPeriod) {
                val clean = item.text
                    .replace(Regex("\\[\\d{4}-\\d{2}-\\d{2}]"), "")
                    .replace("[DONE]", "")
                    .replace("[Güzel An]", "")
                    .trim()
                if (clean.isNotEmpty()) uniqueGoodTexts.add(clean)
            }
        }

        jarNotes.forEach { note ->
            if (note.category == "GOOD_MOMENTS") {
                val clean = note.content.trim()
                if (clean.isNotEmpty()) uniqueGoodTexts.add(clean)
            }
        }

        uniqueGoodTexts.size
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dönem Seçici (Günlük / Haftalık / Aylık)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            periods.forEachIndexed { idx, label ->
                val active = selectedPeriod == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedPeriod = idx },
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
                        modifier = Modifier.padding(vertical = 11.dp),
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

        // Kart 1: Ruh Hali & Güzel Anlar Kartı
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${periods[selectedPeriod]} Ruh Hali Özeti",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStatBox(
                        title = "En Sık Mod",
                        value = dominantMoodLabel,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatBox(
                        title = "Güzel Anlar",
                        value = "$goodMomentsCount anı",
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Duygu kaydı sıklığı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${filteredMoods.size} / $totalDaysInPeriod gün",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (filteredMoods.size.toFloat() / totalDaysInPeriod.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                }
            }
        }

        // Kart 2: Görevler & Düşünce Parkı Kartı
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureHighlightCard(
                icon = Icons.Rounded.CheckCircleOutline,
                title = "Bölünmüş Görevler",
                value = "${tasks.size} görev",
                subtitle = "Küçük adımlarla ilerliyor",
                modifier = Modifier.weight(1f)
            )
            FeatureHighlightCard(
                icon = Icons.Rounded.Psychology,
                title = "Düşünce Parkı",
                value = "${parkedThoughts.size} düşünce",
                subtitle = "Zihninden güvenle bırakıldı",
                modifier = Modifier.weight(1f)
            )
        }

        // Kart 3: Kiri & Kavanoz Kartı
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Kiri & Mama Kavanozu",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStatBox(
                        title = "Kavanozdaki Mama",
                        value = "${preferences.catFoodCount} mama",
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatBox(
                        title = "Kiri'nin Yedikleri",
                        value = "${preferences.catFedCount} mama",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Kart 4: Kiri'nin Sakin Gözlemi
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Kiri'nin Notu",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when {
                            filteredMoods.isEmpty() ->
                                "Bu dönem için henüz ruh hali seçimi yapılmamış; ana sayfadan tek dokunuşla ekleyebilirsin."
                            dominantMoodLabel == "Çok İyi" || dominantMoodLabel == "İyi" ->
                                "Bu dönemde enerjin genel olarak dengeli seyretmiş. Kendine ayırdığın küçük molalar işe yarıyor."
                            else ->
                                "Zorlayıcı günlerin olmuş olabilir. Küçük adımlarla ilerlemek ve dinlenmeye alan açmak bu dönemin en kıymetli parçası."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatBox(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}