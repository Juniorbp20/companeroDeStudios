package com.example.studybuddy.compose.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.HeroCard
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.game.Achievement
import com.example.studybuddy.game.GameStats
import com.example.studybuddy.game.GameUi
import com.example.studybuddy.game.GamificationEngine
import com.example.studybuddy.game.GamificationStore

@Composable
fun AchievementsRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val stats by GamificationStore.stats.collectAsState()
    AchievementsScreen(stats ?: GamificationStore.getStats(context), GamificationStore.unlockedIds(context), onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(stats: GameStats, unlocked: Set<String>, onBack: () -> Unit) {
    val items = GamificationEngine.ACHIEVEMENTS.sortedWith(
        compareByDescending<Achievement> { it.id in unlocked }.thenByDescending { it.progress(stats).toFloat() / it.target }
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.game_achievements_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                Column {
                    HeroCard(stats)
                    Text(
                        if (stats.currentStreak == 0) stringResource(R.string.game_streak_zero)
                        else stringResource(R.string.game_best_streak, stats.bestStreak),
                        color = AppTheme.colors.streak,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        stringResource(R.string.game_achievements_count, unlocked.size.coerceAtMost(items.size), items.size),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            items(items, key = { it.id }) { a -> Badge(a, stats, a.id in unlocked) }
        }
    }
}

@Composable
private fun Badge(a: Achievement, stats: GameStats, unlocked: Boolean) {
    val context = LocalContext.current
    val progress by animateFloatAsState(
        a.progress(stats) / a.target.toFloat(),
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "badge"
    )
    Card(
        modifier = Modifier.alpha(if (unlocked) 1f else 0.7f),
        shape = MaterialTheme.shapes.large,
        border = if (unlocked) BorderStroke(2.dp, AppTheme.colors.xp) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(a.emoji, fontSize = 40.sp)
            Text(GameUi.title(context, a), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            Text(
                GameUi.description(context, a), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 2
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = if (unlocked) AppTheme.colors.xp else MaterialTheme.colorScheme.primary,
                strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {}
            )
            Text(
                (if (unlocked) stringResource(R.string.game_unlocked) else stringResource(R.string.game_achievement_progress, a.progress(stats), a.target)) +
                    " · " + stringResource(R.string.game_achievement_reward, a.xpReward),
                style = MaterialTheme.typography.labelMedium,
                color = if (unlocked) AppTheme.colors.streak else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
