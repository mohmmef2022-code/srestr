package com.agon.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Mark { Home, Video, Reel, Music, Library, Eye, Search, Plus, Clock, Spark, Back, Next }

@Composable
fun Glyph(mark: Mark, size: Dp = 24.dp, color: Color = LocalContentColor.current, solid: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val pen = Stroke(if (solid) 2.15f else 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            fun line(x: Float, y: Float, x2: Float, y2: Float) = drawLine(color, Offset(x, y), Offset(x2, y2), pen.width, StrokeCap.Round)
            fun outline(path: Path) = drawPath(path, color, style = pen)
            fun triangle(x: Float, y: Float, w: Float, h: Float) {
                val p = Path().apply {
                    moveTo(x, y + .8f)
                    quadraticTo(x, y - .3f, x + .96f, y + .17f)
                    lineTo(x + w, y + h / 2f - .63f)
                    quadraticTo(x + w + 1f, y + h / 2f, x + w, y + h / 2f + .63f)
                    lineTo(x + .96f, y + h - .17f)
                    quadraticTo(x, y + h + .28f, x, y + h - .8f)
                    close()
                }
                drawPath(p, color)
            }
            when (mark) {
                Mark.Home -> {
                    val p = Path().apply {
                        fillType = PathFillType.EvenOdd
                        moveTo(2.4f, 10f)
                        quadraticTo(2.4f, 8.8f, 3.6f, 7.95f)
                        lineTo(10.2f, 2.65f)
                        quadraticTo(12f, 1.25f, 13.8f, 2.65f)
                        lineTo(20.4f, 7.95f)
                        quadraticTo(21.6f, 8.8f, 21.6f, 10f)
                        lineTo(21.6f, 18.45f)
                        quadraticTo(21.6f, 21.75f, 18.25f, 21.75f)
                        lineTo(14.25f, 21.75f); lineTo(14.25f, 15.75f)
                        cubicTo(14.25f, 12.9f, 9.75f, 12.9f, 9.75f, 15.75f)
                        lineTo(9.75f, 21.75f); lineTo(5.8f, 21.75f)
                        quadraticTo(2.4f, 21.75f, 2.4f, 18.45f); close()
                    }
                    if (solid) drawPath(p, color) else outline(p)
                }
                Mark.Video -> {
                    drawRoundRect(color, Offset(1.75f, 3.35f), Size(20.5f, 17.3f), CornerRadius(4.6f), style = pen)
                    triangle(9.5f, 8.2f, 6f, 7.6f)
                }
                Mark.Reel -> {
                    drawRoundRect(color, Offset(2.4f, 2.4f), Size(19.2f, 19.2f), CornerRadius(4.75f), style = pen)
                    line(2.7f, 8.55f, 21.3f, 8.55f)
                    line(7f, 2.85f, 10.35f, 8.1f); line(14f, 2.85f, 17.35f, 8.1f)
                    triangle(10f, 11.75f, 4.95f, 6.4f)
                }
                Mark.Music -> {
                    outline(Path().apply {
                        moveTo(9.15f, 18.1f); lineTo(9.15f, 6.45f)
                        quadraticTo(9.15f, 4.5f, 11.2f, 4.15f)
                        lineTo(19f, 2.5f); quadraticTo(21.65f, 1.8f, 21.65f, 4.1f); lineTo(21.65f, 15.6f)
                    })
                    line(9.4f, 8.85f, 21.4f, 6.3f)
                    drawOval(color, Offset(2f, 15.1f), Size(7.15f, 6.55f), style = pen)
                    drawOval(color, Offset(14.5f, 12.6f), Size(7.15f, 6.55f), style = pen)
                }
                Mark.Library -> {
                    line(3.15f, 4f, 3.15f, 20.25f); line(8f, 4f, 8f, 20.25f)
                    outline(Path().apply {
                        moveTo(12.25f, 5f); lineTo(18.05f, 3.45f); lineTo(21.75f, 18.85f); lineTo(16f, 20.35f); close()
                    })
                }
                Mark.Search -> { drawCircle(color, 7.85f, Offset(10.6f, 10.6f), style = pen); line(16.55f, 16.55f, 21.5f, 21.5f) }
                Mark.Plus -> { line(12f, 4f, 12f, 20f); line(4f, 12f, 20f, 12f) }
                Mark.Eye -> {
                    outline(Path().apply {
                        moveTo(1.4f, 12f); quadraticTo(5.5f, 4.7f, 12f, 4.7f)
                        quadraticTo(18.5f, 4.7f, 22.6f, 12f); quadraticTo(18.5f, 19.3f, 12f, 19.3f)
                        quadraticTo(5.5f, 19.3f, 1.4f, 12f); close()
                    })
                    drawCircle(color, 3.15f, Offset(12f, 12f), style = pen)
                }
                Mark.Clock -> {
                    drawCircle(color, 9.65f, Offset(12f, 12f), style = pen)
                    line(12f, 6.6f, 12f, 12f); line(12f, 12f, 15.35f, 14.3f)
                }
                Mark.Spark -> {
                    drawPath(Path().apply {
                        moveTo(9.75f, 2f); quadraticTo(11f, 11.4f, 19f, 13f); quadraticTo(11f, 14.3f, 9.75f, 23f)
                        quadraticTo(8.6f, 14.3f, .5f, 13f); quadraticTo(8.6f, 11.4f, 9.75f, 2f); close()
                    }, color)
                    line(19f, 1.7f, 19f, 8.2f); line(15.8f, 5f, 22.2f, 5f)
                }
                Mark.Back -> { line(8f, 4.5f, 15.5f, 12f); line(15.5f, 12f, 8f, 19.5f) }
                Mark.Next -> { line(15f, 5f, 8f, 12f); line(8f, 12f, 15f, 19f) }
            }
        }
    }
}
