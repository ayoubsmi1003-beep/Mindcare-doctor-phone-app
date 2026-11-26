package com.example.ui.patients

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.ScaleScorePreview
import com.example.domain.model.ClinicalDocument
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.ScaleDefinition

@Composable
fun EditPatientCoordinatesDialog(
  initialPhone: String,
  initialPhoneAlt: String = "",
  initialBirthDate: String = "",
  initialMaritalStatus: String? = null,
  initialIdNumber: String = "",
  initialIdIssuer: String = "",
  initialAddress: String,
  initialNotes: String,
  onDismiss: () -> Unit,
  onSave: (
    phone: String,
    phoneAlt: String,
    birthDate: String,
    maritalStatus: String?,
    idNumber: String,
    idIssuer: String,
    address: String,
    notes: String,
  ) -> Unit,
) {
  var phone by remember { mutableStateOf(initialPhone) }
  var phoneAlt by remember { mutableStateOf(initialPhoneAlt) }
  var birthDate by remember { mutableStateOf(initialBirthDate) }
  var maritalStatus by remember { mutableStateOf(initialMaritalStatus) }
  var idNumber by remember { mutableStateOf(initialIdNumber) }
  var idIssuer by remember { mutableStateOf(initialIdIssuer) }
  var address by remember { mutableStateOf(initialAddress) }
  var notes by remember { mutableStateOf(initialNotes) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Modifier la fiche patient") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone principal *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phoneAlt, onValueChange = { phoneAlt = it }, label = { Text("Téléphone secondaire") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("Date de naissance (AAAA-MM-JJ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = idNumber, onValueChange = { idNumber = it }, label = { Text("N° pièce d'identité (CNI / Passeport)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = idIssuer, onValueChange = { idIssuer = it }, label = { Text("Autorité / Daïra de délivrance") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Situation familiale", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink500)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          listOf("celibataire" to "Célib.", "marie" to "Marié(e)", "divorce" to "Divorcé(e)", "veuf" to "Veuf(ve)").forEach { (code, label) ->
            FilterChip(
              selected = maritalStatus == code,
              onClick = { maritalStatus = if (maritalStatus == code) null else code },
              label = { Text(label) },
            )
          }
        }
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes administratives") }, minLines = 2, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(phone, phoneAlt, birthDate, maritalStatus, idNumber, idIssuer, address, notes) },
        enabled = phone.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Enregistrer") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@Composable
fun RecordDiagnosisDialog(
  onDismiss: () -> Unit,
  onSave: (label: String, code: String?, isPrimary: Boolean) -> Unit,
) {
  var label by remember { mutableStateOf("") }
  var code by remember { mutableStateOf("") }
  var isPrimary by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Enregistrer un diagnostic") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Libellé clinique *") },
          modifier = Modifier.fillMaxWidth().testTag("diag_label_input"),
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("Code CIM-10 (ex. F32.1)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("diag_code_input"),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
          Text("Diagnostic principal", style = MaterialTheme.typography.bodyMedium)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(label, code.ifBlank { null }, isPrimary) },
        enabled = label.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Valider") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@Composable
fun ScaleRunnerDialog(
  scales: List<ScaleDefinition>,
  preview: ScaleScorePreview?,
  onPreview: (String, Map<String, Int>) -> Unit,
  onClearPreview: () -> Unit,
  onDismiss: () -> Unit,
  onSubmit: (String, Map<String, Int>) -> Unit,
) {
  var selectedScale by remember(scales) { mutableStateOf(scales.firstOrNull()) }
  val answers = remember { mutableStateMapOf<String, Int>() }

  AlertDialog(
    onDismissRequest = {
      onClearPreview()
      onDismiss()
    },
    title = { Text("Passation d'échelle clinique") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (scales.isEmpty()) {
          Text("Référentiel d'échelles indisponible.")
        } else {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            scales.forEach { sc ->
              FilterChip(
                selected = selectedScale?.code == sc.code,
                onClick = {
                  selectedScale = sc
                  answers.clear()
                  onClearPreview()
                },
                label = { Text(sc.code) },
              )
            }
          }
          selectedScale?.let { scale ->
            Text(scale.name, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
            scale.questions.forEach { q ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MindCarePalette.Sunken,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(q.text, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink900)
                  q.options.forEach { opt ->
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                          answers[q.id] = opt.score
                          if (answers.size == scale.questions.size) {
                            onPreview(scale.code, answers.toMap())
                          }
                        }
                        .padding(vertical = 2.dp),
                    ) {
                      RadioButton(
                        selected = answers[q.id] == opt.score,
                        onClick = {
                          answers[q.id] = opt.score
                          if (answers.size == scale.questions.size) {
                            onPreview(scale.code, answers.toMap())
                          }
                        },
                      )
                      Text("${opt.score} — ${opt.label}", style = MaterialTheme.typography.bodySmall)
                    }
                  }
                }
              }
            }

            if (preview != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MindCarePalette.Brand100,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text("Score calculé par la base : ${preview.total}", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Brand700)
                  Text(preview.interpretation, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink900)
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      val s = selectedScale
      val ready = s != null && answers.size == s.questions.size
      Button(
        onClick = { if (s != null) onSubmit(s.code, answers.toMap()) },
        enabled = ready,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Enregistrer") }
    },
    dismissButton = {
      TextButton(onClick = {
        onClearPreview()
        onDismiss()
      }) { Text("Fermer") }
    },
  )
}

@Composable
fun StartTreatmentDialog(
  searchResults: List<MedicationCatalogItem>,
  onSearch: (String) -> Unit,
  onDismiss: () -> Unit,
  onStart: (medId: String, dose: String?, unit: String?, freq: String?, instructions: String?) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var selectedMed by remember { mutableStateOf<MedicationCatalogItem?>(null) }
  var dose by remember { mutableStateOf("") }
  var unit by remember { mutableStateOf("mg") }
  var freq by remember { mutableStateOf("1 fois/jour") }
  var instructions by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Initier un traitement") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (selectedMed == null) {
          OutlinedTextField(
            value = query,
            onValueChange = {
              query = it
              onSearch(it)
            },
            label = { Text("Rechercher DCI ou nom commercial") },
            singleLine = true,
          )
          LazyColumn(modifier = Modifier.heightIn(max = 170.dp)) {
            items(searchResults, key = { it.id }) { m ->
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 2.dp)
                  .clickable { selectedMed = m },
                shape = RoundedCornerShape(10.dp),
                color = MindCarePalette.Sunken,
              ) {
                Column(modifier = Modifier.padding(8.dp)) {
                  Text(m.brandName ?: m.rawName, style = MaterialTheme.typography.titleSmall)
                  Text("${m.inn} ${m.strength.orEmpty()} ${m.form.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        } else {
          Surface(shape = RoundedCornerShape(10.dp), color = MindCarePalette.Brand050, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(selectedMed?.brandName ?: selectedMed?.rawName.orEmpty(), style = MaterialTheme.typography.titleSmall)
                Text(selectedMed?.inn.orEmpty(), style = MaterialTheme.typography.bodySmall)
              }
              TextButton(onClick = { selectedMed = null }) { Text("Changer") }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = dose, onValueChange = { dose = it }, label = { Text("Dose") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unité") }, modifier = Modifier.weight(0.7f))
          }
          OutlinedTextField(value = freq, onValueChange = { freq = it }, label = { Text("Fréquence") })
          OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          selectedMed?.let { m ->
            onStart(m.id, dose.ifBlank { null }, unit.ifBlank { null }, freq.ifBlank { null }, instructions.ifBlank { null })
          }
        },
        enabled = selectedMed != null,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Prescrire") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@Composable
fun StopTreatmentDialog(
  treatmentName: String,
  onDismiss: () -> Unit,
  onConfirmStop: (reason: String, notes: String?) -> Unit,
) {
  val reasons = listOf(
    "amelioration" to "Amélioration",
    "effets_indesirables" to "Effets indésirables",
    "inefficacite" to "Inefficacité",
    "decision_clinique" to "Décision clinique",
    "autre" to "Autre",
  )
  var selectedReason by remember { mutableStateOf("decision_clinique") }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Arrêter $treatmentName") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        reasons.forEach { (code, label) ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { selectedReason = code },
          ) {
            RadioButton(selected = selectedReason == code, onClick = { selectedReason = code })
            Text(label, style = MaterialTheme.typography.bodyMedium)
          }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes cliniques (optionnel)") })
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmStop(selectedReason, notes.ifBlank { null }) },
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Critical),
      ) { Text("Confirmer l'arrêt") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@Composable
fun RecordAllergyDialog(
  onDismiss: () -> Unit,
  onSave: (substance: String, reaction: String?, severity: String) -> Unit,
) {
  var substance by remember { mutableStateOf("") }
  var reaction by remember { mutableStateOf("") }
  var severity by remember { mutableStateOf("moderee") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Signaler une allergie") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = substance, onValueChange = { substance = it }, label = { Text("Substance *") })
        OutlinedTextField(value = reaction, onValueChange = { reaction = it }, label = { Text("Réaction observée") })
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("legere" to "Légère", "moderee" to "Modérée", "severe" to "Sévère").forEach { (k, l) ->
            FilterChip(selected = severity == k, onClick = { severity = k }, label = { Text(l) })
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(substance, reaction.ifBlank { null }, severity) },
        enabled = substance.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Enregistrer") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@Composable
fun IssueDocumentDialog(
  patientBirthDate: String,
  patientIdNumber: String,
  onDismiss: () -> Unit,
  onIssue: (docType: String, vars: Map<String, Any>) -> Unit,
) {
  var docType by remember { mutableStateOf("justification") }
  var idNum by remember(patientIdNumber) { mutableStateOf(patientIdNumber) }
  var mairie by remember { mutableStateOf("") }
  var jours by remember { mutableStateOf("3") }
  var dateDebut by remember { mutableStateOf(AlgiersCalendar.todayIso()) }
  var dateNaissance by remember(patientBirthDate) { mutableStateOf(patientBirthDate) }
  var traitement1 by remember { mutableStateOf("") }
  var traitement2 by remember { mutableStateOf("") }
  var dateConsult by remember { mutableStateOf(AlgiersCalendar.todayIso()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Émettre un document") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          listOf(
            "justification" to "Justification",
            "suivi_medical" to "Arrêt / Suivi",
            "bonne_sante_mentale" to "Bonne santé",
            "certificat_medical" to "Certificat",
          ).forEach { (code, label) ->
            FilterChip(selected = docType == code, onClick = { docType = code }, label = { Text(label) })
          }
        }
        when (docType) {
          "bonne_sante_mentale" -> {
            OutlinedTextField(value = idNum, onValueChange = { idNum = it }, label = { Text("N° pièce d'identité *") })
            OutlinedTextField(value = mairie, onValueChange = { mairie = it }, label = { Text("Commune / APC *") })
          }
          "suivi_medical" -> {
            OutlinedTextField(value = jours, onValueChange = { jours = it.filter(Char::isDigit) }, label = { Text("Nombre de jours *") })
            OutlinedTextField(value = dateDebut, onValueChange = { dateDebut = it }, label = { Text("Date début (AAAA-MM-JJ) *") })
          }
          "certificat_medical" -> {
            OutlinedTextField(value = dateNaissance, onValueChange = { dateNaissance = it }, label = { Text("Date naissance (AAAA-MM-JJ) *") })
            OutlinedTextField(value = traitement1, onValueChange = { traitement1 = it }, label = { Text("Traitement 1 *") })
            OutlinedTextField(value = traitement2, onValueChange = { traitement2 = it }, label = { Text("Traitement 2 (facultatif)") })
          }
          "justification" -> {
            OutlinedTextField(value = dateConsult, onValueChange = { dateConsult = it }, label = { Text("Date consultation (AAAA-MM-JJ) *") })
          }
        }
      }
    },
    confirmButton = {
      val vars: Map<String, Any>? = when (docType) {
        "bonne_sante_mentale" -> if (idNum.isNotBlank() && mairie.isNotBlank()) mapOf("id_document_number" to idNum.trim(), "mairie" to mairie.trim()) else null
        "suivi_medical" -> jours.toIntOrNull()?.takeIf { it > 0 }?.let { j ->
          if (dateDebut.isNotBlank()) mapOf("jours" to j, "date_debut" to dateDebut.trim()) else null
        }
        "certificat_medical" -> if (dateNaissance.isNotBlank() && traitement1.isNotBlank()) {
          mapOf("date_naissance" to dateNaissance.trim(), "traitement_1" to traitement1.trim(), "traitement_2" to traitement2.trim())
        } else null
        "justification" -> if (dateConsult.isNotBlank()) mapOf("date_consultation" to dateConsult.trim()) else null
        else -> null
      }
      Button(
        onClick = { if (vars != null) onIssue(docType, vars) },
        enabled = vars != null,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Émettre") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentPreviewSheet(
  document: ClinicalDocument,
  onDismiss: () -> Unit,
  onPrinted: () -> Unit,
  onVoid: (String) -> Unit,
) {
  val context = LocalContext.current
  var showVoidConfirm by remember { mutableStateOf(false) }
  var voidReason by remember { mutableStateOf("") }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MindCarePalette.CardPure,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "${ClinicalFormatters.documentTypeLabelFr(document.docType)} • ${document.docNumber}",
        style = MaterialTheme.typography.titleMedium,
        color = MindCarePalette.Ink900,
      )
      val html = document.renderedHtml
      if (!html.isNullOrBlank()) {
        val safeHtml = com.example.ui.documents.DocumentPrinterHelper.wrapPrintableHtml(html, document.docNumber)
        Surface(
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(340.dp),
          color = MindCarePalette.CardPure,
        ) {
          AndroidView(
            factory = { ctx ->
              WebView(ctx).apply {
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = WebViewClient()
                loadDataWithBaseURL(null, safeHtml, "text/html", "UTF-8", null)
                webViewRef = this
              }
            },
            update = { wv ->
              wv.loadDataWithBaseURL(null, safeHtml, "text/html", "UTF-8", null)
            },
          )
        }
      } else {
        Text("Contenu HTML indisponible pour ce document.", style = MaterialTheme.typography.bodySmall)
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = {
            webViewRef?.let { wv ->
              com.example.ui.documents.DocumentPrinterHelper.printWebView(
                context = context,
                webView = wv,
                docNumber = document.docNumber,
                onPrinted = onPrinted,
              )
            }
          },
          enabled = document.status != "voided" && !html.isNullOrBlank(),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("document_preview_print_btn"),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Imprimer / PDF")
        }

        if (document.status != "voided") {
          OutlinedButton(
            onClick = { showVoidConfirm = true },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text("Annuler l'acte", color = MindCarePalette.Critical)
          }
        }
      }

      if (showVoidConfirm) {
        OutlinedTextField(
          value = voidReason,
          onValueChange = { voidReason = it },
          label = { Text("Motif d'annulation (obligatoire)") },
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { onVoid(voidReason) },
          enabled = voidReason.trim().isNotEmpty(),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Critical),
          modifier = Modifier.fillMaxWidth(),
        ) { Text("Confirmer la révocation du document") }
      }
    }
  }
}

@Composable
fun RecordMeasurementDialog(
  onDismiss: () -> Unit,
  onSave: (kind: String, value: Double, unit: String) -> Unit,
) {
  val kinds = listOf(
    Triple("poids", "Poids", "kg"),
    Triple("tension_systolique", "TA Sys.", "mmHg"),
    Triple("tension_diastolique", "TA Dia.", "mmHg"),
    Triple("frequence_cardiaque", "Pouls", "bpm"),
    Triple("temperature", "Temp.", "°C"),
  )
  var selectedKind by remember { mutableStateOf(kinds.first()) }
  var rawValue by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Nouvelle mesure clinique") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          kinds.take(3).forEach { k ->
            FilterChip(
              selected = selectedKind.first == k.first,
              onClick = { selectedKind = k },
              label = { Text(k.second) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          kinds.drop(3).forEach { k ->
            FilterChip(
              selected = selectedKind.first == k.first,
              onClick = { selectedKind = k },
              label = { Text(k.second) },
            )
          }
        }
        OutlinedTextField(
          value = rawValue,
          onValueChange = { rawValue = it.replace(',', '.').filter { ch -> ch.isDigit() || ch == '.' } },
          label = { Text("Valeur (${selectedKind.third}) *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("measurement_value_input"),
        )
      }
    },
    confirmButton = {
      val parsed = rawValue.toDoubleOrNull()
      Button(
        onClick = { if (parsed != null) onSave(selectedKind.first, parsed, selectedKind.third) },
        enabled = parsed != null && parsed > 0.0,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Enregistrer") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}

@Composable
fun RecordAdverseEventDialog(
  onDismiss: () -> Unit,
  onSave: (symptom: String, severity: String, description: String?) -> Unit,
) {
  var symptom by remember { mutableStateOf("") }
  var severity by remember { mutableStateOf("moderee") }
  var description by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Signaler un effet indésirable") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = symptom,
          onValueChange = { symptom = it },
          label = { Text("Symptôme / Effet observé *") },
          modifier = Modifier.fillMaxWidth().testTag("adverse_symptom_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("legere" to "Léger", "moderee" to "Modéré", "severe" to "Sévère").forEach { (k, l) ->
            FilterChip(selected = severity == k, onClick = { severity = k }, label = { Text(l) })
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Précisions cliniques (optionnel)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(symptom, severity, description.ifBlank { null }) },
        enabled = symptom.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
      ) { Text("Déclarer") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
  )
}
