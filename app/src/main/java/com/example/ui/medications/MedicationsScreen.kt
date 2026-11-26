package com.example.ui.medications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.CircularMetricTile
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalErrorState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.StaggeredEntrance
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.MedicationWorkloadFilter
import com.example.domain.model.MedicationWorkloadRow
import com.example.domain.model.WorkloadMed
import com.example.ui.patients.StopTreatmentDialog

@Composable
fun MedicationsScreen(
  viewModel: MedicationsViewModel,
  onBack: () -> Unit,
  onOpenPatient: (String) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var stopTarget by remember { mutableStateOf<WorkloadMed?>(null) }

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .testTag("medications_lazy_column"),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
              modifier = Modifier.minimumInteractiveComponentSize().testTag("meds_back_btn"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = MindCarePalette.Ink900)
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text("Traitements & Médicaments", style = MaterialTheme.typography.headlineMedium, color = MindCarePalette.Ink900)
            Text("Charge thérapeutique & catalogue DCI", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
          }
        }
      }

      // ---- 4 KPIs glassmorphic circulaires ----
      item {
        val sum = uiState.summary
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CircularMetricTile(
              title = "Patients suivis",
              value = "${sum.patients}",
              subtitle = "Sous traitement",
              icon = Icons.Rounded.People,
              accentColor = MindCarePalette.IndigoPrimary,
              secondaryAccent = MindCarePalette.VioletOrchid,
              progress = 0.78f,
              modifier = Modifier.weight(1f),
            )
            CircularMetricTile(
              title = "Actifs",
              value = "${sum.actifs}",
              subtitle = "Prescriptions en cours",
              icon = Icons.Rounded.Medication,
              accentColor = MindCarePalette.Brand500,
              secondaryAccent = MindCarePalette.CyanAqua,
              progress = 0.85f,
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CircularMetricTile(
              title = "À revoir",
              value = "${sum.revue}",
              subtitle = "Fin / posologie à vérifier",
              icon = Icons.Rounded.WarningAmber,
              accentColor = MindCarePalette.RosePink,
              secondaryAccent = MindCarePalette.AmberGold,
              progress = if (sum.patients > 0) (sum.revue.toFloat() / sum.patients).coerceIn(0.1f, 1f) else 0f,
              modifier = Modifier.weight(1f).testTag("meds_kpi_review"),
              onClick = {
                viewModel.selectTab(MedicationsSubTab.Suivi)
                viewModel.selectFilter(MedicationWorkloadFilter.Revue)
              },
            )
            CircularMetricTile(
              title = "Changements",
              value = "${sum.changements}",
              subtitle = "Sur 30 derniers jours",
              icon = Icons.Rounded.SwapHoriz,
              accentColor = MindCarePalette.CyanAqua,
              secondaryAccent = MindCarePalette.IndigoPrimary,
              progress = 0.56f,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (uiState.feedbackMessage != null) {
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MindCarePalette.InfoBg,
            border = BorderStroke(1.dp, MindCarePalette.Info.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.feedbackMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink900, modifier = Modifier.weight(1f))
              TextButton(onClick = viewModel::clearFeedback) { Text("OK") }
            }
          }
        }
      }

      // ---- Tabs Suivi patients | Catalogue DCI ----
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MedicationsSubTab.entries.forEach { tab ->
            FilterChip(
              selected = uiState.activeTab == tab,
              onClick = { viewModel.selectTab(tab) },
              label = { Text(tab.label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MindCarePalette.IndigoSoft,
                selectedLabelColor = MindCarePalette.IndigoPrimary,
              ),
              modifier = Modifier.testTag("meds_tab_${tab.name.lowercase()}"),
            )
          }
        }
      }

      if (uiState.activeTab == MedicationsSubTab.Suivi) {
        item {
          OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::updateQuery,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MindCarePalette.IndigoPrimary) },
            placeholder = { Text("Filtrer par patient, médicament ou dossier…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).testTag("meds_search_input"),
          )
        }
        item {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MedicationWorkloadFilter.entries.forEach { f ->
              FilterChip(
                selected = uiState.filter == f,
                onClick = { viewModel.selectFilter(f) },
                label = { Text(f.label) },
                modifier = Modifier.testTag("meds_filter_${f.name.lowercase()}"),
              )
            }
          }
        }

        if (uiState.isLoading && uiState.rows.isEmpty()) {
          item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              MindCareShimmerBlock(height = 104.dp)
              MindCareShimmerBlock(height = 104.dp)
            }
          }
        } else if (uiState.errorMessage != null && uiState.rows.isEmpty()) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              ClinicalErrorState(message = uiState.errorMessage.orEmpty(), onRetry = { viewModel.refreshWorkload() })
            }
          }
        } else if (uiState.rows.isEmpty()) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              ClinicalEmptyState(
                icon = Icons.Rounded.Medication,
                title = "Aucun traitement correspondant",
                description = "Ajustez les filtres ou recherchez un autre patient.",
              )
            }
          }
        } else {
          itemsIndexed(uiState.rows, key = { _, r -> r.patientId }) { idx, row ->
            StaggeredEntrance(index = idx) {
              WorkloadPatientCard(
                row = row,
                isSubmitting = uiState.isSubmitting,
                onOpenPatient = { onOpenPatient(row.patientId) },
                onPause = { viewModel.pauseTreatment(it.treatmentId) },
                onResume = { viewModel.resumeTreatment(it.treatmentId) },
                onRenew = { viewModel.renewTreatment30Days(it.treatmentId) },
                onRequestStop = { stopTarget = it },
                modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              )
            }
          }
        }
      } else {
        item {
          Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = uiState.catalogQuery,
              onValueChange = viewModel::searchCatalog,
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MindCarePalette.CyanAqua) },
              placeholder = { Text("Rechercher DCI ou spécialité (ex. Sertraline, Xanax…)") },
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth().testTag("meds_catalog_search_input"),
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf("Sertraline", "Escitalopram", "Venlafaxine", "Alprazolam", "Quétiapine", "Lamotrigine").forEach { quick ->
                FilterChip(
                  selected = uiState.catalogQuery.equals(quick, ignoreCase = true),
                  onClick = { viewModel.searchCatalog(quick) },
                  label = { Text(quick) },
                )
              }
            }
          }
        }

        if (uiState.isCatalogLoading) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              MindCareShimmerBlock(height = 90.dp)
            }
          }
        } else if (uiState.catalogItems.isEmpty()) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              ClinicalEmptyState(
                icon = Icons.Rounded.Medication,
                title = "Catalogue médicaments",
                description = "Saisissez une molécule (DCI) ou sélectionnez un raccourci ci-dessus.",
              )
            }
          }
        } else {
          itemsIndexed(uiState.catalogItems, key = { _, m -> m.id }) { idx, item ->
            StaggeredEntrance(index = idx) {
              CatalogMedicationCard(
                item = item,
                onViewVariants = { viewModel.openVariants(item) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              )
            }
          }
        }
      }
    }
  }

  stopTarget?.let { med ->
    StopTreatmentDialog(
      treatmentName = med.medicationName,
      onDismiss = { stopTarget = null },
      onConfirmStop = { reason, notes ->
        stopTarget = null
        viewModel.stopTreatment(med.treatmentId, reason, notes)
      },
    )
  }

  uiState.selectedCatalogItem?.let { item ->
    AlertDialog(
      onDismissRequest = viewModel::closeVariants,
      title = { Text(item.brandName ?: item.rawName) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("DCI : ${item.inn}", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.IndigoPrimary)
          if (uiState.selectedVariants.isEmpty()) {
            Text("Dosage principal : ${item.strength ?: "Standard"} (${item.form ?: "Comprimé"})", style = MaterialTheme.typography.bodySmall)
          } else {
            Text("Dosages et formes disponibles :", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink500)
            uiState.selectedVariants.forEach { v ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MindCarePalette.Sunken,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(v.rawName, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                  Text(
                    listOfNotNull(v.brandName, v.strength, v.form).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MindCarePalette.Ink500,
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = viewModel::closeVariants) { Text("Fermer") }
      },
    )
  }
}

@Composable
private fun WorkloadPatientCard(
  row: MedicationWorkloadRow,
  isSubmitting: Boolean,
  onOpenPatient: () -> Unit,
  onPause: (WorkloadMed) -> Unit,
  onResume: (WorkloadMed) -> Unit,
  onRenew: (WorkloadMed) -> Unit,
  onRequestStop: (WorkloadMed) -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = if (row.hasOverdueEndDate) MindCarePalette.Critical else if (row.hasMissingPosology) MindCarePalette.Attention else MindCarePalette.Brand500

  TactileBentoCard(
    modifier = modifier.testTag("workload_card_${row.patientId}"),
    glowColor = accent,
    contentPadding = PaddingValues(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(row.patientFullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MindCarePalette.Ink900)
        Text(
          text = buildString {
            append(row.recordNumber)
            row.nextAppointmentAt?.let { append(" • Prochain RDV ${ClinicalFormatters.formatDateFr(it)}") }
          },
          style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
          color = MindCarePalette.Ink500,
        )
      }
      OutlinedButton(
        onClick = onOpenPatient,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("workload_open_${row.patientId}"),
      ) {
        Icon(Icons.Rounded.FolderShared, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Dossier")
      }
    }

    if (row.hasOverdueEndDate || row.hasMissingPosology || row.nextEndDate != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (row.hasOverdueEndDate) {
          StatusBadgeChip("Fin dépassée", MindCarePalette.CriticalBg, MindCarePalette.CriticalInk, showDot = true)
        }
        if (row.hasMissingPosology) {
          StatusBadgeChip("Posologie incomplète", MindCarePalette.AttentionBg, MindCarePalette.AttentionInk, showDot = true)
        }
        row.nextEndDate?.let { d ->
          StatusBadgeChip("Échéance ${ClinicalFormatters.formatDateFr(d)}", MindCarePalette.InfoBg, MindCarePalette.InfoInk)
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      row.meds.forEach { med ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MindCarePalette.Sunken.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, MindCarePalette.Border),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(med.medicationName, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                val poso = listOfNotNull(
                  med.dose?.takeIf { it.isNotBlank() }?.let { "$it ${med.doseUnit.orEmpty()}".trim() },
                  med.frequency?.takeIf { it.isNotBlank() },
                ).joinToString(" • ").ifBlank { "Posologie non précisée" }
                Text(poso, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink700)
                Text(
                  text = "Début ${ClinicalFormatters.formatDateFr(med.startDate)}" +
                    (med.endDate?.let { " → Fin ${ClinicalFormatters.formatDateFr(it)}" } ?: ""),
                  style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle),
                  color = MindCarePalette.Ink400,
                )
              }
              StatusBadgeChip(
                label = ClinicalFormatters.treatmentStatusLabelFr(med.status),
                containerColor = if (med.status == "active") MindCarePalette.PositiveBg else MindCarePalette.AttentionBg,
                contentColor = if (med.status == "active") MindCarePalette.PositiveInk else MindCarePalette.AttentionInk,
              )
            }
            if (med.status != "stopped") {
              Spacer(modifier = Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (med.status == "active") {
                  TextButton(onClick = { onPause(med) }, enabled = !isSubmitting) {
                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pause")
                  }
                } else {
                  TextButton(onClick = { onResume(med) }, enabled = !isSubmitting) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reprendre")
                  }
                }
                TextButton(onClick = { onRenew(med) }, enabled = !isSubmitting) {
                  Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Renouveler")
                }
                TextButton(onClick = { onRequestStop(med) }, enabled = !isSubmitting) {
                  Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp), tint = MindCarePalette.Critical)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Arrêter", color = MindCarePalette.Critical)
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
private fun CatalogMedicationCard(
  item: MedicationCatalogItem,
  onViewVariants: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(
    modifier = modifier.testTag("catalog_card_${item.id}"),
    onClick = onViewVariants,
    glowColor = MindCarePalette.CyanAqua,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(MindCarePalette.CyanSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Medication, contentDescription = null, tint = MindCarePalette.CyanAqua)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.brandName ?: item.rawName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MindCarePalette.Ink900,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${item.inn} • ${item.strength.orEmpty()} ${item.form.orEmpty()}".trim(),
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink500,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      StatusBadgeChip(
        label = "Dosages",
        containerColor = MindCarePalette.IndigoSoft,
        contentColor = MindCarePalette.IndigoPrimary,
      )
    }
  }
}
