package com.example.kiri.ui.tools

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.data.local.KiriDatabase
import com.example.kiri.ui.KiriViewModel

private enum class KiriToolItem(
    val code: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    TASK_BREAKDOWN(
        code = "TINY_STEP",
        title = "Görev Böl",
        subtitle = "Büyük işleri küçük adımlara ayırıp sırayla ilerle",
        icon = Icons.Rounded.PlayArrow
    ),
    FOCUS_TIMER(
        code = "SHORT_TIMER",
        title = "Odaklan",
        subtitle = "Süreni seç, dikkat dağıtıcıları sessize al",
        icon = Icons.Rounded.Timer
    ),
    DECISION_WHEEL(
        code = "DECIDE_FOR_ME",
        title = "Karar Çarkı",
        subtitle = "Kararsız kaldığında seçimi çarka bırak",
        icon = Icons.Rounded.Explore
    ),
    THOUGHT_PARK(
        code = "BRAIN_DUMP",
        title = "Düşünce Parkı",
        subtitle = "Aklına takılanları buraya bırak, zihnin rahatlasın",
        icon = Icons.Rounded.Psychology
    ),
    CALM_AND_GROUND(
        code = "GENTLE_CALM",
        title = "Sakinleş & Topraklan",
        subtitle = "Nefes egzersizi ve duyusal odaklanma",
        icon = Icons.Rounded.Spa
    ),
    GENERAL_REPORTS(
        code = "REPORTS",
        title = "Genel Raporlar",
        subtitle = "Günlük, haftalık ve aylık ritim özetin",
        icon = Icons.Rounded.BarChart
    );

    companion object {
        fun fromStyleCode(code: String?): KiriToolItem? = when (code) {
            "TINY_STEP" -> TASK_BREAKDOWN
            "SHORT_TIMER" -> FOCUS_TIMER
            "DECIDE_FOR_ME" -> DECISION_WHEEL
            "BRAIN_DUMP" -> THOUGHT_PARK
            "GENTLE_CALM" -> CALM_AND_GROUND
            "REPORTS" -> GENERAL_REPORTS
            else -> null
        }
    }
}

@Composable
fun ToolsScreen(
    initialToolCode: String? = null,
    onToolOpened: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: KiriViewModel = viewModel()
) {
    val context = LocalContext.current
    val dao = remember { KiriDatabase.getInstance(context.applicationContext).kiriDao() }

    var activeTool by remember { mutableStateOf<KiriToolItem?>(null) }
    var focusTaskLabel by remember { mutableStateOf<String?>(null) }
    var isFocusLocked by remember { mutableStateOf(false) }

    LaunchedEffect(initialToolCode) {
        val target = KiriToolItem.fromStyleCode(initialToolCode)
        if (target != null) {
            activeTool = target
            onToolOpened()
        }
    }

    if (activeTool != null) {
        if (activeTool != KiriToolItem.FOCUS_TIMER) {
            BackHandler {
                activeTool = null
                focusTaskLabel = null
                isFocusLocked = false
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Odak oturumu aktifken uygulama içi geri okunu gizle
                if (!(activeTool == KiriToolItem.FOCUS_TIMER && isFocusLocked)) {
                    IconButton(onClick = {
                        activeTool = null
                        focusTaskLabel = null
                        isFocusLocked = false
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Araçlara Dön"
                        )
                    }
                }
                Column {
                    Text(
                        text = activeTool!!.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (activeTool == KiriToolItem.FOCUS_TIMER && isFocusLocked) {
                            "Oturum devam ediyor, bitirmek için alttaki butonu kullanabilirsin"
                        } else {
                            "Tüm araçlara dönmek için geri dokunabilirsin"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when (activeTool!!) {
                KiriToolItem.TASK_BREAKDOWN -> TaskBreakdownSection(
                    dao = dao,
                    onFocusOnTask = { selectedTaskTitle ->
                        focusTaskLabel = selectedTaskTitle
                        activeTool = KiriToolItem.FOCUS_TIMER
                    }
                )
                KiriToolItem.FOCUS_TIMER -> FocusTimerSection(
                    dao = dao,
                    initialFocusTitle = focusTaskLabel,
                    viewModel = viewModel,
                    onOpenThoughtPark = {
                        isFocusLocked = false
                        activeTool = KiriToolItem.THOUGHT_PARK
                    },
                    onExitFocusScreen = {
                        isFocusLocked = false
                        activeTool = null
                        focusTaskLabel = null
                    },
                    onFocusSessionStateChanged = { active ->
                        isFocusLocked = active
                    }
                )
                KiriToolItem.DECISION_WHEEL -> DecisionWheelSection(viewModel = viewModel)
                KiriToolItem.THOUGHT_PARK -> ThoughtParkSection(
                    dao = dao,
                    viewModel = viewModel,
                    onOpenTaskBreakdown = { activeTool = KiriToolItem.TASK_BREAKDOWN }
                )
                KiriToolItem.CALM_AND_GROUND -> CalmAndGroundSection(viewModel = viewModel)
                KiriToolItem.GENERAL_REPORTS -> GeneralReportsSection(
                    dao = dao,
                    viewModel = viewModel
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Araçlar",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Şu an hangisi iyi gelecekse onu seçebilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            KiriToolItem.entries.forEach { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.recordToolUsage(item.code)
                            focusTaskLabel = null
                            isFocusLocked = false
                            activeTool = item
                        },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}