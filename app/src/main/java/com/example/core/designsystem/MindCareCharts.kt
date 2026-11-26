package com.example.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class AreaChartPoint(
  val key: String,
  val label: String,
  val primaryValue: Float,
  val secondaryValue: Float = 0f,
)

@Composable
fun SmoothAreaLineChartCard(
  title: String,
  subtitle: String,
  headlineMetric: String,
  trendBadge: String?,
  points: List<AreaChartPoint>,
  primaryLabel: String,
  secondaryLabel: String? = null,
  primaryColor: Color = MindCarePalette.IndigoPrimary,
  secondaryColor: Color = MindCarePalette.RosePink,
  chartTag: String = "smooth_area_chart",
  onPointClick: ((AreaChartPoint) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val anim = remember(points) { Animatable(0f) }
  var selectedIdx by remember(points) { mutableIntStateOf(-1) }

  LaunchedEffect(points) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
  }

  TactileBentoCard(
    modifier = modifier.fillMaxWidth(),
    glowColor = primaryColor,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
      }
      if (trendBadge != null) {
        StatusBadgeChip(
          label = trendBadge,
          containerColor = MindCarePalette.PositiveBg,
          contentColor = MindCarePalette.PositiveInk,
          showDot = true,
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = headlineMetric,
        style = MaterialTheme.typography.headlineSmall.merge(TabularNumStyle),
        color = MindCarePalette.Ink900,
      )
      if (selectedIdx in points.indices) {
        val pt = points[selectedIdx]
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MindCarePalette.Ink900,
        ) {
          Text(
            text = "${pt.label} : ${pt.primaryValue.toInt()}" +
              if (secondaryLabel != null) " · ${pt.secondaryValue.toInt()}" else "",
            style = MaterialTheme.typography.labelMedium.merge(TabularNumStyle),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (points.isEmpty()) {
      Text(
        text = "Aucune donnée mesurée sur la période.",
        style = MaterialTheme.typography.bodySmall,
        color = MindCarePalette.Ink400,
        modifier = Modifier.padding(vertical = 24.dp),
      )
    } else {
      val maxVal = (points.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) } ?: 1f).coerceAtLeast(1f)
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(164.dp)
          .pointerInput(points) {
            detectTapGestures { offset ->
              val n = points.size.coerceAtLeast(1)
              val step = size.width.toFloat() / (n - 1).coerceAtLeast(1)
              val idx = ((offset.x / step) + 0.5f).toInt().coerceIn(0, n - 1)
              selectedIdx = idx
              onPointClick?.invoke(points[idx])
            }
          }
          .testTag(chartTag),
      ) {
        val topPad = 14.dp.toPx()
        val bottomPad = 10.dp.toPx()
        val drawH = (size.height - topPad - bottomPad).coerceAtLeast(24f)

        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { f ->
          val y = topPad + drawH * (1f - f)
          drawLine(
            color = MindCarePalette.Border.copy(alpha = 0.75f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val coords = points.mapIndexed { idx, p ->
          val x = if (points.size == 1) size.width / 2f else (idx.toFloat() / (points.size - 1)) * size.width
          val y = topPad + drawH * (1f - (p.primaryValue / maxVal) * anim.value)
          Offset(x, y)
        }

        val linePath = Path().apply {
          if (coords.isNotEmpty()) {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
              val prev = coords[i - 1]
              val curr = coords[i]
              val midX = (prev.x + curr.x) / 2f
              cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
          }
        }

        if (coords.size >= 2) {
          val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, topPad + drawH)
            lineTo(coords.first().x, topPad + drawH)
            close()
          }
          drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
              colors = listOf(
                primaryColor.copy(alpha = 0.28f),
                primaryColor.copy(alpha = 0.02f),
              ),
              startY = topPad,
              endY = topPad + drawH,
            ),
          )
        }

        drawPath(
          path = linePath,
          brush = Brush.horizontalGradient(listOf(primaryColor, MindCarePalette.CyanAqua)),
          style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
        )

        if (secondaryLabel != null) {
          val secCoords = points.mapIndexed { idx, p ->
            val x = if (points.size == 1) size.width / 2f else (idx.toFloat() / (points.size - 1)) * size.width
            val y = topPad + drawH * (1f - (p.secondaryValue / maxVal) * anim.value)
            Offset(x, y)
          }
          val secPath = Path().apply {
            if (secCoords.isNotEmpty()) {
              moveTo(secCoords.first().x, secCoords.first().y)
              for (i in 1 until secCoords.size) {
                val prev = secCoords[i - 1]
                val curr = secCoords[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
              }
            }
          }
          drawPath(
            path = secPath,
            color = secondaryColor,
            style = Stroke(
              width = 2.dp.toPx(),
              cap = StrokeCap.Round,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
            ),
          )
        }

        coords.forEachIndexed { idx, pt ->
          val isSel = idx == selectedIdx
          if (isSel) {
            drawLine(
              color = primaryColor.copy(alpha = 0.45f),
              start = Offset(pt.x, topPad),
              end = Offset(pt.x, topPad + drawH),
              strokeWidth = 1.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            drawCircle(color = primaryColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = pt)
          }
          drawCircle(color = Color.White, radius = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx(), center = pt)
          drawCircle(
            color = primaryColor,
            radius = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx(),
            center = pt,
            style = Stroke(width = 2.2.dp.toPx()),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
        if (points.size > 2) {
          Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
        }
        Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ChartLegendItem(primaryLabel, primaryColor)
        if (secondaryLabel != null) {
          ChartLegendItem(secondaryLabel, secondaryColor)
        }
      }
    }
  }
}

data class DonutSlice(
  val key: String,
  val label: String,
  val value: Int,
  val color: Color,
)

@Composable
fun AnimatedDonutChartCard(
  title: String,
  subtitle: String,
  centerLabel: String,
  centerCaption: String,
  slices: List<DonutSlice>,
  onSliceClick: ((DonutSlice) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val total = slices.sumOf { it.value }.coerceAtLeast(1)
  val anim = remember(slices) { Animatable(0f) }
  LaunchedEffect(slices) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
  }

  TactileBentoCard(modifier = modifier.fillMaxWidth(), glowColor = MindCarePalette.CyanAqua) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
    Spacer(modifier = Modifier.height(14.dp))

    if (slices.isEmpty() || slices.all { it.value == 0 }) {
      Text("Aucune donnée enregistrée.", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400)
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier = Modifier.size(124.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(124.dp)) {
            val strokeW = 16.dp.toPx()
            val inset = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            var startAngle = -90f
            slices.forEach { s ->
              val sweep = (s.value.toFloat() / total) * 360f * anim.value
              if (sweep > 1f) {
                drawArc(
                  color = s.color,
                  startAngle = startAngle,
                  sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                  useCenter = false,
                  topLeft = Offset(inset, inset),
                  size = arcSize,
                  style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
              }
              startAngle += sweep
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = centerLabel,
              style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle),
              color = MindCarePalette.Ink900,
            )
            Text(
              text = centerCaption,
              style = MaterialTheme.typography.labelSmall,
              color = MindCarePalette.Ink500,
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          slices.forEach { s ->
            val pct = ((s.value * 100f) / total).toInt()
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .then(if (onSliceClick != null) Modifier.clickable { onSliceClick(s) } else Modifier)
                .padding(horizontal = 6.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(s.color))
                Text(
                  text = s.label,
                  style = MaterialTheme.typography.bodySmall,
                  color = MindCarePalette.Ink800,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "${s.value} ($pct%)",
                style = MaterialTheme.typography.labelMedium.merge(TabularNumStyle),
                color = MindCarePalette.Ink900,
              )
            }
          }
        }
      }
    }
  }
}

data class RankedBarItem(
  val key: String,
  val label: String,
  val value: Int,
  val detail: String? = null,
)

@Composable
fun RankedBarsChartCard(
  title: String,
  subtitle: String,
  items: List<RankedBarItem>,
  startColor: Color,
  endColor: Color,
  onBarClick: ((RankedBarItem) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val maxVal = (items.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
  TactileBentoCard(modifier = modifier.fillMaxWidth(), glowColor = startColor) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
    Spacer(modifier = Modifier.height(12.dp))
    if (items.isEmpty()) {
      Text("Aucune donnée sur la période.", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400)
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { row ->
          val frac = row.value.toFloat() / maxVal
          val valueTxt = if (row.detail != null) "${row.value} · ${row.detail}" else "${row.value}"
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .then(if (onBarClick != null) Modifier.clickable { onBarClick(row) } else Modifier)
              .padding(vertical = 2.dp),
          ) {
            AnimatedGradientProgressBar(
              label = row.label,
              valueLabel = valueTxt,
              progress = frac,
              startColor = startColor,
              endColor = endColor,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ChartLegendItem(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink500)
  }
}

@Composable
fun PairedBarGroupCard(
  title: String,
  subtitle: String,
  groups: List<Triple<String, Int, Int>>, // label, firstValue, secondValue
  firstLabel: String,
  secondLabel: String,
  firstColor: Color = MindCarePalette.Brand500,
  secondColor: Color = MindCarePalette.RosePink,
  chartTag: String = "paired_bar_chart",
  onGroupClick: ((String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val anim = remember(groups) { Animatable(0f) }
  var selectedIdx by remember(groups) { mutableIntStateOf(-1) }
  LaunchedEffect(groups) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(640, easing = FastOutSlowInEasing))
  }

  TactileBentoCard(modifier = modifier.fillMaxWidth(), glowColor = firstColor) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
      }
      if (selectedIdx in groups.indices) {
        val g = groups[selectedIdx]
        Surface(shape = RoundedCornerShape(10.dp), color = MindCarePalette.Ink900) {
          Text(
            text = "${g.first} : ${g.second} / ${g.third}",
            style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    if (groups.isEmpty()) {
      Text("Aucune donnée mesurée.", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400)
    } else {
      val maxVal = (groups.maxOfOrNull { maxOf(it.second, it.third) } ?: 1).coerceAtLeast(1)
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp)
          .pointerInput(groups) {
            detectTapGestures { offset ->
              val n = groups.size.coerceAtLeast(1)
              val w = size.width.toFloat() / n
              val idx = (offset.x / w).toInt().coerceIn(0, n - 1)
              selectedIdx = idx
              onGroupClick?.invoke(groups[idx].first)
            }
          }
          .testTag(chartTag),
      ) {
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { f ->
          val y = size.height * (1f - f)
          drawLine(MindCarePalette.Border.copy(alpha = 0.75f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val n = groups.size.coerceAtLeast(1)
        val groupW = size.width / n
        val barW = (groupW * 0.32f).coerceIn(5f, 22.dp.toPx())
        groups.forEachIndexed { idx, (_, a, b) ->
          val x0 = idx * groupW + (groupW - barW * 2 - 4f) / 2f
          val h1 = (a.toFloat() / maxVal) * size.height * anim.value
          val h2 = (b.toFloat() / maxVal) * size.height * anim.value
          val alpha = if (selectedIdx == -1 || selectedIdx == idx) 1f else 0.45f
          if (h1 > 0f) {
            drawRoundRect(
              color = firstColor.copy(alpha = alpha),
              topLeft = Offset(x0, size.height - h1),
              size = Size(barW, h1),
              cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
          }
          if (h2 > 0f) {
            drawRoundRect(
              color = secondColor.copy(alpha = alpha),
              topLeft = Offset(x0 + barW + 4f, size.height - h2),
              size = Size(barW, h2),
              cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(groups.first().first, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
        Text(groups.last().first, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        ChartLegendItem(firstLabel, firstColor)
        ChartLegendItem(secondLabel, secondColor)
      }
    }
  }
}

data class VerticalBarItem(
  val key: String,
  val label: String,
  val value: Int,
)

@Composable
fun VerticalColumnChartCard(
  title: String,
  subtitle: String,
  items: List<VerticalBarItem>,
  startColor: Color = MindCarePalette.IndigoPrimary,
  endColor: Color = MindCarePalette.CyanAqua,
  badgeText: String? = null,
  chartTag: String = "vertical_column_chart",
  onBarClick: ((VerticalBarItem) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val anim = remember(items) { Animatable(0f) }
  var selectedIdx by remember(items) { mutableIntStateOf(-1) }
  LaunchedEffect(items) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
  }

  TactileBentoCard(modifier = modifier.fillMaxWidth(), glowColor = startColor) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
      }
      if (selectedIdx in items.indices) {
        val it = items[selectedIdx]
        Surface(shape = RoundedCornerShape(10.dp), color = MindCarePalette.Ink900) {
          Text(
            text = "${it.label} : ${it.value}",
            style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      } else if (badgeText != null) {
        StatusBadgeChip(
          label = badgeText,
          containerColor = startColor.copy(alpha = 0.14f),
          contentColor = startColor,
          showDot = true,
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    if (items.isEmpty() || items.all { it.value == 0 }) {
      Text("Aucune donnée sur la période.", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400)
    } else {
      val maxVal = (items.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(124.dp)
          .pointerInput(items) {
            detectTapGestures { offset ->
              val n = items.size.coerceAtLeast(1)
              val idx = (offset.x / (size.width.toFloat() / n)).toInt().coerceIn(0, n - 1)
              selectedIdx = idx
              onBarClick?.invoke(items[idx])
            }
          }
          .testTag(chartTag),
      ) {
        listOf(0.33f, 0.66f, 1f).forEach { f ->
          val y = size.height * (1f - f)
          drawLine(MindCarePalette.Border.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val n = items.size.coerceAtLeast(1)
        val slotW = size.width / n
        val barW = (slotW * 0.54f).coerceIn(8f, 28.dp.toPx())
        items.forEachIndexed { idx, item ->
          val h = ((item.value.toFloat() / maxVal) * size.height * anim.value).coerceAtLeast(if (item.value > 0) 6f else 2f)
          val x = idx * slotW + (slotW - barW) / 2f
          val alpha = if (selectedIdx == -1 || selectedIdx == idx) 1f else 0.42f
          drawRoundRect(
            brush = Brush.verticalGradient(listOf(startColor.copy(alpha = alpha), endColor.copy(alpha = alpha))),
            topLeft = Offset(x, size.height - h),
            size = Size(barW, h),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        items.forEach { item ->
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(item.label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink500, maxLines = 1)
            Text("${item.value}", style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle), color = MindCarePalette.Ink900, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
fun SparklineCanvas(
  values: List<Float>,
  lineColor: Color = Color.White,
  fillTopColor: Color = Color.White.copy(alpha = 0.28f),
  modifier: Modifier = Modifier,
) {
  val anim = remember(values) { Animatable(0f) }
  LaunchedEffect(values) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
  }
  Canvas(modifier = modifier) {
    if (values.size < 2) return@Canvas
    val maxV = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    val minV = (values.minOrNull() ?: 0f).coerceAtMost(maxV - 1f)
    val span = (maxV - minV).coerceAtLeast(1f)
    val pad = 4.dp.toPx()
    val drawH = (size.height - pad * 2).coerceAtLeast(8f)

    val coords = values.mapIndexed { idx, v ->
      val x = (idx.toFloat() / (values.size - 1)) * size.width
      val norm = (v - minV) / span
      val y = pad + drawH * (1f - norm * anim.value)
      Offset(x, y)
    }

    val linePath = Path().apply {
      moveTo(coords.first().x, coords.first().y)
      for (i in 1 until coords.size) {
        val prev = coords[i - 1]
        val curr = coords[i]
        val midX = (prev.x + curr.x) / 2f
        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
      }
    }
    val fillPath = Path().apply {
      addPath(linePath)
      lineTo(coords.last().x, size.height)
      lineTo(coords.first().x, size.height)
      close()
    }
    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(listOf(fillTopColor, Color.Transparent)),
    )
    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
    )
    val last = coords.last()
    drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 7.dp.toPx(), center = last)
    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = last)
  }
}

