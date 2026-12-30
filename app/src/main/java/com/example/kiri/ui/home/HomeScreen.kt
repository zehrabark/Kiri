package com.example.kiri.ui.home

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.data.local.BrainDumpEntity
import com.example.kiri.data.preferences.FeedCatOutcome
import com.example.kiri.data.preferences.UserPreferences
import com.example.kiri.ui.KiriViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class CatMoodOption(
    val code: String,
    val label: String,
    val calendarColor: Color
) {
    VERY_GOOD("VERY_GOOD", "Çok İyi", Color(0xFF6BA88E)),
    GOOD("GOOD", "İyi", Color(0xFF7CA4C4)),
    OKAY("OKAY", "Fena Değil", Color(0xFFD4B46A)),
    BAD("BAD", "Kötü", Color(0xFFD49272)),
    VERY_BAD("VERY_BAD", "Çok Kötü", Color(0xFFC97885));

    companion object {
        fun fromCode(code: String?): CatMoodOption? = when (code) {
            "VERY_GOOD" -> VERY_GOOD
            "GOOD" -> GOOD
            "OKAY", "BORED" -> OKAY
            "BAD", "CONFUSED" -> BAD
            "VERY_BAD", "OVERWHELMED" -> VERY_BAD
            else -> null
        }
    }
}

private enum class NoteTag(
    val code: String,
    val prefix: String,
    val chipLabel: String,
    val placeholder: String
) {
    GOOD_MOMENT("GOOD_MOMENT", "[Güzel An] ", "Güzel An", "Bugün seni gülümseten küçük bir an..."),
    HARD_MOMENT("HARD_MOMENT", "[Zor An] ", "Zor An", "İçini dökmek istediğin zorlayıcı bir düşünce..."),
    REMIND("REMIND", "[Hatırlat] ", "Sonra Hatırlat", "Örn: Su iç, ilacını al...")
}

private data class SuggestionData(
    val title: String,
    val body: String,
    val buttonText: String,
    val targetStyleCode: String
)

private data class ParsedDailyNote(
    val entity: BrainDumpEntity,
    val targetDateKey: String,
    val isDone: Boolean,
    val categoryCode: String,
    val badgeLabel: String,
    val cleanText: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onNavigateToTools: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: KiriViewModel = viewModel()
) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsState()
    val moodEntries by viewModel.moodEntries.collectAsState()
    val brainDumpItems by viewModel.brainDumpItems.collectAsState()
    val adaptationOffer by viewModel.adaptationOffer.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    val todayKey = remember { getTodayDateKey() }
    val moodMap = remember(moodEntries) {
        moodEntries.associate { it.dateKey to it.mood }
    }
    val selectedMood = remember(moodMap, todayKey) {
        CatMoodOption.fromCode(moodMap[todayKey])
    }

    var displayedMonth by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
            }
        )
    }

    var selectedReminderTime by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var reminderHelperError by remember { mutableStateOf<String?>(null) }

    var brainDumpInput by remember { mutableStateOf("") }
    var selectedNoteTag by remember { mutableStateOf(NoteTag.GOOD_MOMENT) }
    var noteFilter by remember { mutableStateOf("ALL") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var catStatusMessage by remember { mutableStateOf<String?>(null) }

    val nowMillis = System.currentTimeMillis()
    val isCatFull = preferences.catFullUntilMillis > nowMillis
    val remainingFullMinutes = if (isCatFull) {
        (((preferences.catFullUntilMillis - nowMillis) / 60_000L).toInt()).coerceAtLeast(1)
    } else {
        0
    }

    val greetingTitle = remember(preferences.userName, preferences.isPreferencesSet) {
        if (preferences.isPreferencesSet && preferences.userName.isNotBlank()) {
            "Selam, " + preferences.userName
        } else {
            "Ana Sayfa"
        }
    }

    val peakTimeSubtitle = remember(preferences.peakTime, preferences.isPreferencesSet) {
        if (!preferences.isPreferencesSet) {
            "Seni tanımam için aşağıdaki adımları tamamlayabilirsin."
        } else {
            when (preferences.peakTime) {
                "MORNING" -> "Verimli vaktin: Sabah saatleri • Kendi ritminde ilerleyelim."
                "AFTERNOON" -> "Verimli vaktin: Öğleden sonra • Tek bir küçük adımla başlayalım."
                "NIGHT" -> "Verimli vaktin: Gece saatleri • Gündüz kendini zorlamana gerek yok."
                else -> "Enerjin günden güne değişebilir; şu anki haline göre ilerleyelim."
            }
        }
    }

    val todaysNotes = remember(brainDumpItems, todayKey) {
        brainDumpItems
            .map { parseDailyNote(it, todayKey) }
            .filter { it.targetDateKey == todayKey }
            .reversed()
    }

    val filteredNotes = remember(todaysNotes, noteFilter) {
        if (noteFilter == "ALL") todaysNotes
        else todaysNotes.filter { it.categoryCode == noteFilter }
    }

    val suggestion = remember(selectedMood, preferences) {
        buildHolisticSuggestion(selectedMood, preferences)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = "Kiri",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = greetingTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = peakTimeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = { showSettingsDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Ayarlar",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Kavanoz • ${preferences.catFoodCount}/100",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canFeast = preferences.catFoodCount >= 10 && !isCatFull
                    TextButton(
                        onClick = {
                            viewModel.feedCatNow(10) { outcome ->
                                catStatusMessage = when (outcome) {
                                    is FeedCatOutcome.BecameFull ->
                                        "Ziyafet verildi! Kiri 4 saat boyunca tamamen doydu ve mırıldanıyor."
                                    is FeedCatOutcome.AlreadyFull ->
                                        "Kiri şu an tok (${outcome.remainingMinutes} dk sonra tekrar acıkır)."
                                    is FeedCatOutcome.NotEnoughFood ->
                                        "Ziyafet için kavanozda en az 10 mama birikmeli."
                                    is FeedCatOutcome.BiteEaten -> ""
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Ziyafet (10)",
                            maxLines = 1,
                            softWrap = false,
                            color = if (canFeast) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            }
                        )
                    }

                    val canFeedOne = preferences.catFoodCount >= 1 && !isCatFull
                    TextButton(
                        onClick = {
                            viewModel.feedCatNow(1) { outcome ->
                                catStatusMessage = when (outcome) {
                                    is FeedCatOutcome.BiteEaten ->
                                        "Kiri 1 mama yedi (${outcome.currentBites}/5). Doymasına ${outcome.remainingForFull} mama kaldı."
                                    is FeedCatOutcome.BecameFull ->
                                        "Kiri 5 mamayla karnını doyurdu! 30 dk boyunca tok."
                                    is FeedCatOutcome.AlreadyFull ->
                                        "Kiri şu an tok; ${outcome.remainingMinutes} dk sonra tekrar acıkır."
                                    is FeedCatOutcome.NotEnoughFood ->
                                        "Kavanoz boş; odaklanarak, ruh hali seçerek veya not ekleyerek mama kazanabilirsin."
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Besle",
                            maxLines = 1,
                            softWrap = false,
                            color = if (canFeedOne) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            }
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (preferences.catFoodCount / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.background
            )

            val defaultJarSubtitle = when {
                isCatFull -> "Kiri şu an tok ve mırıldanıyor ($remainingFullMinutes dk sonra tekrar acıkır)."
                preferences.catRecentBites > 0 -> "Kiri atıştırıyor (${preferences.catRecentBites}/5 mama yedi • 5 olunca 30 dk doyar)."
                preferences.catFoodCount == 0 -> "Kiri biraz acıktı. Günlük adımlarınla kavanozu doldurabilirsin."
                else -> "Kiri mama bekliyor! 5 mama yediğinde 30 dk boyunca doyar."
            }

            Text(
                text = catStatusMessage ?: defaultJarSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = adaptationOffer != null) {
            adaptationOffer?.let { offer ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = offer.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = offer.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.acceptStyleAdaptation(offer.suggestedStyleCode) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Evet, Güncelle")
                            }
                            TextButton(
                                onClick = { viewModel.dismissStyleAdaptation(offer.suggestedStyleCode) }
                            ) {
                                Text("Şimdiki Kalsın")
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Şu an nasıl hissediyorsun?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Günlük +1 Mama",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CatMoodOption.entries.forEach { mood ->
                    val isSelected = selectedMood == mood
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.saveMood(todayKey, mood.code) { rewarded ->
                                    if (rewarded) {
                                        catStatusMessage = "Bugünkü ruh halini paylaştın: Kavanoza +1 mama eklendi!"
                                    }
                                }
                            }
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatMoodFace(
                            mood = mood,
                            selected = isSelected,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!preferences.isPreferencesSet) {
                    Text(
                        text = "Seni henüz tanımıyorum",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Sana uygun öneriler ve hatırlatıcılar sunabilmem için 5 kısa adımı tamamlayabilirsin. Tamamladığında kavanozuna +5 mama hediye gelir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.resetFullApp() },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "Adımları Tamamla (+5 Mama)")
                    }
                } else {
                    Text(
                        text = "Sana Özel Öneri",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = suggestion.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            viewModel.recordToolUsage(suggestion.targetStyleCode)
                            onNavigateToTools(suggestion.targetStyleCode)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = suggestion.buttonText)
                    }
                }
            }
        }

        if (preferences.isPreferencesSet) {
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bugünün Notları & Hatırlatıcı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "+1 Mama",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NoteTag.entries.forEach { tag ->
                        val selected = selectedNoteTag == tag
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedNoteTag = tag
                                    reminderHelperError = null
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            }
                        ) {
                            Text(
                                text = tag.chipLabel,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = selectedNoteTag == NoteTag.REMIND) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val nowCal = Calendar.getInstance()
                                    val initialH = selectedReminderTime?.first ?: nowCal.get(Calendar.HOUR_OF_DAY)
                                    val initialM = selectedReminderTime?.second ?: nowCal.get(Calendar.MINUTE)
                                    TimePickerDialog(
                                        context,
                                        { _, selectedH, selectedM ->
                                            selectedReminderTime = selectedH to selectedM
                                            reminderHelperError = null
                                        },
                                        initialH,
                                        initialM,
                                        true
                                    ).show()
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val labelText = selectedReminderTime?.let { (h, m) ->
                                        val now = Calendar.getInstance()
                                        val target = Calendar.getInstance().apply {
                                            set(Calendar.HOUR_OF_DAY, h)
                                            set(Calendar.MINUTE, m)
                                            set(Calendar.SECOND, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        val dayPrefix = if (target.timeInMillis <= now.timeInMillis) "Yarın" else "Bugün"
                                        val formatted = String.format(Locale.US, "%02d:%02d", h, m)
                                        "Seçilen Saat: $dayPrefix $formatted"
                                    } ?: "Saat seçilmedi (dokunup saat seç)"

                                    Text(
                                        text = labelText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = if (selectedReminderTime == null) "Saat Seç" else "Değiştir",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        reminderHelperError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = brainDumpInput,
                        onValueChange = {
                            brainDumpInput = it
                            reminderHelperError = null
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(selectedNoteTag.placeholder) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val trimmed = brainDumpInput.trim()
                                if (trimmed.isEmpty()) {
                                    reminderHelperError = "Önce hatırlatılacak metni yaz."
                                    return@clickable
                                }

                                if (selectedNoteTag == NoteTag.REMIND) {
                                    val chosenTime = selectedReminderTime
                                    if (chosenTime == null) {
                                        reminderHelperError = "Lütfen önce hatırlatma saati seç."
                                        return@clickable
                                    }

                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                                        != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }

                                    val (h, m) = chosenTime
                                    val targetCal = Calendar.getInstance().apply {
                                        set(Calendar.HOUR_OF_DAY, h)
                                        set(Calendar.MINUTE, m)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                        if (timeInMillis <= System.currentTimeMillis()) {
                                            add(Calendar.DAY_OF_YEAR, 1)
                                        }
                                    }
                                    val targetDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(targetCal.time)
                                    val timeFormatted = String.format(Locale.US, "%02d:%02d", h, m)
                                    val stored = "${NoteTag.REMIND.prefix}($timeFormatted) $trimmed"

                                    viewModel.addScheduledNote(
                                        storedText = stored,
                                        plainNoteText = trimmed,
                                        targetDateKey = targetDateKey,
                                        reminderTriggerMillis = targetCal.timeInMillis
                                    ) { added ->
                                        val dayText = if (targetDateKey == todayKey) "bugün" else "yarın"
                                        val foodNote = if (added > 0) " (+1 mama)" else ""
                                        catStatusMessage = "Kiri $dayText saat $timeFormatted için \"$trimmed\" hatırlatıcısı kurdu$foodNote."
                                    }
                                    selectedReminderTime = null
                                    reminderHelperError = null
                                    brainDumpInput = ""
                                    noteFilter = "ALL"
                                } else {
                                    val addedTag = selectedNoteTag
                                    viewModel.addScheduledNote(
                                        storedText = addedTag.prefix + trimmed,
                                        plainNoteText = trimmed,
                                        targetDateKey = todayKey,
                                        reminderTriggerMillis = null
                                    ) { added ->
                                        catStatusMessage = if (added > 0) {
                                            "Bugünün anısına eklendi, kavanoza +1 mama geldi!"
                                        } else {
                                            "Bugünün anısına eklendi."
                                        }
                                    }
                                    reminderHelperError = null
                                    brainDumpInput = ""
                                    noteFilter = if (addedTag == NoteTag.GOOD_MOMENT) "GOOD_MOMENT" else "ALL"
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Ekle",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                if (todaysNotes.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val filters = listOf(
                            "ALL" to "Bugün (${todaysNotes.size})",
                            "REMIND" to "Hatırlat",
                            "GOOD_MOMENT" to "Güzel Anlar",
                            "HARD_MOMENT" to "Zor Anlar"
                        )
                        filters.forEach { (code, title) ->
                            val active = noteFilter == code
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { noteFilter = code }
                            )
                        }
                    }
                }

                if (filteredNotes.isEmpty()) {
                    Text(
                        text = "Bu bölümde henüz kayıt yok. Eklediğin not ve hatırlatıcılar burada görünür.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredNotes.forEach { parsed ->
                                NoteRowItem(
                                    parsed = parsed,
                                    onToggleDone = { viewModel.toggleBrainDumpDone(parsed.entity) },
                                    onDelete = { viewModel.deleteBrainDump(parsed.entity) }
                                )
                            }
                        }
                    }
                    if (filteredNotes.size > 3) {
                        Text(
                            text = "Tümünü görmek için listeyi aşağı kaydırabilirsin (${filteredNotes.size} kayıt)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        MonthlyMoodCalendarSection(
            displayedMonth = displayedMonth,
            todayKey = todayKey,
            moodMap = moodMap,
            onPreviousMonth = {
                displayedMonth = (displayedMonth.clone() as Calendar).apply {
                    add(Calendar.MONTH, -1)
                }
            },
            onNextMonth = {
                displayedMonth = (displayedMonth.clone() as Calendar).apply {
                    add(Calendar.MONTH, 1)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showSettingsDialog) {
        SettingsDialog(
            preferences = preferences,
            onUpdateName = { viewModel.updateUserName(it) },
            onSelectPeakTime = { viewModel.updatePeakTime(it) },
            onSelectStyle = { viewModel.updateSuggestionStyle(it) },
            onUpdateDailyCheckIn = { enabled, hour, minute ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.updateDailyCheckIn(enabled, hour, minute)
            },
            onSelectTheme = { viewModel.updateThemeMode(it) },
            onOpenSystemNotifications = {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(intent)
            },
            onResetApp = {
                showSettingsDialog = false
                selectedReminderTime = null
                viewModel.resetFullApp()
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

private fun parseDailyNote(entity: BrainDumpEntity, fallbackDateKey: String): ParsedDailyNote {
    var raw = entity.text.trim()
    var targetDate = fallbackDateKey

    if (raw.length >= 12 && raw.startsWith("[") && raw[11] == ']') {
        val candidate = raw.substring(1, 11)
        if (candidate.count { it == '-' } == 2) {
            targetDate = candidate
            raw = raw.substring(12).trim()
        }
    }

    val isDone = raw.startsWith("[DONE]")
    if (isDone) {
        raw = raw.removePrefix("[DONE]").trim()
    }

    return when {
        raw.startsWith("[Güzel An]") -> ParsedDailyNote(
            entity = entity,
            targetDateKey = targetDate,
            isDone = isDone,
            categoryCode = "GOOD_MOMENT",
            badgeLabel = "Güzel An",
            cleanText = raw.removePrefix("[Güzel An]").trim()
        )
        raw.startsWith("[Zor An]") -> ParsedDailyNote(
            entity = entity,
            targetDateKey = targetDate,
            isDone = isDone,
            categoryCode = "HARD_MOMENT",
            badgeLabel = "Zor An",
            cleanText = raw.removePrefix("[Zor An]").trim()
        )
        raw.startsWith("[Hatırlat]") -> ParsedDailyNote(
            entity = entity,
            targetDateKey = targetDate,
            isDone = isDone,
            categoryCode = "REMIND",
            badgeLabel = "Hatırlat",
            cleanText = raw.removePrefix("[Hatırlat]").trim()
        )
        else -> ParsedDailyNote(
            entity = entity,
            targetDateKey = targetDate,
            isDone = isDone,
            categoryCode = "OTHER",
            badgeLabel = "Not",
            cleanText = raw
        )
    }
}

@Composable
private fun NoteRowItem(
    parsed: ParsedDailyNote,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit
) {
    val (badgeContainer, badgeContent) = when (parsed.categoryCode) {
        "GOOD_MOMENT" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        "HARD_MOMENT" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        "REMIND" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (parsed.categoryCode == "REMIND") {
            Checkbox(
                checked = parsed.isDone,
                onCheckedChange = { onToggleDone() },
                modifier = Modifier.size(28.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeContainer
        ) {
            Text(
                text = parsed.badgeLabel,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = badgeContent,
                fontWeight = FontWeight.Medium
            )
        }

        Text(
            text = parsed.cleanText,
            style = MaterialTheme.typography.bodyMedium,
            textDecoration = if (parsed.isDone) TextDecoration.LineThrough else TextDecoration.None,
            color = if (parsed.isDone) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = parsed.categoryCode == "REMIND") { onToggleDone() }
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Sil",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CatMoodFace(
    mood: CatMoodOption,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val strokeColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val fillColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = if (selected) 4.2f else 3.2f

        val headPath = Path().apply {
            moveTo(w * 0.22f, h * 0.42f)
            lineTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.41f, h * 0.30f)
            quadraticTo(w * 0.50f, h * 0.28f, w * 0.59f, h * 0.30f)
            lineTo(w * 0.76f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.42f)
            cubicTo(w * 0.86f, h * 0.62f, w * 0.72f, h * 0.84f, w * 0.50f, h * 0.84f)
            cubicTo(w * 0.28f, h * 0.84f, w * 0.14f, h * 0.62f, w * 0.22f, h * 0.42f)
            close()
        }

        drawPath(path = headPath, color = fillColor)
        drawPath(path = headPath, color = strokeColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))

        when (mood) {
            CatMoodOption.VERY_GOOD -> {
                drawArc(strokeColor, 190f, 160f, false, Offset(w * 0.32f, h * 0.46f), Size(w * 0.12f, h * 0.10f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
                drawArc(strokeColor, 190f, 160f, false, Offset(w * 0.56f, h * 0.46f), Size(w * 0.12f, h * 0.10f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
                drawArc(strokeColor, 15f, 150f, false, Offset(w * 0.41f, h * 0.58f), Size(w * 0.18f, h * 0.13f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
            }
            CatMoodOption.GOOD -> {
                drawCircle(strokeColor, w * 0.036f, Offset(w * 0.38f, h * 0.51f))
                drawCircle(strokeColor, w * 0.036f, Offset(w * 0.62f, h * 0.51f))
                drawArc(strokeColor, 20f, 140f, false, Offset(w * 0.43f, h * 0.59f), Size(w * 0.14f, h * 0.10f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
            }
            CatMoodOption.OKAY -> {
                drawCircle(strokeColor, w * 0.036f, Offset(w * 0.38f, h * 0.51f))
                drawCircle(strokeColor, w * 0.036f, Offset(w * 0.62f, h * 0.51f))
                drawLine(strokeColor, Offset(w * 0.44f, h * 0.64f), Offset(w * 0.56f, h * 0.64f), strokeWidth, StrokeCap.Round)
            }
            CatMoodOption.BAD -> {
                drawLine(strokeColor, Offset(w * 0.33f, h * 0.49f), Offset(w * 0.43f, h * 0.53f), strokeWidth, StrokeCap.Round)
                drawLine(strokeColor, Offset(w * 0.67f, h * 0.49f), Offset(w * 0.57f, h * 0.53f), strokeWidth, StrokeCap.Round)
                drawArc(strokeColor, 200f, 140f, false, Offset(w * 0.43f, h * 0.62f), Size(w * 0.14f, h * 0.09f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
            }
            CatMoodOption.VERY_BAD -> {
                drawArc(strokeColor, 15f, 150f, false, Offset(w * 0.32f, h * 0.46f), Size(w * 0.12f, h * 0.09f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
                drawArc(strokeColor, 15f, 150f, false, Offset(w * 0.56f, h * 0.46f), Size(w * 0.12f, h * 0.09f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
                drawArc(strokeColor, 195f, 150f, false, Offset(w * 0.41f, h * 0.62f), Size(w * 0.18f, h * 0.11f), style = Stroke(strokeWidth, cap = StrokeCap.Round))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyMoodCalendarSection(
    displayedMonth: Calendar,
    todayKey: String,
    moodMap: Map<String, String>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val monthTitle = remember(displayedMonth.timeInMillis) {
        val formatter = SimpleDateFormat("MMMM yyyy", Locale("tr", "TR"))
        formatter.format(displayedMonth.time).replaceFirstChar { it.uppercase(Locale("tr", "TR")) }
    }

    val daysInMonth = displayedMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = remember(displayedMonth.timeInMillis) {
        val dayOfWeek = displayedMonth.get(Calendar.DAY_OF_WEEK)
        if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    }

    val year = displayedMonth.get(Calendar.YEAR)
    val month = displayedMonth.get(Calendar.MONTH) + 1
    val weekDays = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Aylık Duygu Takvimi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Önceki Ay"
                    )
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Sonraki Ay"
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekDays.forEach { dayLabel ->
                Text(
                    text = dayLabel,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val totalCells = firstDayOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - firstDayOffset + 1

                        if (dayNumber in 1..daysInMonth) {
                            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNumber)
                            val moodOption = CatMoodOption.fromCode(moodMap[dateKey])
                            val isToday = dateKey == todayKey

                            val cellColor = moodOption?.calendarColor ?: Color.Transparent
                            val textColor = if (moodOption != null) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                                shape = CircleShape,
                                color = cellColor,
                                border = if (isToday) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isToday || moodOption != null) FontWeight.Bold else FontWeight.Normal,
                                        color = textColor
                                    )
                                }
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CatMoodOption.entries.forEach { mood ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(mood.calendarColor)
                    )
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsDialog(
    preferences: UserPreferences,
    onUpdateName: (String) -> Unit,
    onSelectPeakTime: (String) -> Unit,
    onSelectStyle: (String) -> Unit,
    onUpdateDailyCheckIn: (Boolean, Int, Int) -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpenSystemNotifications: () -> Unit,
    onResetApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var nameInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }

    val themeOptions = listOf(
        "system" to "Sistem",
        "light" to "Açık",
        "dark" to "Koyu"
    )

    val peakOptions = listOf(
        "MORNING" to "Sabah",
        "AFTERNOON" to "Öğleden Sonra",
        "NIGHT" to "Gece",
        "VARIABLE" to "Değişken"
    )

    val styleOptions = listOf(
        "TINY_STEP" to "Küçük Adım",
        "BRAIN_DUMP" to "Zihin Boşalt",
        "DECIDE_FOR_ME" to "Karar Çarkı",
        "SHORT_TIMER" to "Kısa Sayaç",
        "GENTLE_CALM" to "Sakin Kal"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Ayarlar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (preferences.isPreferencesSet) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Profil & Ritim",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    placeholder = { Text("Hitap ismi") },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Button(
                                    onClick = {
                                        val cleanName = nameInput.trim()
                                        if (cleanName.isNotEmpty()) {
                                            onUpdateName(cleanName)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Kaydet")
                                }
                            }

                            Text(
                                text = "Verimli Zaman Dilimi",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                peakOptions.forEach { (code, label) ->
                                    SettingsChip(
                                        label = label,
                                        selected = preferences.peakTime == code,
                                        onClick = { onSelectPeakTime(code) }
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Kiri Eşlik Tarzı & Bildirimler",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                styleOptions.forEach { (code, label) ->
                                    SettingsChip(
                                        label = label,
                                        selected = preferences.suggestionStyle == code,
                                        onClick = { onSelectStyle(code) }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Günlük Nazik Kontrol (Girmeyi unutursan)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SettingsChip(
                                        label = "Kapalı",
                                        selected = !preferences.dailyCheckInEnabled,
                                        fullWidth = true,
                                        onClick = {
                                            onUpdateDailyCheckIn(
                                                false,
                                                preferences.dailyCheckInHour,
                                                preferences.dailyCheckInMinute
                                            )
                                        }
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    SettingsChip(
                                        label = "Açık",
                                        selected = preferences.dailyCheckInEnabled,
                                        fullWidth = true,
                                        onClick = {
                                            onUpdateDailyCheckIn(
                                                true,
                                                preferences.dailyCheckInHour,
                                                preferences.dailyCheckInMinute
                                            )
                                        }
                                    )
                                }
                            }

                            if (preferences.dailyCheckInEnabled) {
                                val formattedCheckIn = String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    preferences.dailyCheckInHour,
                                    preferences.dailyCheckInMinute
                                )
                                OutlinedButton(
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                onUpdateDailyCheckIn(true, h, m)
                                            },
                                            preferences.dailyCheckInHour,
                                            preferences.dailyCheckInMinute,
                                            true
                                        ).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Kontrol Saati: $formattedCheckIn (Değiştir)")
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenSystemNotifications,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Sistem Bildirim İznini Yönet")
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Görünüm Teması",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            themeOptions.forEach { (modeKey, label) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    SettingsChip(
                                        label = label,
                                        selected = preferences.themeMode == modeKey,
                                        fullWidth = true,
                                        onClick = { onSelectTheme(modeKey) }
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Kiri Bakım Özeti",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Kiri bugüne kadar toplam ${preferences.catFedCount} mama ile beslendi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!confirmReset) {
                            OutlinedButton(
                                onClick = { confirmReset = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Tüm Verileri Sıfırla")
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Tüm notların, hatırlatıcıların, duygu geçmişin ve mama sayacın sıfırlanacak. Emin misin?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { confirmReset = false },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Vazgeç")
                                        }
                                        Button(
                                            onClick = onResetApp,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error
                                            )
                                        ) {
                                            Text("Sıfırla")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tamam")
            }
        }
    )
}

@Composable
private fun SettingsChip(
    label: String,
    selected: Boolean,
    fullWidth: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

private fun getTodayDateKey(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return formatter.format(Calendar.getInstance().time)
}

private fun buildHolisticSuggestion(
    mood: CatMoodOption?,
    preferences: UserPreferences
): SuggestionData {
    val style = preferences.suggestionStyle
    val peakTime = preferences.peakTime
    val challenges = preferences.challenges
    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    val isCurrentlyInPeakTime = when (peakTime) {
        "MORNING" -> currentHour in 6..11
        "AFTERNOON" -> currentHour in 12..17
        "NIGHT" -> currentHour >= 21 || currentHour <= 3
        else -> true
    }

    val peakContextNote = when {
        peakTime == "VARIABLE" -> ""
        isCurrentlyInPeakTime -> when (peakTime) {
            "MORNING" -> "Şu an seçtiğin en verimli sabah saatlerindesin. "
            "AFTERNOON" -> "Şu an öğleden sonra odak penceresindesin. "
            "NIGHT" -> "Şu an en rahat odaklandığın gece sakinliğindesin. "
            else -> ""
        }
        else -> when (peakTime) {
            "MORNING" -> "Asıl verimli vaktin sabah olduğu için şu an kendini ağır işlere zorlama. "
            "AFTERNOON" -> "En verimli vaktin öğleden sonra; şu an sadece hafif hazırlık yeterli. "
            "NIGHT" -> "En verimli vaktin gece; gündüz kendini zorlamadan ufak dokunuşlar yapabilirsin. "
            else -> ""
        }
    }

    val challengeNote = when {
        challenges.contains("START") -> "Başlama direncini kırmak için "
        challenges.contains("OVERLOAD") -> "Zihnindeki yükü hafifletmek için "
        challenges.contains("DECISION") -> "Kararsızlık yorgunluğunu önlemek için "
        challenges.contains("FOCUS") -> "Dikkatinin dağılmaması için "
        else -> ""
    }

    return when (style) {
        "BRAIN_DUMP" -> when (mood) {
            null -> SuggestionData(
                title = "Önce kafandaki kalabalığı boşaltalım",
                body = "${peakContextNote}${challengeNote}seçtiğin 'Zihin Boşalt' tarzıyla başlayabilir, yukarıdan ruh halini de işaretleyebilirsin.",
                buttonText = "Düşünce Parkını Aç",
                targetStyleCode = "BRAIN_DUMP"
            )
            CatMoodOption.VERY_GOOD, CatMoodOption.GOOD -> SuggestionData(
                title = "Zihnin açıkken fikirlerini sıraya koy",
                body = "${peakContextNote}${challengeNote}aklındakileri yazıp en önemli tek tanesini küçük adımlara bölebilirsin.",
                buttonText = "Görev Bölmeye Geç",
                targetStyleCode = "TINY_STEP"
            )
            CatMoodOption.OKAY -> SuggestionData(
                title = "Düzenlemeye çalışmadan sadece yaz",
                body = "${peakContextNote}${challengeNote}düşüncelerini park edip karar yükünü çarka bırakabilirsin.",
                buttonText = "Karar Çarkını Aç",
                targetStyleCode = "DECIDE_FOR_ME"
            )
            CatMoodOption.BAD, CatMoodOption.VERY_BAD -> SuggestionData(
                title = "Bugün çözüm üretmek zorunda değilsin",
                body = "${peakContextNote}seni yoran düşünceleri bırakıp nefes ve topraklanma ile rahatlayabilirsin.",
                buttonText = "Sakinleş & Topraklan",
                targetStyleCode = "GENTLE_CALM"
            )
        }

        "DECIDE_FOR_ME" -> when (mood) {
            null -> SuggestionData(
                title = "Seçim yükünü Karar Çarkı'na devret",
                body = "${peakContextNote}${challengeNote}senin yerine seçim yapacak Karar Çarkı hazır.",
                buttonText = "Karar Çarkını Aç",
                targetStyleCode = "DECIDE_FOR_ME"
            )
            CatMoodOption.VERY_GOOD, CatMoodOption.GOOD -> SuggestionData(
                title = "Enerjin yüksek, çark ilk hedefi seçsin",
                body = "${peakContextNote}${challengeNote}seçenekler arasında düşünmeden çarkı çevir ve hemen başla.",
                buttonText = "Karar Çarkını Çevir",
                targetStyleCode = "DECIDE_FOR_ME"
            )
            CatMoodOption.OKAY -> SuggestionData(
                title = "Tek dokunuşla küçük bir başlangıç seçelim",
                body = "${peakContextNote}${challengeNote}çark senin yerine en zahmetsiz adımı belirlesin.",
                buttonText = "Karar Çarkını Aç",
                targetStyleCode = "DECIDE_FOR_ME"
            )
            CatMoodOption.BAD, CatMoodOption.VERY_BAD -> SuggestionData(
                title = "Bugün karar verme baskısını bırak",
                body = "${peakContextNote}enerjin düşükken seçim yapmak yorucudur; bugün sadece sakinleşip dinlenebilirsin.",
                buttonText = "Sakinleş & Topraklan",
                targetStyleCode = "GENTLE_CALM"
            )
        }

        "SHORT_TIMER" -> when (mood) {
            null -> SuggestionData(
                title = "Kısa ve sessiz bir odak turu hazır",
                body = "${peakContextNote}${challengeNote}odaklandığın her dakika kavanoza +1 mama ekler.",
                buttonText = "Odak Sayacını Aç",
                targetStyleCode = "SHORT_TIMER"
            )
            CatMoodOption.VERY_GOOD -> SuggestionData(
                title = if (isCurrentlyInPeakTime) "Verimli vaktinde 10 dk odak turu" else "Berrak enerjinle 10 dk odak",
                body = "${peakContextNote}${challengeNote}odak sayacını başlatıp hem işini ilerlet hem mama kazan.",
                buttonText = "Odaklanmayı Aç",
                targetStyleCode = "SHORT_TIMER"
            )
            CatMoodOption.GOOD, CatMoodOption.OKAY -> SuggestionData(
                title = "Sadece 5 dakikalık yumuşak bir giriş",
                body = "${peakContextNote}${challengeNote}kısa bir sayaç açıp sadece masaya ısınman yeterli.",
                buttonText = "Odaklanmayı Aç",
                targetStyleCode = "SHORT_TIMER"
            )
            CatMoodOption.BAD, CatMoodOption.VERY_BAD -> SuggestionData(
                title = "Bugün sayaçları durdurup dinlenme vakti",
                body = "${peakContextNote}keyfin düşükken zamana karşı yarışmana gerek yok; bugün sadece nefes al ve dinlen.",
                buttonText = "Sakinleş & Topraklan",
                targetStyleCode = "GENTLE_CALM"
            )
        }

        "GENTLE_CALM" -> when (mood) {
            null -> SuggestionData(
                title = "Baskısız ve kendi ritminde ilerle",
                body = "${peakContextNote}${challengeNote}bugün hiçbir şeyi yetiştirmek zorunda değilsin.",
                buttonText = "Sakinleş & Topraklan",
                targetStyleCode = "GENTLE_CALM"
            )
            CatMoodOption.VERY_GOOD, CatMoodOption.GOOD -> SuggestionData(
                title = "İyi hissederken de baskısız kalabiliriz",
                body = "${peakContextNote}enerjin güzelken bile kendini zorlamadan keyif aldığın tek bir küçük şeyi yapabilirsin.",
                buttonText = "Görev Bölmeyi Aç",
                targetStyleCode = "TINY_STEP"
            )
            else -> SuggestionData(
                title = "Hiçbir şey yapmamak da bugünün hakkı",
                body = "${peakContextNote}Kiri yanında. Zorlandığın bir anda sadece nefes almak ve topraklanmak yeterlidir.",
                buttonText = "Sakinleş & Topraklan",
                targetStyleCode = "GENTLE_CALM"
            )
        }

        else -> when (mood) {
            null -> SuggestionData(
                title = "Büyük işleri tek bir küçük adıma indir",
                body = "${peakContextNote}${challengeNote}seçtiğin 'Küçük Adım' tarzı hazır. Ruh halini seçerek dozunu ayarlayabilirsin.",
                buttonText = "Görev Bölmeyi Aç",
                targetStyleCode = "TINY_STEP"
            )
            CatMoodOption.VERY_GOOD -> SuggestionData(
                title = if (isCurrentlyInPeakTime) "Verimli vaktinde ilk 2 adımı art arda at" else "Enerjin yüksekken ilk 2 adımı at",
                body = "${peakContextNote}${challengeNote}gözünde büyüyen işi parçalara böl ve ilk iki minik adımını tamamla.",
                buttonText = "Görev Bölmeye Başla",
                targetStyleCode = "TINY_STEP"
            )
            CatMoodOption.GOOD -> SuggestionData(
                title = "Dengeli enerjinle tek bir parçayı tamamla",
                body = "${peakContextNote}${challengeNote}tüm işi bitirmeye odaklanma; sadece ilk minik parçayı yapalım.",
                buttonText = "Görev Bölmeyi Aç",
                targetStyleCode = "TINY_STEP"
            )
            CatMoodOption.OKAY -> SuggestionData(
                title = "Sadece hazırlanma adımını yapman yeterli",
                body = "${peakContextNote}${challengeNote}işi yapmak yerine sadece defteri açmak veya dosyayı hazırlamak bile harika bir başlangıç.",
                buttonText = "Görev Bölmeyi Aç",
                targetStyleCode = "TINY_STEP"
            )
            CatMoodOption.BAD, CatMoodOption.VERY_BAD -> SuggestionData(
                title = "Bugün tek adımın sadece dinlenmek olsun",
                body = "${peakContextNote}zorlandığın bir günde büyük hedefleri rafa kaldırıyoruz. Kiri yanında, kendine yüklenme.",
                buttonText = "Sakinleş & Topraklan",
                targetStyleCode = "GENTLE_CALM"
            )
        }
    }
}