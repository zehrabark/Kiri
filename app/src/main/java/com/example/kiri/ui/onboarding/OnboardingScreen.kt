package com.example.kiri.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.ui.KiriViewModel
import kotlinx.coroutines.launch

private data class ChoiceOption(
    val code: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val relatedChallenge: String? = null
)

@Composable
fun OnboardingScreen(
    onCompleted: () -> Unit = {},
    viewModel: KiriViewModel = viewModel()
) {
    val savedPrefs by viewModel.preferences.collectAsState()
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(pageCount = { 6 })

    var userName by remember(savedPrefs.userName) { mutableStateOf(savedPrefs.userName) }
    var selectedChallenges by remember(savedPrefs.challenges) { mutableStateOf(savedPrefs.challenges) }
    var selectedPeakTime by remember(savedPrefs.peakTime) { mutableStateOf(savedPrefs.peakTime) }
    var selectedStyle by remember(savedPrefs.suggestionStyle) { mutableStateOf(savedPrefs.suggestionStyle) }
    var selectedTheme by remember(savedPrefs.themeMode) { mutableStateOf(savedPrefs.themeMode) }

    val progress by animateFloatAsState(
        targetValue = (pagerState.currentPage.coerceAtLeast(1)) / 5f,
        label = "onboarding_progress"
    )

    val challengeOptions = remember {
        listOf(
            ChoiceOption(
                code = "START",
                title = "Bir türlü başlayamamak",
                subtitle = "Masaya oturmak veya ilk adımı atmak zor geliyor",
                icon = Icons.Rounded.PlayArrow
            ),
            ChoiceOption(
                code = "OVERLOAD",
                title = "Aklın çok dolu olması",
                subtitle = "Kafamda aynı anda bir sürü düşünce dönüyor",
                icon = Icons.Rounded.Psychology
            ),
            ChoiceOption(
                code = "DECISION",
                title = "Ne yapacağını seçememek",
                subtitle = "Seçenekler arasında kalıp karar veremiyorum",
                icon = Icons.Rounded.Explore
            ),
            ChoiceOption(
                code = "FOCUS",
                title = "Çabuk kopup dağılmak",
                subtitle = "Başlasam bile dikkatim hemen başka yere kayıyor",
                icon = Icons.Rounded.Timer
            )
        )
    }

    val peakTimeOptions = remember {
        listOf(
            ChoiceOption(
                code = "MORNING",
                title = "Sabah saatleri",
                subtitle = "Güne başlarken kafam daha berrak",
                icon = Icons.Rounded.WbSunny
            ),
            ChoiceOption(
                code = "AFTERNOON",
                title = "Öğleden sonra",
                subtitle = "Günün ortasına doğru ritmimi buluyorum",
                icon = Icons.Rounded.Schedule
            ),
            ChoiceOption(
                code = "NIGHT",
                title = "Gece geç saatler",
                subtitle = "Ortam sessizleşince odaklanmam kolaylaşıyor",
                icon = Icons.Rounded.Bedtime
            ),
            ChoiceOption(
                code = "VARIABLE",
                title = "Günden güne değişiyor",
                subtitle = "Sabit bir saatim yok, o anki enerjime bağlı",
                icon = Icons.Rounded.AutoAwesome
            )
        )
    }

    val dynamicStyleOptions = remember(selectedChallenges) {
        val allStyles = listOf(
            ChoiceOption(
                code = "TINY_STEP",
                title = "Tek bir küçük adım ver",
                subtitle = "Büyük işi küçültüp sadece ilk 2 dakikayı göster",
                icon = Icons.Rounded.PlayArrow,
                relatedChallenge = "START"
            ),
            ChoiceOption(
                code = "BRAIN_DUMP",
                title = "Önce aklımı boşalttır",
                subtitle = "Kafamdakileri yazıp zihnimi hafifleteyim",
                icon = Icons.Rounded.Psychology,
                relatedChallenge = "OVERLOAD"
            ),
            ChoiceOption(
                code = "DECIDE_FOR_ME",
                title = "Benim yerime seçim yap",
                subtitle = "Kararsız kaldığımda seçeneklerden birini sen seç",
                icon = Icons.Rounded.Explore,
                relatedChallenge = "DECISION"
            ),
            ChoiceOption(
                code = "SHORT_TIMER",
                title = "Kısa bir odak sayacı başlat",
                subtitle = "Sadece 5-10 dakikalık sessiz bir sayaç aç",
                icon = Icons.Rounded.Timer,
                relatedChallenge = "FOCUS"
            ),
            ChoiceOption(
                code = "GENTLE_CALM",
                title = "Sadece sakinleştir, baskı yapma",
                subtitle = "Hiçbir şey yapmasam da sorun olmadığını hatırlat",
                icon = Icons.Rounded.Spa,
                relatedChallenge = null
            )
        )
        allStyles.sortedByDescending { option ->
            option.relatedChallenge != null && selectedChallenges.contains(option.relatedChallenge)
        }
    }

    val themeOptions = remember {
        listOf(
            ChoiceOption(
                code = "system",
                title = "Telefonla aynı olsun",
                subtitle = "Cihazının mevcut temasını takip eder",
                icon = Icons.Rounded.SettingsBrightness
            ),
            ChoiceOption(
                code = "light",
                title = "Aydınlık ve ferah",
                subtitle = "Yumuşak pastel tonlarda açık görünüm",
                icon = Icons.Rounded.LightMode
            ),
            ChoiceOption(
                code = "dark",
                title = "Karanlık ve sakin",
                subtitle = "Göz yormayan, düşük ışıklı koyu görünüm",
                icon = Icons.Rounded.DarkMode
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage == 0) {
                        Text(
                            text = "Kiri",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { viewModel.skipOnboarding(onCompleted) }
                        ) {
                            Text("Şimdilik Geç")
                        }
                    } else {
                        Text(
                            text = "Soru " + pagerState.currentPage + " / 5",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                AnimatedVisibility(visible = pagerState.currentPage > 0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        strokeCap = StrokeCap.Round,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) { page ->
                when (page) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pets,
                                        contentDescription = "Kiri Pati Logosu",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Text(
                                text = "Selam, ben Kiri.",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Katı listeler ya da baskı yok. Adımları tamamladığında kavanozuna ilk 5 kedi maması hediye olarak eklenir.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))

                            when (page) {
                                1 -> {
                                    Text(
                                        text = "Sana nasıl hitap etmemi istersin?",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "İstersen boş bırakabilirsin; seni daha sıcak karşılamak için.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    OutlinedTextField(
                                        value = userName,
                                        onValueChange = { userName = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("İsmin veya takma adın") },
                                        placeholder = { Text("Örn: Zehra") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                }

                                2 -> {
                                    Text(
                                        text = "Gün içinde en çok nerede takılıyorsun?",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Birden fazlasını seçebilirsin; sana daha iyi eşlik edebilmem için bunları bilmem yeterli.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    challengeOptions.forEach { option ->
                                        val isSelected = selectedChallenges.contains(option.code)
                                        OptionCard(
                                            option = option,
                                            selected = isSelected,
                                            multiSelect = true,
                                            badgeText = null,
                                            onClick = {
                                                selectedChallenges = if (isSelected) {
                                                    if (selectedChallenges.size > 1) selectedChallenges - option.code else selectedChallenges
                                                } else {
                                                    selectedChallenges + option.code
                                                }
                                                val firstMatch = when {
                                                    selectedChallenges.contains("START") -> "TINY_STEP"
                                                    selectedChallenges.contains("OVERLOAD") -> "BRAIN_DUMP"
                                                    selectedChallenges.contains("DECISION") -> "DECIDE_FOR_ME"
                                                    selectedChallenges.contains("FOCUS") -> "SHORT_TIMER"
                                                    else -> "GENTLE_CALM"
                                                }
                                                selectedStyle = firstMatch
                                            }
                                        )
                                    }
                                }

                                3 -> {
                                    Text(
                                        text = "Zihnin günün hangi vaktinde daha açık oluyor?",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Kendi ritmine göre ilerlemek, düşük enerjili saatlerde kendine yüklenmemeni sağlar.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    peakTimeOptions.forEach { option ->
                                        OptionCard(
                                            option = option,
                                            selected = selectedPeakTime == option.code,
                                            multiSelect = false,
                                            badgeText = null,
                                            onClick = { selectedPeakTime = option.code }
                                        )
                                    }
                                }

                                4 -> {
                                    Text(
                                        text = "Tıkandığın anlarda sana nasıl eşlik edeyim?",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Sana en çok uyacağını düşündüğüm seçenekleri en üste aldım.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    dynamicStyleOptions.forEach { option ->
                                        val isRecommended = option.relatedChallenge != null &&
                                                selectedChallenges.contains(option.relatedChallenge)
                                        OptionCard(
                                            option = option,
                                            selected = selectedStyle == option.code,
                                            multiSelect = false,
                                            badgeText = if (isRecommended) "Sana uygun" else null,
                                            onClick = { selectedStyle = option.code }
                                        )
                                    }
                                }

                                5 -> {
                                    Text(
                                        text = "Gözünü en az yoran görünümü seç",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Dokunduğun an ekran değişir; sonradan Ayarlar'dan da değiştirebilirsin.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    themeOptions.forEach { option ->
                                        OptionCard(
                                            option = option,
                                            selected = selectedTheme == option.code,
                                            multiSelect = false,
                                            badgeText = null,
                                            onClick = {
                                                selectedTheme = option.code
                                                viewModel.updateThemeMode(option.code)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Geri")
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < 5) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            viewModel.saveOnboardingAnswers(
                                userName = userName,
                                challenges = selectedChallenges,
                                peakTime = selectedPeakTime,
                                suggestionStyle = selectedStyle,
                                themeMode = selectedTheme,
                                onComplete = onCompleted
                            )
                        }
                    },
                    modifier = Modifier.weight(if (pagerState.currentPage > 0) 1.5f else 1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        when (pagerState.currentPage) {
                            0 -> "Başlayalım"
                            in 1..4 -> "Devam Et"
                            else -> "Kiri'ye Başla (+5 Mama)"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionCard(
    option: ChoiceOption,
    selected: Boolean,
    multiSelect: Boolean,
    badgeText: String?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.background
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = option.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badgeText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = option.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (multiSelect) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}