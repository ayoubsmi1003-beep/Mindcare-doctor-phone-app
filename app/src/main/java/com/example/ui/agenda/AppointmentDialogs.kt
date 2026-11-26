package com.example.ui.agenda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.domain.model.AgendaEntry
import com.example.domain.model.PatientListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentDetailSheet(
  entry: AgendaEntry,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
  onMarkArrived: () -> Unit,
  onMarkNoShow: () -> Unit,
  onCancel: (String) -> Unit,
  onStartConsultation: () -> Unit,
  onOpenPatient: () -> Unit,
) {
  var showCancelConfirm by remember { mutableStateOf(false) }
  var cancelReason by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MindCarePalette.CardPure,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.patientFullName,
            style = MaterialTheme.typography.headlineSmall,
            color = MindCarePalette.Ink900,
          )
          Text(
            text = "${ClinicalFormatters.formatDateFr(entry.startsAt)} • ${ClinicalFormatters.formatTimeHHmm(entry.startsAt)} (${entry.durationMinutes} min)",
            style = MaterialTheme.typography.bodyMedium.merge(TabularNumStyle),
            color = MindCarePalette.Ink500,
          )
        }
        StatusBadgeChip(
          label = ClinicalFormatters.appointmentStatusLabelFr(entry.status),
          containerColor = MindCarePalette.Brand100,
          contentColor = MindCarePalette.Brand700,
        )
      }

      if (!entry.notesAdmin.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MindCarePalette.Sunken,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = entry.notesAdmin,
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink800,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      if (entry.patientId != null && entry.status in listOf("confirmed", "arrived", "in_session", "in_progress")) {
        Button(
          onClick = onStartConsultation,
          enabled = !isSubmitting,
          modifier = Modifier.fillMaxWidth().height(50.dp).minimumInteractiveComponentSize().testTag("rdv_start_consultation_btn"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Ouvrir / Reprendre la séance")
        }
      }

      if (entry.patientId != null) {
        OutlinedButton(
          onClick = onOpenPatient,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("rdv_open_patient_btn"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.FolderOpen, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Voir le dossier patient")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (entry.status == "requested") {
          Button(
            onClick = onConfirm,
            enabled = !isSubmitting,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rdv_confirm_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Positive),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Confirmer")
          }
        }
        if (entry.status == "confirmed") {
          OutlinedButton(
            onClick = onMarkArrived,
            enabled = !isSubmitting,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rdv_arrived_btn"),
          ) {
            Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Arrivé")
          }
        }
        if (entry.status in listOf("confirmed", "arrived")) {
          OutlinedButton(
            onClick = onMarkNoShow,
            enabled = !isSubmitting,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rdv_noshow_btn"),
          ) {
            Icon(Icons.Rounded.PersonOff, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Absent")
          }
        }
      }

      if (entry.status in listOf("requested", "confirmed", "arrived")) {
        if (!showCancelConfirm) {
          TextButton(
            onClick = { showCancelConfirm = true },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("rdv_cancel_prompt_btn"),
          ) {
            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MindCarePalette.Critical)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Annuler ce rendez-vous", color = MindCarePalette.Critical)
          }
        } else {
          OutlinedTextField(
            value = cancelReason,
            onValueChange = { cancelReason = it },
            label = { Text("Motif d'annulation (obligatoire)") },
            modifier = Modifier.fillMaxWidth().testTag("rdv_cancel_reason_input"),
            shape = RoundedCornerShape(12.dp),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(
              onClick = { showCancelConfirm = false },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text("Retour")
            }
            Button(
              onClick = { onCancel(cancelReason) },
              enabled = !isSubmitting && cancelReason.trim().isNotEmpty(),
              colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Critical),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rdv_cancel_confirm_btn"),
            ) {
              Text("Confirmer l'annulation")
            }
          }
        }
      }
    }
  }
}

@Composable
fun CreateAppointmentDialog(
  defaultDateIso: String,
  searchQuery: String,
  patientResults: List<PatientListItem>,
  isSubmitting: Boolean,
  onQueryChange: (String) -> Unit,
  onDismiss: () -> Unit,
  onCreate: (patientId: String, dateIso: String, timeHHmm: String, durationMinutes: Int, kind: String, notesAdmin: String?) -> Unit,
) {
  var selectedPatient by remember { mutableStateOf<PatientListItem?>(null) }
  var dateIso by remember(defaultDateIso) { mutableStateOf(defaultDateIso) }
  var timeHHmm by remember { mutableStateOf("10:00") }
  var durationMin by remember { mutableIntStateOf(45) }
  var kind by remember { mutableStateOf("suivi") }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Planifier un rendez-vous") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (selectedPatient == null) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            label = { Text("Rechercher un patient (nom / tél / dossier)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_rdv_patient_search"),
          )
          LazyColumn(modifier = Modifier.heightIn(max = 150.dp)) {
            items(patientResults, key = { it.id }) { p ->
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 2.dp)
                  .clickable { selectedPatient = p }
                  .testTag("create_rdv_pick_patient_${p.id}"),
                shape = RoundedCornerShape(10.dp),
                color = MindCarePalette.Sunken,
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(p.fullName, style = MaterialTheme.typography.titleSmall)
                  Text(p.recordNumber, style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle))
                }
              }
            }
          }
        } else {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MindCarePalette.Brand050,
            border = BorderStroke(1.dp, MindCarePalette.Brand500),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(selectedPatient?.fullName.orEmpty(), style = MaterialTheme.typography.titleSmall)
                Text(selectedPatient?.recordNumber.orEmpty(), style = MaterialTheme.typography.bodySmall)
              }
              TextButton(onClick = { selectedPatient = null }) { Text("Changer") }
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dateIso,
            onValueChange = { dateIso = it },
            label = { Text("Date (AAAA-MM-JJ)") },
            singleLine = true,
            modifier = Modifier.weight(1.2f).testTag("create_rdv_date_input"),
          )
          OutlinedTextField(
            value = timeHHmm,
            onValueChange = { timeHHmm = it },
            label = { Text("Heure") },
            singleLine = true,
            modifier = Modifier.weight(0.8f).testTag("create_rdv_time_input"),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(30, 45, 60).forEach { mins ->
            FilterChip(
              selected = durationMin == mins,
              onClick = { durationMin = mins },
              label = { Text("${mins} min") },
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("premiere_consultation" to "1re", "suivi" to "Suivi", "urgence" to "Urgence").forEach { (k, label) ->
            FilterChip(
              selected = kind == k,
              onClick = { kind = k },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes administratives (optionnel)") },
          modifier = Modifier.fillMaxWidth().testTag("create_rdv_notes_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          selectedPatient?.let { p ->
            onCreate(p.id, dateIso.trim(), timeHHmm.trim(), durationMin, kind, notes.ifBlank { null })
          }
        },
        enabled = !isSubmitting && selectedPatient != null && dateIso.length == 10 && timeHHmm.length == 5,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        modifier = Modifier.testTag("create_rdv_submit_btn"),
      ) {
        Text("Planifier")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}
