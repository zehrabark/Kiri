package com.example.kiri.ui.tools

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.NumberPicker
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.MainActivity
import com.example.kiri.data.local.KiriDao
import com.example.kiri.data.local.ThoughtParkEntity
import com.example.kiri.notification.KiriReminderReceiver
import com.example.kiri.ui.KiriViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private const val BREAK_ALARM_REQUEST_CODE = 88421

@Composable
fun FocusTimerSection(
    dao: KiriDao,
    initialFocusTitle: String? = null,
    viewModel: KiriViewModel = viewModel(),
    onOpenThoughtPark: () -> Unit = {},
    onExitFocusScreen: () -> Unit = {},
    onFocusSessionStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    val presetOptions = listOf(5, 10, 20)
    var selectedMinutes by remember { mutableIntStateOf(10) }
    var isCustomDuration by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(10 * 60) }

    // Kaydırmalı Dakika Seçici Penceresi
    var showMinutePickerDialog by remember { mutableStateOf(false) }
    var pickerTempMinutes by remember { mutableIntStateOf(15) }

    var isRunning by remember { mutableStateOf(false) }
    var hasStartedSession by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }

    // Oturum aktif/pasif bilgisini üst ekrana (ToolsScreen geri okuna) bildir
    LaunchedEffect(hasStartedSession) {
        onFocusSessionStateChanged(hasStartedSession)
    }

    // Başlamadan önce seçilen ayarlar
    var hideTimeDisplay by remember { mutableStateOf(false) }
    var appBlockEnabled by remember { mutableStateOf(false) }
    var showPermissionGuideDialog by remember { mutableStateOf(false) }
    var gentleRedirectMessage by remember { mutableStateOf<String?>(null) }

    // Geri tuşuna basılınca yanlışlıkla oturumu sıfırlamayı önleyen onay penceresi
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    // Kısa mola durumu
    var isOnBreak by remember { mutableStateOf(false) }
    var breakSecondsLeft by remember { mutableIntStateOf(5 * 60) }
    var breakOverReminder by remember { mutableStateOf(false) }

    // Odak sırasında park edilen düşünceler
    val sessionParkedThoughts = remember { mutableStateListOf<String>() }
    var showParkDialog by remember { mutableStateOf(false) }
    var parkInput by remember { mutableStateOf("") }
    var showPostFocusReview by remember { mutableStateOf(false) }

    // Acil durum penceresi
    var showEmergencyDialog by remember { mutableStateOf(false) }

    // Sistem geri tuşunu yakala: oturum aktifse yanlışlıkla çıkışı engelle!
    BackHandler(enabled = true) {
        when {
            hasStartedSession && appBlockEnabled -> {
                gentleRedirectMessage = "Odak kalkanı açıkken geri tuşu kilitlidir. Çıkmak için alttaki Acil Durum seçeneğini kullanabilirsin."
            }
            hasStartedSession -> {
                showExitConfirmDialog = true
            }
            else -> {
                onExitFocusScreen()
            }
        }
    }

    // Forest Tarzı Nazik Uygulama Kalkanı Döngüsü
    LaunchedEffect(hasStartedSession, appBlockEnabled, isOnBreak) {
        if (hasStartedSession && appBlockEnabled && !isOnBreak) {
            while (hasStartedSession && appBlockEnabled && !isOnBreak) {
                delay(1200L)
                val currentPkg = FocusAppGuard.getForegroundPackageName(context)
                if (currentPkg != null && !FocusAppGuard.isAllowedDuringFocus(context, currentPkg)) {
                    FocusAppGuard.bringKiriToFront(context)
                    gentleRedirectMessage = "Şu an odak turundasın, Kiri seni burada bekliyor."
                }
            }
        }
    }

    // Ana odak sayacı döngüsü
    LaunchedEffect(isRunning, isOnBreak, remainingSeconds) {
        if (isRunning && !isOnBreak && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                isRunning = false
                hasStartedSession = false
                isCompleted = true
                gentleRedirectMessage = null
                cancelBreakNotification(context)
                activity?.stopScreenPinningSafely()
                val rewardAmount = selectedMinutes.coerceIn(1, 25)
                viewModel.earnCatFood(rewardAmount)
                if (sessionParkedThoughts.isNotEmpty()) {
                    showPostFocusReview = true
                }
            }
        }
    }

    // Kısa mola sayacı döngüsü
    LaunchedEffect(isOnBreak, breakSecondsLeft) {
        if (isOnBreak && breakSecondsLeft > 0) {
            delay(1000L)
            breakSecondsLeft -= 1
            if (breakSecondsLeft == 0) {
                isOnBreak = false
                breakOverReminder = true
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onFocusSessionStateChanged(false)
            activity?.stopScreenPinningSafely()
        }
    }

    val totalSeconds = selectedMinutes * 60
    val progress = if (totalSeconds > 0) {
        remainingSeconds.toFloat() / totalSeconds.toFloat()
    } else {
        0f
    }

    val formattedTime = remember(remainingSeconds) {
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val formattedBreakTime = remember(breakSecondsLeft) {
        val mins = breakSecondsLeft / 60
        val secs = breakSecondsLeft % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!initialFocusTitle.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Şu anki adım:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = initialFocusTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        if (gentleRedirectMessage != null && hasStartedSession) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
            ) {
                Text(
                    text = gentleRedirectMessage!!,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        if (breakOverReminder) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Kısa molan tamamlandı",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "Hazır hissediyorsan kaldığın yerden devam edebilirsin, bugünlük yeter dersen oturumu burada kapatabiliriz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                breakOverReminder = false
                                isRunning = true
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Devam Edelim")
                        }
                        TextButton(
                            onClick = {
                                breakOverReminder = false
                                isRunning = false
                                hasStartedSession = false
                                activity?.stopScreenPinningSafely()
                            }
                        ) {
                            Text("Bugünlük Yeter")
                        }
                    }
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
                        text = "Odak Zamanlayıcı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Süreni seç, dikkat dağıtıcıları sessize al. Tamamlanan her dakika kavanoza +1 mama ekler.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!hasStartedSession) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetOptions.forEach { mins ->
                            val selected = selectedMinutes == mins && !isCustomDuration
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        isCustomDuration = false
                                        selectedMinutes = mins
                                        remainingSeconds = mins * 60
                                        isCompleted = false
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.background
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
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$mins dk",
                                        style = MaterialTheme.typography.labelLarge,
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
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                pickerTempMinutes = selectedMinutes
                                showMinutePickerDialog = true
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCustomDuration) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        border = BorderStroke(
                            width = if (isCustomDuration) 2.dp else 1.dp,
                            color = if (isCustomDuration) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isCustomDuration) {
                                        "Seçilen Süre: $selectedMinutes dakika"
                                    } else {
                                        "Kaydırarak dakika ayarla (1 - 120 dk)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Text(
                                text = "Ayarla",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .size(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(190.dp),
                        strokeWidth = 10.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isOnBreak) {
                            Text(
                                text = formattedBreakTime,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Kısa mola",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (hideTimeDisplay && hasStartedSession) {
                            Text(
                                text = "Süre Gizli",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Sadece şu ana odaklan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = when {
                                    isCompleted -> "Tamamlandı (+${selectedMinutes.coerceIn(1, 25)} mama)"
                                    isRunning -> "Odaklanılıyor"
                                    hasStartedSession -> "Duraklatıldı"
                                    else -> "Hazır"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kalan Süreyi Gizle",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Geri sayımı görmeden devam edebilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = hideTimeDisplay,
                            onCheckedChange = { hideTimeDisplay = it }
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (appBlockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = "Uygulama Kalkanı",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasStartedSession) {
                                    "Diğer Uygulamaları Kapat (Aktif)"
                                } else {
                                    "Diğer Uygulamalara Girişi Kapat"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (hasStartedSession) {
                                    "Oturum bitene kadar diğer uygulamalardan nazikçe geri döndürür."
                                } else {
                                    "Başka uygulamaya geçildiğinde Kiri'ye geri döndürür."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = appBlockEnabled,
                            enabled = !hasStartedSession,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    val hasUsage = FocusAppGuard.hasUsageStatsPermission(context)
                                    val hasOverlay = FocusAppGuard.hasOverlayPermission(context)
                                    if (!hasUsage || !hasOverlay) {
                                        showPermissionGuideDialog = true
                                    } else {
                                        appBlockEnabled = true
                                    }
                                } else {
                                    appBlockEnabled = false
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (isOnBreak) {
                                cancelBreakNotification(context)
                                isOnBreak = false
                                isRunning = true
                            } else if (!isRunning) {
                                if (remainingSeconds == 0) {
                                    remainingSeconds = selectedMinutes * 60
                                }
                                isCompleted = false
                                isRunning = true
                                hasStartedSession = true
                                if (appBlockEnabled) {
                                    activity?.startScreenPinningSafely()
                                }
                            } else {
                                isRunning = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = when {
                                isOnBreak -> "Molayı Bitir ve Dön"
                                isRunning -> "Duraklat"
                                isCompleted -> "Tekrar Başlat"
                                hasStartedSession -> "Devam Et"
                                else -> "Başlat"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            cancelBreakNotification(context)
                            isRunning = false
                            isOnBreak = false
                            breakOverReminder = false
                            hasStartedSession = false
                            isCompleted = false
                            gentleRedirectMessage = null
                            remainingSeconds = selectedMinutes * 60
                            activity?.stopScreenPinningSafely()
                            if (sessionParkedThoughts.isNotEmpty()) {
                                showPostFocusReview = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (hasStartedSession) "Oturumu Bitir" else "Sıfırla")
                    }
                }

                if (hasStartedSession) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showParkDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Aklıma Takıldı", maxLines = 1)
                        }

                        if (!isOnBreak) {
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    breakSecondsLeft = 5 * 60
                                    breakOverReminder = false
                                    isOnBreak = true
                                    activity?.stopScreenPinningSafely()
                                    scheduleBreakNotification(context, 5)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Coffee,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("5 Dk Mola Ver", maxLines = 1)
                            }
                        }
                    }
                }

                if (hasStartedSession && appBlockEnabled) {
                    TextButton(
                        onClick = { showEmergencyDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Emergency,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Acil Durum / Temel Uygulamalar",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = { Text("Odak oturumun hala açık") },
            text = {
                Text(
                    text = "Şu an geri dönersen mevcut sayaç ($formattedTime) sıfırlanır. Odağına devam etmek ister misin?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showExitConfirmDialog = false }) {
                    Text("Odağa Devam Et")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        cancelBreakNotification(context)
                        activity?.stopScreenPinningSafely()
                        isRunning = false
                        hasStartedSession = false
                        showExitConfirmDialog = false
                        onExitFocusScreen()
                    }
                ) {
                    Text("Oturumu Kapat ve Çık")
                }
            }
        )
    }

    if (showMinutePickerDialog) {
        AlertDialog(
            onDismissRequest = { showMinutePickerDialog = false },
            title = { Text("Odak Süresini Ayarla (Dakika)") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            NumberPicker(ctx).apply {
                                minValue = 1
                                maxValue = 120
                                value = pickerTempMinutes.coerceIn(1, 120)
                                wrapSelectorWheel = false
                                setFormatter { "$it dk" }
                                setOnValueChangedListener { _, _, newVal ->
                                    pickerTempMinutes = newVal
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 25, 45, 60).forEach { quickMin ->
                            OutlinedButton(
                                onClick = {
                                    pickerTempMinutes = quickMin
                                    isCustomDuration = true
                                    selectedMinutes = quickMin
                                    remainingSeconds = quickMin * 60
                                    isCompleted = false
                                    showMinutePickerDialog = false
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("${quickMin}d", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isCustomDuration = true
                        selectedMinutes = pickerTempMinutes
                        remainingSeconds = pickerTempMinutes * 60
                        isCompleted = false
                        showMinutePickerDialog = false
                    }
                ) {
                    Text("Tamam")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMinutePickerDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showPermissionGuideDialog) {
        val hasUsage = FocusAppGuard.hasUsageStatsPermission(context)
        val hasOverlay = FocusAppGuard.hasOverlayPermission(context)
        AlertDialog(
            onDismissRequest = { showPermissionGuideDialog = false },
            title = { Text("Odak Kalkanı İzinleri") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Odak sırasında başka bir uygulamaya geçtiğinde seni nazikçe Kiri'ye geri döndürebilmem için iki kısa izin gerekiyor:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { FocusAppGuard.openUsageAccessSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasUsage) "1. Kullanım Erişimi (Verildi ✓)" else "1. Kullanım Erişimi İznini Aç")
                    }
                    OutlinedButton(
                        onClick = { FocusAppGuard.openOverlaySettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasOverlay) "2. Üstte Gösterme (Verildi ✓)" else "2. Üstte Gösterme İznini Aç")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionGuideDialog = false
                        if (FocusAppGuard.hasUsageStatsPermission(context) &&
                            FocusAppGuard.hasOverlayPermission(context)
                        ) {
                            appBlockEnabled = true
                        }
                    }
                ) {
                    Text("Kontrol Et ve Aç")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionGuideDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showParkDialog) {
        AlertDialog(
            onDismissRequest = { showParkDialog = false },
            title = { Text("Aklına Takılanı Park Et") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Odağını bozmadan buraya bırakabilirsin; süre bitince bakmak isteyip istemediğini soracağım.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = parkInput,
                        onValueChange = { parkInput = it },
                        placeholder = { Text("Örn: Faturayı kontrol et...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = parkInput.trim()
                        if (clean.isNotEmpty()) {
                            sessionParkedThoughts.add(clean)
                            parkInput = ""
                            showParkDialog = false
                            scope.launch {
                                dao.insertThoughtParkItem(ThoughtParkEntity(text = clean))
                            }
                        }
                    }
                ) {
                    Text("Park Et ve Dön")
                }
            },
            dismissButton = {
                TextButton(onClick = { showParkDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showPostFocusReview) {
        AlertDialog(
            onDismissRequest = { showPostFocusReview = false },
            title = { Text("Odaklanırken aklına şunlar gelmişti") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Şimdi bunlara göz atmak ister misin, yoksa Düşünce Parkı'nda kalsın mı?",
                        style = MaterialTheme.typography.bodySmall
                    )
                    sessionParkedThoughts.forEach { thought ->
                        Text(
                            text = "• $thought",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        sessionParkedThoughts.clear()
                        showPostFocusReview = false
                        onOpenThoughtPark()
                    }
                ) {
                    Text("Düşünce Parkına Git")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        sessionParkedThoughts.clear()
                        showPostFocusReview = false
                    }
                ) {
                    Text("Sonra Bakarım")
                }
            }
        )
    }

    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = { Text("Acil Durum & Temel Araçlar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Acil bir durum olduysa temel uygulamalara geçiş yapabilirsin:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            activity?.stopScreenPinningSafely()
                            showEmergencyDialog = false
                            context.startActivity(Intent(Intent.ACTION_DIAL))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Telefon / Arama Aç")
                    }
                    OutlinedButton(
                        onClick = {
                            activity?.stopScreenPinningSafely()
                            showEmergencyDialog = false
                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Mesajlar Aç")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelBreakNotification(context)
                        activity?.stopScreenPinningSafely()
                        isRunning = false
                        hasStartedSession = false
                        appBlockEnabled = false
                        gentleRedirectMessage = null
                        showEmergencyDialog = false
                    }
                ) {
                    Text("Kalkanı Tamamen Kapat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text("Odağa Dön")
                }
            }
        )
    }
}

private fun scheduleBreakNotification(context: Context, minutes: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, KiriReminderReceiver::class.java).apply {
        putExtra(
            KiriReminderReceiver.EXTRA_NOTE_TEXT,
            "Kısa molan doldu, hazır hissediyorsan kaldığın yerden devam edebiliriz"
        )
        putExtra(KiriReminderReceiver.EXTRA_REMINDER_ID, BREAK_ALARM_REQUEST_CODE)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        BREAK_ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = System.currentTimeMillis() + minutes * 60_000L

    val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else {
        true
    }

    if (canUseExact) {
        val showAppIntent = PendingIntent.getActivity(
            context,
            BREAK_ALARM_REQUEST_CODE + 1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAt, showAppIntent),
            pendingIntent
        )
    } else {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }
}

private fun cancelBreakNotification(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, KiriReminderReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        BREAK_ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pendingIntent != null) {
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}