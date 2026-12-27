package com.huarongdao.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import com.huarongdao.app.ui.theme.LocalHuarongPalette

@Composable
fun MiniBoardPreview(
    pieces: List<Piece>,
    modifier: Modifier = Modifier
) {
    val palette = LocalHuarongPalette.current

    Canvas(modifier = modifier) {
        val framePad = size.minDimension * 0.06f
        val innerW = size.width - framePad * 2f
        val innerH = size.height - framePad * 2f
        val cellW = innerW / 4f
        val cellH = innerH / 5f
        val cell = minOf(cellW, cellH)
        val gridW = cell * 4f
        val gridH = cell * 5f
        val left = (size.width - gridW) / 2f
        val top = (size.height - gridH) / 2f

        // Wooden outer frame
        drawRoundRect(
            color = palette.boardFrameTop,
            topLeft = Offset(left - framePad, top - framePad),
            size = Size(gridW + framePad * 2f, gridH + framePad * 2f),
            cornerRadius = CornerRadius(framePad * 1.4f, framePad * 1.4f)
        )

        // Recessed board well
        drawRoundRect(
            color = palette.boardWell,
            topLeft = Offset(left, top),
            size = Size(gridW, gridH),
            cornerRadius = CornerRadius(framePad * 0.6f, framePad * 0.6f)
        )

        // Bottom exit gate notch
        drawRect(
            color = palette.accentGold,
            topLeft = Offset(left + cell, top + gridH),
            size = Size(cell * 2f, framePad * 0.85f)
        )

        // Draw each piece
        val gap = cell * 0.08f
        for (piece in pieces) {
            val fillColor = when (piece.type) {
                PieceType.CAO_CAO -> palette.caoCaoTop
                PieceType.HORIZONTAL -> palette.horizontalTop
                PieceType.VERTICAL -> palette.verticalTop
                PieceType.SOLDIER -> palette.soldierTop
            }
            val borderColor = when (piece.type) {
                PieceType.CAO_CAO -> palette.caoCaoBorder
                PieceType.HORIZONTAL -> palette.horizontalBorder
                PieceType.VERTICAL -> palette.verticalBorder
                PieceType.SOLDIER -> palette.soldierBorder
            }
            val px = left + piece.col * cell + gap
            val py = top + piece.row * cell + gap
            val pw = piece.width * cell - gap * 2f
            val ph = piece.height * cell - gap * 2f
            val cr = CornerRadius(cell * 0.16f, cell * 0.16f)

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(px, py),
                size = Size(pw, ph),
                cornerRadius = cr
            )
            drawRoundRect(
                color = borderColor.copy(alpha = 0.55f),
                topLeft = Offset(px, py),
                size = Size(pw, ph),
                cornerRadius = cr,
                style = Stroke(width = 1f)
            )
        }
    }
}
