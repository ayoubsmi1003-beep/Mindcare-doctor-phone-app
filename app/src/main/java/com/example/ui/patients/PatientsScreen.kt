package com.example.ui.patients

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.domain.model.PatientListItem
import com.example.domain.model.SimilarPatientCandidate

@Composable
fun PatientsScreen(
  viewModel: PatientsViewModel,
  onOpenPatient: (String) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.statusBars),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Patients",
              style = MaterialTheme.typography.headlineMedium,
              color = MindCarePalette.Ink900,
            )
            Text(
              text = "${uiState.patients.size} dossiers affichés (accès audité)",
              style = MaterialTheme.typography.bodySmall,
              color = MindCarePalette.Ink500,
            )
          }
          FilledTonalIconButton(
            onClick = viewModel::openCreateDialog,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("patients_create_button"),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
              containerColor = MindCarePalette.Brand600,
              contentColor = Color.White,
            ),
          ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = "Nouveau patient")
          }
        }
      }

      item {
        OutlinedTextField(
          value = uiState.query,
          onValueChange = viewModel::onQueryChange,
          placeholder = { Text("Nom, prénom, téléphone ou n° dossier…") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.query.isNotEmpty()) {
              IconButton(onClick = { viewModel.onQueryChange("") }) {
                Icon(Icons.Rounded.Clear, contentDescription = "Effacer la recherche")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("patients_search_input"),
        )
      }

      if (uiState.isLoading && uiState.patients.isEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MindCareShimmerBlock(height = 78.dp)
            MindCareShimmerBlock(height = 78.dp)
            MindCareShimmerBlock(height = 78.dp)
          }
        }
      } else if (uiState.errorMessage != null && uiState.patients.isEmpty()) {
        item {
          ClinicalErrorState(
            message = uiState.errorMessage.orEmpty(),
            onRetry = viewModel::refresh,
          )
        }
      } else if (uiState.patients.isEmpty()) {
        item {
          ClinicalEmptyState(
            icon = Icons.Rounded.PersonSearch,
            title = if (uiState.query.isBlank()) "Aucun dossier patient" else "Aucun résultat",
            description = if (uiState.query.isBlank()) {
              "Créez une fiche patient ou recherchez un dossier existant dans le cabinet."
            } else {
              "Aucun dossier ne correspond à « ${uiState.query} »."
            },
            actionLabel = "Créer un dossier",
            onAction = viewModel::openCreateDialog,
          )
        }
      } else {
        items(uiState.patients, key = { it.id }) { patient ->
          PatientRowCard(patient = patient, onClick = { onOpenPatient(patient.id) })
        }
      }
    }
  }

  if (uiState.showCreateDialog) {
    CreatePatientDialog(
      similarCandidates = uiState.similarCandidates,
      isSubmitting = uiState.isSubmitting,
      errorMessage = uiState.errorMessage,
      onCheckDuplicates = viewModel::checkDuplicates,
      onOpenExisting = { id ->
        viewModel.dismissCreateDialog()
        onOpenPatient(id)
      },
      onDismiss = viewModel::dismissCreateDialog,
      onCreate = { fn, ln, phone, dob, sex, marital, notes ->
        viewModel.createPatient(fn, ln, phone, dob, sex, marital, notes, onOpenPatient)
      },
    )
  }
}

@Composable
private fun PatientRowCard(
  patient: PatientListItem,
  onClick: () -> Unit,
) {
  TactileBentoCard(
    modifier = Modifier.fillMaxWidth().testTag("patient_card_${patient.id}"),
    onClick = onClick,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(MindCarePalette.Brand100),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = patient.initials,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MindCarePalette.Brand700,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = patient.fullName,
          style = MaterialTheme.typography.titleMedium,
          color = MindCarePalette.Ink900,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = buildString {
            append(patient.recordNumber)
            if (patient.age != null) append(" • ${patient.age} ans")
            if (patient.phone.isNotBlank()) append(" • ${patient.phone}")
          },
          style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
          color = MindCarePalette.Ink500,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (!patient.isActive) {
        StatusBadgeChip(
          label = "Archivé",
          containerColor = MindCarePalette.Sunken,
          contentColor = MindCarePalette.Ink500,
        )
      }
    }
  }
}

@Composable
private fun CreatePatientDialog(
  similarCandidates: List<SimilarPatientCandidate>,
  isSubmitting: Boolean,
  errorMessage: String?,
  onCheckDuplicates: (String, String, String, String) -> Unit,
  onOpenExisting: (String) -> Unit,
  onDismiss: () -> Unit,
  onCreate: (String, String, String, String?, String?, String?, String?) -> Unit,
) {
  var firstName by remember { mutableStateOf("") }
  var lastName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var birthDate by remember { mutableStateOf("") }
  var sex by remember { mutableStateOf<String?>(null) }
  var marital by remember { mutableStateOf<String?>(null) }
  var notes by remember { mutableStateOf("") }

  LaunchedEffect(firstName, lastName, phone, birthDate) {
    onCheckDuplicates(firstName, lastName, phone, birthDate)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Nouveau dossier patient") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = firstName,
          onValueChange = { firstName = it },
          label = { Text("Prénom *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_patient_first_name"),
        )
        OutlinedTextField(
          value = lastName,
          onValueChange = { lastName = it },
          label = { Text("Nom *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_patient_last_name"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Téléphone *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_patient_phone"),
        )
        OutlinedTextField(
          value = birthDate,
          onValueChange = { birthDate = it },
          label = { Text("Date de naissance (AAAA-MM-JJ)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_patient_birth_date"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("F" to "Femme", "M" to "Homme").forEach { (code, label) ->
            FilterChip(
              selected = sex == code,
              onClick = { sex = if (sex == code) null else code },
              label = { Text(label) },
            )
          }
        }

        if (similarCandidates.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MindCarePalette.AttentionBg,
            border = BorderStroke(1.dp, MindCarePalette.Attention.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("duplicate_warning_box"),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MindCarePalette.AttentionInk, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Dossiers similaires détectés :",
                  style = MaterialTheme.typography.labelMedium,
                  color = MindCarePalette.AttentionInk,
                )
              }
              similarCandidates.take(3).forEach { cand ->
                Text(
                  text = "${cand.firstName} ${cand.lastName} (${cand.recordNumber}) • ${cand.phone}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MindCarePalette.Ink900,
                  modifier = Modifier.clickable { onOpenExisting(cand.id) }.padding(vertical = 2.dp),
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes administratives") },
          modifier = Modifier.fillMaxWidth().testTag("create_patient_notes"),
        )

        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Critical,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreate(
            firstName,
            lastName,
            phone,
            birthDate.trim().takeIf { it.isNotEmpty() },
            sex,
            marital,
            notes.trim().takeIf { it.isNotEmpty() },
          )
        },
        enabled = !isSubmitting && firstName.isNotBlank() && lastName.isNotBlank() && phone.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        modifier = Modifier.testTag("create_patient_submit"),
      ) {
        Text("Créer le dossier")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}
