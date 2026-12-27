package com.huarongdao.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.huarongdao.app.engine.BoardEngine
import com.huarongdao.app.model.Direction
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.MoveStep
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import com.huarongdao.app.ui.theme.LocalHuarongPalette
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun HuarongBoard(
    levelId: Int,
    boardVersion: Int,
    pieces: List<Piece>,
    selectedPieceId: String?,
    hintMove: MoveStep?,
    hintPieceId: String?,
    isWon: Boolean,
    isAutoSolving: Boolean,
    hapticsEnabled: Boolean,
    onStepMove: (pieceId: String, from: GridPos, to: GridPos) -> Unit,
    onPieceTap: (pieceId: String) -> Unit,
    onTargetCellTap: (GridPos) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHuarongPalette.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val frameSidePx = with(density) { 14.dp.toPx() }
        val bottomApronPx = with(density) { 34.dp.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        val rawCellPx = minOf(
            (maxW - frameSidePx * 2f) / BoardEngine.COLS,
            (maxH - frameSidePx - bottomApronPx) / BoardEngine.ROWS
        ).coerceAtLeast(24f)
        val cellSizePx = floor(rawCellPx)
        val gridWidthPx = cellSizePx * BoardEngine.COLS
        val gridHeightPx = cellSizePx * BoardEngine.ROWS

        val frameWidthDp = with(density) { (gridWidthPx + frameSidePx * 2f).toDp() }
        val frameHeightDp = with(density) { (gridHeightPx + frameSidePx + bottomApronPx).toDp() }
        val gridWidthDp = with(density) { gridWidthPx.toDp() }
        val gridHeightDp = with(density) { gridHeightPx.toDp() }
        val frameSideDp = with(density) { frameSidePx.toDp() }

        val pulseTransition = rememberInfiniteTransition(label = "boardPulse")
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )

        Box(modifier = Modifier.size(frameWidthDp, frameHeightDp)) {
            // 1. Sculpted Wooden Frame + Exit Gate + Recessed Grid Well
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frameR = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                val wellLeft = frameSidePx
                val wellTop = frameSidePx

                // Drop shadow under frame
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.25f),
                    topLeft = Offset(2.dp.toPx(), 5.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 3.dp.toPx()),
                    cornerRadius = frameR
                )

                // Main rosewood frame
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(palette.boardFrameTop, palette.boardFrameBottom)
                    ),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = frameR
                )

                // Carved outer rim highlight
                drawRoundRect(
                    color = palette.boardFrameTrim.copy(alpha = 0.65f),
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Corner brass studs
                val studInset = frameSidePx * 0.65f
                val studR = 2.6.dp.toPx()
                listOf(
                    Offset(studInset, studInset),
                    Offset(size.width - studInset, studInset),
                    Offset(studInset, size.height - studInset),
                    Offset(size.width - studInset, size.height - studInset)
                ).forEach { center ->
                    drawCircle(color = palette.accentGold.copy(alpha = 0.8f), radius = studR, center = center)
                }

                // Recessed inner board well
                drawRoundRect(
                    color = palette.boardWell,
                    topLeft = Offset(wellLeft, wellTop),
                    size = Size(gridWidthPx, gridHeightPx),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Bottom-center Exit Gate cutout (cols 1..3)
                val gateLeft = wellLeft + cellSizePx
                val gateWidth = cellSizePx * 2f
                val gateTop = wellTop + gridHeightPx
                val gateHeight = bottomApronPx

                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.boardWell,
                            palette.accentGold.copy(alpha = 0.22f)
                        ),
                        startY = gateTop,
                        endY = gateTop + gateHeight
                    ),
                    topLeft = Offset(gateLeft, gateTop - 2.dp.toPx()),
                    size = Size(gateWidth, gateHeight + 2.dp.toPx())
                )

                // Golden threshold trim on gate sides
                drawLine(
                    color = palette.accentGold.copy(alpha = 0.75f),
                    start = Offset(gateLeft, gateTop),
                    end = Offset(gateLeft, size.height - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    color = palette.accentGold.copy(alpha = 0.75f),
                    start = Offset(gateLeft + gateWidth, gateTop),
                    end = Offset(gateLeft + gateWidth, size.height - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )

                // Glowing gate threshold arrow indicator
                val gateCenterX = gateLeft + gateWidth / 2f
                val arrowY = gateTop + gateHeight * 0.76f
                val chevron = Path().apply {
                    moveTo(gateCenterX - 10.dp.toPx(), arrowY - 4.dp.toPx())
                    lineTo(gateCenterX, arrowY + 4.dp.toPx())
                    lineTo(gateCenterX + 10.dp.toPx(), arrowY - 4.dp.toPx())
                }
                drawPath(
                    path = chevron,
                    color = palette.accentGold.copy(alpha = pulseAlpha),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Subtle grid grooves inside the well
                for (c in 1 until BoardEngine.COLS) {
                    val x = wellLeft + c * cellSizePx
                    drawLine(
                        color = palette.boardGroove,
                        start = Offset(x, wellTop + 4.dp.toPx()),
                        end = Offset(x, wellTop + gridHeightPx - 4.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                for (r in 1 until BoardEngine.ROWS) {
                    val y = wellTop + r * cellSizePx
                    drawLine(
                        color = palette.boardGroove,
                        start = Offset(wellLeft + 4.dp.toPx(), y),
                        end = Offset(wellLeft + gridWidthPx - 4.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Exit Zone subtle golden corner markers at (1, 3)-(2, 4)
                val goalRectLeft = wellLeft + cellSizePx + 4.dp.toPx()
                val goalRectTop = wellTop + 3f * cellSizePx + 4.dp.toPx()
                val goalRectW = cellSizePx * 2f - 8.dp.toPx()
                val goalRectH = cellSizePx * 2f - 8.dp.toPx()
                drawRoundRect(
                    color = palette.accentGold.copy(alpha = 0.16f),
                    topLeft = Offset(goalRectLeft, goalRectTop),
                    size = Size(goalRectW, goalRectH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                )
            }

            // Label inside bottom exit gate
            Text(
                text = "华 容 出 口",
                color = palette.accentGold.copy(alpha = 0.90f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-14).dp)
            )

            // 2. Interactive 4x5 Grid Layer
            val view = LocalView.current
            var activePieceId by remember(levelId, boardVersion) { mutableStateOf<String?>(null) }
            var activeDragX by remember(levelId, boardVersion) { mutableFloatStateOf(0f) }
            var activeDragY by remember(levelId, boardVersion) { mutableFloatStateOf(0f) }

            val currentPieces by rememberUpdatedState(pieces)
            val currentIsWon by rememberUpdatedState(isWon)
            val currentIsAutoSolving by rememberUpdatedState(isAutoSolving)
            val currentSelectedId by rememberUpdatedState(selectedPieceId)
            val currentHapticsEnabled by rememberUpdatedState(hapticsEnabled)
            val currentOnStepMove by rememberUpdatedState(onStepMove)
            val currentOnPieceTap by rememberUpdatedState(onPieceTap)
            val currentOnTargetCellTap by rememberUpdatedState(onTargetCellTap)
            val currentOnClearSelection by rememberUpdatedState(onClearSelection)

            Box(
                modifier = Modifier
                    .offset(x = frameSideDp, y = frameSideDp)
                    .size(gridWidthDp, gridHeightDp)
                    .pointerInput(levelId, boardVersion, cellSizePx) {
                        val tapSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (currentIsWon || currentIsAutoSolving) return@awaitEachGesture

                            val tappedCol = (down.position.x / cellSizePx).toInt().coerceIn(0, 3)
                            val tappedRow = (down.position.y / cellSizePx).toInt().coerceIn(0, 4)

                            var workingPieces = currentPieces
                            val hitPiece = BoardEngine.pieceAt(workingPieces, tappedCol, tappedRow)

                            if (hitPiece == null) {
                                down.consume()
                                var movedAway = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    if ((change.position - down.position).getDistance() > tapSlop) {
                                        movedAway = true
                                    }
                                }
                                if (!movedAway) {
                                    if (currentSelectedId != null) {
                                        currentOnTargetCellTap(GridPos(tappedCol, tappedRow))
                                    } else {
                                        currentOnClearSelection()
                                    }
                                }
                                return@awaitEachGesture
                            }

                            down.consume()
                            var curCol = hitPiece.col
                            var curRow = hitPiece.row
                            var dragX = 0f
                            var dragY = 0f
                            var totalDist = 0f
                            var movedDuringGesture = false

                            activePieceId = hitPiece.id
                            activeDragX = 0f
                            activeDragY = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    val finalTarget = resolveReleaseTarget(
                                        pieces = workingPieces,
                                        pieceId = hitPiece.id,
                                        curCol = curCol,
                                        curRow = curRow,
                                        dragX = dragX,
                                        dragY = dragY,
                                        threshold = 0.30f * cellSizePx
                                    )
                                    if (finalTarget != null) {
                                        currentOnStepMove(hitPiece.id, GridPos(curCol, curRow), finalTarget)
                                        if (currentHapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        movedDuringGesture = true
                                    } else if (!movedDuringGesture && totalDist < tapSlop) {
                                        currentOnPieceTap(hitPiece.id)
                                    }
                                    activePieceId = null
                                    activeDragX = 0f
                                    activeDragY = 0f
                                    break
                                }

                                val delta = change.positionChange()
                                if (delta != Offset.Zero) {
                                    change.consume()
                                    totalDist += delta.getDistance()

                                    val canLeft = BoardEngine.canMoveOneCell(workingPieces, hitPiece.id, Direction.LEFT)
                                    val canRight = BoardEngine.canMoveOneCell(workingPieces, hitPiece.id, Direction.RIGHT)
                                    val canUp = BoardEngine.canMoveOneCell(workingPieces, hitPiece.id, Direction.UP)
                                    val canDown = BoardEngine.canMoveOneCell(workingPieces, hitPiece.id, Direction.DOWN)

                                    var nextX = (dragX + delta.x).coerceIn(
                                        if (canLeft) -cellSizePx else 0f,
                                        if (canRight) cellSizePx else 0f
                                    )
                                    var nextY = (dragY + delta.y).coerceIn(
                                        if (canUp) -cellSizePx else 0f,
                                        if (canDown) cellSizePx else 0f
                                    )

                                    if (abs(nextX) >= abs(nextY)) {
                                        if (abs(nextX) > 4f) nextY = 0f
                                    } else {
                                        if (abs(nextY) > 4f) nextX = 0f
                                    }

                                    val commitThreshold = 0.52f * cellSizePx
                                    if (nextX >= commitThreshold && canRight) {
                                        val to = GridPos(curCol + 1, curRow)
                                        currentOnStepMove(hitPiece.id, GridPos(curCol, curRow), to)
                                        workingPieces = BoardEngine.applyMove(workingPieces, hitPiece.id, to)
                                        if (currentHapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        curCol = to.col
                                        nextX -= cellSizePx
                                        movedDuringGesture = true
                                    } else if (nextX <= -commitThreshold && canLeft) {
                                        val to = GridPos(curCol - 1, curRow)
                                        currentOnStepMove(hitPiece.id, GridPos(curCol, curRow), to)
                                        workingPieces = BoardEngine.applyMove(workingPieces, hitPiece.id, to)
                                        if (currentHapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        curCol = to.col
                                        nextX += cellSizePx
                                        movedDuringGesture = true
                                    } else if (nextY >= commitThreshold && canDown) {
                                        val to = GridPos(curCol, curRow + 1)
                                        currentOnStepMove(hitPiece.id, GridPos(curCol, curRow), to)
                                        workingPieces = BoardEngine.applyMove(workingPieces, hitPiece.id, to)
                                        if (currentHapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        curRow = to.row
                                        nextY -= cellSizePx
                                        movedDuringGesture = true
                                    } else if (nextY <= -commitThreshold && canUp) {
                                        val to = GridPos(curCol, curRow - 1)
                                        currentOnStepMove(hitPiece.id, GridPos(curCol, curRow), to)
                                        workingPieces = BoardEngine.applyMove(workingPieces, hitPiece.id, to)
                                        if (currentHapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        curRow = to.row
                                        nextY += cellSizePx
                                        movedDuringGesture = true
                                    }

                                    dragX = nextX
                                    dragY = nextY
                                    activeDragX = dragX
                                    activeDragY = dragY
                                }
                            }
                        }
                    }
            ) {
                // Selected piece tap-target cell highlights
                val selectedPiece = pieces.find { it.id == selectedPieceId }
                if (selectedPiece != null && activePieceId == null) {
                    val targetHighlightCells = computeTapTargetCells(pieces, selectedPiece)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 4.dp.toPx()
                        val cr = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        for (cell in targetHighlightCells) {
                            val left = cell.col * cellSizePx + pad
                            val top = cell.row * cellSizePx + pad
                            val s = cellSizePx - pad * 2f
                            drawRoundRect(
                                color = palette.accentGold.copy(alpha = 0.24f * pulseAlpha),
                                topLeft = Offset(left, top),
                                size = Size(s, s),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = palette.accentGold.copy(alpha = pulseAlpha),
                                topLeft = Offset(left, top),
                                size = Size(s, s),
                                cornerRadius = cr,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = palette.accentGold.copy(alpha = pulseAlpha),
                                radius = 5.dp.toPx(),
                                center = Offset(
                                    cell.col * cellSizePx + cellSizePx / 2f,
                                    cell.row * cellSizePx + cellSizePx / 2f
                                )
                            )
                        }
                    }
                }

                // Render each wooden block piece
                for (piece in pieces) {
                    val isDragging = piece.id == activePieceId
                    val isSelected = piece.id == selectedPieceId
                    val isHinted = piece.id == hintPieceId

                    PieceTile(
                        levelId = levelId,
                        piece = piece,
                        cellSizePx = cellSizePx,
                        isDragging = isDragging,
                        dragOffsetX = if (isDragging) activeDragX else 0f,
                        dragOffsetY = if (isDragging) activeDragY else 0f,
                        isSelected = isSelected,
                        isHinted = isHinted,
                        pulseAlpha = pulseAlpha
                    )
                }

                // Hint target ghost footprint + golden directional arrow overlay
                if (hintMove != null) {
                    val hintPiece = pieces.find {
                        it.id == hintPieceId || (it.col == hintMove.fromCol && it.row == hintMove.fromRow)
                    }
                    if (hintPiece != null) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(10f)
                        ) {
                            val gap = 4.dp.toPx()
                            val gx = hintMove.toCol * cellSizePx + gap
                            val gy = hintMove.toRow * cellSizePx + gap
                            val gw = hintPiece.width * cellSizePx - gap * 2f
                            val gh = hintPiece.height * cellSizePx - gap * 2f
                            val cr = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                            drawRoundRect(
                                color = palette.accentGold.copy(alpha = 0.22f * pulseAlpha),
                                topLeft = Offset(gx, gy),
                                size = Size(gw, gh),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = palette.accentGold.copy(alpha = pulseAlpha),
                                topLeft = Offset(gx, gy),
                                size = Size(gw, gh),
                                cornerRadius = cr,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                )
                            )

                            val startCenter = Offset(
                                (hintMove.fromCol + hintPiece.width / 2f) * cellSizePx,
                                (hintMove.fromRow + hintPiece.height / 2f) * cellSizePx
                            )
                            val endCenter = Offset(
                                (hintMove.toCol + hintPiece.width / 2f) * cellSizePx,
                                (hintMove.toRow + hintPiece.height / 2f) * cellSizePx
                            )

                            drawArrow(
                                start = startCenter,
                                end = endCenter,
                                color = Color(0xFFFFE082).copy(alpha = 0.95f),
                                strokePx = 4.dp.toPx(),
                                headPx = 11.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PieceTile(
    levelId: Int,
    piece: Piece,
    cellSizePx: Float,
    isDragging: Boolean,
    dragOffsetX: Float,
    dragOffsetY: Float,
    isSelected: Boolean,
    isHinted: Boolean,
    pulseAlpha: Float
) {
    val palette = LocalHuarongPalette.current
    val density = LocalDensity.current

    val animX = remember(levelId, piece.id) { Animatable(piece.col * cellSizePx) }
    val animY = remember(levelId, piece.id) { Animatable(piece.row * cellSizePx) }
    var lastVisualX by remember(levelId, piece.id) { mutableFloatStateOf(piece.col * cellSizePx) }
    var lastVisualY by remember(levelId, piece.id) { mutableFloatStateOf(piece.row * cellSizePx) }

    val activeX = piece.col * cellSizePx + dragOffsetX
    val activeY = piece.row * cellSizePx + dragOffsetY
    if (isDragging) {
        lastVisualX = activeX
        lastVisualY = activeY
    }

    LaunchedEffect(isDragging, piece.col, piece.row, cellSizePx) {
        val targetX = piece.col * cellSizePx
        val targetY = piece.row * cellSizePx
        if (!isDragging) {
            if (abs(animX.value - lastVisualX) > 0.5f) animX.snapTo(lastVisualX)
            if (abs(animY.value - lastVisualY) > 0.5f) animY.snapTo(lastVisualY)
            launch {
                animX.animateTo(
                    targetX,
                    spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.85f)
                )
            }
            launch {
                animY.animateTo(
                    targetY,
                    spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.85f)
                )
            }
        }
    }

    val renderX = if (isDragging) activeX else animX.value
    val renderY = if (isDragging) activeY else animY.value
    if (!isDragging) {
        lastVisualX = renderX
        lastVisualY = renderY
    }

    val pieceWidthDp = with(density) { (piece.width * cellSizePx).toDp() }
    val pieceHeightDp = with(density) { (piece.height * cellSizePx).toDp() }

    val (topColor, bottomColor, borderColor, textColor) = when (piece.type) {
        PieceType.CAO_CAO -> PieceStyle(
            palette.caoCaoTop,
            palette.caoCaoBottom,
            palette.caoCaoBorder,
            palette.caoCaoText
        )
        PieceType.HORIZONTAL -> PieceStyle(
            palette.horizontalTop,
            palette.horizontalBottom,
            palette.horizontalBorder,
            palette.horizontalText
        )
        PieceType.VERTICAL -> PieceStyle(
            palette.verticalTop,
            palette.verticalBottom,
            palette.verticalBorder,
            palette.verticalText
        )
        PieceType.SOLDIER -> PieceStyle(
            palette.soldierTop,
            palette.soldierBottom,
            palette.soldierBorder,
            palette.soldierText
        )
    }

    val fontSizeSp = when (piece.type) {
        PieceType.CAO_CAO -> (cellSizePx / density.density * 0.34f).coerceIn(20f, 30f).sp
        PieceType.HORIZONTAL -> (cellSizePx / density.density * 0.24f).coerceIn(15f, 22f).sp
        PieceType.VERTICAL -> (cellSizePx / density.density * 0.23f).coerceIn(14f, 21f).sp
        PieceType.SOLDIER -> (cellSizePx / density.density * 0.26f).coerceIn(15f, 22f).sp
    }

    Box(
        modifier = Modifier
            .zIndex(if (isDragging) 6f else if (isSelected || isHinted) 3f else 1f)
            .offset { IntOffset(renderX.roundToInt(), renderY.roundToInt()) }
            .size(pieceWidthDp, pieceHeightDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 3.dp.toPx()
            val left = inset
            val top = inset
            val w = size.width - inset * 2f
            val h = size.height - inset * 2f
            val radius = 10.dp.toPx()
            val cr = CornerRadius(radius, radius)

            // Lift shadow
            val shadowOffsetY = if (isDragging) 5.dp.toPx() else 2.5.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDragging) 0.42f else 0.28f),
                topLeft = Offset(left + 1.dp.toPx(), top + shadowOffsetY),
                size = Size(w, h),
                cornerRadius = cr
            )

            // Main sculpted block body
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = cr
            )

            // Subtle wood-grain horizontal lines
            val grainColor = Color.White.copy(alpha = 0.05f)
            val stepY = (h / 5f).coerceAtLeast(8f)
            var gy = top + stepY
            while (gy < top + h - 6f) {
                drawLine(
                    color = grainColor,
                    start = Offset(left + 8.dp.toPx(), gy),
                    end = Offset(left + w - 8.dp.toPx(), gy),
                    strokeWidth = 1.dp.toPx()
                )
                gy += stepY
            }

            // Top specular bevel edge
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(left + radius * 0.6f, top + 1.5.dp.toPx()),
                end = Offset(left + w - radius * 0.6f, top + 1.5.dp.toPx()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Bottom bevel shade
            drawLine(
                color = Color.Black.copy(alpha = 0.30f),
                start = Offset(left + radius * 0.6f, top + h - 1.5.dp.toPx()),
                end = Offset(left + w - radius * 0.6f, top + h - 1.5.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Carved inner border frame
            val innerInset = if (piece.type == PieceType.CAO_CAO) 5.dp.toPx() else 3.5.dp.toPx()
            drawRoundRect(
                color = borderColor.copy(alpha = if (piece.type == PieceType.CAO_CAO) 0.72f else 0.45f),
                topLeft = Offset(left + innerInset, top + innerInset),
                size = Size(w - innerInset * 2f, h - innerInset * 2f),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                style = Stroke(width = if (piece.type == PieceType.CAO_CAO) 1.6.dp.toPx() else 1.1.dp.toPx())
            )

            // Selection / Hint highlight halo
            if (isSelected || isHinted) {
                drawRoundRect(
                    color = palette.accentGold.copy(alpha = pulseAlpha),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = cr,
                    style = Stroke(width = 2.8.dp.toPx())
                )
            }
        }

        if (piece.type == PieceType.VERTICAL) {
            Text(
                text = piece.label.toCharArray().joinToString("\n"),
                color = textColor,
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp * 1.18f,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
        } else {
            Text(
                text = piece.label,
                color = textColor,
                fontSize = fontSizeSp,
                fontWeight = if (piece.type == PieceType.CAO_CAO) FontWeight.ExtraBold else FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = if (piece.type == PieceType.CAO_CAO) 3.sp else 1.sp
            )
        }
    }
}

private data class PieceStyle(
    val top: Color,
    val bottom: Color,
    val border: Color,
    val text: Color
)

private fun resolveReleaseTarget(
    pieces: List<Piece>,
    pieceId: String,
    curCol: Int,
    curRow: Int,
    dragX: Float,
    dragY: Float,
    threshold: Float
): GridPos? {
    return when {
        dragX >= threshold && BoardEngine.canMoveOneCell(pieces, pieceId, Direction.RIGHT) ->
            GridPos(curCol + 1, curRow)
        dragX <= -threshold && BoardEngine.canMoveOneCell(pieces, pieceId, Direction.LEFT) ->
            GridPos(curCol - 1, curRow)
        dragY >= threshold && BoardEngine.canMoveOneCell(pieces, pieceId, Direction.DOWN) ->
            GridPos(curCol, curRow + 1)
        dragY <= -threshold && BoardEngine.canMoveOneCell(pieces, pieceId, Direction.UP) ->
            GridPos(curCol, curRow - 1)
        else -> null
    }
}

private fun computeTapTargetCells(pieces: List<Piece>, piece: Piece): List<GridPos> {
    val cells = LinkedHashSet<GridPos>()
    for (dir in Direction.entries) {
        if (!BoardEngine.canMoveOneCell(pieces, piece.id, dir)) continue
        val nc = piece.col + dir.dCol
        val nr = piece.row + dir.dRow
        for (r in nr until (nr + piece.height)) {
            for (c in nc until (nc + piece.width)) {
                val insideOrig = c in piece.col until (piece.col + piece.width) &&
                    r in piece.row until (piece.row + piece.height)
                if (!insideOrig) {
                    cells.add(GridPos(c, r))
                }
            }
        }
    }
    return cells.toList()
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokePx: Float,
    headPx: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (len < 1f) return
    val ux = dx / len
    val uy = dy / len

    val shaftEnd = Offset(end.x - ux * headPx * 0.65f, end.y - uy * headPx * 0.65f)
    drawLine(
        color = Color.Black.copy(alpha = 0.45f),
        start = start + Offset(0f, 2f),
        end = shaftEnd + Offset(0f, 2f),
        strokeWidth = strokePx + 2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = start,
        end = shaftEnd,
        strokeWidth = strokePx,
        cap = StrokeCap.Round
    )

    val perpX = -uy
    val perpY = ux
    val tip = end
    val leftWing = Offset(
        end.x - ux * headPx + perpX * headPx * 0.58f,
        end.y - uy * headPx + perpY * headPx * 0.58f
    )
    val rightWing = Offset(
        end.x - ux * headPx - perpX * headPx * 0.58f,
        end.y - uy * headPx - perpY * headPx * 0.58f
    )
    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(leftWing.x, leftWing.y)
        lineTo(rightWing.x, rightWing.y)
        close()
    }
    drawPath(headPath, color = color)
}
