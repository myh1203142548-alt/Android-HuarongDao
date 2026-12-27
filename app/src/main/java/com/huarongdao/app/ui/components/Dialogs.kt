package com.huarongdao.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.huarongdao.app.model.AppSettings
import com.huarongdao.app.model.ImportMode
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.model.LevelDefinition
import com.huarongdao.app.model.ThemeMode
import com.huarongdao.app.ui.PendingImportPreview
import com.huarongdao.app.ui.screens.formatEpochDateTime
import com.huarongdao.app.ui.theme.LocalHuarongPalette

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}

@Composable
fun VictoryDialog(
    level: LevelDefinition,
    moves: Int,
    elapsedSeconds: Int,
    stars: Int,
    isNewBest: Boolean,
    usedAutoSolve: Boolean,
    hasNextLevel: Boolean,
    onReplay: () -> Unit,
    onBackToLevels: () -> Unit,
    onNextLevel: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateTrigger = true }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.5.dp, palette.accentGold.copy(alpha = 0.7f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "破阵通关！",
                    color = palette.accentCrimson,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "第 ${level.id} 关 · ${level.name}",
                    color = palette.inkSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (idx in 1..3) {
                        val earned = idx <= stars
                        val scale by animateFloatAsState(
                            targetValue = if (animateTrigger && earned) 1.15f else 0.9f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "starScale$idx"
                        )
                        Icon(
                            imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (earned) palette.accentGold else palette.inkSecondary.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(if (idx == 2) 44.dp else 36.dp)
                                .scale(scale)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (moves == level.optimalSteps && !usedAutoSolve) {
                    BadgePill(
                        text = "完美最优解！",
                        bgColor = palette.accentCrimson.copy(alpha = 0.14f),
                        fgColor = palette.accentCrimson
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                } else if (isNewBest) {
                    BadgePill(
                        text = "新纪录！",
                        bgColor = palette.accentGold.copy(alpha = 0.2f),
                        fgColor = palette.accentGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                } else if (usedAutoSolve) {
                    BadgePill(
                        text = "自动演示通关（计 1 星）",
                        bgColor = palette.cardSurfaceAlt,
                        fgColor = palette.inkSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurfaceAlt)
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    VictoryMetric(label = "本局步数", value = "${moves}步")
                    VictoryMetric(label = "最少步数", value = "${level.optimalSteps}步")
                    VictoryMetric(label = "用时", value = formatDuration(elapsedSeconds))
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCrimson,
                            contentColor = Color.White
                        )
                    ) {
                        Text("挑战下一关", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Text("重玩本关", color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                    }
                    OutlinedButton(
                        onClick = onBackToLevels,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Text("返回选关", color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, bgColor: Color, fgColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = fgColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VictoryMetric(label: String, value: String) {
    val palette = LocalHuarongPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = palette.inkSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = palette.inkPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    val palette = LocalHuarongPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "华容道玩法说明",
                    color = palette.inkPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(12.dp))

                RuleParagraph(
                    title = "通关目标",
                    body = "滑动棋盘内的将士棋子，为大块【曹操】（2×2）腾出通道，使其最终到达棋盘底部正中的【华容出口】位置即可通关。"
                )
                RuleParagraph(
                    title = "棋子类型",
                    body = "• 曹操（2×2 红金）：唯一目标棋子。\n• 横将（2×1 翠玉）：如关羽等横置大将。\n• 竖将（1×2 靛蓝）：如张飞、赵云等竖置大将。\n• 小卒（1×1 暖黄）：四名机动小兵。"
                )
                RuleParagraph(
                    title = "操控方式",
                    body = "• 按住任意棋子即可沿着空位连续滑动（支持直滑两格与小卒拐弯）。\n• 也可轻点棋子：仅有一个方向可走时自动滑行；有多个方向时，再点击高亮的目标空位即可移动。"
                )
                RuleParagraph(
                    title = "计步规则（经典规则）",
                    body = "连续移动同一枚棋子多格（或折返调整）只记作 1 步；若将其推回本步起点，则自动取消该步。所有关卡均内置离线最优解算法，可随时查看【提示】或开启【演示】。"
                )
                RuleParagraph(
                    title = "星级评定",
                    body = "接近或达到最少最优步数获 ★★★；中等步数获 ★★☆；完成或使用自动演示获 ★☆☆。"
                )

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentCrimson,
                        contentColor = Color.White
                    )
                ) {
                    Text("明白了", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RuleParagraph(title: String, body: String) {
    val palette = LocalHuarongPalette.current
    Text(
        text = title,
        color = palette.accentCrimson,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
        text = body,
        color = palette.inkPrimary,
        fontSize = 13.sp,
        lineHeight = 19.sp
    )
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onOpenBackupCenter: () -> Unit,
    onRequestResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "游戏设置",
                    color = palette.inkPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(14.dp))

                SettingSwitchRow(
                    title = "木块音效",
                    subtitle = "离线合成木块碰撞与通关古音",
                    checked = settings.soundEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) }
                )

                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.6f))

                SettingSwitchRow(
                    title = "触感反馈",
                    subtitle = "棋子落格时给予轻柔震动反馈",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) }
                )

                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "界面主题",
                    color = palette.inkPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) palette.accentCrimson else palette.cardSurfaceAlt
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.accentCrimson else palette.cardBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onUpdateSettings(settings.copy(themeMode = mode)) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) Color.White else palette.inkPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onOpenBackupCenter,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentGold,
                        contentColor = Color(0xFF2B1D14)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("对战数据与换机备份", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onRequestResetProgress,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accentCrimson.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "清除全部通关纪录",
                        color = palette.accentCrimson,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cardSurfaceAlt,
                        contentColor = palette.inkPrimary
                    )
                ) {
                    Text("完成", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalHuarongPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.inkPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = palette.inkSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accentCrimson
            )
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String = "取消",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    color = palette.inkSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(dismissText, color = palette.inkSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDestructive) palette.accentCrimson else palette.accentGold,
                            contentColor = Color.White
                        )
                    ) {
                        Text(confirmText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ImportCodeDialog(
    onPasteFromClipboard: () -> String,
    onValidateAndPreview: (String) -> String?,
    onDismiss: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    var text by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "粘贴存档码导入",
                    color = palette.inkPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "支持粘贴以 HRD1: 开头的存档码或完整 JSON 存档文本。",
                    color = palette.inkSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        errorMsg = null
                    },
                    placeholder = {
                        Text(
                            text = "HRD1:...",
                            color = palette.inkSecondary.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentCrimson,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        val pasted = onPasteFromClipboard()
                        if (pasted.isBlank()) {
                            errorMsg = "剪贴板为空，请先复制存档码。"
                        } else {
                            text = pasted
                            errorMsg = null
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("从剪贴板粘贴", color = palette.inkPrimary, fontSize = 13.sp)
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMsg!!,
                        color = palette.accentCrimson,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = palette.inkSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val err = onValidateAndPreview(text)
                            if (err != null) {
                                errorMsg = err
                            } else {
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentCrimson,
                            contentColor = Color.White
                        )
                    ) {
                        Text("解析并预览", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ImportPreviewDialog(
    preview: PendingImportPreview,
    onConfirm: (ImportMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    val totalLevels = LevelCatalog.levels.size
    val cleared = preview.data.progressMap.values.count { it.cleared }
    val stars = preview.data.progressMap.values.sumOf { it.stars }
    val recordCount = preview.data.battleHistory.size
    val hasSession = preview.data.savedSession != null

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.5.dp, palette.accentGold.copy(alpha = 0.75f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "确认恢复对战数据",
                    color = palette.inkPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "来源：${preview.sourceLabel} · 导出于 ${formatEpochDateTime(preview.exportedAtEpochMs)}",
                    color = palette.inkSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardSurfaceAlt)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewSummaryRow("已破关卡", "$cleared / $totalLevels 关")
                    PreviewSummaryRow("累计星数", "★ $stars / ${totalLevels * 3}")
                    PreviewSummaryRow("对局战绩", "$recordCount 条")
                    PreviewSummaryRow(
                        "未完棋局",
                        if (hasSession) "第 ${preview.data.savedSession!!.levelId} 关（${preview.data.savedSession.moves} 步）" else "无"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "「智能合并」保留双方最佳成绩与全部战绩（自动去重）；「完全覆盖」将用备份内容替换本地全部数据与设置。",
                    color = palette.inkSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onConfirm(ImportMode.MERGE) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentCrimson,
                        contentColor = Color.White
                    )
                ) {
                    Text("智能合并（推荐）", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onConfirm(ImportMode.OVERWRITE) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accentCrimson.copy(alpha = 0.55f))
                ) {
                    Text("完全覆盖本地", color = palette.accentCrimson, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("取消", color = palette.inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun PreviewSummaryRow(label: String, value: String) {
    val palette = LocalHuarongPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = palette.inkSecondary, fontSize = 13.sp)
        Text(
            text = value,
            color = palette.inkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
