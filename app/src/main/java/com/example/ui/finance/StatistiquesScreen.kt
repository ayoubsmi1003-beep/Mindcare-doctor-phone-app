package com.example.ui.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AnimatedDonutChartCard
import com.example.core.designsystem.AnimatedGradientProgressBar
import com.example.core.designsystem.AreaChartPoint
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ChartLegendItem
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.DonutSlice
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.PairedBarGroupCard
import com.example.core.designsystem.RankedBarItem
import com.example.core.designsystem.RankedBarsChartCard
import com.example.core.designsystem.SmoothAreaLineChartCard
import com.example.core.designsystem.SparklineCanvas
import com.example.core.designsystem.StaggeredEntrance
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.core.designsystem.VerticalBarItem
import com.example.core.designsystem.VerticalColumnChartCard
import com.example.domain.model.AnalysisAgeBand
import com.example.domain.model.AnalysisContinuityPoint
import com.example.domain.model.AnalysisOverview
import com.example.domain.model.AnalysisScaleStat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatistiquesScreen(
  viewModel: FinanceViewModel,
  onBack: () -> Unit,
  onOpenPatient: (String) -> Unit = {},
  onOpenConsultation: (String) -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val stats = uiState.statsOverview

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .testTag("stats_lazy_column"),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // ---- En-tête Analyses ----
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = CircleShape,
            color = MindCarePalette.FrostedGlassStrong,
            border = BorderStroke(1.dp, Color.White),
            shadowElevation = 4.dp,
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("stats_back_btn"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = MindCarePalette.Ink900)
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Analyses cliniques", style = MaterialTheme.typography.headlineMedium, color = MindCarePalette.Ink900)
            Text(
              "Parité complète cabinet Dr. LARBI. N • Touchez un graphique ou chiffre pour explorer",
              style = MaterialTheme.typography.bodySmall,
              color = MindCarePalette.Ink500,
            )
          }
        }
      }

      // ---- Sélecteur de période ----
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FinancePeriodPreset.entries.forEach { preset ->
            FilterChip(
              selected = uiState.period == preset,
              onClick = { viewModel.selectPeriod(preset) },
              label = { Text(preset.label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MindCarePalette.IndigoSoft,
                selectedLabelColor = MindCarePalette.IndigoPrimary,
              ),
              modifier = Modifier.testTag("stats_period_${preset.name}"),
            )
          }
        }
      }

      if (uiState.isLoading && stats == null) {
        item {
          Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MindCareShimmerBlock(height = 170.dp)
            MindCareShimmerBlock(height = 190.dp)
            MindCareShimmerBlock(height = 150.dp)
          }
        }
      } else if (stats == null) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
            ClinicalEmptyState(
              icon = Icons.Rounded.Analytics,
              title = "Statistiques indisponibles",
              description = "Aucune donnée agrégée pour cette période.",
            )
          }
        }
      } else {
        // ---- 1. Bannière Ligne Encaissée ----
        if (stats.encaisseMontant != null) {
          item {
            StaggeredEntrance(index = 0) {
              LigneEncaisseBanner(
                stats = stats,
                modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              )
            }
          }
        }

        // ---- 2. Synthèse Vedette Sombre + 4 Satellites Cliquables ----
        item {
          StaggeredEntrance(index = 1) {
            SyntheseVedetteSection(
              stats = stats,
              periodLabel = uiState.period.label,
              onDrilldown = { kind, key, title, sub -> viewModel.openDrilldown(kind, key, title, sub) },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 3. Courbe d'activité dans le temps (Séances vs Absences) ----
        if (stats.buckets.isNotEmpty()) {
          item {
            StaggeredEntrance(index = 2) {
              SmoothAreaLineChartCard(
                title = "Activité dans le temps",
                subtitle = "Évolution des séances réalisées et absences • Touchez un point",
                headlineMetric = "${stats.seances} séances",
                trendBadge = formatDelta(stats.seances, stats.prevSeances),
                points = stats.buckets.map { (label, sCount, aCount) ->
                  AreaChartPoint(key = label, label = label, primaryValue = sCount.toFloat(), secondaryValue = aCount.toFloat())
                },
                primaryLabel = "Séances",
                secondaryLabel = "Absences",
                primaryColor = MindCarePalette.IndigoPrimary,
                secondaryColor = MindCarePalette.RosePink,
                chartTag = "stats_sessions_chart",
                onPointClick = { pt ->
                  viewModel.openDrilldown("seances", pt.key, "Activité : ${pt.label}", "${pt.primaryValue.toInt()} séances")
                },
                modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              )
            }
          }
        }

        // ---- 4. Statuts des rendez-vous ----
        if (stats.statuts.isNotEmpty()) {
          item {
            val statusColors = listOf(
              MindCarePalette.Brand500,
              MindCarePalette.CyanAqua,
              MindCarePalette.IndigoPrimary,
              MindCarePalette.RosePink,
              MindCarePalette.AmberGold,
            )
            val totalStatus = stats.statuts.sumOf { it.second }
            AnimatedDonutChartCard(
              title = "Statuts des rendez-vous",
              subtitle = "Issue des rendez-vous sur la période • Touchez une tranche",
              centerLabel = "$totalStatus",
              centerCaption = "RDV",
              slices = stats.statuts.mapIndexed { idx, (k, v) ->
                DonutSlice(
                  key = k,
                  label = ClinicalFormatters.appointmentStatusLabelFr(k),
                  value = v,
                  color = statusColors[idx % statusColors.size],
                )
              },
              onSliceClick = { slice ->
                viewModel.openDrilldown("statut", slice.key, "Statut : ${slice.label}", "${slice.value} rendez-vous")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).testTag("stats_status_donut"),
            )
          }
        }

        // ---- 5. Nouveaux vs Retours (Barre proportionnelle + 2 plaques) ----
        item {
          NouveauxVsRetoursCard(
            nouveaux = stats.nouveauxPatients,
            retours = stats.retours,
            prevNouveaux = stats.prevNouveaux,
            prevRetours = stats.prevRetours,
            onClickNouveaux = { viewModel.openDrilldown("nouveaux", null, "Nouveaux patients", "${stats.nouveauxPatients} dossiers") },
            onClickRetours = { viewModel.openDrilldown("seances", null, "Patients en retour", "${stats.retours} patients vus") },
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          )
        }

        // ---- 6. Rythme par jour de la semaine (Histogramme vertical L..D) ----
        if (stats.weekdays.isNotEmpty()) {
          item {
            val peakDay = stats.weekdays.maxByOrNull { it.second }
            VerticalColumnChartCard(
              title = "Rythme par jour de la semaine",
              subtitle = "Répartition des consultations Lundi → Dimanche • Touchez une colonne",
              items = stats.weekdays.map { (rawKey, count) ->
                VerticalBarItem(key = rawKey, label = weekdayLabelFr(rawKey), value = count)
              },
              startColor = MindCarePalette.CyanAqua,
              endColor = MindCarePalette.Brand500,
              badgeText = peakDay?.let { "Pic : ${weekdayLabelFr(it.first)} (${it.second})" },
              chartTag = "stats_weekdays_chart",
              onBarClick = { bar ->
                viewModel.openDrilldown("jour_semaine", bar.key, "Jour : ${bar.label}", "${bar.value} séances")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 7. Moments de la journée (Tranches horaires) ----
        if (stats.hours.isNotEmpty()) {
          item {
            val peakHour = stats.hours.maxByOrNull { it.second }
            VerticalColumnChartCard(
              title = "Moments de la journée",
              subtitle = "Affluence par tranche horaire d'ouverture",
              items = stats.hours.map { (rawHour, count) ->
                val formatted = if (rawHour.endsWith("h")) rawHour else "${rawHour}h"
                VerticalBarItem(key = rawHour, label = formatted, value = count)
              },
              startColor = MindCarePalette.IndigoPrimary,
              endColor = MindCarePalette.VioletOrchid,
              badgeText = peakHour?.let { "Pic : ${it.first}h (${it.second})" },
              chartTag = "stats_hours_chart",
              onBarClick = { bar ->
                viewModel.openDrilldown("heure", bar.key, "Créneau : ${bar.label}", "${bar.value} séances")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 8. Pyramide des âges (Femmes / Hommes par tranche) ----
        if (stats.ageBands.isNotEmpty()) {
          item {
            AgePyramidCard(
              bands = stats.ageBands,
              onBandClick = { b ->
                viewModel.openDrilldown("age_band", b.band, "Tranche d'âge : ${b.band} ans", "${b.total} patients")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 9. Types de consultations ----
        if (stats.types.isNotEmpty()) {
          item {
            val totalTypes = stats.types.sumOf { it.second }.coerceAtLeast(1)
            RankedBarsChartCard(
              title = "Types de consultations",
              subtitle = "Ventilation des actes cliniques sur la période • Touchez un acte",
              items = stats.types.map { (k, v) ->
                val pct = ((v * 100f) / totalTypes).toInt()
                RankedBarItem(
                  key = k,
                  label = ClinicalFormatters.consultationKindLabelFr(k),
                  value = v,
                  detail = "$pct%",
                )
              },
              startColor = MindCarePalette.IndigoPrimary,
              endColor = MindCarePalette.VioletOrchid,
              onBarClick = { item ->
                viewModel.openDrilldown("type", item.key, "Acte : ${item.label}", "${item.value} séances")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 10. Durée des séances + Médiane ----
        if (stats.durationBuckets.isNotEmpty()) {
          item {
            DurationHistogramCard(
              buckets = stats.durationBuckets,
              medianMinutes = stats.durationMedianMinutes,
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 11. Continuité des soins (Cohortes 30j / 60j / 90j) ----
        if (stats.continuityPoints.isNotEmpty()) {
          item {
            ContinuityCohortCard(
              points = stats.continuityPoints,
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 12. Flux diagnostics (Nouveaux vs Résolus) & Top Diagnostics ----
        if (stats.diagStockPoints.isNotEmpty()) {
          item {
            PairedBarGroupCard(
              title = "Flux diagnostics cliniques",
              subtitle = "Nouveaux diagnostics enregistrés vs résolus par mois",
              groups = stats.diagStockPoints.map { Triple(it.key, it.newlyRecorded, it.resolved) },
              firstLabel = "Nouveaux",
              secondLabel = "Résolus",
              firstColor = MindCarePalette.IndigoPrimary,
              secondColor = MindCarePalette.Positive,
              chartTag = "stats_diag_stock_chart",
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        if (stats.topDiagnostics.isNotEmpty()) {
          item {
            val totalDiag = stats.topDiagnostics.sumOf { it.second }.coerceAtLeast(1)
            RankedBarsChartCard(
              title = "Diagnostics les plus fréquents",
              subtitle = "Touchez un diagnostic pour afficher les dossiers associés",
              items = stats.topDiagnostics.take(8).map { (lbl, total) ->
                val pct = ((total * 100f) / totalDiag).toInt()
                RankedBarItem(
                  key = lbl.substringBefore(" —").trim(),
                  label = lbl,
                  value = total,
                  detail = "$pct%",
                )
              },
              startColor = MindCarePalette.Brand600,
              endColor = MindCarePalette.CyanAqua,
              onBarClick = { item ->
                viewModel.openDrilldown("diagnostic", item.key, "Diagnostic : ${item.label}", "${item.value} dossiers")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 13. Échelles cliniques (Toutes les mesures vs Dernière mesure) ----
        if (stats.scaleStats.isNotEmpty()) {
          item {
            ClinicalScalesStatsCard(
              scales = stats.scaleStats,
              onScaleClick = { sc ->
                viewModel.openDrilldown("echelle", sc.code, "Échelle ${sc.code}", "${sc.count} passations")
              },
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 14. Qualité du dossier & Délais entre séances ----
        item {
          QualiteDossierCard(
            stats = stats,
            onClickNotesSignees = { viewModel.openDrilldown("seances", null, "Séances avec notes signées", "${stats.notesSignees} notes signées") },
            onClickNotesManquantes = { viewModel.openDrilldown("notes_manquantes", null, "Notes cliniques à compléter", "${stats.notesManquantes} en attente") },
            onClickNonClotures = { viewModel.openDrilldown("statut", "arrived", "Rendez-vous non clôturés", "${stats.rdvNonClotures} dossiers") },
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          )
        }

        if (stats.delays.isNotEmpty()) {
          item {
            VerticalColumnChartCard(
              title = "Délais entre séances",
              subtitle = "Intervalle en jours entre deux consultations successives",
              items = stats.delays.map { (bucket, n) ->
                VerticalBarItem(key = bucket, label = "${bucket}j", value = n)
              },
              startColor = MindCarePalette.VioletOrchid,
              endColor = MindCarePalette.RosePink,
              badgeText = "Cadence suivi",
              chartTag = "stats_delays_chart",
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
            )
          }
        }

        // ---- 15. Traitements actifs & Synthèse Secondaire (Fond de cabinet) ----
        item {
          TraitementsEtFondCabinetSection(
            stats = stats,
            onDrilldown = { kind, key, title, sub -> viewModel.openDrilldown(kind, key, title, sub) },
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          )
        }

        // ---- 16. Accordéon Méthode & Périmètre ----
        item {
          MethodePerimetreAccordionCard(
            stats = stats,
            periodLabel = uiState.period.label,
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          )
        }
      }
    }
  }

  // ---- Tiroir nominatif (Drilldown Bureau) ----
  val dd = uiState.drilldown
  if (dd.isOpen) {
    ModalBottomSheet(
      onDismissRequest = viewModel::closeDrilldown,
      containerColor = MindCarePalette.CardPure,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 540.dp)
          .padding(horizontal = 16.dp)
          .padding(bottom = 28.dp)
          .testTag("stats_drilldown_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(dd.title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
            Text(dd.subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
          }
          IconButton(onClick = viewModel::closeDrilldown) {
            Icon(Icons.Rounded.Close, contentDescription = "Fermer")
          }
        }

        when {
          dd.isLoading -> {
            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(color = MindCarePalette.IndigoPrimary)
            }
          }
          dd.error != null -> {
            Text(dd.error, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Critical)
          }
          dd.result == null || dd.result.rows.isEmpty() -> {
            Text("Aucun dossier nominatif trouvé sur cette tranche.", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
          }
          else -> {
            Text(
              text = "${dd.result.total} enregistrement(s)",
              style = MaterialTheme.typography.labelMedium,
              color = MindCarePalette.IndigoPrimary,
            )
            LazyColumn(
              modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(dd.result.rows) { r ->
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MindCarePalette.Sunken.copy(alpha = 0.6f),
                  border = BorderStroke(1.dp, MindCarePalette.Border),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(r.name, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                      Text(
                        text = listOfNotNull(
                          r.recordNumber,
                          ClinicalFormatters.formatDateTimeFr(r.occurredAt),
                          r.value,
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MindCarePalette.Ink500,
                      )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      if (r.consultationId != null) {
                        TextButton(
                          onClick = {
                            viewModel.closeDrilldown()
                            onOpenConsultation(r.consultationId)
                          },
                        ) { Text("Séance") }
                      }
                      IconButton(
                        onClick = {
                          viewModel.closeDrilldown()
                          onOpenPatient(r.patientId)
                        },
                      ) {
                        Icon(Icons.Rounded.FolderShared, contentDescription = "Dossier", tint = MindCarePalette.IndigoPrimary)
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
  }
}

@Composable
private fun LigneEncaisseBanner(
  stats: AnalysisOverview,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(
    modifier = modifier.testTag("stats_encaisse_banner"),
    containerColor = MindCarePalette.FrostedTintMint,
    glowColor = MindCarePalette.Brand500,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier = Modifier.size(40.dp).clip(CircleShape).background(MindCarePalette.Brand100),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MindCarePalette.Brand700)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Recettes encaissées", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
            stats.encaissePerimetre?.takeIf { it.isNotBlank() }?.let { perim ->
              StatusBadgeChip(
                label = if (perim == "praticienne") "Votre exercice" else "Cabinet",
                containerColor = MindCarePalette.Brand100,
                contentColor = MindCarePalette.Brand800,
              )
            }
          }
          Text(
            "${stats.patientsSuivis} patients suivis • ${stats.rdvAVenir} RDV à venir",
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink500,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = ClinicalFormatters.formatDzd(stats.encaisseMontant ?: 0L),
        style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle),
        color = MindCarePalette.Brand700,
      )
    }
  }
}

@Composable
private fun SyntheseVedetteSection(
  stats: AnalysisOverview,
  periodLabel: String,
  onDrilldown: (kind: String, key: String?, title: String, subtitle: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val seancesDelta = formatDelta(stats.seances, stats.prevSeances)
  val sparkValues = remember(stats.buckets) {
    stats.buckets.map { it.second.toFloat() }.ifEmpty { listOf(8f, 11f, 10f, 14f, stats.seances.toFloat()) }
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // ---- Carte Vedette Dark-Glass Synthèse (Séances + Sparkline temps réel) ----
    val vedetteShape = RoundedCornerShape(26.dp)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .shadow(16.dp, vedetteShape, ambientColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.28f), spotColor = MindCarePalette.BrandMintGlow.copy(alpha = 0.28f))
        .clip(vedetteShape)
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFF101936), Color(0xFF1C2952), Color(0xFF134E43)),
          ),
        )
        .border(1.dp, Color.White.copy(alpha = 0.22f), vedetteShape)
        .clickable { onDrilldown("seances", null, "Séances réalisées", "${stats.seances} séances") }
        .testTag("stats_kpi_seances")
        .padding(18.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
              modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = MindCarePalette.BrandMintGlow, modifier = Modifier.size(18.dp))
            }
            Column {
              Text("Synthèse — Séances réalisées", style = MaterialTheme.typography.titleSmall, color = Color.White)
              Text("Période : $periodLabel • Touchez pour la liste", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
            }
          }
          if (seancesDelta != null) {
            StatusBadgeChip(
              label = "$seancesDelta vs préc.",
              containerColor = MindCarePalette.BrandMintGlow.copy(alpha = 0.22f),
              contentColor = Color(0xFFA7F3D0),
              showDot = true,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column {
            Text(
              text = "${stats.seances}",
              style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold).merge(TabularNumStyle),
              color = Color.White,
            )
            Text(
              text = "${stats.patientesVues} patients vus • ${stats.prevSeances} sur période préc.",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFA5B4FC),
            )
          }
          SparklineCanvas(
            values = sparkValues,
            lineColor = MindCarePalette.BrandMintGlow,
            fillTopColor = MindCarePalette.BrandMintGlow.copy(alpha = 0.35f),
            modifier = Modifier.width(136.dp).height(52.dp),
          )
        }
      }
    }

    // ---- 4 Tuiles Satellites Cliquables : Patients vus, Nouveaux, Retours, Absences ----
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      StatKpiBox(
        title = "Patients vus",
        value = "${stats.patientesVues}",
        subtitle = "Files actives",
        delta = formatDelta(stats.patientesVues, stats.prevPatientesVues),
        icon = Icons.Rounded.Groups,
        accent = MindCarePalette.IndigoPrimary,
        onClick = { onDrilldown("seances", null, "Patients vus", "${stats.patientesVues} patients") },
        modifier = Modifier.weight(1f).testTag("stats_kpi_patients_vus"),
      )
      StatKpiBox(
        title = "Nouveaux",
        value = "${stats.nouveauxPatients}",
        subtitle = "Premières prises",
        delta = formatDelta(stats.nouveauxPatients, stats.prevNouveaux),
        icon = Icons.Rounded.PersonAdd,
        accent = MindCarePalette.CyanAqua,
        onClick = { onDrilldown("nouveaux", null, "Nouveaux patients", "${stats.nouveauxPatients} dossiers") },
        modifier = Modifier.weight(1f).testTag("stats_kpi_nouveaux"),
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      StatKpiBox(
        title = "Retours",
        value = "${stats.retours}",
        subtitle = "Suivis fidélisés",
        delta = formatDelta(stats.retours, stats.prevRetours),
        icon = Icons.Rounded.Repeat,
        accent = MindCarePalette.Brand500,
        onClick = { onDrilldown("seances", null, "Patients en retour", "${stats.retours} suivis") },
        modifier = Modifier.weight(1f).testTag("stats_kpi_retours"),
      )
      StatKpiBox(
        title = "Absences",
        value = "${stats.absences}",
        subtitle = "${stats.annulations} annulations",
        delta = formatDelta(stats.absences, stats.prevAbsences, invertPositive = true),
        icon = Icons.Rounded.EventBusy,
        accent = MindCarePalette.RosePink,
        onClick = { onDrilldown("absences", null, "Absences & non-présentations", "${stats.absences} absences") },
        modifier = Modifier.weight(1f).testTag("stats_kpi_absences"),
      )
    }
  }
}

@Composable
private fun NouveauxVsRetoursCard(
  nouveaux: Int,
  retours: Int,
  prevNouveaux: Int,
  prevRetours: Int,
  onClickNouveaux: () -> Unit,
  onClickRetours: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val total = (nouveaux + retours).coerceAtLeast(1)
  val pctNew = ((nouveaux * 100f) / total).toInt()
  val pctRet = (100 - pctNew).coerceAtLeast(0)
  val animFrac by animateFloatAsState(
    targetValue = (nouveaux.toFloat() / total).coerceIn(0.05f, 0.95f),
    animationSpec = tween(700, easing = FastOutSlowInEasing),
    label = "newVsReturningFrac",
  )

  TactileBentoCard(
    modifier = modifier.testTag("stats_new_returning_card"),
    glowColor = MindCarePalette.CyanAqua,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Nouveaux vs Retours", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text("Équilibre acquisition et rétention sur $total dossiers vus", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
      }
      StatusBadgeChip("$pctRet% suivi", MindCarePalette.Brand100, MindCarePalette.Brand800)
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Barre empilée proportionnelle animée
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(14.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(MindCarePalette.Sunken),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(animFrac)
          .height(14.dp)
          .background(Brush.horizontalGradient(listOf(MindCarePalette.CyanAqua, MindCarePalette.Brand500))),
      )
      Box(
        modifier = Modifier
          .weight(1f)
          .height(14.dp)
          .background(Brush.horizontalGradient(listOf(MindCarePalette.IndigoPrimary, MindCarePalette.VioletOrchid))),
      )
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MindCarePalette.CyanSoft.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MindCarePalette.CyanAqua.copy(alpha = 0.3f)),
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClickNouveaux),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Nouveaux ($pctNew%)", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.InfoInk)
          Text("$nouveaux", style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle), color = MindCarePalette.Ink900)
          Text("Précédent : $prevNouveaux", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
        }
      }
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MindCarePalette.IndigoSoft.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MindCarePalette.IndigoPrimary.copy(alpha = 0.25f)),
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClickRetours),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Retours ($pctRet%)", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.IndigoPrimary)
          Text("$retours", style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle), color = MindCarePalette.Ink900)
          Text("Précédent : $prevRetours", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
        }
      }
    }
  }
}

@Composable
private fun QualiteDossierCard(
  stats: AnalysisOverview,
  onClickNotesSignees: () -> Unit,
  onClickNotesManquantes: () -> Unit,
  onClickNonClotures: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalNotes = (stats.notesSignees + stats.notesManquantes).coerceAtLeast(1)
  val completionPct = ((stats.notesSignees * 100f) / totalNotes).toInt()
  val deltaNotes = formatDelta(stats.notesSignees, stats.prevNotesSignees)

  TactileBentoCard(
    modifier = modifier.testTag("stats_quality_card"),
    glowColor = MindCarePalette.Brand500,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MindCarePalette.Brand600, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text("Qualité & tenue des dossiers", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
          Text("Complétude des notes SOAP et clôture des séances", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
        }
      }
      StatusBadgeChip("$completionPct% complet", MindCarePalette.PositiveBg, MindCarePalette.PositiveInk, showDot = true)
    }

    Spacer(modifier = Modifier.height(12.dp))
    AnimatedGradientProgressBar(
      label = "Taux de notes signées (${stats.notesSignees} / $totalNotes)",
      valueLabel = deltaNotes ?: "$completionPct%",
      progress = stats.notesSignees.toFloat() / totalNotes,
      startColor = MindCarePalette.Brand500,
      endColor = MindCarePalette.CyanAqua,
    )

    Spacer(modifier = Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MindCarePalette.PositiveBg,
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClickNotesSignees).testTag("stats_kpi_notes"),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text("${stats.notesSignees}", style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle), color = MindCarePalette.PositiveInk)
          Text("Notes signées", style = MaterialTheme.typography.labelSmall, color = MindCarePalette.PositiveInk)
        }
      }
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (stats.notesManquantes > 0) MindCarePalette.AmberSoft else MindCarePalette.Sunken,
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClickNotesManquantes),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text("${stats.notesManquantes}", style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle), color = MindCarePalette.AttentionInk)
          Text("Manquantes", style = MaterialTheme.typography.labelSmall, color = MindCarePalette.AttentionInk)
        }
      }
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (stats.rdvNonClotures > 0) MindCarePalette.RoseSoft else MindCarePalette.Sunken,
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClickNonClotures),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text("${stats.rdvNonClotures}", style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle), color = MindCarePalette.RosePink)
          Text("Non clôturés", style = MaterialTheme.typography.labelSmall, color = MindCarePalette.RosePink)
        }
      }
    }
  }
}

@Composable
private fun TraitementsEtFondCabinetSection(
  stats: AnalysisOverview,
  onDrilldown: (kind: String, key: String?, title: String, subtitle: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // ---- Traitements actifs & ajustements ----
    TactileBentoCard(
      modifier = Modifier.fillMaxWidth().testTag("stats_treatments_card"),
      glowColor = MindCarePalette.AmberGold,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.Medication, contentDescription = null, tint = MindCarePalette.AmberGold, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text("Traitements & ajustements", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
            Text("Prescriptions actives et révisions thérapeutiques", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatKpiBox(
          title = "Traitements actifs",
          value = "${stats.traitementsActifs}",
          subtitle = "Touchez pour la liste",
          delta = null,
          icon = Icons.Rounded.Medication,
          accent = MindCarePalette.AmberGold,
          onClick = { onDrilldown("traitements", null, "Patients sous traitement actif", "${stats.traitementsActifs} actifs") },
          modifier = Modifier.weight(1f).testTag("stats_kpi_traitements"),
        )
        StatKpiBox(
          title = "Ajustements",
          value = "${stats.changementsTraitement}",
          subtitle = "Sur la période",
          delta = null,
          icon = Icons.Rounded.WarningAmber,
          accent = MindCarePalette.VioletOrchid,
          onClick = { onDrilldown("traitements", null, "Ajustements thérapeutiques", "${stats.changementsTraitement} modifications") },
          modifier = Modifier.weight(1f),
        )
      }
    }

    // ---- Fond de cabinet (Synthèse Secondaire) ----
    TactileBentoCard(
      modifier = Modifier.fillMaxWidth().testTag("stats_secondary_summary_card"),
      containerColor = MindCarePalette.FrostedTintIndigo,
      glowColor = MindCarePalette.IndigoPrimary,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = MindCarePalette.IndigoPrimary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text("Synthèse secondaire — Fond de cabinet", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
          Text("File active globale, échelles passées et échéances", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SecondaryMiniTile("Dossiers totaux", "${stats.patientsTotal}", MindCarePalette.IndigoPrimary, Modifier.weight(1f))
        SecondaryMiniTile("Patients suivis", "${stats.patientsSuivis}", MindCarePalette.Brand600, Modifier.weight(1f))
        SecondaryMiniTile("RDV à venir", "${stats.rdvAVenir}", MindCarePalette.CyanAqua, Modifier.weight(1f))
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        StatKpiBox(
          title = "Échelles passées",
          value = "${stats.echellesAdministrees}",
          subtitle = "PHQ-9 / GAD-7",
          delta = null,
          icon = Icons.Rounded.Assessment,
          accent = MindCarePalette.VioletOrchid,
          onClick = { onDrilldown("echelles", null, "Passations d'échelles", "${stats.echellesAdministrees} bilans") },
          modifier = Modifier.weight(1f).testTag("stats_kpi_echelles"),
        )
        StatKpiBox(
          title = "Annulations",
          value = "${stats.annulations}",
          subtitle = "RDV annulés",
          delta = null,
          icon = Icons.Rounded.EventBusy,
          accent = MindCarePalette.RosePink,
          onClick = { onDrilldown("statut", "cancelled", "Rendez-vous annulés", "${stats.annulations} annulations") },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SecondaryMiniTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(value, style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle), color = accent)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink500, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun MethodePerimetreAccordionCard(
  stats: AnalysisOverview,
  periodLabel: String,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  val chevronRot by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(260),
    label = "methodeChevron",
  )

  TactileBentoCard(
    modifier = modifier.testTag("stats_methode_card"),
    onClick = { expanded = !expanded },
    glowColor = MindCarePalette.Ink500,
    contentPadding = PaddingValues(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = MindCarePalette.IndigoPrimary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text("Méthode & périmètre", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
          Text(
            "Couverture : ${ClinicalFormatters.formatDateFr(stats.firstActivityDate)} → ${ClinicalFormatters.formatDateFr(stats.lastActivityDate)}",
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink500,
          )
        }
      }
      Icon(
        Icons.Rounded.ExpandMore,
        contentDescription = if (expanded) "Réduire" else "Développer",
        tint = MindCarePalette.Ink700,
        modifier = Modifier.rotate(chevronRot),
      )
    }

    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MethodRow(
          title = "Fenêtre active & comparaison",
          detail = "Agrégation sur « $periodLabel ». Les badges de variation comparent à la fenêtre précédente équivalente (${stats.prevSeances} séances, ${stats.prevNouveaux} nouveaux, ${stats.prevAbsences} absences).",
        )
        MethodRow(
          title = "Échelles & Continuité",
          detail = "PHQ-9 / GAD-7 distinguent toutes les passations vs la dernière mesure par dossier. La rétention (30/60/90j) mesure les patients revenus après une consultation initiale.",
        )
        MethodRow(
          title = "Sources & confidentialité",
          detail = "Calculs consolidés côté base du cabinet (postes agendas, notes signées, diagnostics CIM-10, paiements DZD). Aucune donnée patient n'est envoyée vers l'extérieur.",
        )
      }
    }
  }
}

@Composable
private fun MethodRow(title: String, detail: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MindCarePalette.Sunken.copy(alpha = 0.6f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = MindCarePalette.Ink800)
      Text(detail, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
    }
  }
}

@Composable
private fun StatKpiBox(
  title: String,
  value: String,
  subtitle: String,
  delta: String?,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(
    modifier = modifier,
    onClick = onClick,
    glowColor = accent,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
      }
      if (delta != null) {
        val positive = delta.startsWith("+")
        StatusBadgeChip(
          label = delta,
          containerColor = if (positive) MindCarePalette.PositiveBg else MindCarePalette.RoseSoft,
          contentColor = if (positive) MindCarePalette.PositiveInk else MindCarePalette.RosePink,
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(value, style = MaterialTheme.typography.headlineSmall.merge(TabularNumStyle), color = MindCarePalette.Ink900)
    Text(title, style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink700, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
private fun AgePyramidCard(
  bands: List<AnalysisAgeBand>,
  onBandClick: (AnalysisAgeBand) -> Unit,
  modifier: Modifier = Modifier,
) {
  val maxSide = (bands.maxOfOrNull { maxOf(it.female, it.male) } ?: 1).coerceAtLeast(1)
  TactileBentoCard(modifier = modifier.testTag("stats_age_pyramid_card"), glowColor = MindCarePalette.RosePink) {
    Text("Pyramide des âges", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
    Text("Répartition Femmes / Hommes par tranche • Touchez une tranche", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
      ChartLegendItem("Femmes", MindCarePalette.RosePink)
      ChartLegendItem("Hommes", MindCarePalette.IndigoPrimary)
    }
    Spacer(modifier = Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      bands.forEach { b ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onBandClick(b) }
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("${b.female}", style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle), color = MindCarePalette.RosePink, modifier = Modifier.width(24.dp))
          Box(
            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(999.dp)).background(MindCarePalette.RoseSoft),
            contentAlignment = Alignment.CenterEnd,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth((b.female.toFloat() / maxSide).coerceIn(0f, 1f))
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(listOf(MindCarePalette.RosePink, MindCarePalette.VioletOrchid))),
            )
          }
          Text(b.band, style = MaterialTheme.typography.labelMedium.merge(TabularNumStyle), color = MindCarePalette.Ink900, modifier = Modifier.width(46.dp))
          Box(
            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(999.dp)).background(MindCarePalette.IndigoSoft),
            contentAlignment = Alignment.CenterStart,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth((b.male.toFloat() / maxSide).coerceIn(0f, 1f))
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(listOf(MindCarePalette.IndigoPrimary, MindCarePalette.CyanAqua))),
            )
          }
          Text("${b.male}", style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle), color = MindCarePalette.IndigoPrimary, modifier = Modifier.width(24.dp))
        }
      }
    }
  }
}

@Composable
private fun DurationHistogramCard(
  buckets: List<Pair<String, Int>>,
  medianMinutes: Int?,
  modifier: Modifier = Modifier,
) {
  val anim = remember(buckets) { Animatable(0f) }
  LaunchedEffect(buckets) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
  }
  val maxVal = (buckets.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

  TactileBentoCard(modifier = modifier.testTag("stats_duration_card"), glowColor = MindCarePalette.AmberGold) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Durée des séances", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text("Distribution en minutes", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
      }
      if (medianMinutes != null) {
        StatusBadgeChip(
          label = "Médiane $medianMinutes min",
          containerColor = MindCarePalette.AmberSoft,
          contentColor = MindCarePalette.AttentionInk,
          showDot = true,
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
      val count = buckets.size.coerceAtLeast(1)
      val gap = 10.dp.toPx()
      val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(10f)
      buckets.forEachIndexed { idx, (_, n) ->
        val h = ((n.toFloat() / maxVal) * size.height * anim.value).coerceAtLeast(6f)
        val x = idx * (barW + gap)
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(MindCarePalette.AmberGold, MindCarePalette.IndigoPrimary)),
          topLeft = Offset(x, size.height - h),
          size = Size(barW, h),
          cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      buckets.forEach { (label, count) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("$label'", style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink500)
          Text("$count", style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle), color = MindCarePalette.Ink900)
        }
      }
    }
  }
}

@Composable
private fun ContinuityCohortCard(
  points: List<AnalysisContinuityPoint>,
  modifier: Modifier = Modifier,
) {
  SmoothAreaLineChartCard(
    title = "Continuité des soins",
    subtitle = "Part de cohorte revenue dans les 30, 60 et 90 jours",
    headlineMetric = points.firstOrNull()?.pct?.let { "${it.toInt()}% à 30j" } ?: "—",
    trendBadge = "Rétention",
    points = points.map { pt ->
      AreaChartPoint(
        key = "${pt.horizonDays}j",
        label = "${pt.horizonDays} jours",
        primaryValue = (pt.pct ?: 0.0).toFloat(),
      )
    },
    primaryLabel = "% cohorte revue",
    primaryColor = MindCarePalette.Brand500,
    chartTag = "stats_continuity_chart",
    modifier = modifier,
  )
}

@Composable
private fun ClinicalScalesStatsCard(
  scales: List<AnalysisScaleStat>,
  onScaleClick: (AnalysisScaleStat) -> Unit,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(modifier = modifier.testTag("stats_scales_card"), glowColor = MindCarePalette.VioletOrchid) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MindCarePalette.VioletOrchid, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Column {
        Text("Échelles cliniques standardisées", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
        Text("Toutes les passations vs dernière mesure par dossier", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      scales.forEach { sc ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MindCarePalette.Sunken.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, MindCarePalette.Border),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onScaleClick(sc) },
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(sc.name, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900, modifier = Modifier.weight(1f))
              StatusBadgeChip("${sc.count} passations", MindCarePalette.VioletSoft, MindCarePalette.VioletOrchid)
            }
            Text("${sc.patients} patients • ${sc.repeatedCount} dossiers avec suivi répété", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
            if (sc.bands.isNotEmpty()) {
              Text("Toutes les mesures", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MindCarePalette.Ink700)
              Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sc.bands.forEach { (band, n) ->
                  StatusBadgeChip("$band : $n", MindCarePalette.CardPure, MindCarePalette.Ink800)
                }
              }
            }
            if (sc.latestBands.isNotEmpty()) {
              Text("Dernière mesure par patient", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MindCarePalette.Brand700)
              Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sc.latestBands.forEach { (band, n) ->
                  StatusBadgeChip("$band : $n", MindCarePalette.Brand100, MindCarePalette.Brand800)
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun weekdayLabelFr(key: String): String = when (key.trim().lowercase()) {
  "1", "lun", "lundi" -> "Lun"
  "2", "mar", "mardi" -> "Mar"
  "3", "mer", "mercredi" -> "Mer"
  "4", "jeu", "jeudi" -> "Jeu"
  "5", "ven", "vendredi" -> "Ven"
  "6", "sam", "samedi" -> "Sam"
  "0", "7", "dim", "dimanche" -> "Dim"
  else -> key.take(4)
}

private fun formatDelta(current: Int, previous: Int, invertPositive: Boolean = false): String? {
  if (previous <= 0) return null
  val pct = (((current - previous).toFloat() / previous) * 100f).toInt()
  val sign = if (pct >= 0) "+" else ""
  if (invertPositive) {
    return "$sign$pct%"
  }
  return "$sign$pct%"
}
