package com.example.kiri.ui.jar

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.data.local.JarNoteEntity
import com.example.kiri.data.local.KiriDatabase
import com.example.kiri.data.preferences.FeedCatOutcome
import com.example.kiri.ui.KiriViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class JarCategory(
    val code: String,
    val label: String,
    val placeholder: String
) {
    GOOD_MOMENTS(
        code = "GOOD_MOMENTS",
        label = "Güzel Anlar",
        placeholder = "Bugün küçük de olsa iyi giden bir anı yaz..."
    ),
    HARD_MOMENTS(
        code = "HARD_MOMENTS",
        label = "Zor Anı Bırak",
        placeholder = "Seni yoran veya ağır gelen bir anı buraya bırakıp hafifleyebilirsin..."
    ),
    NOTES_TO_SELF(
        code = "NOTES_TO_SELF",
        label = "Kendime Notlar",
        placeholder = "Zorlandığında kendine okumak isteyeceğin bir cümle veya iyi gelen bir şey..."
    );

    companion object {
        fun fromCode(code: String): JarCategory = when (code) {
            "GOOD_MOMENTS" -> GOOD_MOMENTS
            "HARD_MOMENTS" -> HARD_MOMENTS
            else -> NOTES_TO_SELF
        }
    }
}

@Composable
fun JarScreen(
    modifier: Modifier = Modifier,
    viewModel: KiriViewModel = viewModel()
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val dao = remember { KiriDatabase.getInstance(context.applicationContext).kiriDao() }
    val scope = rememberCoroutineScope()

    val preferences by viewModel.preferences.collectAsState()
    val allNotes by dao.getAllJarNotes().collectAsState(initial = emptyList())
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }

    // Daha önce mükerrer oluşan kopyaları temizle
    LaunchedEffect(allNotes) {
        val seen = mutableSetOf<String>()
        allNotes.forEach { note ->
            val key = "${note.category}:${note.content.trim()}"
            if (!seen.add(key)) {
                dao.deleteJarNote(note)
            }
        }
    }

    val currentFood = preferences.catFoodCount
    val fedTotal = preferences.catFedCount
    val maxCapacity = 100
    val targetFillRatio = (currentFood.coerceIn(0, maxCapacity) / maxCapacity.toFloat())
    val animatedFill by animateFloatAsState(
        targetValue = targetFillRatio,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "jar_fill_animation"
    )

    val nowMillis = System.currentTimeMillis()
    val isCatFull = preferences.catFullUntilMillis > nowMillis
    val remainingFullMinutes = if (isCatFull) {
        (((preferences.catFullUntilMillis - nowMillis) / 60_000L).toInt()).coerceAtLeast(1)
    } else {
        0
    }

    var isKiriHappy by remember { mutableStateOf(false) }
    var petTriggerCount by remember { mutableIntStateOf(0) }

    val petMessages = remember {
        listOf(
            "Mırrr... Başını okşaman Kiri'yi çok rahatlattı.",
            "Kiri gözlerini kısıp eline yaslandı: 'Bugün elinden geleni yapman yeterli.'",
            "Maman olmasa da Kiri her zaman senin yanında.",
            "Kiri kuyruğunu usulca sallayıp sana eşlik ediyor."
        )
    }

    var kiriReactionMessage by remember { mutableStateOf<String?>(null) }

    val defaultReactionText = when {
        isCatFull -> "Kiri şu an tok ve mırıldanıyor ($remainingFullMinutes dk sonra tekrar acıkır)."
        preferences.catRecentBites > 0 -> "Kiri atıştırıyor (${preferences.catRecentBites}/5 mama yedi • 5 olunca 30 dk doyar)."
        else -> "Kiri'ye dokunup okşayabilir veya kavanozdan mama ikram edebilirsin."
    }

    LaunchedEffect(petTriggerCount) {
        if (petTriggerCount > 0) {
            isKiriHappy = true
            delay(1800L)
            isKiriHappy = false
        }
    }

    var selectedFilter by remember { mutableStateOf<JarCategory?>(null) }
    var selectedAddCategory by remember { mutableStateOf(JarCategory.GOOD_MOMENTS) }
    var noteInput by remember { mutableStateOf("") }

    var drawnNote by remember { mutableStateOf<JarNoteEntity?>(null) }
    var editingNote by remember { mutableStateOf<JarNoteEntity?>(null) }

    val supportiveNotes = remember(allNotes) {
        allNotes.filter { it.category != JarCategory.HARD_MOMENTS.code }
    }

    val filteredNotes = remember(allNotes, selectedFilter) {
        if (selectedFilter == null) {
            allNotes
        } else {
            allNotes.filter { JarCategory.fromCode(it.category) == selectedFilter }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Başlık
        Column {
            Text(
                text = "Kavanozum",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kiri'nin mama kavanozu ve senin duygu birikimin bir arada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Görsel 100'lük Cam Mama Kavanozu + Küçük Dokunulabilir Kiri
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mama Kavanozu & Kiri",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${currentFood.coerceAtMost(maxCapacity)} / $maxCapacity",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Yan Yana: Cam Mama Kavanozu + Küçültülmüş Kiri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    AnimatedMamaJarCanvas(
                        fillRatio = animatedFill,
                        modifier = Modifier.size(width = 135.dp, height = 165.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KiriPetCanvas(
                            isHappy = isKiriHappy || isCatFull,
                            modifier = Modifier
                                .size(width = 86.dp, height = 92.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    petTriggerCount += 1
                                    kiriReactionMessage = petMessages[petTriggerCount % petMessages.size]
                                }
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    petTriggerCount += 1
                                    kiriReactionMessage = petMessages[petTriggerCount % petMessages.size]
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Kiri'yi Okşa",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // Kiri'nin Tepki Balonu
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = kiriReactionMessage ?: defaultReactionText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Besleme Butonları
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.feedCatNow(1) { outcome ->
                                kiriReactionMessage = when (outcome) {
                                    is FeedCatOutcome.BiteEaten -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        petTriggerCount += 1
                                        "Kiri 1 mama yedi (${outcome.currentBites}/5). Doymasına ${outcome.remainingForFull} mama kaldı."
                                    }
                                    is FeedCatOutcome.BecameFull -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        petTriggerCount += 1
                                        "Kiri 5 mamayla karnını doyurdu! 30 dk boyunca tok ve mırlıyor."
                                    }
                                    is FeedCatOutcome.AlreadyFull ->
                                        "Kiri şu an tok; ${outcome.remainingMinutes} dk sonra tekrar acıkır."
                                    is FeedCatOutcome.NotEnoughFood ->
                                        "Kavanoz boş; odaklanarak, ruh hali seçerek veya anı ekleyerek doldurabilirsin."
                                }
                            }
                        },
                        enabled = currentFood >= 1 && !isCatFull,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Besle (-1)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.feedCatNow(10) { outcome ->
                                kiriReactionMessage = when (outcome) {
                                    is FeedCatOutcome.BecameFull -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        petTriggerCount += 1
                                        "Ziyafet verildi! Kiri 4 saat boyunca tamamen doydu ve mırıldanıyor."
                                    }
                                    is FeedCatOutcome.AlreadyFull ->
                                        "Kiri şu an tok (${outcome.remainingMinutes} dk sonra tekrar acıkır)."
                                    is FeedCatOutcome.NotEnoughFood ->
                                        "Ziyafet için kavanozda en az 10 mama birikmeli."
                                    is FeedCatOutcome.BiteEaten -> ""
                                }
                            }
                        },
                        enabled = currentFood >= 10 && !isCatFull,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Celebration,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Ziyafet (-10)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Text(
                    text = "Bugüne kadar Kiri'ye $fedTotal mama ikram ettin",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Yeni Anı / Not Bırakma Kartı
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
                    text = "Kavanoza Anı veya Not Bırak (+1 Mama)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(JarCategory.entries) { category ->
                        val isSelected = selectedAddCategory == category
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedAddCategory = category },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.background
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                }
                            )
                        ) {
                            Text(
                                text = category.label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(selectedAddCategory.placeholder) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp)
                )

                Button(
                    onClick = {
                        val clean = noteInput.trim()
                        if (clean.isNotEmpty()) {
                            noteInput = ""
                            val chosenCat = selectedAddCategory
                            viewModel.addJarNoteSynced(
                                categoryCode = chosenCat.code,
                                content = clean,
                                todayKey = todayKey
                            ) {
                                petTriggerCount += 1
                                kiriReactionMessage = if (chosenCat == JarCategory.HARD_MOMENTS) {
                                    "Zor bir andı ama buraya bırakıp hafifledin. Kavanoza +1 mama eklendi."
                                } else {
                                    "Güzel bir iz bıraktın! Kavanoza +1 mama eklendi."
                                }
                            }
                        }
                    },
                    enabled = noteInput.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Kavanoza Bırak (+1 Mama)")
                }
            }
        }

        // Kavanozdan Rastgele İyi Not Çekme Kartı
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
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
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Not Çek",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Kavanozdan İyi Bir Not Çek",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Text(
                    text = if (supportiveNotes.isEmpty()) {
                        "Güzel anlarını veya kendine notlarını eklediğinde buradan rastgele çekebilirsin."
                    } else {
                        "Kavanozunda ${supportiveNotes.size} iyi anı ve destek notu birikti. İhtiyaç duyduğunda birini çekebilirsin."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )

                Button(
                    onClick = {
                        if (supportiveNotes.isNotEmpty()) {
                            drawnNote = if (supportiveNotes.size > 1 && drawnNote != null) {
                                supportiveNotes.filter { it.id != drawnNote!!.id }.random()
                            } else {
                                supportiveNotes.random()
                            }
                        }
                    },
                    enabled = supportiveNotes.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Rastgele Bir Not Çek")
                }

                if (drawnNote != null) {
                    val cat = JarCategory.fromCode(drawnNote!!.category)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = drawnNote!!.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Biriken Anılar ve Notlar Listesi
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Kavanozdaki Kayıtlar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChipItem(
                        label = "Tümü (${allNotes.size})",
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null }
                    )
                }
                items(JarCategory.entries) { category ->
                    val count = allNotes.count { JarCategory.fromCode(it.category) == category }
                    FilterChipItem(
                        label = "${category.label} ($count)",
                        selected = selectedFilter == category,
                        onClick = { selectedFilter = category }
                    )
                }
            }

            if (filteredNotes.isEmpty()) {
                Text(
                    text = "Bu bölümde henüz kayıt yok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                filteredNotes.forEach { note ->
                    val category = JarCategory.fromCode(note.category)
                    val isHardMoment = category == JarCategory.HARD_MOMENTS
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isHardMoment) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isHardMoment) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )

                                Row {
                                    IconButton(
                                        onClick = { editingNote = note },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Düzenle",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (drawnNote?.id == note.id) drawnNote = null
                                            scope.launch {
                                                dao.deleteJarNote(note)
                                                if (isHardMoment) {
                                                    kiriReactionMessage = "Zor anı sembolik olarak serbest bıraktın."
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = if (isHardMoment) "Zihinden Bırak" else "Sil",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (editingNote != null) {
        EditJarNoteDialog(
            note = editingNote!!,
            onDismiss = { editingNote = null },
            onSave = { updatedText ->
                val target = editingNote!!
                editingNote = null
                scope.launch {
                    val updated = target.copy(content = updatedText)
                    dao.updateJarNote(updated)
                    if (drawnNote?.id == updated.id) {
                        drawnNote = updated
                    }
                }
            }
        )
    }
}

@Composable
private fun KiriPetCanvas(
    isHappy: Boolean,
    modifier: Modifier = Modifier
) {
    val furColor = MaterialTheme.colorScheme.primaryContainer
    val earInnerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
    val outlineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val heartColor = MaterialTheme.colorScheme.tertiary

    val heartAlpha by animateFloatAsState(
        targetValue = if (isHappy) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "kiri_heart_alpha"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val headTop = h * 0.28f
        val headHeight = h * 0.62f
        val headWidth = w * 0.78f
        val headLeft = cx - headWidth / 2f

        val leftEar = Path().apply {
            moveTo(headLeft + headWidth * 0.12f, headTop + headHeight * 0.22f)
            lineTo(headLeft + headWidth * 0.16f, headTop - h * 0.10f)
            lineTo(headLeft + headWidth * 0.38f, headTop + headHeight * 0.08f)
            close()
        }
        drawPath(leftEar, color = furColor)
        drawPath(leftEar, color = outlineColor, style = Stroke(width = 2.dp.toPx()))

        val leftInnerEar = Path().apply {
            moveTo(headLeft + headWidth * 0.17f, headTop + headHeight * 0.16f)
            lineTo(headLeft + headWidth * 0.19f, headTop - h * 0.04f)
            lineTo(headLeft + headWidth * 0.32f, headTop + headHeight * 0.08f)
            close()
        }
        drawPath(leftInnerEar, color = earInnerColor)

        val rightEar = Path().apply {
            moveTo(headLeft + headWidth * 0.88f, headTop + headHeight * 0.22f)
            lineTo(headLeft + headWidth * 0.84f, headTop - h * 0.10f)
            lineTo(headLeft + headWidth * 0.62f, headTop + headHeight * 0.08f)
            close()
        }
        drawPath(rightEar, color = furColor)
        drawPath(rightEar, color = outlineColor, style = Stroke(width = 2.dp.toPx()))

        val rightInnerEar = Path().apply {
            moveTo(headLeft + headWidth * 0.83f, headTop + headHeight * 0.16f)
            lineTo(headLeft + headWidth * 0.81f, headTop - h * 0.04f)
            lineTo(headLeft + headWidth * 0.68f, headTop + headHeight * 0.08f)
            close()
        }
        drawPath(rightInnerEar, color = earInnerColor)

        drawRoundRect(
            color = furColor,
            topLeft = Offset(headLeft, headTop),
            size = Size(headWidth, headHeight),
            cornerRadius = CornerRadius(headWidth * 0.45f, headHeight * 0.45f)
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(headLeft, headTop),
            size = Size(headWidth, headHeight),
            cornerRadius = CornerRadius(headWidth * 0.45f, headHeight * 0.45f),
            style = Stroke(width = 2.dp.toPx())
        )

        val eyeY = headTop + headHeight * 0.46f
        val leftEyeX = cx - headWidth * 0.20f
        val rightEyeX = cx + headWidth * 0.20f

        if (isHappy) {
            val leftArc = Path().apply {
                moveTo(leftEyeX - 5.5.dp.toPx(), eyeY + 1.5.dp.toPx())
                quadraticTo(leftEyeX, eyeY - 4.5.dp.toPx(), leftEyeX + 5.5.dp.toPx(), eyeY + 1.5.dp.toPx())
            }
            val rightArc = Path().apply {
                moveTo(rightEyeX - 5.5.dp.toPx(), eyeY + 1.5.dp.toPx())
                quadraticTo(rightEyeX, eyeY - 4.5.dp.toPx(), rightEyeX + 5.5.dp.toPx(), eyeY + 1.5.dp.toPx())
            }
            drawPath(leftArc, color = outlineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rightArc, color = outlineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

            drawCircle(
                color = earInnerColor,
                radius = 4.dp.toPx(),
                center = Offset(leftEyeX - 4.dp.toPx(), eyeY + 7.dp.toPx())
            )
            drawCircle(
                color = earInnerColor,
                radius = 4.dp.toPx(),
                center = Offset(rightEyeX + 4.dp.toPx(), eyeY + 7.dp.toPx())
            )
        } else {
            drawCircle(color = outlineColor, radius = 3.2.dp.toPx(), center = Offset(leftEyeX, eyeY))
            drawCircle(color = outlineColor, radius = 3.2.dp.toPx(), center = Offset(rightEyeX, eyeY))
            drawCircle(color = Color.White, radius = 1.2.dp.toPx(), center = Offset(leftEyeX - 1.dp.toPx(), eyeY - 1.dp.toPx()))
            drawCircle(color = Color.White, radius = 1.2.dp.toPx(), center = Offset(rightEyeX - 1.dp.toPx(), eyeY - 1.dp.toPx()))
        }

        val noseY = eyeY + 7.5.dp.toPx()
        drawCircle(color = earInnerColor, radius = 2.5.dp.toPx(), center = Offset(cx, noseY))

        val mouthPath = Path().apply {
            moveTo(cx - 5.dp.toPx(), noseY + 3.5.dp.toPx())
            quadraticTo(cx - 2.dp.toPx(), noseY + 6.dp.toPx(), cx, noseY + 3.dp.toPx())
            quadraticTo(cx + 2.dp.toPx(), noseY + 6.dp.toPx(), cx + 5.dp.toPx(), noseY + 3.5.dp.toPx())
        }
        drawPath(mouthPath, color = outlineColor, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))

        drawLine(
            color = outlineColor.copy(alpha = 0.6f),
            start = Offset(headLeft + 3.dp.toPx(), noseY),
            end = Offset(headLeft + 13.dp.toPx(), noseY + 1.5.dp.toPx()),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = outlineColor.copy(alpha = 0.6f),
            start = Offset(headLeft + headWidth - 3.dp.toPx(), noseY),
            end = Offset(headLeft + headWidth - 13.dp.toPx(), noseY + 1.5.dp.toPx()),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round
        )

        if (heartAlpha > 0.05f) {
            drawCircle(
                color = heartColor.copy(alpha = heartAlpha),
                radius = 3.5.dp.toPx(),
                center = Offset(cx, headTop - 10.dp.toPx())
            )
            drawCircle(
                color = heartColor.copy(alpha = heartAlpha * 0.8f),
                radius = 2.5.dp.toPx(),
                center = Offset(cx + 10.dp.toPx(), headTop - 15.dp.toPx())
            )
        }
    }
}

@Composable
private fun AnimatedMamaJarCanvas(
    fillRatio: Float,
    modifier: Modifier = Modifier
) {
    val glassOutlineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val glassFillColor = MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
    val lidColor = MaterialTheme.colorScheme.primary
    val kibbleFillColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f)
    val kibbleDotColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val lidHeight = h * 0.11f
        val neckHeight = h * 0.06f
        val bodyTop = lidHeight + neckHeight
        val bodyLeft = w * 0.14f
        val bodyRight = w * 0.86f
        val bodyWidth = bodyRight - bodyLeft
        val bodyHeight = h - bodyTop - 6.dp.toPx()

        val jarBodyPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = bodyLeft,
                    top = bodyTop,
                    right = bodyRight,
                    bottom = bodyTop + bodyHeight,
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                )
            )
        }

        drawPath(path = jarBodyPath, color = glassFillColor)

        if (fillRatio > 0.005f) {
            clipPath(jarBodyPath) {
                val filledHeight = bodyHeight * fillRatio.coerceIn(0.04f, 1f)
                val fillTop = bodyTop + bodyHeight - filledHeight

                drawRect(
                    color = kibbleFillColor,
                    topLeft = Offset(bodyLeft, fillTop),
                    size = Size(bodyWidth, filledHeight)
                )

                val dotRadius = 3.5.dp.toPx()
                val cols = 5
                val rows = (filledHeight / (dotRadius * 3.2f)).toInt().coerceAtMost(14)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val offsetX = bodyLeft + bodyWidth * (0.16f + c * 0.17f) +
                                if (r % 2 == 0) 3.dp.toPx() else -3.dp.toPx()
                        val offsetY = bodyTop + bodyHeight - (r + 1) * (dotRadius * 2.8f)
                        if (offsetY > fillTop + dotRadius) {
                            drawCircle(
                                color = kibbleDotColor,
                                radius = dotRadius,
                                center = Offset(offsetX, offsetY)
                            )
                        }
                    }
                }
            }
        }

        drawPath(
            path = jarBodyPath,
            color = glassOutlineColor,
            style = Stroke(width = 2.8.dp.toPx())
        )

        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(bodyLeft + 9.dp.toPx(), bodyTop + 16.dp.toPx()),
            end = Offset(bodyLeft + 9.dp.toPx(), bodyTop + bodyHeight * 0.65f),
            strokeWidth = 2.8.dp.toPx()
        )

        drawRoundRect(
            color = glassOutlineColor.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.24f, lidHeight),
            size = Size(w * 0.52f, neckHeight + 4.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        drawRoundRect(
            color = lidColor,
            topLeft = Offset(w * 0.20f, 2.dp.toPx()),
            size = Size(w * 0.60f, lidHeight),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            }
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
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

@Composable
private fun EditJarNoteDialog(
    note: JarNoteEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(note.id) { mutableStateOf(note.content) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Notu Düzenle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = text.trim()
                    if (clean.isNotEmpty()) onSave(clean)
                },
                enabled = text.trim().isNotEmpty()
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}