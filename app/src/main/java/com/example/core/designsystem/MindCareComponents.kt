package com.example.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun AtmosphericBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val inf = rememberInfiniteTransition(label = "bgOrbs")
  val driftX by inf.animateFloat(
    initialValue = -0.04f,
    targetValue = 0.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(9000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "driftX",
  )
  val driftY by inf.animateFloat(
    initialValue = -0.03f,
    targetValue = 0.03f,
    animationSpec = infiniteRepeatable(
      animation = tween(7500, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "driftY",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            MindCarePalette.SoftAtmosphereTop,
            MindCarePalette.SoftAtmosphereMid,
            MindCarePalette.SoftAtmosphereBottom,
          ),
        ),
      ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val indigoCenter = Offset(size.width * (0.86f + driftX), size.height * (0.09f + driftY))
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            MindCarePalette.IndigoPrimary.copy(alpha = 0.22f),
            MindCarePalette.VioletOrchid.copy(alpha = 0.09f),
            Color.Transparent,
          ),
          center = indigoCenter,
          radius = size.width * 0.72f,
        ),
        center = indigoCenter,
        radius = size.width * 0.72f,
      )
      val aquaCenter = Offset(size.width * (0.10f - driftX), size.height * (0.26f - driftY))
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            MindCarePalette.BrandMintGlow.copy(alpha = 0.20f),
            MindCarePalette.CyanAqua.copy(alpha = 0.08f),
            Color.Transparent,
          ),
          center = aquaCenter,
          radius = size.width * 0.58f,
        ),
        center = aquaCenter,
        radius = size.width * 0.58f,
      )
      val roseCenter = Offset(size.width * 0.78f, size.height * 0.72f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            MindCarePalette.RosePink.copy(alpha = 0.10f),
            Color.Transparent,
          ),
          center = roseCenter,
          radius = size.width * 0.52f,
        ),
        center = roseCenter,
        radius = size.width * 0.52f,
      )
    }
    content()
  }
}

@Composable
fun StaggeredEntrance(
  index: Int,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    delay((index.coerceAtMost(8) * 35L))
    visible = true
  }
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(300)) + slideInVertically(
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
      ),
      initialOffsetY = { it / 8 },
    ),
    modifier = modifier,
  ) {
    content()
  }
}

@Composable
fun TactileBentoCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  cornerRadius: Dp = 24.dp,
  containerColor: Color = MindCarePalette.FrostedGlass,
  borderColor: Color = MindCarePalette.BorderGlassHighlight,
  glowColor: Color = MindCarePalette.IndigoPrimary,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && onClick != null) 0.975f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "cardScale",
  )

  val shape = RoundedCornerShape(cornerRadius)
  Surface(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .shadow(
        elevation = if (onClick != null) 10.dp else 5.dp,
        shape = shape,
        ambientColor = glowColor.copy(alpha = 0.14f),
        spotColor = glowColor.copy(alpha = 0.18f),
      )
      .clip(shape)
      .then(
        if (onClick != null) {
          Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(color = glowColor),
            onClick = onClick,
          )
        } else {
          Modifier
        },
      ),
    shape = shape,
    color = containerColor,
    border = BorderStroke(
      width = 1.15.dp,
      brush = Brush.verticalGradient(
        colors = listOf(
          borderColor,
          MindCarePalette.Border.copy(alpha = 0.55f),
        ),
      ),
    ),
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun CircularMetricTile(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  progress: Float,
  modifier: Modifier = Modifier,
  secondaryAccent: Color = MindCarePalette.CyanAqua,
  onClick: (() -> Unit)? = null,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
    label = "metricArc",
  )

  TactileBentoCard(
    modifier = modifier,
    onClick = onClick,
    cornerRadius = 22.dp,
    containerColor = MindCarePalette.FrostedGlass,
    glowColor = accentColor,
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
  ) {
    Box(
      modifier = Modifier.size(48.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 3.5.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        drawArc(
          color = accentColor.copy(alpha = 0.14f),
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
          brush = Brush.sweepGradient(
            colors = listOf(accentColor, secondaryAccent, accentColor),
          ),
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
      Box(
        modifier = Modifier
          .size(35.dp)
          .clip(CircleShape)
          .background(
            brush = Brush.linearGradient(
              colors = listOf(
                accentColor.copy(alpha = 0.22f),
                secondaryAccent.copy(alpha = 0.12f),
              ),
            ),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle),
      color = MindCarePalette.Ink900,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.labelMedium,
      color = MindCarePalette.Ink500,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (subtitle.isNotBlank()) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MindCarePalette.Ink400,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ClinicalHeroBannerCard(
  badgeText: String,
  title: String,
  subtitle: String,
  actionLabel: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  gradientColors: List<Color> = listOf(
    MindCarePalette.HeroStart,
    MindCarePalette.HeroMid,
    MindCarePalette.HeroEnd,
  ),
  tag: String = "hero_banner_card",
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.982f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "heroScale",
  )

  val inf = rememberInfiniteTransition(label = "heroShimmer")
  val wavePhase by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(5200, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "wavePhase",
  )

  val shape = RoundedCornerShape(26.dp)
  Box(
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .shadow(
        elevation = 16.dp,
        shape = shape,
        ambientColor = gradientColors.first().copy(alpha = 0.34f),
        spotColor = gradientColors.last().copy(alpha = 0.34f),
      )
      .clip(shape)
      .background(
        brush = Brush.linearGradient(colors = gradientColors),
      )
      .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(color = Color.White),
        onClick = onClick,
      )
      .testTag(tag)
      .padding(20.dp),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      // Crête fluide translucide inspirée de la carte Keep Going!
      val peakShift = (wavePhase - 0.5f) * 28f
      val wavePath = Path().apply {
        moveTo(size.width * 0.35f, size.height * 1.1f)
        cubicTo(
          size.width * 0.56f,
          size.height * (0.48f + peakShift * 0.002f),
          size.width * 0.78f,
          size.height * 0.15f,
          size.width * 1.1f,
          size.height * 0.65f,
        )
        lineTo(size.width * 1.1f, size.height * 1.1f)
        close()
      }
      drawPath(
        path = wavePath,
        brush = Brush.verticalGradient(
          colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f)),
        ),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.12f),
        radius = size.height * 0.62f,
        center = Offset(size.width * (0.90f - wavePhase * 0.04f), size.height * 0.18f),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color.White.copy(alpha = 0.22f),
          border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f)),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.90f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Surface(
        modifier = Modifier
          .size(48.dp)
          .minimumInteractiveComponentSize(),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 6.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = actionLabel,
            tint = gradientColors.first(),
            modifier = Modifier.size(26.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AnimatedGradientProgressBar(
  label: String,
  valueLabel: String,
  progress: Float,
  startColor: Color,
  endColor: Color,
  modifier: Modifier = Modifier,
) {
  val animated by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
    label = "barFill",
  )

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = MindCarePalette.Ink800,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = valueLabel,
        style = MaterialTheme.typography.labelMedium.merge(TabularNumStyle),
        color = MindCarePalette.Ink900,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(9.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(startColor.copy(alpha = 0.14f)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(fraction = animated.coerceAtLeast(if (progress > 0f) 0.04f else 0f))
          .height(9.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(Brush.horizontalGradient(listOf(startColor, endColor))),
      )
    }
  }
}

sealed interface LanUiConnectionStatus {
  data object Connected : LanUiConnectionStatus
  data object Connecting : LanUiConnectionStatus
  data object WifiDisconnected : LanUiConnectionStatus
  data object ServerUnavailable : LanUiConnectionStatus
  data object SessionExpired : LanUiConnectionStatus
  data object DeviceRevoked : LanUiConnectionStatus
  data class RequestFailed(val message: String) : LanUiConnectionStatus
}

@Composable
fun ConnectionStatusPill(
  status: LanUiConnectionStatus,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val (label, bg, fg, icon) = when (status) {
    LanUiConnectionStatus.Connected -> Quad(
      "LAN Connecté",
      MindCarePalette.PositiveBg,
      MindCarePalette.PositiveInk,
      Icons.Rounded.Wifi,
    )
    LanUiConnectionStatus.Connecting -> Quad(
      "Connexion…",
      MindCarePalette.InfoBg,
      MindCarePalette.InfoInk,
      Icons.Rounded.Sync,
    )
    LanUiConnectionStatus.WifiDisconnected -> Quad(
      "Wi-Fi coupé",
      MindCarePalette.AttentionBg,
      MindCarePalette.AttentionInk,
      Icons.Rounded.WifiOff,
    )
    LanUiConnectionStatus.ServerUnavailable -> Quad(
      "Cabinet hors ligne",
      MindCarePalette.AttentionBg,
      MindCarePalette.AttentionInk,
      Icons.Rounded.CloudOff,
    )
    LanUiConnectionStatus.SessionExpired -> Quad(
      "Session expirée",
      MindCarePalette.CriticalBg,
      MindCarePalette.CriticalInk,
      Icons.Rounded.Lock,
    )
    LanUiConnectionStatus.DeviceRevoked -> Quad(
      "Poste révoqué",
      MindCarePalette.CriticalBg,
      MindCarePalette.CriticalInk,
      Icons.Rounded.ErrorOutline,
    )
    is LanUiConnectionStatus.RequestFailed -> Quad(
      "Erreur réseau",
      MindCarePalette.CriticalBg,
      MindCarePalette.CriticalInk,
      Icons.Rounded.ErrorOutline,
    )
  }

  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(999.dp))
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .testTag("connection_status_pill"),
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = fg,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
      )
    }
  }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun ConnectionAlertBanner(
  status: LanUiConnectionStatus,
  onReconnect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val visible = status !is LanUiConnectionStatus.Connected
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + slideInVertically { -it / 2 },
    exit = fadeOut(),
  ) {
    val (title, detail, isCritical) = when (status) {
      LanUiConnectionStatus.Connected -> Triple("", "", false)
      LanUiConnectionStatus.Connecting -> Triple(
        "Synchronisation avec le poste cabinet…",
        "Connexion sécurisée au réseau local en cours.",
        false,
      )
      LanUiConnectionStatus.WifiDisconnected -> Triple(
        "Wi-Fi de la clinique déconnecté",
        "Connectez le téléphone au Wi-Fi local du cabinet pour actualiser.",
        false,
      )
      LanUiConnectionStatus.ServerUnavailable -> Triple(
        "Poste MindCare indisponible",
        "Vérifiez que l'application Windows du cabinet est démarrée.",
        false,
      )
      LanUiConnectionStatus.SessionExpired -> Triple(
        "Session expirée",
        "Veuillez vous reconnecter avec vos identifiants praticien.",
        true,
      )
      LanUiConnectionStatus.DeviceRevoked -> Triple(
        "Cet appareil a été révoqué",
        "Générez un nouveau code d'invitation depuis Paramètres → Cabinet sur Windows.",
        true,
      )
      is LanUiConnectionStatus.RequestFailed -> Triple(
        "Requête interrompue",
        status.message,
        true,
      )
    }

    val bg = if (isCritical) MindCarePalette.CriticalBg else MindCarePalette.AttentionBg
    val fg = if (isCritical) MindCarePalette.CriticalInk else MindCarePalette.AttentionInk

    Surface(
      modifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag("connection_alert_banner"),
      shape = RoundedCornerShape(18.dp),
      color = bg,
      border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (isCritical) Icons.Rounded.ErrorOutline else Icons.Rounded.CloudOff,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(text = title, style = MaterialTheme.typography.titleSmall, color = fg)
          Text(text = detail, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.9f))
        }
        Surface(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onReconnect)
            .testTag("reconnect_banner_button"),
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.85f),
        ) {
          Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Réessayer la connexion",
              tint = fg,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun StatusBadgeChip(
  label: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  showDot: Boolean = false,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (showDot) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(contentColor),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MindCareShimmerBlock(
  modifier: Modifier = Modifier,
  height: Dp = 76.dp,
  cornerRadius: Dp = 20.dp,
) {
  val transition = rememberInfiniteTransition(label = "shimmer")
  val alpha by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.85f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "shimmerAlpha",
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(RoundedCornerShape(cornerRadius))
      .background(MindCarePalette.Sunken.copy(alpha = alpha))
      .border(1.dp, MindCarePalette.BorderGlassHighlight, RoundedCornerShape(cornerRadius)),
  )
}

@Composable
fun ClinicalEmptyState(
  icon: ImageVector,
  title: String,
  description: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  TactileBentoCard(
    modifier = modifier.fillMaxWidth(),
    containerColor = MindCarePalette.FrostedGlass,
    contentPadding = PaddingValues(24.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(58.dp)
          .clip(CircleShape)
          .background(
            brush = Brush.linearGradient(
              colors = listOf(MindCarePalette.IndigoSoft, MindCarePalette.Brand100),
            ),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MindCarePalette.IndigoPrimary,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MindCarePalette.Ink900,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MindCarePalette.Ink500,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Button(
          onClick = onAction,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.IndigoPrimary),
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(text = actionLabel)
        }
      }
    }
  }
}

@Composable
fun ClinicalErrorState(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(
    modifier = modifier.fillMaxWidth(),
    containerColor = MindCarePalette.CriticalBg,
    borderColor = MindCarePalette.Critical.copy(alpha = 0.25f),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = MindCarePalette.Critical,
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MindCarePalette.CriticalInk,
        modifier = Modifier.weight(1f),
      )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Button(
      onClick = onRetry,
      shape = RoundedCornerShape(12.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Critical),
      modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
      Text("Réessayer")
    }
  }
}

@Composable
fun VerifiedDoctorAvatar(
  initials: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(48.dp)
      .minimumInteractiveComponentSize()
      .shadow(8.dp, CircleShape, spotColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.35f))
      .clip(CircleShape)
      .background(
        brush = Brush.linearGradient(
          colors = listOf(MindCarePalette.HeroStart, MindCarePalette.HeroVioletEnd),
        ),
      )
      .border(2.2.dp, Color.White, CircleShape)
      .clickable(onClick = onClick)
      .testTag("doctor_avatar_button"),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = Color.White,
    )
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .size(15.dp)
        .clip(CircleShape)
        .background(Color.White),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = null,
        tint = MindCarePalette.Positive,
        modifier = Modifier.size(13.dp),
      )
    }
  }
}
