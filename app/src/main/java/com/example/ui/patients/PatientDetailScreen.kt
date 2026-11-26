package com.example.ui.patients

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.domain.model.TreatmentItem

@Composable
fun PatientDetailScreen(
  viewModel: PatientDetailViewModel,
  onBack: () -> Unit,
  onOpenConsultation: (String) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val ws = uiState.workspace

  var showEditDialog by remember { mutableStateOf(false) }
  var showDiagnosisDialog by remember { mutableStateOf(false) }
  var showScaleRunner by remember { mutableStateOf(false) }
  var showMeasurementDialog by remember { mutableStateOf(false) }
  var showStartTreatmentDialog by remember { mutableStateOf(false) }
  var stoppingTreatment by remember { mutableStateOf<TreatmentItem?>(null) }
  var showAllergyDialog by remember { mutableStateOf(false) }
  var showAdverseDialog by remember { mutableStateOf(false) }
  var showIssueDocDialog by remember { mutableStateOf(false) }

  AtmosphericBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      // ---- En-tête dégradé signature (Réf. 3 & 5) ----
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            brush = Brush.linearGradient(
              colors = listOf(MindCarePalette.HeroStart, MindCarePalette.HeroMid, MindCarePalette.HeroEnd),
            ),
          )
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              shape = CircleShape,
              color = Color.White.copy(alpha = 0.2f),
            ) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("patient_detail_back"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Retour aux patients",
                  tint = Color.White,
                )
              }
            }
            if (ws != null) {
              StatusBadgeChip(
                label = ws.recordNumber,
                containerColor = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White,
              )
            }
            Surface(
              shape = CircleShape,
              color = Color.White.copy(alpha = 0.2f),
            ) {
              IconButton(
                onClick = viewModel::refreshAll,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("patient_detail_refresh"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser le dossier", tint = Color.White)
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          if (ws != null) {
            Text(
              text = ws.fullName,
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
            Text(
              text = buildString {
                ws.age?.let { append("$it ans • ") }
                append(ws.phone)
                if (!ws.address.isNullOrBlank()) append(" • ${ws.address}")
              },
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.88f),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PatientDetailTab.entries.forEach { tab ->
                val selected = uiState.selectedTab == tab
                Surface(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { viewModel.selectTab(tab) }
                    .testTag("patient_tab_${tab.name.lowercase()}"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MindCarePalette.HeroStart else Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                  )
                }
              }
            }
          }
        }
      }

      if (uiState.feedbackMessage != null) {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          shape = RoundedCornerShape(12.dp),
          color = MindCarePalette.InfoBg,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = uiState.feedbackMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MindCarePalette.Ink900,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = viewModel::clearFeedback) { Text("OK") }
          }
        }
      }

      if (uiState.isLoading && ws == null) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          MindCareShimmerBlock(height = 96.dp)
          MindCareShimmerBlock(height = 120.dp)
          MindCareShimmerBlock(height = 120.dp)
        }
      } else if (uiState.errorMessage != null && ws == null) {
        Box(modifier = Modifier.padding(16.dp)) {
          ClinicalErrorState(message = uiState.errorMessage.orEmpty(), onRetry = viewModel::refreshAll)
        }
      } else if (ws != null) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          when (uiState.selectedTab) {
            PatientDetailTab.Apercu -> {
              val todayRdv = ws.todayAppointments.firstOrNull {
                it.status in listOf("confirmed", "arrived", "in_session", "in_progress")
              }
              if (todayRdv != null) {
                item {
                  TactileBentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MindCarePalette.Brand050,
                    borderColor = MindCarePalette.Brand600,
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text("Rendez-vous aujourd'hui", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Brand700)
                        Text(
                          text = "${ClinicalFormatters.formatTimeHHmm(todayRdv.startsAt)} • ${ClinicalFormatters.appointmentStatusLabelFr(todayRdv.status)}",
                          style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle),
                          color = MindCarePalette.Ink900,
                        )
                      }
                      Button(
                        onClick = { viewModel.startConsultationFromAppointment(todayRdv.id, onOpenConsultation) },
                        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("patient_start_today_consult"),
                      ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Séance")
                      }
                    }
                  }
                }
              }

              item {
                TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Identité & Coordonnées", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
                    IconButton(
                      onClick = { showEditDialog = true },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("patient_edit_button"),
                    ) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Modifier la fiche", tint = MindCarePalette.Brand600)
                    }
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  InfoLine("Naissance", ClinicalFormatters.formatDateFr(ws.birthDate))
                  InfoLine("Situation", ClinicalFormatters.maritalStatusLabelFr(ws.maritalStatus))
                  InfoLine("Téléphone", ws.phone)
                  ws.phoneAlt?.let { InfoLine("Tél. secondaire", it) }
                  ws.idDocumentNumber?.let { InfoLine("N° pièce d'identité", it) }
                  ws.idDocumentIssuer?.let { InfoLine("Autorité délivrance", it) }
                  ws.address?.let { InfoLine("Adresse", it) }
                  ws.emergencyContact?.let { ec ->
                    InfoLine("Contact d'urgence", listOfNotNull(ec.name, ec.relation, ec.phone).joinToString(" • "))
                  }
                  if (!ws.notesAdmin.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Notes administratives : ${ws.notesAdmin}", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
                  }
                }
              }

              item {
                TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                  Text("Synthèse dossier", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MiniStatChip("Consultations", "${ws.consultationCount ?: 0}", Modifier.weight(1f))
                    MiniStatChip("Traitements actifs", "${ws.activeTreatments?.size ?: 0}", Modifier.weight(1f))
                    MiniStatChip("Documents", "${ws.documentCount}", Modifier.weight(1f))
                  }
                }
              }
            }

            PatientDetailTab.Clinique -> {
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = { showDiagnosisDialog = true },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_add_diagnosis"),
                    colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Diagnostic")
                  }
                  OutlinedButton(
                    onClick = { showScaleRunner = true },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_run_scale"),
                  ) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Échelle")
                  }
                }
              }

              item {
                Text("Diagnostics", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
              }
              val diags = ws.diagnostics.orEmpty()
              if (diags.isEmpty()) {
                item {
                  ClinicalEmptyState(
                    icon = Icons.Rounded.Assessment,
                    title = "Aucun diagnostic saisi",
                    description = "Enregistrez un diagnostic CIM-10 ou DSM pour structurer le suivi clinique.",
                  )
                }
              } else {
                items(diags, key = { it.id }) { diag ->
                  TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(diag.label, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                        Text(
                          text = listOfNotNull(diag.codeSystem, diag.code, if (diag.isPrimary) "Principal" else null).joinToString(" • "),
                          style = MaterialTheme.typography.bodySmall,
                          color = MindCarePalette.Ink500,
                        )
                      }
                      if (diag.resolvedAt == null) {
                        TextButton(onClick = { viewModel.resolveDiagnosis(diag.id) }) {
                          Text("Résoudre")
                        }
                      } else {
                        StatusBadgeChip(
                          label = "Résolu",
                          containerColor = MindCarePalette.PositiveBg,
                          contentColor = MindCarePalette.Positive,
                        )
                      }
                    }
                  }
                }
              }

              item {
                Text("Passations d'échelles cliniques", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
              }
              if (uiState.scaleHistory.isEmpty()) {
                item {
                  TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                      text = "Aucune passation d'échelle enregistrée.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MindCarePalette.Ink500,
                    )
                  }
                }
              } else {
                items(uiState.scaleHistory, key = { it.id }) { sc ->
                  TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(sc.scaleName, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                        Text(
                          text = "${ClinicalFormatters.formatDateFr(sc.administeredAt)} • ${sc.interpretation ?: ""}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MindCarePalette.Ink500,
                        )
                      }
                      StatusBadgeChip(
                        label = sc.score?.toInt()?.toString() ?: "—",
                        containerColor = MindCarePalette.Brand100,
                        contentColor = MindCarePalette.Brand700,
                      )
                    }
                  }
                }
              }

              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("Constantes & mesures", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
                  TextButton(
                    onClick = { showMeasurementDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_add_measurement"),
                  ) {
                    Icon(Icons.Rounded.MonitorHeart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mesure")
                  }
                }
              }
              if (uiState.measurements.isEmpty()) {
                item {
                  TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                      text = "Aucune constante ou mesure enregistrée.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MindCarePalette.Ink500,
                    )
                  }
                }
              } else {
                items(uiState.measurements, key = { it.id }) { m ->
                  TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(m.kind.replace('_', ' ').replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                        Text(ClinicalFormatters.formatDateFr(m.measuredAt), style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
                      }
                      StatusBadgeChip(
                        label = "${m.value} ${m.unit.orEmpty()}".trim(),
                        containerColor = MindCarePalette.InfoBg,
                        contentColor = MindCarePalette.Info,
                      )
                    }
                  }
                }
              }
            }

            PatientDetailTab.Traitements -> {
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { showStartTreatmentDialog = true },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_add_treatment"),
                    colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
                  ) {
                    Icon(Icons.Rounded.Medication, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Prescrire", maxLines = 1)
                  }
                  OutlinedButton(
                    onClick = { showAllergyDialog = true },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_add_allergy"),
                  ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Allergie", maxLines = 1)
                  }
                  OutlinedButton(
                    onClick = { showAdverseDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_add_adverse_event"),
                  ) {
                    Icon(Icons.Rounded.ReportProblem, contentDescription = "Signaler un effet indésirable", modifier = Modifier.size(18.dp))
                  }
                }
              }

              if (uiState.adverseEvents.isNotEmpty()) {
                item {
                  TactileBentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MindCarePalette.AttentionBg,
                    borderColor = MindCarePalette.Attention.copy(alpha = 0.30f),
                  ) {
                    Text("Effets indésirables déclarés", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.AttentionInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    uiState.adverseEvents.forEach { ae ->
                      Text(
                        text = "• ${ae.symptom}${ae.severity?.let { " ($it)" } ?: ""} — ${ClinicalFormatters.formatDateFr(ae.recordedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindCarePalette.Ink900,
                      )
                    }
                  }
                }
              }

              if (uiState.allergies.isNotEmpty()) {
                item {
                  TactileBentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MindCarePalette.CriticalBg,
                    borderColor = MindCarePalette.Critical.copy(alpha = 0.28f),
                  ) {
                    Text("Allergies déclarées", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Critical)
                    Spacer(modifier = Modifier.height(4.dp))
                    uiState.allergies.forEach { al ->
                      Text(
                        text = "• ${al.substance}${al.severity?.let { " ($it)" } ?: ""}${al.reaction?.let { " — $it" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindCarePalette.Ink900,
                      )
                    }
                  }
                }
              }

              val allTreatments = ws.activeTreatments.orEmpty() + ws.pausedTreatments.orEmpty() + ws.stoppedTreatments.orEmpty()
              if (allTreatments.isEmpty()) {
                item {
                  ClinicalEmptyState(
                    icon = Icons.Rounded.Medication,
                    title = "Aucun traitement enregistré",
                    description = "Initiez un traitement depuis le catalogue médicamenteux du cabinet.",
                  )
                }
              } else {
                items(allTreatments, key = { it.id }) { tr ->
                  TreatmentCard(
                    tr = tr,
                    isSubmitting = uiState.isSubmitting,
                    onPause = { viewModel.pauseTreatment(tr.id, tr.currentVersion) },
                    onResume = { viewModel.resumeTreatment(tr.id, tr.currentVersion) },
                    onStop = { stoppingTreatment = tr },
                    onRenew = { viewModel.renewTreatment(tr.id, tr.currentVersion, null) },
                  )
                }
              }
            }

            PatientDetailTab.Documents -> {
              item {
                Button(
                  onClick = { showIssueDocDialog = true },
                  enabled = uiState.documentReadiness?.canIssue != false,
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_issue_document"),
                  colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
                ) {
                  Icon(Icons.Rounded.Description, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Émettre un document officiel")
                }
              }
              if (uiState.documentReadiness?.missingLabels?.isNotEmpty() == true) {
                item {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MindCarePalette.AttentionBg,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "Profil incomplet pour impression : ${uiState.documentReadiness?.missingLabels?.joinToString(", ")}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MindCarePalette.AttentionInk,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
              }
              if (uiState.documents.isEmpty()) {
                item {
                  ClinicalEmptyState(
                    icon = Icons.Rounded.Description,
                    title = "Aucun document émis",
                    description = "Les certificats et ordonnances horodatés du patient apparaîtront ici.",
                  )
                }
              } else {
                items(uiState.documents, key = { it.id }) { doc ->
                  TactileBentoCard(
                    modifier = Modifier.fillMaxWidth().testTag("doc_card_${doc.id}"),
                    onClick = { viewModel.openDocument(doc.id) },
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(ClinicalFormatters.documentTypeLabelFr(doc.docType), style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                        Text(
                          text = "${doc.docNumber} • ${ClinicalFormatters.formatDateFr(doc.issuedAt)}",
                          style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                          color = MindCarePalette.Ink500,
                        )
                      }
                      StatusBadgeChip(
                        label = if (doc.status == "voided") "Annulé" else "Valide",
                        containerColor = if (doc.status == "voided") MindCarePalette.CriticalBg else MindCarePalette.PositiveBg,
                        contentColor = if (doc.status == "voided") MindCarePalette.Critical else MindCarePalette.Positive,
                      )
                    }
                  }
                }
              }
            }

            PatientDetailTab.Chronologie -> {
              if (uiState.timeline.isEmpty()) {
                item {
                  ClinicalEmptyState(
                    icon = Icons.Rounded.History,
                    title = "Historique vide",
                    description = "Aucun événement horodaté enregistré pour ce dossier.",
                  )
                }
              } else {
                items(uiState.timeline, key = { "${it.eventId}_${it.occurredAt}" }) { ev ->
                  TactileBentoCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Text(
                      text = ev.labelKey.replace('_', ' ').replaceFirstChar { it.uppercase() },
                      style = MaterialTheme.typography.titleSmall,
                      color = MindCarePalette.Ink900,
                    )
                    Text(
                      text = "${ClinicalFormatters.formatDateTimeFr(ev.occurredAt)}${ev.practitionerName?.let { " • $it" } ?: ""}",
                      style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                      color = MindCarePalette.Ink500,
                    )
                    ev.detail?.let {
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(text = it, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink800)
                    }
                  }
                }
                if (uiState.hasMoreTimeline) {
                  item {
                    OutlinedButton(
                      onClick = viewModel::loadMoreTimeline,
                      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                      Text("Charger les événements précédents")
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

  if (showEditDialog && ws != null) {
    EditPatientCoordinatesDialog(
      initialPhone = ws.phone,
      initialPhoneAlt = ws.phoneAlt.orEmpty(),
      initialBirthDate = ws.birthDate.orEmpty(),
      initialMaritalStatus = ws.maritalStatus,
      initialIdNumber = ws.idDocumentNumber.orEmpty(),
      initialIdIssuer = ws.idDocumentIssuer.orEmpty(),
      initialAddress = ws.address.orEmpty(),
      initialNotes = ws.notesAdmin.orEmpty(),
      onDismiss = { showEditDialog = false },
      onSave = { phone, phoneAlt, birthDate, marital, idNum, idIssuer, address, notes ->
        showEditDialog = false
        viewModel.updatePatientProfile(
          phone = phone,
          phoneAlt = phoneAlt,
          birthDate = birthDate,
          maritalStatus = marital,
          idDocumentNumber = idNum,
          idDocumentIssuer = idIssuer,
          address = address,
          notesAdmin = notes,
        )
      },
    )
  }

  if (showDiagnosisDialog) {
    RecordDiagnosisDialog(
      onDismiss = { showDiagnosisDialog = false },
      onSave = { label, code, primary ->
        showDiagnosisDialog = false
        viewModel.recordDiagnosis(label, code, primary)
      },
    )
  }

  if (showScaleRunner) {
    ScaleRunnerDialog(
      scales = uiState.availableScales,
      preview = uiState.scalePreview,
      onPreview = viewModel::previewScale,
      onClearPreview = viewModel::clearScalePreview,
      onDismiss = { showScaleRunner = false },
      onSubmit = { code, responses ->
        showScaleRunner = false
        viewModel.submitScale(code, responses)
      },
    )
  }

  if (showStartTreatmentDialog) {
    StartTreatmentDialog(
      searchResults = uiState.medicationResults,
      onSearch = viewModel::searchMedications,
      onDismiss = { showStartTreatmentDialog = false },
      onStart = { medId, dose, unit, freq, instr ->
        showStartTreatmentDialog = false
        viewModel.startTreatment(medId, dose, unit, freq, instr)
      },
    )
  }

  stoppingTreatment?.let { tr ->
    StopTreatmentDialog(
      treatmentName = tr.displayName,
      onDismiss = { stoppingTreatment = null },
      onConfirmStop = { reason, notes ->
        stoppingTreatment = null
        viewModel.stopTreatment(tr.id, tr.currentVersion, reason, notes)
      },
    )
  }

  if (showAllergyDialog) {
    RecordAllergyDialog(
      onDismiss = { showAllergyDialog = false },
      onSave = { substance, reaction, severity ->
        showAllergyDialog = false
        viewModel.recordAllergy(substance, reaction, severity)
      },
    )
  }

  if (showIssueDocDialog && ws != null) {
    IssueDocumentDialog(
      patientBirthDate = ws.birthDate.orEmpty(),
      patientIdNumber = ws.idDocumentNumber.orEmpty(),
      onDismiss = { showIssueDocDialog = false },
      onIssue = { docType, vars ->
        showIssueDocDialog = false
        viewModel.issueDocument(docType, vars)
      },
    )
  }

  uiState.viewingDocument?.let { doc ->
    DocumentPreviewSheet(
      document = doc,
      onDismiss = viewModel::closeDocumentPreview,
      onPrinted = { viewModel.markDocumentPrinted(doc.id) },
      onVoid = { reason -> viewModel.voidDocument(doc.id, reason) },
    )
  }

  if (showMeasurementDialog) {
    RecordMeasurementDialog(
      onDismiss = { showMeasurementDialog = false },
      onSave = { kind, value, unit ->
        showMeasurementDialog = false
        viewModel.recordMeasurement(kind, value, unit)
      },
    )
  }

  if (showAdverseDialog) {
    RecordAdverseEventDialog(
      onDismiss = { showAdverseDialog = false },
      onSave = { symptom, severity, desc ->
        showAdverseDialog = false
        viewModel.recordAdverseEvent(symptom, severity, desc)
      },
    )
  }
}

@Composable
private fun InfoLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink400)
    Spacer(modifier = Modifier.width(12.dp))
    Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MindCarePalette.Ink900)
  }
}

@Composable
private fun MiniStatChip(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MindCarePalette.Sunken,
  ) {
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(text = value, style = MaterialTheme.typography.titleLarge.merge(TabularNumStyle), color = MindCarePalette.Brand600)
      Text(text = label, style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink500)
    }
  }
}

@Composable
private fun TreatmentCard(
  tr: TreatmentItem,
  isSubmitting: Boolean,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onStop: () -> Unit,
  onRenew: () -> Unit,
) {
  val (bg, fg) = when (tr.status) {
    "active" -> MindCarePalette.PositiveBg to MindCarePalette.Positive
    "paused" -> MindCarePalette.AttentionBg to MindCarePalette.AttentionInk
    else -> MindCarePalette.Sunken to MindCarePalette.Ink500
  }
  TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(tr.displayName, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
        Text(
          text = listOfNotNull(tr.dose?.let { "$it ${tr.doseUnit.orEmpty()}".trim() }, tr.frequency, tr.form).joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MindCarePalette.Ink500,
        )
      }
      StatusBadgeChip(
        label = ClinicalFormatters.treatmentStatusLabelFr(tr.status),
        containerColor = bg,
        contentColor = fg,
      )
    }
    if (!tr.instructions.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(tr.instructions, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink800)
    }
    if (tr.status != "stopped") {
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (tr.status == "active") {
          OutlinedButton(
            onClick = onPause,
            enabled = !isSubmitting,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pause")
          }
          TextButton(onClick = onRenew, enabled = !isSubmitting) {
            Text("Renouveler")
          }
        } else if (tr.status == "paused") {
          OutlinedButton(
            onClick = onResume,
            enabled = !isSubmitting,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reprendre")
          }
        }
        TextButton(onClick = onStop, enabled = !isSubmitting) {
          Icon(Icons.Rounded.Stop, contentDescription = null, tint = MindCarePalette.Critical, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Arrêter", color = MindCarePalette.Critical)
        }
      }
    }
  }
}
