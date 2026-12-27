package com.huarongdao.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huarongdao.app.model.DifficultyTier
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.model.LevelDefinition
import com.huarongdao.app.model.LevelProgress
import com.huarongdao.app.model.SavedSession
import com.huarongdao.app.ui.components.MiniBoardPreview
import com.huarongdao.app.ui.components.formatDuration
import com.huarongdao.app.ui.theme.LocalHuarongPalette

@Composable
fun LevelSelectScreen(
    selectedTier: DifficultyTier?,
    progressMap: Map<Int, LevelProgress>,
    savedSession: SavedSession?,
    onSelectTier: (DifficultyTier?) -> Unit,
    onOpenLevel: (levelId: Int, resumeSaved: Boolean) -> Unit,
    onOpenRules: () -> Unit,
    onOpenDataCenter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    val allLevels = LevelCatalog.levels
    val filteredLevels = if (selectedTier == null) {
        allLevels
    } else {
        allLevels.filter { it.tier == selectedTier }
    }

    val totalStars = progressMap.values.sumOf { it.stars }
    val maxStars = allLevels.size * 3
    val clearedCount = progressMap.values.count { it.cleared }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "三国华容道",
                    color = palette.inkPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderStatChip(
                        icon = true,
                        text = "$totalStars / $maxStars"
                    )
                    HeaderStatChip(
                        icon = false,
                        text = "已破 $clearedCount / ${allLevels.size} 关"
                    )
                }
            }

            IconButton(
                onClick = onOpenDataCenter,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.cardSurface.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = "战绩与存档",
                    tint = palette.inkPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onOpenRules,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.cardSurface.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "玩法说明",
                    tint = palette.inkPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.cardSurface.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "设置",
                    tint = palette.inkPrimary
                )
            }
        }

        // Difficulty Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                TierFilterChip(
                    label = "全部 (${allLevels.size})",
                    selected = selectedTier == null,
                    onClick = { onSelectTier(null) }
                )
            }
            items(DifficultyTier.entries) { tier ->
                val count = allLevels.count { it.tier == tier }
                TierFilterChip(
                    label = "${tier.title} ($count)",
                    selected = selectedTier == tier,
                    onClick = { onSelectTier(tier) }
                )
            }
        }

        // Grid of Levels (with optional Resume Session banner spanning full width)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (savedSession != null) {
                val savedLevel = LevelCatalog.getById(savedSession.levelId)
                item(span = { GridItemSpan(2) }) {
                    ResumeSessionBanner(
                        level = savedLevel,
                        session = savedSession,
                        onResume = { onOpenLevel(savedLevel.id, true) }
                    )
                }
            }

            items(filteredLevels, key = { it.id }) { level ->
                LevelCard(
                    level = level,
                    progress = progressMap[level.id],
                    hasSaved = savedSession?.levelId == level.id,
                    onClick = {
                        val resume = savedSession?.levelId == level.id
                        onOpenLevel(level.id, resume)
                    }
                )
            }
        }
    }
}

@Composable
private fun HeaderStatChip(icon: Boolean, text: String) {
    val palette = LocalHuarongPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = palette.accentGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = palette.inkPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TierFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCrimson else palette.cardSurface)
            .border(
                width = 1.dp,
                color = if (selected) palette.accentCrimson else palette.cardBorder,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else palette.inkPrimary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ResumeSessionBanner(
    level: LevelDefinition,
    session: SavedSession,
    onResume: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.5.dp, palette.accentGold.copy(alpha = 0.8f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onResume)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniBoardPreview(
                pieces = session.pieces,
                modifier = Modifier
                    .width(46.dp)
                    .aspectRatio(0.8f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "继续未完棋局",
                    color = palette.accentCrimson,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "第 ${level.id} 关 · ${level.name}",
                    color = palette.inkPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "已走 ${session.moves} 步 · 用时 ${formatDuration(session.elapsedSeconds)}",
                    color = palette.inkSecondary,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = onResume,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentCrimson,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text("继续", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: LevelDefinition,
    progress: LevelProgress?,
    hasSaved: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    val (tierBg, tierFg) = palette.tierColors(level.tier)
    val stars = progress?.stars ?: 0
    val cleared = progress?.cleared == true

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(
            width = if (cleared) 1.2.dp else 1.dp,
            color = if (cleared) palette.accentGold.copy(alpha = 0.65f) else palette.cardBorder
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "%02d".format(level.id),
                    color = palette.inkSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tierBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = level.tier.title,
                        color = tierFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniBoardPreview(
                    pieces = level.pieces,
                    modifier = Modifier
                        .width(56.dp)
                        .aspectRatio(0.8f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = level.name,
                        color = palette.inkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "最优 ${level.optimalSteps} 步",
                        color = palette.inkSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = when {
                            progress?.bestMoves != null -> "最佳 ${progress.bestMoves} 步"
                            cleared -> "演示通关"
                            hasSaved -> "进行中"
                            else -> "待破阵"
                        },
                        color = when {
                            progress?.bestMoves != null -> palette.accentCrimson
                            hasSaved -> palette.accentGold
                            else -> palette.inkSecondary.copy(alpha = 0.75f)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..3) {
                    Icon(
                        imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (i <= stars) palette.accentGold else palette.inkSecondary.copy(alpha = 0.30f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                }
            }
        }
    }
}
