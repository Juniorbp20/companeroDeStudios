package com.example.studybuddy.compose.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.appChipColors
import com.example.studybuddy.compose.components.rememberHaptics
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.subjects.SubjectViewModel
import com.example.studybuddy.util.OnboardingPrefs
import com.example.studybuddy.util.StudyGoalManager
import kotlinx.coroutines.launch
import java.util.Locale

private const val PAGES = 3
val GOAL_OPTIONS = listOf(0.5f, 1f, 2f, 3f, 4f)

@Composable
fun OnboardingRoute(onFinish: () -> Unit, subjectVm: SubjectViewModel = viewModel()) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var goal by rememberSaveable { mutableFloatStateOf(StudyGoalManager.getTargetHours(context)) }
    var subjectName by rememberSaveable { mutableStateOf("") }
    var subjectColor by rememberSaveable { mutableIntStateOf(CategoryEntity.CUSTOM_COLORS.first()) }
    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    fun granted() = !needsPermission ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    var notificationsOn by rememberSaveable { mutableStateOf(granted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notificationsOn = ok
        if (ok) haptics.confirm()
    }

    fun finish() {
        StudyGoalManager.setTargetHours(context, goal)
        if (subjectName.isNotBlank()) subjectVm.addSubject(subjectName.trim(), subjectColor, "ic_cat_book")
        OnboardingPrefs.setDone(context)
        haptics.celebrate()
        onFinish()
    }

    OnboardingScreen(
        pager = rememberPagerState { PAGES },
        goal = goal, onGoal = { goal = it; haptics.tick() },
        subjectName = subjectName, onSubjectName = { subjectName = it },
        subjectColor = subjectColor, onSubjectColor = { subjectColor = it; haptics.tick() },
        notificationsOn = notificationsOn,
        onRequestNotifications = {
            if (needsPermission) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else notificationsOn = true
        },
        onFinish = ::finish
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    pager: PagerState,
    goal: Float,
    onGoal: (Float) -> Unit,
    subjectName: String,
    onSubjectName: (String) -> Unit,
    subjectColor: Int,
    onSubjectColor: (Int) -> Unit,
    notificationsOn: Boolean,
    onRequestNotifications: () -> Unit,
    onFinish: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val colors = AppTheme.colors
    val accent by animateColorAsState(
        when (pager.currentPage) {
            0 -> MaterialTheme.colorScheme.primary
            1 -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.tertiary
        }, label = "accent"
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
        )
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                if (pager.currentPage < PAGES - 1) {
                    TextButton(onClick = onFinish) { Text(stringResource(R.string.onboarding_skip)) }
                } else Spacer(Modifier.height(48.dp))
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val active = pager.currentPage == page
                    val scale by animateFloatAsState(
                        if (active) 1f else 0.6f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "emoji"
                    )
                    Box(
                        Modifier.size(132.dp).scale(scale).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroCenter, colors.heroEnd))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(listOf("🎯", "📚", "🔔")[page], fontSize = 60.sp)
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(
                        stringResource(listOf(R.string.onboarding_goal_title, R.string.onboarding_subject_title, R.string.onboarding_notif_title)[page]),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(listOf(R.string.onboarding_goal_desc, R.string.onboarding_subject_desc, R.string.onboarding_notif_desc)[page]),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(28.dp))
                    when (page) {
                        0 -> FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GOAL_OPTIONS.forEach { h ->
                                FilterChip(
                                    selected = kotlin.math.abs(goal - h) < 0.01f,
                                    onClick = { onGoal(h) },
                                    label = {
                                        Text(
                                            if (h < 1f) "${(h * 60).toInt()} min" else String.format(Locale.getDefault(), "%.0f h", h),
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                        )
                                    },
                                    colors = appChipColors()
                                )
                            }
                        }
                        1 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OutlinedTextField(
                                value = subjectName, onValueChange = onSubjectName,
                                label = { Text(stringResource(R.string.subject_name_hint)) },
                                singleLine = true, modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(16.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CategoryEntity.CUSTOM_COLORS.forEach { c ->
                                    val size by animateDpAsState(if (c == subjectColor) 42.dp else 34.dp, label = "dot")
                                    Box(
                                        Modifier.size(size).clip(CircleShape).background(Color(c))
                                            .border(if (c == subjectColor) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            .clickable { onSubjectColor(c) }
                                    )
                                }
                            }
                        }
                        else -> if (notificationsOn) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = colors.success)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.onboarding_notif_on), style = MaterialTheme.typography.titleMedium, color = colors.success)
                            }
                        } else {
                            FilledTonalButton(onClick = onRequestNotifications) {
                                Icon(Icons.Rounded.NotificationsActive, null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.onboarding_notif_allow))
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(PAGES) { i ->
                        val w by animateDpAsState(
                            if (pager.currentPage == i) 28.dp else 8.dp,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "dot"
                        )
                        Box(
                            Modifier.height(8.dp).width(w).clip(CircleShape)
                                .background(if (pager.currentPage == i) accent else MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
                val last = pager.currentPage == PAGES - 1
                Button(
                    onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    Text(
                        stringResource(if (last) R.string.onboarding_start else R.string.onboarding_next),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
