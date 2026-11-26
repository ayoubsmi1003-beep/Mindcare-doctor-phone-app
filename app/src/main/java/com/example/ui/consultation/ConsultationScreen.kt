package com.example.ui.consultation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalErrorState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.ui.patients.ScaleRunnerDialog
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun ConsultationScreen(
  viewModel: ConsultationViewModel,
  onBack: () -> Unit,
  onOpenPatient: (String) -> Unit,
  onOpenDocuments: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val consult = uiState.consultation
  val isSigned = consult?.note?.status == "signed"

  var elapsedSec by remember { mutableLongStateOf(0L) }
  var showSignConfirm by remember { mutableStateOf(false) }
  var showAmendDialog by remember { mutableStateOf(false) }
  var showCloseConfirm by remember { mutableStateOf(false) }
  var showScaleRunner by remember { mutableStateOf(false) }

  LaunchedEffect(consult?.status) {
    if (consult?.status == "open") {
      while (true) {
        delay(1000L)
        elapsedSec++
      }
    }
  }

  AtmosphericBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      // ---- En-tête séance clinique ----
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
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f)) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("consultation_back_button"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
              }
            }
            val mm = elapsedSec / 60
            val ss = elapsedSec % 60
            StatusBadgeChip(
              label = if (consult?.status == "closed") "CLÔTURÉE" else String.format(Locale.US, "EN SÉANCE • %02d:%02d", mm, ss),
              containerColor = Color.White.copy(alpha = 0.2f),
              contentColor = Color.White,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f)) {
                IconButton(
                  onClick = onOpenDocuments,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("consultation_open_documents"),
                ) {
                  Icon(Icons.Rounded.Description, contentDescription = "Documents & Ordonnances", tint = Color.White)
                }
              }
              consult?.patientId?.let { pId ->
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f)) {
                  IconButton(
                    onClick = { onOpenPatient(pId) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("consultation_open_patient"),
                  ) {
                    Icon(Icons.Rounded.FolderShared, contentDescription = "Ouvrir le dossier patient", tint = Color.White)
                  }
                }
              }
            }
          }

          if (consult != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = consult.patientFullName,
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White,
            )
            Text(
              text = listOfNotNull(
                consult.recordNumber,
                ClinicalFormatters.consultationKindLabelFr(consult.appointmentKind),
                "Début ${ClinicalFormatters.formatTimeHHmm(consult.startedAt)}",
              ).joinToString(" • "),
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.88f),
            )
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

      if (uiState.isLoading && consult == null) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          MindCareShimmerBlock(height = 120.dp)
          MindCareShimmerBlock(height = 200.dp)
        }
      } else if (uiState.errorMessage != null && consult == null) {
        Box(modifier = Modifier.padding(16.dp)) {
          ClinicalErrorState(message = uiState.errorMessage.orEmpty(), onRetry = viewModel::refresh)
        }
      } else if (consult != null) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // ---- Repères cliniques de sécurité (Allergies, Traitements actifs & Échelle) ----
          if (uiState.allergies.isNotEmpty() || uiState.activeTreatments.isNotEmpty() || uiState.availableScales.isNotEmpty()) {
            item {
              TactileBentoCard(
                modifier = Modifier.fillMaxWidth().testTag("consultation_clinical_context"),
                containerColor = if (uiState.allergies.isNotEmpty()) MindCarePalette.CriticalBg else MindCarePalette.Brand050,
                borderColor = if (uiState.allergies.isNotEmpty()) MindCarePalette.Critical.copy(alpha = 0.28f) else MindCarePalette.Border,
                contentPadding = PaddingValues(14.dp),
              ) {
                if (uiState.allergies.isNotEmpty()) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MindCarePalette.Critical, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Allergies : ${uiState.allergies.joinToString(", ") { it.substance }}",
                      style = MaterialTheme.typography.titleSmall,
                      color = MindCarePalette.Critical,
                    )
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                }
                if (uiState.activeTreatments.isNotEmpty()) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Medication, contentDescription = null, tint = MindCarePalette.Brand600, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Traitements actifs (${uiState.activeTreatments.size}) : ${uiState.activeTreatments.take(3).joinToString(", ") { it.displayName }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MindCarePalette.Ink900,
                    )
                  }
                }
                if (uiState.availableScales.isNotEmpty()) {
                  Spacer(modifier = Modifier.height(8.dp))
                  OutlinedButton(
                    onClick = { showScaleRunner = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("consultation_run_scale_btn"),
                  ) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Passer une échelle clinique")
                  }
                }
              }
            }
          }

          // ---- Brouillon de notes libres (auto-save) ----
          item {
            TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Brouillon libre de séance", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
                Text(
                  text = when {
                    uiState.isSavingDraft -> "Sauvegarde…"
                    uiState.isSavedSynced -> "Synchronisé"
                    else -> "Modifié"
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = if (uiState.isSavedSynced) MindCarePalette.Positive else MindCarePalette.AttentionInk,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedTextField(
                value = uiState.rawNotesDraft,
                onValueChange = viewModel::onRawNotesChange,
                readOnly = consult.status == "closed",
                minLines = 3,
                placeholder = { Text("Notes cliniques rapides au fil de l'entretien…") },
                modifier = Modifier.fillMaxWidth().testTag("consultation_raw_notes"),
                shape = RoundedCornerShape(14.dp),
              )
            }
          }

          // ---- Note structurée SOAP (immuable après signature) ----
          item {
            TactileBentoCard(
              modifier = Modifier.fillMaxWidth(),
              borderColor = if (isSigned) MindCarePalette.Positive.copy(alpha = 0.45f) else MindCarePalette.Border,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Note structurée SOAP", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
                if (isSigned) {
                  StatusBadgeChip(
                    label = "Signée & immuable",
                    containerColor = MindCarePalette.PositiveBg,
                    contentColor = MindCarePalette.Positive,
                  )
                } else {
                  StatusBadgeChip(
                    label = "Brouillon",
                    containerColor = MindCarePalette.AttentionBg,
                    contentColor = MindCarePalette.AttentionInk,
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              SoapField("S — Subjectif (motif, vécu patient)", uiState.soapSubjective, readOnly = isSigned) {
                viewModel.onSoapChange(s = it)
              }
              SoapField("O — Objectif (observation, examen mental)", uiState.soapObjective, readOnly = isSigned) {
                viewModel.onSoapChange(o = it)
              }
              SoapField("A — Analyse / Évaluation clinique", uiState.soapAssessment, readOnly = isSigned) {
                viewModel.onSoapChange(a = it)
              }
              SoapField("P — Plan thérapeutique & suivi", uiState.soapPlan, readOnly = isSigned) {
                viewModel.onSoapChange(p = it)
              }

              Spacer(modifier = Modifier.height(12.dp))

              if (!isSigned) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  OutlinedButton(
                    onClick = viewModel::saveSoapNote,
                    enabled = !uiState.isSubmitting,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("soap_save_button"),
                  ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sauvegarder")
                  }
                  Button(
                    onClick = { showSignConfirm = true },
                    enabled = !uiState.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("soap_sign_button"),
                  ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Signer")
                  }
                }
              } else {
                Text(
                  text = "Signée le ${ClinicalFormatters.formatDateTimeFr(consult.note?.signedAt)} par ${consult.note?.signerName ?: "Praticienne"}. Toute modification ultérieure passe par un amendement horodaté.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MindCarePalette.Ink500,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                  onClick = { showAmendDialog = true },
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("soap_amend_button"),
                ) {
                  Icon(Icons.Rounded.HistoryEdu, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Ajouter un amendement")
                }
              }

              if (uiState.amendments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Amendements (${uiState.amendments.size})", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                uiState.amendments.forEach { am ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MindCarePalette.Sunken,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                  ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Text(
                        text = "${am.reason} • ${ClinicalFormatters.formatDateTimeFr(am.createdAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MindCarePalette.Brand700,
                      )
                      Text(text = am.body, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink900)
                    }
                  }
                }
              }
            }
          }

          // ---- Honoraires & Encaissement comptant ----
          item {
            TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MindCarePalette.Brand600)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Honoraires de la séance", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
              }
              Spacer(modifier = Modifier.height(10.dp))
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = uiState.feeInputDzd,
                  onValueChange = viewModel::onFeeChange,
                  label = { Text("Montant (DZD)") },
                  singleLine = true,
                  modifier = Modifier.weight(1f).testTag("consultation_fee_input"),
                )
                Button(
                  onClick = viewModel::saveFee,
                  enabled = !uiState.isSubmitting && uiState.feeInputDzd.isNotBlank(),
                  colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("consultation_fee_save_btn"),
                ) {
                  Text("Fixer")
                }
              }
              uiState.payment?.let { pay ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (pay.collectedAt != null) MindCarePalette.PositiveBg else MindCarePalette.AttentionBg,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      Text(
                        text = "${ClinicalFormatters.formatDzd(pay.amountDzd)} • ${pay.receiptNumber}",
                        style = MaterialTheme.typography.titleSmall.merge(TabularNumStyle),
                        color = MindCarePalette.Ink900,
                      )
                      Text(
                        text = if (pay.collectedAt != null) "Encaissé le ${ClinicalFormatters.formatDateTimeFr(pay.collectedAt)}" else "En attente d'encaissement",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindCarePalette.Ink500,
                      )
                    }
                    if (pay.collectedAt == null) {
                      Button(
                        onClick = viewModel::collectPayment,
                        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Positive),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("consultation_collect_payment_btn"),
                      ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Encaisser")
                      }
                    }
                  }
                }
              }
            }
          }

          // ---- Clôture de séance ----
          if (consult.status == "open") {
            item {
              Button(
                onClick = { showCloseConfirm = true },
                enabled = !uiState.isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Ink900),
                modifier = Modifier.fillMaxWidth().height(52.dp).minimumInteractiveComponentSize().testTag("consultation_close_btn"),
                shape = RoundedCornerShape(16.dp),
              ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clôturer la consultation")
              }
            }
          }
        }
      }
    }
  }

  if (showSignConfirm) {
    AlertDialog(
      onDismissRequest = { showSignConfirm = false },
      title = { Text("Signer et sceller la note ?") },
      text = {
        Text("Une note signée devient immuable conformément à la traçabilité médico-légale MindCare. Vous pourrez uniquement y joindre des amendements.")
      },
      confirmButton = {
        Button(
          onClick = {
            showSignConfirm = false
            viewModel.signNote()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        ) { Text("Confirmer la signature") }
      },
      dismissButton = { TextButton(onClick = { showSignConfirm = false }) { Text("Annuler") } },
    )
  }

  if (showAmendDialog) {
    var reason by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAmendDialog = false },
      title = { Text("Nouvel amendement horodaté") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Motif de l'ajout *") })
          OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Précision clinique *") }, minLines = 3)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showAmendDialog = false
            viewModel.amendNote(reason, body)
          },
          enabled = reason.isNotBlank() && body.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        ) { Text("Ajouter l'amendement") }
      },
      dismissButton = { TextButton(onClick = { showAmendDialog = false }) { Text("Annuler") } },
    )
  }

  if (showCloseConfirm) {
    AlertDialog(
      onDismissRequest = { showCloseConfirm = false },
      title = { Text("Clôturer cette séance ?") },
      text = { Text("La consultation sera marquée comme terminée dans l'agenda du cabinet.") },
      confirmButton = {
        Button(
          onClick = {
            showCloseConfirm = false
            viewModel.closeConsultation(onBack)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        ) { Text("Clôturer") }
      },
      dismissButton = { TextButton(onClick = { showCloseConfirm = false }) { Text("Annuler") } },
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
}

@Composable
private fun SoapField(
  label: String,
  value: String,
  readOnly: Boolean,
  onValueChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    readOnly = readOnly,
    minLines = 2,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
  )
}
