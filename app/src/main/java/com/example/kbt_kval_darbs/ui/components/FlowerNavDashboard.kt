package com.example.kbt_kval_darbs.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.ui.theme.CenterSprout
import com.example.kbt_kval_darbs.ui.theme.LeafGreen
import com.example.kbt_kval_darbs.ui.theme.PetalEntries
import com.example.kbt_kval_darbs.ui.theme.PetalFinish
import com.example.kbt_kval_darbs.ui.theme.PetalNewEntry
import com.example.kbt_kval_darbs.ui.theme.PetalSettings

private val SettingsButtonSize = 56.dp

@Composable
fun FlowerNavDashboard(
    availableHeight: Dp,
    modifier: Modifier = Modifier,
    onNewEntryClick: () -> Unit,
    onFinishEntriesClick: () -> Unit,
    onEntriesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onStatisticsClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        val petalGap = 8.dp
        val placeGearBetweenPetals = maxWidth >= 304.dp && LocalDensity.current.fontScale <= 1.25f
        val extraSettingsHeight = if (placeGearBetweenPetals) 0.dp else SettingsButtonSize + petalGap
        val petalHeight = ((availableHeight - extraSettingsHeight) * 0.23f).coerceIn(92.dp, 184.dp)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.flower_title),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium
                )
                Icon(
                    painterResource(R.drawable.ic_flower_mark),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = LeafGreen
                )
            }
            Petal(
                Modifier.fillMaxWidth(0.57f), R.drawable.ic_add_note_google, R.string.nav_new_entry,
                PetalNewEntry, Color(0xFF392579), onNewEntryClick,
                minHeight = petalHeight,
                shape = RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomEnd = 38.dp, bottomStart = 38.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = petalGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!placeGearBetweenPetals) {
                    FlowerSettings(onSettingsClick)
                    Spacer(Modifier.height(petalGap))
                }
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(petalGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Petal(
                        Modifier.weight(1f).fillMaxHeight(), R.drawable.ic_book_google, R.string.nav_entries,
                        PetalEntries, Color(0xFF174B30), onEntriesClick,
                        minHeight = petalHeight, titleMinLines = 2,
                        shape = RoundedCornerShape(topStart = 48.dp, topEnd = 26.dp, bottomStart = 48.dp, bottomEnd = 26.dp)
                    )
                    if (placeGearBetweenPetals) FlowerSettings(onSettingsClick)
                    Petal(
                        Modifier.weight(1f).fillMaxHeight(), R.drawable.ic_check_circle, R.string.nav_finish_entries,
                        PetalFinish, Color(0xFF17456C), onFinishEntriesClick,
                        minHeight = petalHeight, titleMinLines = 2,
                        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 48.dp, bottomStart = 26.dp, bottomEnd = 48.dp)
                    )
                }
            }
            val leafOverlap = 24.dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(-leafOverlap)
            ) {
                Petal(
                    Modifier.fillMaxWidth(0.55f).zIndex(1f), R.drawable.ic_line_graph, R.string.nav_stats,
                    PetalSettings, Color(0xFF78253E), onStatisticsClick,
                    minHeight = petalHeight * 0.85f,
                    shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomStart = 62.dp, bottomEnd = 62.dp)
                )
                FlowerStem(height = (petalHeight * 0.50f).coerceAtLeast(70.dp) + leafOverlap)
            }
        }
    }
}

@Composable
private fun FlowerSettings(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(SettingsButtonSize),
        color = CenterSprout,
        contentColor = Color(0xFF624018),
        shape = CircleShape
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_settings_google),
                contentDescription = stringResource(R.string.nav_settings),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun Petal(
    modifier: Modifier, icon: Int, title: Int, background: Color,
    foreground: Color, onClick: () -> Unit,
    minHeight: Dp,
    titleMinLines: Int = 1,
    shape: RoundedCornerShape
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = background, contentColor = foreground)
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
        ) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                minLines = titleMinLines
            )
        }
    }
}

@Composable
private fun FlowerStem(height: Dp) {
    Spacer(
        Modifier.fillMaxWidth(0.94f).height(height).drawWithCache {
            val center = size.width / 2
            val height = size.height
            val leafSpan = center * 0.98f
            val junction = height * 0.98f
            val tipHeight = height * 0.04f
            val stemHalfWidth = 2.5.dp.toPx()
            val stemJoin = height * 0.89f

            val silhouette = Path().apply {
                moveTo(center - stemHalfWidth, 0f)
                lineTo(center - stemHalfWidth, stemJoin)
                cubicTo(
                    center - leafSpan * 0.16f, height * 0.43f,
                    center - leafSpan * 0.55f, height * 0.07f,
                    center - leafSpan, tipHeight
                )
                cubicTo(
                    center - leafSpan * 0.94f, height * 0.46f,
                    center - leafSpan * 0.40f, height * 0.62f,
                    center, junction
                )
                cubicTo(
                    center + leafSpan * 0.40f, height * 0.62f,
                    center + leafSpan * 0.94f, height * 0.46f,
                    center + leafSpan, tipHeight
                )
                cubicTo(
                    center + leafSpan * 0.55f, height * 0.07f,
                    center + leafSpan * 0.16f, height * 0.43f,
                    center + stemHalfWidth, stemJoin
                )
                lineTo(center + stemHalfWidth, 0f)
                close()
            }
            val veins = Path().apply {
                for (direction in listOf(-1f, 1f)) {
                    val span = leafSpan * direction
                    moveTo(center + span * 0.91f, height * 0.13f)
                    quadraticTo(
                        center + span * 0.42f, height * 0.33f,
                        center + span * 0.04f, height * 0.88f
                    )
                }
            }

            onDrawBehind {
                drawPath(silhouette, LeafGreen)
                drawPath(veins, Color.Black.copy(alpha = 0.15f), style = Stroke(width = 1.dp.toPx()))
            }
        }
    )
}
