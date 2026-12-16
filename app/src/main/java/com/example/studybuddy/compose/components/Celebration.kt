package com.example.studybuddy.compose.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.studybuddy.R
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.game.GameEvent
import com.example.studybuddy.game.GameUi
import com.example.studybuddy.game.GamificationStore

/**
 * Escucha los eventos de juego mientras la app está en primer plano:
 * solo XP → snackbar breve; logro o subida de nivel → tarjeta animada con confeti y vibración.
 */
@Composable
fun CelebrationHost(snackbar: SnackbarHostState) {
    val resources = LocalResources.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val haptics = rememberHaptics()
    var current by remember { mutableStateOf<GameEvent?>(null) }
    var confetti by remember { mutableIntStateOf(0) }
    val colors = AppTheme.colors
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            GamificationStore.events.collect { event ->
                if (event.isEmpty) return@collect
                if (event.unlocked.isEmpty() && event.newLevel == null) {
                    haptics.tick()
                    snackbar.showSnackbar("✨ " + resources.getString(R.string.game_xp_gained, event.xpGained), duration = SnackbarDuration.Short)
                } else {
                    haptics.celebrate()
                    confetti++
                    current = event
                }
            }
        }
    }

    ConfettiOverlay(confetti, Modifier.fillMaxSize(), listOf(scheme.primary, scheme.secondary, colors.xp, colors.success, colors.info))
    current?.let { CelebrationDialog(it) { current = null } }
}

@Composable
fun CelebrationDialog(event: GameEvent, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) { CelebrationCard(event, onDismiss) }
}

@Composable
fun CelebrationCard(event: GameEvent, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val inspection = LocalInspectionMode.current
    var shown by remember { mutableStateOf(inspection) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(
        if (shown) 1f else 0.3f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "pop"
    )
    val level = event.newLevel
    val first = event.unlocked.firstOrNull()
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().scale(0.85f + 0.15f * pop)
    ) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(112.dp).scale(pop).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroCenter, colors.heroEnd))),
                contentAlignment = Alignment.Center
            ) {
                if (first != null) Text(first.emoji, fontSize = 52.sp)
                else Text("$level", fontSize = 48.sp, fontWeight = FontWeight.Black, color = colors.xp)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(if (first != null) R.string.game_achievement_unlocked_title else R.string.game_level_up_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            event.unlocked.forEach { a ->
                Text(GameUi.title(context, a), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(
                    GameUi.description(context, a),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.clip(CircleShape).background(colors.xp.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.game_achievement_reward, a.xpReward), color = colors.streak, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
            if (level != null) {
                Text(
                    stringResource(R.string.game_level_up_message, level, GameUi.rankName(context, level)),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Button(onClick = onDismiss, modifier = Modifier.width(180.dp)) {
                    Text(stringResource(R.string.game_awesome), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
