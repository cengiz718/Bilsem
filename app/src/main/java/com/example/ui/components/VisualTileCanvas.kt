package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FillStyle
import com.example.domain.ShapeKind
import com.example.domain.ShapeToken
import com.example.domain.SilhouetteFigure
import com.example.domain.VisualTile
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralError
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OrangeWarm
import com.example.ui.theme.PlumViolet
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.WarmBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VisualTileRenderer(
    tile: VisualTile,
    modifier: Modifier = Modifier
) {
    when (tile) {
        is VisualTile.SingleShape -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                drawShapeToken(tile.token, center, size.minDimension * 0.36f)
            }
        }

        is VisualTile.MultiShape -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val count = tile.tokens.size.coerceAtLeast(1)
                val radius = size.minDimension * if (count <= 2) 0.22f else 0.16f
                tile.tokens.forEachIndexed { index, token ->
                    val xFrac = (index + 1f) / (count + 1f)
                    drawShapeToken(token, Offset(size.width * xFrac, size.height * 0.5f), radius)
                }
            }
        }

        is VisualTile.PixelPattern -> {
            val borderColor = MaterialTheme.colorScheme.outline
            val emptyCellColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (r in 0 until tile.rows) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until tile.cols) {
                            val cellColor = tile.cells.getOrNull(r * tile.cols + c)?.color
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cellColor ?: emptyCellColor)
                                    .border(
                                        width = 1.dp,
                                        color = if (cellColor != null) Color.White.copy(alpha = 0.4f) else borderColor,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                            )
                        }
                    }
                }
            }
        }

        is VisualTile.ShapeGrid -> {
            val borderColor = MaterialTheme.colorScheme.outline
            val highlightBg = MaterialTheme.colorScheme.secondaryContainer
            val highlightBorder = MaterialTheme.colorScheme.secondary
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (r in 0 until tile.rows) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (c in 0 until tile.cols) {
                            val idx = r * tile.cols + c
                            val token = tile.cells.getOrNull(idx)
                            val isHighlighted = idx == tile.highlightIndex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isHighlighted) highlightBg else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        width = if (isHighlighted) 2.dp else 1.dp,
                                        color = if (isHighlighted) highlightBorder else borderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (token != null) {
                                    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                        drawShapeToken(token, center, size.minDimension * 0.36f)
                                    }
                                } else {
                                    Text(
                                        text = "?",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp
                                        ),
                                        color = highlightBorder
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        is VisualTile.CompositeSilhouette -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val scaleX = if (tile.mirrorX) -1f else 1f
                rotate(degrees = tile.rotationDeg, pivot = center) {
                    scale(scaleX = scaleX, scaleY = 1f, pivot = center) {
                        drawCompositeFigure(
                            figure = tile.figure,
                            isShadow = tile.isShadow,
                            missingDetail = tile.missingDetail,
                            extraDetail = tile.extraDetail
                        )
                    }
                }
            }
        }

        is VisualTile.CubeStack -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                drawIsometricCubeStack(
                    gridSize = tile.gridSize,
                    heights = tile.heights,
                    baseColor = tile.color.color
                )
            }
        }

        is VisualTile.NumberBadge -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tile.color.color.copy(alpha = 0.16f))
                        .border(2.dp, tile.color.color, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${tile.number}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = tile.color.color
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawIsometricCubeStack(
    gridSize: Int,
    heights: List<Int>,
    baseColor: Color
) {
    val maxHeight = (heights.maxOrNull() ?: 1).coerceAtLeast(1)
    val unit = (size.minDimension / (gridSize * 2.15f + maxHeight * 0.9f)).coerceAtLeast(6f)
    val dx = unit * 0.92f
    val dy = unit * 0.48f
    val cubeH = unit * 0.95f

    val totalHeightPx = (gridSize - 1) * 2f * dy + maxHeight * cubeH + dy * 2f
    val originX = center.x
    val originY = center.y + totalHeightPx * 0.42f - (gridSize - 1) * dy * 1.4f

    val topFaceColor = baseColor.copy(alpha = 0.78f)
    val leftFaceColor = baseColor
    val rightFaceColor = Color(
        red = (baseColor.red * 0.72f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.72f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val strokeColor = InkPrimary

    // Painter's algorithm: back (r=0,c=0) to front (r=N-1,c=N-1)
    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            val stackCount = heights.getOrNull(r * gridSize + c) ?: 0
            for (z in 0 until stackCount) {
                val cx = originX + (c - r) * dx
                val cy = originY + (c + r) * dy - z * cubeH

                // Top face (diamond)
                val topPath = Path().apply {
                    moveTo(cx, cy - dy)
                    lineTo(cx + dx, cy)
                    lineTo(cx, cy + dy)
                    lineTo(cx - dx, cy)
                    close()
                }
                // Left face
                val leftPath = Path().apply {
                    moveTo(cx - dx, cy)
                    lineTo(cx, cy + dy)
                    lineTo(cx, cy + dy + cubeH)
                    lineTo(cx - dx, cy + cubeH)
                    close()
                }
                // Right face
                val rightPath = Path().apply {
                    moveTo(cx, cy + dy)
                    lineTo(cx + dx, cy)
                    lineTo(cx + dx, cy + cubeH)
                    lineTo(cx, cy + dy + cubeH)
                    close()
                }

                drawPath(leftPath, color = leftFaceColor)
                drawPath(rightPath, color = rightFaceColor)
                drawPath(topPath, color = topFaceColor)

                val stroke = Stroke(width = 2.2f, join = StrokeJoin.Round)
                drawPath(leftPath, color = strokeColor, style = stroke)
                drawPath(rightPath, color = strokeColor, style = stroke)
                drawPath(topPath, color = strokeColor, style = stroke)
            }
        }
    }
}

private fun DrawScope.drawShapeToken(
    token: ShapeToken,
    center: Offset,
    radius: Float
) {
    val r = radius * token.scaleFactor
    val strokeWidth = (r * 0.22f).coerceAtLeast(3f)
    val style = if (token.fillStyle == FillStyle.SOLID) Fill else Stroke(
        width = strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val baseColor = token.color.color

    rotate(degrees = token.rotationDeg, pivot = center) {
        when (token.shape) {
            ShapeKind.CIRCLE -> {
                drawCircle(color = baseColor, radius = r, center = center, style = style)
            }

            ShapeKind.SQUARE -> {
                val side = r * 1.72f
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
                    style = style
                )
            }

            ShapeKind.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(center.x, center.y - r * 1.05f)
                    lineTo(center.x + r * 0.98f, center.y + r * 0.82f)
                    lineTo(center.x - r * 0.98f, center.y + r * 0.82f)
                    close()
                }
                drawPath(path = path, color = baseColor, style = style)
            }

            ShapeKind.DIAMOND -> {
                val path = Path().apply {
                    moveTo(center.x, center.y - r * 1.05f)
                    lineTo(center.x + r * 0.85f, center.y)
                    lineTo(center.x, center.y + r * 1.05f)
                    lineTo(center.x - r * 0.85f, center.y)
                    close()
                }
                drawPath(path = path, color = baseColor, style = style)
            }

            ShapeKind.HEXAGON -> {
                val path = polygonPath(center, r * 1.02f, sides = 6, startAngleDeg = -90f)
                drawPath(path = path, color = baseColor, style = style)
            }

            ShapeKind.STAR -> {
                val path = starPath(center, outerRadius = r * 1.12f, innerRadius = r * 0.48f, points = 5)
                drawPath(path = path, color = baseColor, style = style)
            }

            ShapeKind.HEART -> {
                val path = Path().apply {
                    val topY = center.y - r * 0.25f
                    moveTo(center.x, center.y + r * 0.95f)
                    cubicTo(
                        center.x - r * 1.25f, center.y + r * 0.2f,
                        center.x - r * 1.05f, topY - r * 0.85f,
                        center.x, topY - r * 0.15f
                    )
                    cubicTo(
                        center.x + r * 1.05f, topY - r * 0.85f,
                        center.x + r * 1.25f, center.y + r * 0.2f,
                        center.x, center.y + r * 0.95f
                    )
                    close()
                }
                drawPath(path = path, color = baseColor, style = style)
            }

            ShapeKind.ARROW -> {
                val path = Path().apply {
                    moveTo(center.x, center.y - r * 1.05f)
                    lineTo(center.x + r * 0.85f, center.y - r * 0.05f)
                    lineTo(center.x + r * 0.34f, center.y - r * 0.05f)
                    lineTo(center.x + r * 0.34f, center.y + r * 0.95f)
                    lineTo(center.x - r * 0.34f, center.y + r * 0.95f)
                    lineTo(center.x - r * 0.34f, center.y - r * 0.05f)
                    lineTo(center.x - r * 0.85f, center.y - r * 0.05f)
                    close()
                }
                drawPath(path = path, color = baseColor, style = style)
            }
        }
    }

    // Inner dots for level 2-3 pattern/matrix/odd-one-out
    if (token.innerDots > 0) {
        val dotColor = if (token.fillStyle == FillStyle.SOLID) Color.White else baseColor
        val dotR = (r * 0.15f).coerceAtLeast(3.5f)
        when (token.innerDots) {
            1 -> drawCircle(dotColor, radius = dotR, center = center)
            2 -> {
                drawCircle(dotColor, radius = dotR, center = Offset(center.x - r * 0.26f, center.y))
                drawCircle(dotColor, radius = dotR, center = Offset(center.x + r * 0.26f, center.y))
            }
            else -> {
                drawCircle(dotColor, radius = dotR, center = Offset(center.x, center.y - r * 0.26f))
                drawCircle(dotColor, radius = dotR, center = Offset(center.x - r * 0.26f, center.y + r * 0.2f))
                drawCircle(dotColor, radius = dotR, center = Offset(center.x + r * 0.26f, center.y + r * 0.2f))
            }
        }
    }
}

private fun polygonPath(
    center: Offset,
    radius: Float,
    sides: Int,
    startAngleDeg: Float = 0f
): Path {
    return Path().apply {
        for (i in 0 until sides) {
            val angle = (startAngleDeg + i * (360f / sides)) * (PI / 180.0)
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private fun starPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    points: Int
): Path {
    return Path().apply {
        val total = points * 2
        for (i in 0 until total) {
            val angle = (-90.0 + i * (360.0 / total)) * (PI / 180.0)
            val rad = if (i % 2 == 0) outerRadius else innerRadius
            val x = center.x + (rad * cos(angle)).toFloat()
            val y = center.y + (rad * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private fun DrawScope.drawCompositeFigure(
    figure: SilhouetteFigure,
    isShadow: Boolean,
    missingDetail: Boolean,
    extraDetail: Boolean
) {
    val w = size.width
    val h = size.height
    val u = size.minDimension / 100f // normalized 0..100 coordinates centered
    val ox = (w - 100f * u) / 2f
    val oy = (h - 100f * u) / 2f
    fun pt(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)

    val shadowColor = InkPrimary
    fun c(normal: Color): Color = if (isShadow) shadowColor else normal

    when (figure) {
        SilhouetteFigure.ROCKET -> {
            // Left fin (asymmetric size to detect mirror/missing!)
            val leftFin = Path().apply {
                moveTo(pt(36f, 58f).x, pt(36f, 58f).y)
                lineTo(pt(18f, 78f).x, pt(18f, 78f).y)
                lineTo(pt(36f, 74f).x, pt(36f, 74f).y)
                close()
            }
            drawPath(leftFin, color = c(CoralError))

            if (!missingDetail) {
                // Right top-angled wing flag
                val rightFin = Path().apply {
                    moveTo(pt(64f, 54f).x, pt(64f, 54f).y)
                    lineTo(pt(84f, 72f).x, pt(84f, 72f).y)
                    lineTo(pt(64f, 72f).x, pt(64f, 72f).y)
                    close()
                }
                drawPath(rightFin, color = c(OrangeWarm))
            }

            // Body
            drawRoundRect(
                color = c(CobaltPrimary),
                topLeft = pt(36f, 26f),
                size = Size(28f * u, 50f * u),
                cornerRadius = CornerRadius(12f * u, 12f * u)
            )
            // Nose cone
            val nose = Path().apply {
                moveTo(pt(50f, 8f).x, pt(50f, 8f).y)
                lineTo(pt(65f, 30f).x, pt(65f, 30f).y)
                lineTo(pt(35f, 30f).x, pt(35f, 30f).y)
                close()
            }
            drawPath(nose, color = c(CoralError))
            // Exhaust flame
            val flame = Path().apply {
                moveTo(pt(42f, 76f).x, pt(42f, 76f).y)
                lineTo(pt(50f, 92f).x, pt(50f, 92f).y)
                lineTo(pt(58f, 76f).x, pt(58f, 76f).y)
                close()
            }
            drawPath(flame, color = c(AmberSecondary))
            if (!isShadow) {
                drawCircle(Color.White, radius = 7f * u, center = pt(50f, 46f))
                drawCircle(SkyCyan, radius = 4.5f * u, center = pt(50f, 46f))
            }
            if (extraDetail) {
                // Extra side antenna
                drawRoundRect(
                    color = c(AmberSecondary),
                    topLeft = pt(72f, 34f),
                    size = Size(14f * u, 6f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
            }
        }

        SilhouetteFigure.ROBOT -> {
            // Antenna (asymmetric offset on left!)
            if (!missingDetail) {
                drawLine(
                    color = c(AmberSecondary),
                    start = pt(36f, 22f),
                    end = pt(36f, 10f),
                    strokeWidth = 4f * u,
                    cap = StrokeCap.Round
                )
                drawCircle(color = c(CoralError), radius = 5f * u, center = pt(36f, 10f))
            }
            if (extraDetail) {
                drawLine(
                    color = c(AmberSecondary),
                    start = pt(64f, 22f),
                    end = pt(64f, 10f),
                    strokeWidth = 4f * u,
                    cap = StrokeCap.Round
                )
                drawCircle(color = c(CoralError), radius = 5f * u, center = pt(64f, 10f))
            }
            // Head
            drawRoundRect(
                color = c(SkyCyan),
                topLeft = pt(30f, 20f),
                size = Size(40f * u, 24f * u),
                cornerRadius = CornerRadius(6f * u, 6f * u)
            )
            // Raised left arm & lowered right arm (asymmetric!)
            drawRoundRect(
                color = c(AmberSecondary),
                topLeft = pt(14f, 32f),
                size = Size(14f * u, 26f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            drawRoundRect(
                color = c(AmberSecondary),
                topLeft = pt(72f, 48f),
                size = Size(14f * u, 26f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            // Torso
            drawRoundRect(
                color = c(CobaltPrimary),
                topLeft = pt(28f, 46f),
                size = Size(44f * u, 30f * u),
                cornerRadius = CornerRadius(7f * u, 7f * u)
            )
            // Legs
            drawRoundRect(
                color = c(PlumViolet),
                topLeft = pt(34f, 76f),
                size = Size(12f * u, 16f * u),
                cornerRadius = CornerRadius(4f * u, 4f * u)
            )
            drawRoundRect(
                color = c(PlumViolet),
                topLeft = pt(54f, 76f),
                size = Size(12f * u, 16f * u),
                cornerRadius = CornerRadius(4f * u, 4f * u)
            )
            if (!isShadow) {
                drawCircle(Color.White, radius = 4f * u, center = pt(41f, 31f))
                drawCircle(Color.White, radius = 4f * u, center = pt(59f, 31f))
                drawRoundRect(
                    color = MintTertiary,
                    topLeft = pt(38f, 55f),
                    size = Size(24f * u, 10f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
            }
        }

        SilhouetteFigure.SAILBOAT -> {
            // Hull
            val hull = Path().apply {
                moveTo(pt(14f, 66f).x, pt(14f, 66f).y)
                lineTo(pt(86f, 66f).x, pt(86f, 66f).y)
                lineTo(pt(74f, 84f).x, pt(74f, 84f).y)
                lineTo(pt(26f, 84f).x, pt(26f, 84f).y)
                close()
            }
            drawPath(hull, color = c(CobaltPrimary))
            // Mast
            drawLine(c(InkPrimary), pt(48f, 16f), pt(48f, 68f), strokeWidth = 4f * u)
            // Large left sail
            val mainSail = Path().apply {
                moveTo(pt(46f, 18f).x, pt(46f, 18f).y)
                lineTo(pt(18f, 62f).x, pt(18f, 62f).y)
                lineTo(pt(46f, 62f).x, pt(46f, 62f).y)
                close()
            }
            drawPath(mainSail, color = c(AmberSecondary))
            // Small right sail
            if (!missingDetail) {
                val sideSail = Path().apply {
                    moveTo(pt(50f, 28f).x, pt(50f, 28f).y)
                    lineTo(pt(76f, 62f).x, pt(76f, 62f).y)
                    lineTo(pt(50f, 62f).x, pt(50f, 62f).y)
                    close()
                }
                drawPath(sideSail, color = c(CoralError))
            }
            // Top flag pointing right
            val flag = Path().apply {
                moveTo(pt(48f, 12f).x, pt(48f, 12f).y)
                lineTo(pt(64f, 17f).x, pt(64f, 17f).y)
                lineTo(pt(48f, 22f).x, pt(48f, 22f).y)
                close()
            }
            drawPath(flag, color = c(MintTertiary))
            if (extraDetail) {
                drawCircle(color = c(OrangeWarm), radius = 8f * u, center = pt(82f, 24f))
            }
        }

        SilhouetteFigure.HOUSE -> {
            // Chimney on left
            if (!missingDetail) {
                drawRoundRect(
                    color = c(CoralError),
                    topLeft = pt(26f, 16f),
                    size = Size(12f * u, 24f * u),
                    cornerRadius = CornerRadius(2f * u, 2f * u)
                )
            }
            // Roof
            val roof = Path().apply {
                moveTo(pt(50f, 16f).x, pt(50f, 16f).y)
                lineTo(pt(86f, 48f).x, pt(86f, 48f).y)
                lineTo(pt(14f, 48f).x, pt(14f, 48f).y)
                close()
            }
            drawPath(roof, color = c(OrangeWarm))
            // Walls
            drawRoundRect(
                color = c(AmberSecondary),
                topLeft = pt(22f, 46f),
                size = Size(56f * u, 40f * u),
                cornerRadius = CornerRadius(4f * u, 4f * u)
            )
            // Side garage/tree on right
            if (extraDetail) {
                drawRoundRect(
                    color = c(MintTertiary),
                    topLeft = pt(78f, 56f),
                    size = Size(14f * u, 30f * u),
                    cornerRadius = CornerRadius(4f * u, 4f * u)
                )
            }
            if (!isShadow) {
                drawRoundRect(
                    color = CobaltPrimary,
                    topLeft = pt(34f, 60f),
                    size = Size(14f * u, 26f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
                drawCircle(SkyCyan, radius = 7f * u, center = pt(63f, 64f))
            }
        }

        SilhouetteFigure.BUTTERFLY -> {
            // Wings (asymmetric spot/curl or missing bottom wing)
            drawCircle(c(PlumViolet), radius = 19f * u, center = pt(30f, 36f))
            drawCircle(c(PlumViolet), radius = 19f * u, center = pt(70f, 36f))
            drawCircle(c(CoralError), radius = 14f * u, center = pt(33f, 66f))
            if (!missingDetail) {
                drawCircle(c(CoralError), radius = 14f * u, center = pt(67f, 66f))
            }
            if (extraDetail) {
                drawCircle(c(AmberSecondary), radius = 9f * u, center = pt(16f, 52f))
                drawCircle(c(AmberSecondary), radius = 9f * u, center = pt(84f, 52f))
            }
            // Body
            drawRoundRect(
                color = c(InkPrimary),
                topLeft = pt(45f, 24f),
                size = Size(10f * u, 54f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            // Antennae (left curved taller than right for mirror check)
            drawLine(c(InkPrimary), pt(48f, 25f), pt(34f, 10f), strokeWidth = 3.5f * u, cap = StrokeCap.Round)
            drawLine(c(InkPrimary), pt(52f, 25f), pt(64f, 14f), strokeWidth = 3.5f * u, cap = StrokeCap.Round)
            drawCircle(c(AmberSecondary), radius = 4f * u, center = pt(34f, 10f))
        }

        SilhouetteFigure.FLOWER -> {
            // Stem
            drawRoundRect(
                color = c(MintTertiary),
                topLeft = pt(46f, 48f),
                size = Size(8f * u, 40f * u),
                cornerRadius = CornerRadius(4f * u, 4f * u)
            )
            // Left leaf
            drawOval(color = c(MintTertiary), topLeft = pt(22f, 62f), size = Size(24f * u, 13f * u))
            // Right leaf (higher up!)
            if (!missingDetail) {
                drawOval(color = c(MintTertiary), topLeft = pt(54f, 54f), size = Size(22f * u, 12f * u))
            }
            if (extraDetail) {
                drawOval(color = c(MintTertiary), topLeft = pt(54f, 74f), size = Size(22f * u, 12f * u))
            }
            // 5 Petals
            for (i in 0 until 5) {
                val angle = (-90.0 + i * 72.0) * (PI / 180.0)
                val px = 50f + (18f * cos(angle)).toFloat()
                val py = 32f + (18f * sin(angle)).toFloat()
                drawCircle(color = c(CoralError), radius = 12f * u, center = pt(px, py))
            }
            drawCircle(color = c(AmberSecondary), radius = 10f * u, center = pt(50f, 32f))
        }

        SilhouetteFigure.CAT -> {
            // Tail curving left
            if (!missingDetail) {
                val tail = Path().apply {
                    moveTo(pt(30f, 76f).x, pt(30f, 76f).y)
                    cubicTo(
                        pt(10f, 74f).x, pt(10f, 74f).y,
                        pt(10f, 44f).x, pt(10f, 44f).y,
                        pt(22f, 46f).x, pt(22f, 46f).y
                    )
                }
                drawPath(
                    tail,
                    color = c(OrangeWarm),
                    style = Stroke(width = 8f * u, cap = StrokeCap.Round)
                )
            }
            if (extraDetail) {
                drawCircle(color = c(CoralError), radius = 7f * u, center = pt(78f, 78f))
            }
            // Body
            drawOval(color = c(OrangeWarm), topLeft = pt(30f, 46f), size = Size(40f * u, 40f * u))
            // Ears
            val leftEar = Path().apply {
                moveTo(pt(34f, 30f).x, pt(34f, 30f).y)
                lineTo(pt(32f, 12f).x, pt(32f, 12f).y)
                lineTo(pt(46f, 22f).x, pt(46f, 22f).y)
                close()
            }
            val rightEar = Path().apply {
                moveTo(pt(66f, 30f).x, pt(66f, 30f).y)
                lineTo(pt(68f, 12f).x, pt(68f, 12f).y)
                lineTo(pt(54f, 22f).x, pt(54f, 22f).y)
                close()
            }
            drawPath(leftEar, color = c(OrangeWarm))
            drawPath(rightEar, color = c(OrangeWarm))
            // Head
            drawCircle(color = c(OrangeWarm), radius = 18f * u, center = pt(50f, 34f))
            if (!isShadow) {
                drawCircle(InkPrimary, radius = 2.6f * u, center = pt(43f, 33f))
                drawCircle(InkPrimary, radius = 2.6f * u, center = pt(57f, 33f))
                drawCircle(CoralError, radius = 2.5f * u, center = pt(50f, 38f))
            }
        }

        SilhouetteFigure.TREE -> {
            // Trunk
            drawRoundRect(
                color = c(Color(0xFF92400E)),
                topLeft = pt(43f, 56f),
                size = Size(14f * u, 34f * u),
                cornerRadius = CornerRadius(4f * u, 4f * u)
            )
            // Asymmetric side branch on right
            if (!missingDetail) {
                drawLine(
                    color = c(Color(0xFF92400E)),
                    start = pt(54f, 70f),
                    end = pt(74f, 56f),
                    strokeWidth = 6f * u,
                    cap = StrokeCap.Round
                )
                drawCircle(color = c(MintTertiary), radius = 10f * u, center = pt(76f, 54f))
            }
            if (extraDetail) {
                drawCircle(color = c(MintTertiary), radius = 10f * u, center = pt(20f, 64f))
            }
            // Canopy puffs
            drawCircle(color = c(MintTertiary), radius = 22f * u, center = pt(50f, 32f))
            drawCircle(color = c(MintTertiary), radius = 17f * u, center = pt(32f, 44f))
            drawCircle(color = c(MintTertiary), radius = 17f * u, center = pt(68f, 44f))
            if (!isShadow) {
                drawCircle(CoralError, radius = 4f * u, center = pt(42f, 30f))
                drawCircle(CoralError, radius = 4f * u, center = pt(60f, 42f))
                drawCircle(CoralError, radius = 4f * u, center = pt(34f, 48f))
            }
        }

        SilhouetteFigure.TRAIN -> {
            // Chimney on right front
            if (!missingDetail) {
                drawRoundRect(
                    color = c(CoralError),
                    topLeft = pt(62f, 22f),
                    size = Size(12f * u, 22f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
                drawCircle(c(SkyCyan), radius = 5f * u, center = pt(72f, 14f))
            }
            // Cabin on left
            drawRoundRect(
                color = c(CobaltPrimary),
                topLeft = pt(16f, 28f),
                size = Size(30f * u, 44f * u),
                cornerRadius = CornerRadius(6f * u, 6f * u)
            )
            // Boiler body
            drawRoundRect(
                color = c(AmberSecondary),
                topLeft = pt(40f, 42f),
                size = Size(42f * u, 30f * u),
                cornerRadius = CornerRadius(6f * u, 6f * u)
            )
            // Front bumper
            val bumper = Path().apply {
                moveTo(pt(82f, 56f).x, pt(82f, 56f).y)
                lineTo(pt(92f, 72f).x, pt(92f, 72f).y)
                lineTo(pt(82f, 72f).x, pt(82f, 72f).y)
                close()
            }
            drawPath(bumper, color = c(CoralError))
            // Wheels
            drawCircle(c(InkPrimary), radius = 10f * u, center = pt(30f, 78f))
            drawCircle(c(InkPrimary), radius = 8f * u, center = pt(56f, 80f))
            drawCircle(c(InkPrimary), radius = 8f * u, center = pt(74f, 80f))
            if (extraDetail) {
                drawRoundRect(
                    color = c(MintTertiary),
                    topLeft = pt(10f, 18f),
                    size = Size(12f * u, 14f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
            }
            if (!isShadow) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = pt(22f, 35f),
                    size = Size(16f * u, 14f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
            }
        }

        SilhouetteFigure.CROWN -> {
            // Base band
            drawRoundRect(
                color = c(AmberSecondary),
                topLeft = pt(18f, 64f),
                size = Size(64f * u, 18f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            // 3 peaks (asymmetric tall right peak!)
            val crownPath = Path().apply {
                moveTo(pt(18f, 66f).x, pt(18f, 66f).y)
                lineTo(pt(14f, 30f).x, pt(14f, 30f).y)
                lineTo(pt(34f, 48f).x, pt(34f, 48f).y)
                lineTo(pt(50f, 20f).x, pt(50f, 20f).y)
                lineTo(pt(66f, 48f).x, pt(66f, 48f).y)
                lineTo(pt(86f, 26f).x, pt(86f, 26f).y)
                lineTo(pt(82f, 66f).x, pt(82f, 66f).y)
                close()
            }
            drawPath(crownPath, color = c(AmberSecondary))
            drawCircle(c(CoralError), radius = 5f * u, center = pt(14f, 28f))
            drawCircle(c(CobaltPrimary), radius = 6f * u, center = pt(50f, 18f))
            if (!missingDetail) {
                drawCircle(c(CoralError), radius = 5f * u, center = pt(86f, 24f))
            }
            if (extraDetail) {
                drawCircle(c(MintTertiary), radius = 6f * u, center = pt(50f, 88f))
            }
            if (!isShadow) {
                drawCircle(CoralError, radius = 4.5f * u, center = pt(50f, 73f))
                drawCircle(CobaltPrimary, radius = 3.5f * u, center = pt(32f, 73f))
                drawCircle(MintTertiary, radius = 3.5f * u, center = pt(68f, 73f))
            }
        }

        SilhouetteFigure.FISH -> {
            // Tail on left (asymmetric top fin larger)
            val tail = Path().apply {
                moveTo(pt(30f, 50f).x, pt(30f, 50f).y)
                lineTo(pt(10f, 26f).x, pt(10f, 26f).y)
                lineTo(pt(16f, 50f).x, pt(16f, 50f).y)
                lineTo(pt(10f, 70f).x, pt(10f, 70f).y)
                close()
            }
            drawPath(tail, color = c(OrangeWarm))
            // Top dorsal fin
            if (!missingDetail) {
                val dorsal = Path().apply {
                    moveTo(pt(42f, 32f).x, pt(42f, 32f).y)
                    lineTo(pt(56f, 12f).x, pt(56f, 12f).y)
                    lineTo(pt(64f, 34f).x, pt(64f, 34f).y)
                    close()
                }
                drawPath(dorsal, color = c(CoralError))
            }
            // Body
            drawOval(color = c(SkyCyan), topLeft = pt(28f, 28f), size = Size(58f * u, 44f * u))
            if (extraDetail) {
                drawCircle(c(SkyCyan), radius = 6f * u, center = pt(86f, 22f))
            }
            if (!isShadow) {
                drawCircle(Color.White, radius = 6f * u, center = pt(70f, 44f))
                drawCircle(InkPrimary, radius = 3f * u, center = pt(72f, 44f))
            }
        }

        SilhouetteFigure.UMBRELLA -> {
            // Canopy
            drawArc(
                color = c(PlumViolet),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = pt(14f, 22f),
                size = Size(72f * u, 60f * u)
            )
            // Top tip
            if (!missingDetail) {
                drawRoundRect(
                    color = c(AmberSecondary),
                    topLeft = pt(47f, 12f),
                    size = Size(6f * u, 12f * u),
                    cornerRadius = CornerRadius(3f * u, 3f * u)
                )
            }
            // Handle curving right
            drawLine(c(AmberSecondary), pt(50f, 52f), pt(50f, 78f), strokeWidth = 6f * u, cap = StrokeCap.Round)
            drawArc(
                color = c(AmberSecondary),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = pt(50f, 70f),
                size = Size(18f * u, 18f * u),
                style = Stroke(width = 6f * u, cap = StrokeCap.Round)
            )
            if (extraDetail) {
                drawCircle(c(SkyCyan), radius = 6f * u, center = pt(20f, 74f))
            }
            if (!isShadow) {
                drawCircle(AmberSecondary, radius = 5f * u, center = pt(34f, 38f))
                drawCircle(CoralError, radius = 5f * u, center = pt(50f, 34f))
                drawCircle(MintTertiary, radius = 5f * u, center = pt(66f, 38f))
            }
        }

        SilhouetteFigure.AIRPLANE -> {
            // Tail fin on left
            if (!missingDetail) {
                val tailFin = Path().apply {
                    moveTo(pt(16f, 46f).x, pt(16f, 46f).y)
                    lineTo(pt(12f, 22f).x, pt(12f, 22f).y)
                    lineTo(pt(30f, 46f).x, pt(30f, 46f).y)
                    close()
                }
                drawPath(tailFin, color = c(CoralError))
            }
            // Fuselage pointing right
            drawRoundRect(
                color = c(CobaltPrimary),
                topLeft = pt(14f, 42f),
                size = Size(72f * u, 18f * u),
                cornerRadius = CornerRadius(9f * u, 9f * u)
            )
            // Top wing
            val topWing = Path().apply {
                moveTo(pt(42f, 44f).x, pt(44f, 44f).y)
                lineTo(pt(34f, 18f).x, pt(34f, 18f).y)
                lineTo(pt(58f, 44f).x, pt(58f, 44f).y)
                close()
            }
            drawPath(topWing, color = c(AmberSecondary))
            // Bottom wing
            val bottomWing = Path().apply {
                moveTo(pt(44f, 58f).x, pt(44f, 58f).y)
                lineTo(pt(34f, 84f).x, pt(34f, 84f).y)
                lineTo(pt(62f, 58f).x, pt(62f, 58f).y)
                close()
            }
            drawPath(bottomWing, color = c(AmberSecondary))
            if (extraDetail) {
                drawCircle(c(CoralError), radius = 6f * u, center = pt(90f, 51f))
            }
            if (!isShadow) {
                drawCircle(Color.White, radius = 3.5f * u, center = pt(46f, 51f))
                drawCircle(Color.White, radius = 3.5f * u, center = pt(58f, 51f))
                drawCircle(Color.White, radius = 3.5f * u, center = pt(70f, 51f))
            }
        }

        SilhouetteFigure.CASTLE -> {
            // Left tall tower
            drawRoundRect(
                color = c(CobaltPrimary),
                topLeft = pt(16f, 34f),
                size = Size(20f * u, 52f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u)
            )
            val leftRoof = Path().apply {
                moveTo(pt(26f, 14f).x, pt(26f, 14f).y)
                lineTo(pt(38f, 36f).x, pt(38f, 36f).y)
                lineTo(pt(14f, 36f).x, pt(14f, 36f).y)
                close()
            }
            drawPath(leftRoof, color = c(CoralError))
            // Center wall
            drawRoundRect(
                color = c(AmberSecondary),
                topLeft = pt(34f, 48f),
                size = Size(32f * u, 38f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u)
            )
            // Right shorter tower + flag
            drawRoundRect(
                color = c(CobaltPrimary),
                topLeft = pt(64f, 42f),
                size = Size(20f * u, 44f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u)
            )
            if (!missingDetail) {
                drawLine(c(InkPrimary), pt(74f, 22f), pt(74f, 42f), strokeWidth = 3f * u)
                val flag = Path().apply {
                    moveTo(pt(74f, 22f).x, pt(74f, 22f).y)
                    lineTo(pt(88f, 27f).x, pt(88f, 27f).y)
                    lineTo(pt(74f, 32f).x, pt(74f, 32f).y)
                    close()
                }
                drawPath(flag, color = c(MintTertiary))
            }
            if (extraDetail) {
                drawCircle(c(AmberSecondary), radius = 6f * u, center = pt(50f, 36f))
            }
            if (!isShadow) {
                drawRoundRect(
                    color = Color(0xFF78350F),
                    topLeft = pt(43f, 64f),
                    size = Size(14f * u, 22f * u),
                    cornerRadius = CornerRadius(7f * u, 7f * u)
                )
            }
        }
    }
}
