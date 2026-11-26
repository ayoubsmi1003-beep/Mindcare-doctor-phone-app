package com.example.ui.finance

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalErrorState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.domain.model.FinanceBreakdownPart
import com.example.domain.model.FinanceDayPoint
import kotlin.math.roundToInt

@Composable
fun FinanceScreen(
  viewModel: FinanceViewModel,
  onOpenStats: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var showAddCharge by remember { mutableStateOf(false) }
  var onlyUnpaidFilter by remember { mutableStateOf(false) }

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .testTag("finance_lazy_column"),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Caisse & Finances", style = MaterialTheme.typography.headlineMedium, color = MindCarePalette.Ink900)
            Text("Comptabilité au comptant en DZD", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
          }
          OutlinedButton(
            onClick = onOpenStats,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("finance_open_stats"),
          ) {
            Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Analyses")
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FinancePeriodPreset.entries.forEach { preset ->
            FilterChip(
              selected = uiState.period == preset,
              onClick = { viewModel.selectPeriod(preset) },
              label = { Text(preset.label) },
              modifier = Modifier.testTag("finance_period_${preset.name}"),
            )
          }
        }
      }

      item {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
        ) {
          FinanceSubTab.entries.forEach { tab ->
            FilterChip(
              selected = uiState.subTab == tab,
              onClick = {
                onlyUnpaidFilter = false
                viewModel.selectSubTab(tab)
              },
              label = { Text(tab.label) },
              modifier = Modifier.testTag("finance_tab_${tab.name.lowercase()}"),
            )
          }
        }
      }

      if (uiState.feedbackMessage != null) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MindCarePalette.InfoBg,
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
          ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.feedbackMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
              TextButton(onClick = viewModel::clearFeedback) { Text("OK") }
            }
          }
        }
      }

      if (uiState.isLoading && uiState.overview == null) {
        item {
          Column(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MindCareShimmerBlock(height = 110.dp)
            MindCareShimmerBlock(height = 180.dp)
          }
        }
      } else if (uiState.errorMessage != null && uiState.overview == null) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            ClinicalErrorState(message = uiState.errorMessage.orEmpty(), onRetry = viewModel::refreshAll)
          }
        }
      } else if (uiState.overview == null) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            ClinicalEmptyState(
              icon = Icons.Rounded.AccountBalanceWallet,
              title = "Aucune donnée de caisse",
              description = "Aucune recette ou charge n'est visible sur votre périmètre pour cette période.",
            )
          }
        }
      } else {
        val ov = uiState.overview!!
        when (uiState.subTab) {
          FinanceSubTab.Apercu -> {
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                SolidKpiCard(
                  label = "Encaissé période",
                  amount = ClinicalFormatters.formatDzd(ov.encaisseDzd),
                  sub = "${ov.seancesCount} séances",
                  accent = MindCarePalette.Positive,
                  modifier = Modifier.weight(1f),
                )
                SolidKpiCard(
                  label = "Charges",
                  amount = ClinicalFormatters.formatDzd(ov.chargesTotalDzd),
                  sub = "Résultat ${ClinicalFormatters.formatDzd(ov.resultatNetDzd)}",
                  accent = MindCarePalette.Info,
                  modifier = Modifier.weight(1f),
                )
              }
            }
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                SolidKpiCard(
                  label = "Impayés (voir)",
                  amount = ClinicalFormatters.formatDzd(ov.impayesTotalDzd),
                  sub = if (ov.impayesCount > 0) "${ov.impayesCount} en attente • Toucher" else "Aucun dossier impayé",
                  accent = if (ov.impayesCount > 0) MindCarePalette.AttentionInk else MindCarePalette.Ink500,
                  onClick = {
                    onlyUnpaidFilter = true
                    viewModel.selectSubTab(FinanceSubTab.Seances)
                  },
                  modifier = Modifier.weight(1f).testTag("finance_kpi_impayes"),
                )
                SolidKpiCard(
                  label = "Panier moyen",
                  amount = ClinicalFormatters.formatDzd(ov.panierMoyenDzd),
                  sub = "Aujourd'hui : ${ClinicalFormatters.formatDzd(ov.revenuAujourdHuiDzd)}",
                  accent = MindCarePalette.Brand600,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            if (ov.calendrier.isNotEmpty()) {
              item {
                DailyReceiptsChartCard(
                  points = ov.calendrier.takeLast(14),
                  modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                )
              }
            }

            if (ov.revenusParType.isNotEmpty()) {
              item {
                BreakdownCard(
                  title = "Recettes par type d'acte",
                  items = ov.revenusParType,
                  barColor = MindCarePalette.Brand600,
                  modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                )
              }
            }

            if (ov.chargesParCategorie.isNotEmpty()) {
              item {
                BreakdownCard(
                  title = "Charges par catégorie",
                  items = ov.chargesParCategorie,
                  barColor = MindCarePalette.Info,
                  modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                )
              }
            }

            if (ov.echeancesAVenir.isNotEmpty()) {
              item {
                TactileBentoCard(
                  modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                  containerColor = MindCarePalette.CardPure,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Event, contentDescription = null, tint = MindCarePalette.AttentionInk, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Échéances à venir", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  ov.echeancesAVenir.forEach { due ->
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(due.title, style = MaterialTheme.typography.bodyMedium, color = MindCarePalette.Ink900)
                        Text(
                          text = "Échéance ${ClinicalFormatters.formatDateFr(due.dueDate)}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MindCarePalette.Ink500,
                        )
                      }
                      Column(horizontalAlignment = Alignment.End) {
                        Text(
                          text = ClinicalFormatters.formatDzd(due.amountDzd),
                          style = MaterialTheme.typography.titleSmall.merge(TabularNumStyle),
                          color = MindCarePalette.Ink900,
                        )
                        StatusBadgeChip(
                          label = if (due.daysRemaining <= 0) "Aujourd'hui" else "J-${due.daysRemaining}",
                          containerColor = if (due.daysRemaining <= 3) MindCarePalette.AttentionBg else MindCarePalette.Sunken,
                          contentColor = if (due.daysRemaining <= 3) MindCarePalette.AttentionInk else MindCarePalette.Ink500,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          FinanceSubTab.Seances -> {
            item {
              Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = !onlyUnpaidFilter,
                  onClick = { onlyUnpaidFilter = false },
                  label = { Text("Toutes (${uiState.sessions.size})") },
                )
                FilterChip(
                  selected = onlyUnpaidFilter,
                  onClick = { onlyUnpaidFilter = true },
                  label = { Text("Impayés (${uiState.sessions.count { !it.paid }})") },
                )
              }
            }
            val visibleSessions = if (onlyUnpaidFilter) {
              uiState.sessions.filter { !it.paid }
            } else {
              uiState.sessions
            }
            if (visibleSessions.isEmpty()) {
              item {
                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                  ClinicalEmptyState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = if (onlyUnpaidFilter) "Aucun impayé sur la période" else "Aucune séance facturée",
                    description = "Les honoraires et reçus enregistrés durant la période apparaîtront ici.",
                  )
                }
              }
            } else {
              items(visibleSessions, key = { it.id }) { s ->
                TactileBentoCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(s.patientName, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                      Text(
                        text = "${ClinicalFormatters.formatDateFr(s.date)} • ${s.receiptNumber} • ${ClinicalFormatters.formatDzd(s.amountDzd)}",
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                        color = MindCarePalette.Ink500,
                      )
                    }
                    if (s.paid) {
                      StatusBadgeChip(label = "Réglé", containerColor = MindCarePalette.PositiveBg, contentColor = MindCarePalette.Positive)
                    } else {
                      Button(
                        onClick = { viewModel.collectSessionPayment(s.id) },
                        enabled = !uiState.isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Positive),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Encaisser")
                      }
                    }
                  }
                }
              }
            }
          }

          FinanceSubTab.Charges -> {
            item {
              Button(
                onClick = { showAddCharge = true },
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).minimumInteractiveComponentSize().testTag("finance_add_charge_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Déclarer une charge cabinet")
              }
            }
            if (uiState.charges.isEmpty()) {
              item {
                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                  ClinicalEmptyState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Aucune charge sur cette période",
                    description = "Ajoutez vos loyers, fournitures ou charges récurrentes pour suivre le résultat net.",
                  )
                }
              }
            } else {
              items(uiState.charges, key = { it.id }) { ch ->
                TactileBentoCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(ch.title, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                      Text(
                        text = "${ch.category} • ${ClinicalFormatters.formatDzd(ch.amountDzd)} • ${ClinicalFormatters.formatDateFr(ch.dateCharge)}",
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                        color = MindCarePalette.Ink500,
                      )
                    }
                    IconButton(
                      onClick = { viewModel.deactivateCharge(ch.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Rounded.Archive, contentDescription = "Désactiver la charge", tint = MindCarePalette.Ink400)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddCharge) {
    AddChargeDialog(
      onDismiss = { showAddCharge = false },
      onCreate = { title, amount, cat, type, freq ->
        showAddCharge = false
        viewModel.createCharge(title, amount, cat, type, freq)
      },
    )
  }
}

@Composable
private fun DailyReceiptsChartCard(
  points: List<FinanceDayPoint>,
  modifier: Modifier = Modifier,
) {
  val animProgress = remember(points) { Animatable(0f) }
  var selectedIndex by remember(points) { mutableIntStateOf(-1) }

  LaunchedEffect(points) {
    animProgress.snapTo(0f)
    animProgress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
  }

  TactileBentoCard(modifier = modifier, containerColor = MindCarePalette.CardPure) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Recettes quotidiennes", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text("Touchez une barre pour inspecter le détail", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400)
      }
      if (selectedIndex in points.indices) {
        val sel = points[selectedIndex]
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MindCarePalette.Brand050,
          modifier = Modifier.testTag("finance_chart_tooltip"),
        ) {
          Text(
            text = "${ClinicalFormatters.formatDateFr(sel.date)} : ${ClinicalFormatters.formatDzd(sel.encaisse)}",
            style = MaterialTheme.typography.labelMedium.merge(TabularNumStyle),
            color = MindCarePalette.Brand700,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    val maxVal = (points.maxOfOrNull { it.encaisse } ?: 1L).coerceAtLeast(1L)
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(150.dp)
        .pointerInput(points) {
          detectTapGestures { offset ->
            val count = points.size.coerceAtLeast(1)
            val slotW = size.width.toFloat() / count
            val idx = (offset.x / slotW).toInt().coerceIn(0, count - 1)
            selectedIndex = if (selectedIndex == idx) -1 else idx
          }
        }
        .testTag("finance_daily_chart"),
    ) {
      val gridColor = MindCarePalette.Border
      listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
        val y = size.height * (1f - frac)
        drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
      }

      val count = points.size.coerceAtLeast(1)
      val gap = 8.dp.toPx()
      val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(6f)
      points.forEachIndexed { idx, pt ->
        val rawRatio = (pt.encaisse.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
        val h = size.height * rawRatio * animProgress.value
        val x = idx * (barW + gap)
        val barColor = if (idx == selectedIndex) MindCarePalette.BrandMintGlow else MindCarePalette.Brand600
        drawRoundRect(
          color = barColor,
          topLeft = Offset(x, size.height - h),
          size = Size(barW, h),
          cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
      }
    }

    if (points.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(ClinicalFormatters.formatDateFr(points.first().date), style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
        if (points.size > 2) {
          Text(ClinicalFormatters.formatDateFr(points[points.size / 2].date), style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
        }
        Text(ClinicalFormatters.formatDateFr(points.last().date), style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink400)
      }
    }
  }
}

@Composable
private fun BreakdownCard(
  title: String,
  items: List<FinanceBreakdownPart>,
  barColor: Color,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(modifier = modifier, containerColor = MindCarePalette.CardPure) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
    Spacer(modifier = Modifier.height(10.dp))
    items.forEach { part ->
      val ratio = (part.pct.toFloat() / 100f).coerceIn(0.04f, 1f)
      Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = ClinicalFormatters.consultationKindLabelFr(part.label),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MindCarePalette.Ink900,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "${ClinicalFormatters.formatDzd(part.amountDzd)} (${part.pct.roundToInt()}%)",
            style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
            color = MindCarePalette.Ink500,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MindCarePalette.Sunken),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(ratio)
              .fillMaxHeight()
              .clip(RoundedCornerShape(4.dp))
              .background(barColor),
          )
        }
      }
    }
  }
}

@Composable
private fun SolidKpiCard(
  label: String,
  amount: String,
  sub: String,
  accent: Color,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(
    modifier = modifier,
    onClick = onClick,
    containerColor = MindCarePalette.CardPure,
    contentPadding = PaddingValues(14.dp),
  ) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink500)
    Spacer(modifier = Modifier.height(4.dp))
    Text(amount, style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle), color = accent, maxLines = 1)
    Spacer(modifier = Modifier.height(2.dp))
    Text(sub, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400, maxLines = 1)
  }
}

@Composable
private fun AddChargeDialog(
  onDismiss: () -> Unit,
  onCreate: (title: String, amountDzd: Long, category: String, type: String, frequency: String?) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("loyer") }
  var type by remember { mutableStateOf("ponctuelle") }
  var frequency by remember { mutableStateOf("mensuelle") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Nouvelle charge cabinet") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Intitulé *") })
        OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Montant (DZD) *") })
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("ponctuelle" to "Ponctuelle", "recurrente" to "Récurrente").forEach { (k, l) ->
            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(l) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("loyer", "salaires", "fournitures", "autre").forEach { cat ->
            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.replaceFirstChar { it.uppercase() }) })
          }
        }
      }
    },
    confirmButton = {
      val num = amount.toLongOrNull() ?: 0L
      Button(
        onClick = { onCreate(title, num, category, type, if (type == "recurrente") frequency else null) },
        enabled = title.isNotBlank() && num > 0L,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Enregistrer") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}
