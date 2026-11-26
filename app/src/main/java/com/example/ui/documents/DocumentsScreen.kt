package com.example.ui.documents

import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalErrorState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.StaggeredEntrance
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.data.repository.AlgiersCalendar
import com.example.domain.model.ClinicalDocument
import com.example.domain.model.EditableDocumentDraft
import com.example.domain.model.EditableDraftPreview
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.PatientListItem
import com.example.domain.model.PatientWorkspace
import com.example.ui.patients.DocumentPreviewSheet

private val DOCUMENT_TYPES = listOf(
  "ordonnance" to "Ordonnance",
  "bonne_sante_mentale" to "Bonne santé mentale",
  "suivi_medical" to "Suivi / Arrêt",
  "certificat_medical" to "Certificat médical",
  "justification" to "Justification",
)

@Composable
fun DocumentsScreen(
  viewModel: DocumentsViewModel,
  onBack: () -> Unit,
  onOpenPatient: (String) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var showCreateStudio by remember { mutableStateOf(false) }

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .testTag("documents_lazy_column"),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Surface(
              shape = CircleShape,
              color = MindCarePalette.FrostedGlassStrong,
              border = BorderStroke(1.dp, Color.White),
              shadowElevation = 4.dp,
            ) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("documents_back_btn"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = MindCarePalette.Ink900)
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text("Documents & Impressions", style = MaterialTheme.typography.headlineMedium, color = MindCarePalette.Ink900)
              Text("Feuille A5 officielle Dr. LARBI. N • Mahelma Zéralda", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
            }
          }
          Button(
            onClick = { showCreateStudio = true },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand700),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("documents_create_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Nouveau")
          }
        }
      }

      uiState.readiness?.let { r ->
        if (!r.canIssue && r.missingLabels.isNotEmpty()) {
          item {
            TactileBentoCard(
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              containerColor = MindCarePalette.AttentionBg,
              glowColor = MindCarePalette.Attention,
              contentPadding = PaddingValues(14.dp),
            ) {
              Text("Profil documentaire incomplet", style = MaterialTheme.typography.titleSmall, color = MindCarePalette.AttentionInk)
              Text(
                "Champs requis avant émission : ${r.missingLabels.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MindCarePalette.AttentionInk,
              )
            }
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

      // ---- Sélecteur Documents émis | Brouillons ----
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DocumentsTab.entries.forEach { tab ->
            val selected = uiState.activeTab == tab
            val count = if (tab == DocumentsTab.Emis) uiState.documents.size else uiState.drafts.size
            FilterChip(
              selected = selected,
              onClick = { viewModel.selectTab(tab) },
              label = { Text("${tab.label} ($count)") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MindCarePalette.Brand100,
                selectedLabelColor = MindCarePalette.Brand700,
              ),
              modifier = Modifier.testTag("documents_tab_${tab.name.lowercase()}"),
            )
          }
        }
      }

      if (uiState.activeTab == DocumentsTab.Emis) {
        item {
          OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::updateQuery,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MindCarePalette.Brand600) },
            placeholder = { Text("Rechercher par N°, nom patient ou dossier…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).testTag("documents_search_input"),
          )
        }
        item {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = uiState.selectedTypeFilter == null,
              onClick = { viewModel.selectTypeFilter(null) },
              label = { Text("Tous les types") },
              modifier = Modifier.testTag("documents_type_all"),
            )
            DOCUMENT_TYPES.forEach { (code, label) ->
              FilterChip(
                selected = uiState.selectedTypeFilter == code,
                onClick = { viewModel.selectTypeFilter(if (uiState.selectedTypeFilter == code) null else code) },
                label = { Text(label) },
                modifier = Modifier.testTag("documents_type_$code"),
              )
            }
          }
        }
      }

      if (uiState.isLoading && uiState.documents.isEmpty() && uiState.drafts.isEmpty()) {
        item {
          Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MindCareShimmerBlock(height = 96.dp)
            MindCareShimmerBlock(height = 96.dp)
          }
        }
      } else if (uiState.errorMessage != null && uiState.documents.isEmpty()) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
            ClinicalErrorState(message = uiState.errorMessage.orEmpty(), onRetry = { viewModel.refresh() })
          }
        }
      } else if (uiState.activeTab == DocumentsTab.Emis) {
        if (uiState.documents.isEmpty()) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              ClinicalEmptyState(
                icon = Icons.Rounded.Description,
                title = "Aucun document émis",
                description = "Ouvrez l'atelier A5 officiel pour générer une ordonnance ou un certificat éditable.",
                actionLabel = "Créer un document",
                onAction = { showCreateStudio = true },
              )
            }
          }
        } else {
          itemsIndexed(uiState.documents, key = { _, d -> d.id }) { idx, doc ->
            StaggeredEntrance(index = idx) {
              IssuedDocumentCard(
                doc = doc,
                onPreview = { viewModel.openDocument(doc.id) },
                onPrint = {
                  val html = doc.renderedHtml
                  if (!html.isNullOrBlank()) {
                    DocumentPrinterHelper.printHtmlDirectly(context, doc.docNumber, html) {
                      viewModel.markDocumentPrinted(doc.id)
                    }
                  } else {
                    viewModel.openDocument(doc.id)
                  }
                },
                onRevise = { viewModel.reviseDocument(doc.id) },
                onOpenPatient = { doc.patientId?.let(onOpenPatient) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              )
            }
          }
        }
      } else {
        if (uiState.drafts.isEmpty()) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              ClinicalEmptyState(
                icon = Icons.Rounded.EditNote,
                title = "Aucun brouillon en cours",
                description = "Ouvrez un document éditable pour personnaliser son contenu avant émission.",
                actionLabel = "Nouveau brouillon",
                onAction = { showCreateStudio = true },
              )
            }
          }
        } else {
          itemsIndexed(uiState.drafts, key = { _, d -> d.id }) { idx, draft ->
            StaggeredEntrance(index = idx) {
              DocumentDraftCard(
                draft = draft,
                onEdit = { viewModel.openDraftEditor(draft) },
                onDuplicate = { viewModel.duplicateDraft(draft.id) },
                onArchive = { viewModel.archiveDraft(draft.id) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              )
            }
          }
        }
      }
    }
  }

  uiState.selectedDocument?.let { doc ->
    DocumentPreviewSheet(
      document = doc,
      onDismiss = viewModel::closeDocumentPreview,
      onPrinted = { viewModel.markDocumentPrinted(doc.id) },
      onVoid = { reason -> viewModel.voidDocument(doc.id, reason) },
    )
  }

  uiState.editingDraft?.let { draft ->
    DraftEditorSheet(
      draft = draft,
      preview = uiState.draftPreview,
      isSubmitting = uiState.isSubmitting,
      onDismiss = viewModel::closeDraftEditor,
      onSaveAndPreview = { body, vars, date -> viewModel.saveAndPreviewDraft(draft, body, vars, date) },
      onIssue = { preview -> viewModel.issueEditingDraft(preview) },
    )
  }

  if (showCreateStudio) {
    CreateStationeryDocumentStudioSheet(
      patients = uiState.patients,
      patientWorkspace = uiState.selectedPatientWorkspace,
      medicationResults = uiState.medicationResults,
      frenchWordsPreview = uiState.frenchWordsPreview,
      onLoadPatientWorkspace = viewModel::loadPatientWorkspace,
      onSearchMedication = viewModel::searchMedicationCatalog,
      onRequestWords = viewModel::computeFrenchDaysWords,
      onDismiss = { showCreateStudio = false },
      onIssueDirect = { patId, docType, vars ->
        showCreateStudio = false
        viewModel.issueQuickDocument(patId, docType, vars)
      },
      onCreateDraft = { patId, docType, vars ->
        showCreateStudio = false
        viewModel.createAndOpenDraft(patId, docType, vars)
      },
    )
  }
}

@Composable
private fun IssuedDocumentCard(
  doc: ClinicalDocument,
  onPreview: () -> Unit,
  onPrint: () -> Unit,
  onRevise: () -> Unit,
  onOpenPatient: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isVoided = doc.status == "voided"
  val (typeColor, typeSoft) = when (doc.docType) {
    "ordonnance" -> MindCarePalette.Brand700 to MindCarePalette.Brand100
    "bonne_sante_mentale" -> MindCarePalette.Positive to MindCarePalette.PositiveBg
    "suivi_medical" -> MindCarePalette.CyanAqua to MindCarePalette.CyanSoft
    "justification" -> MindCarePalette.VioletOrchid to MindCarePalette.VioletSoft
    else -> MindCarePalette.IndigoPrimary to MindCarePalette.IndigoSoft
  }

  TactileBentoCard(
    modifier = modifier.testTag("doc_card_${doc.id}"),
    onClick = onPreview,
    glowColor = if (isVoided) MindCarePalette.Critical else typeColor,
    contentPadding = PaddingValues(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(typeSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Description, contentDescription = null, tint = typeColor, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = ClinicalFormatters.documentTypeLabelFr(doc.docType),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MindCarePalette.Ink900,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${doc.patientFullName} • ${doc.recordNumber ?: doc.docNumber}",
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink700,
            modifier = Modifier.clickable(onClick = onOpenPatient),
          )
          Text(
            text = "${doc.docNumber} • ${ClinicalFormatters.formatDateTimeFr(doc.issuedAt)}",
            style = MaterialTheme.typography.labelSmall.merge(TabularNumStyle),
            color = MindCarePalette.Ink400,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusBadgeChip(
        label = if (isVoided) "Annulé" else if (doc.printedCount > 0) "Imprimé (${doc.printedCount}x)" else "Prêt à imprimer",
        containerColor = if (isVoided) MindCarePalette.CriticalBg else if (doc.printedCount > 0) MindCarePalette.PositiveBg else typeSoft,
        contentColor = if (isVoided) MindCarePalette.CriticalInk else if (doc.printedCount > 0) MindCarePalette.PositiveInk else typeColor,
        showDot = true,
      )
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onPreview,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("doc_preview_${doc.id}"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Aperçu")
      }
      if (!isVoided) {
        Button(
          onClick = onPrint,
          colors = ButtonDefaults.buttonColors(containerColor = typeColor),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("doc_print_${doc.id}"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Imprimer")
        }
        IconButton(
          onClick = onRevise,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("doc_revise_${doc.id}"),
        ) {
          Icon(Icons.Rounded.EditNote, contentDescription = "Réviser en brouillon", tint = MindCarePalette.Ink700)
        }
      }
    }
  }
}

@Composable
private fun DocumentDraftCard(
  draft: EditableDocumentDraft,
  onEdit: () -> Unit,
  onDuplicate: () -> Unit,
  onArchive: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TactileBentoCard(
    modifier = modifier.testTag("draft_card_${draft.id}"),
    onClick = onEdit,
    glowColor = MindCarePalette.VioletOrchid,
    contentPadding = PaddingValues(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        StatusBadgeChip(
          label = "Brouillon • Rév. ${draft.revision}",
          containerColor = MindCarePalette.VioletSoft,
          contentColor = MindCarePalette.VioletOrchid,
          showDot = true,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(draft.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MindCarePalette.Ink900)
        Text("${draft.patientName} • ${ClinicalFormatters.formatDateFr(draft.documentDate)}", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
        if (draft.bodyText.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(draft.bodyText, style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink700, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      Button(
        onClick = onEdit,
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.VioletOrchid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("draft_edit_${draft.id}"),
      ) {
        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Éditer & émettre")
      }
      IconButton(onClick = onDuplicate, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(Icons.Rounded.ContentCopy, contentDescription = "Dupliquer", tint = MindCarePalette.IndigoPrimary)
      }
      IconButton(onClick = onArchive, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(Icons.Rounded.Archive, contentDescription = "Archiver", tint = MindCarePalette.Ink400)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DraftEditorSheet(
  draft: EditableDocumentDraft,
  preview: EditableDraftPreview?,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSaveAndPreview: (bodyText: String, variables: Map<String, String>, date: String) -> Unit,
  onIssue: (EditableDraftPreview) -> Unit,
) {
  var bodyText by remember(draft.id) { mutableStateOf(draft.bodyText) }
  var docDate by remember(draft.id) { mutableStateOf(draft.documentDate.ifBlank { AlgiersCalendar.todayIso() }) }
  var varNotes by remember(draft.id) { mutableStateOf(draft.variables.entries.joinToString("\n") { "${it.key}=${it.value}" }) }
  val context = LocalContext.current
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MindCarePalette.CardPure,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 640.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(draft.title, style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
          Text("${draft.patientName} • Rév. ${preview?.revision ?: draft.revision}", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Ink500)
        }
        StatusBadgeChip(label = ClinicalFormatters.documentTypeLabelFr(draft.kind), containerColor = MindCarePalette.Brand100, contentColor = MindCarePalette.Brand700)
      }

      OutlinedTextField(
        value = docDate,
        onValueChange = { docDate = it },
        label = { Text("Date du document (AAAA-MM-JJ)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = bodyText,
        onValueChange = { bodyText = it },
        label = { Text("Texte complet du document (éditable) *") },
        minLines = 6,
        modifier = Modifier.fillMaxWidth().testTag("draft_body_input"),
      )

      if (draft.variables.isNotEmpty() || varNotes.isNotBlank()) {
        OutlinedTextField(
          value = varNotes,
          onValueChange = { varNotes = it },
          label = { Text("Champs structurés (clé=valeur)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Button(
        onClick = {
          val parsedVars = buildMap {
            varNotes.lines().forEach { line ->
              val idx = line.indexOf('=')
              if (idx > 0) put(line.substring(0, idx).trim(), line.substring(idx + 1).trim())
            }
          }
          onSaveAndPreview(bodyText, parsedVars, docDate)
        },
        enabled = !isSubmitting && bodyText.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand700),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("draft_preview_btn"),
      ) {
        Icon(Icons.Rounded.Visibility, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Enregistrer & Prévisualiser feuille A5")
      }

      if (preview != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MindCarePalette.Border),
          modifier = Modifier.fillMaxWidth().height(280.dp),
          color = MindCarePalette.CardPure,
        ) {
          AndroidView(
            factory = { ctx ->
              WebView(ctx).apply {
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = WebViewClient()
                loadDataWithBaseURL(null, DocumentPrinterHelper.wrapPrintableHtml(preview.html), "text/html", "UTF-8", null)
                webViewRef = this
              }
            },
            update = { wv ->
              wv.loadDataWithBaseURL(null, DocumentPrinterHelper.wrapPrintableHtml(preview.html), "text/html", "UTF-8", null)
            },
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = {
              webViewRef?.let { wv ->
                DocumentPrinterHelper.printWebView(context, wv, "BROUILLON_${draft.id}")
              }
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Imprimer essai")
          }
          Button(
            onClick = { onIssue(preview) },
            enabled = preview.canIssue && !isSubmitting,
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("draft_issue_btn"),
          ) {
            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Émettre officiel")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateStationeryDocumentStudioSheet(
  patients: List<PatientListItem>,
  patientWorkspace: PatientWorkspace?,
  medicationResults: List<MedicationCatalogItem>,
  frenchWordsPreview: String?,
  onLoadPatientWorkspace: (String) -> Unit,
  onSearchMedication: (String) -> Unit,
  onRequestWords: (Int) -> Unit,
  onDismiss: () -> Unit,
  onIssueDirect: (patientId: String, docType: String, vars: Map<String, Any>) -> Unit,
  onCreateDraft: (patientId: String, kind: String, vars: Map<String, String>) -> Unit,
) {
  val context = LocalContext.current
  var selectedPatient by remember(patients) { mutableStateOf(patients.firstOrNull()) }
  var docType by remember { mutableStateOf("bonne_sante_mentale") }
  var docDateIso by remember { mutableStateOf(AlgiersCalendar.todayIso()) }

  // Champs structurés préremplis depuis le dossier patient
  var idNum by remember { mutableStateOf("") }
  var mairie by remember { mutableStateOf("") }
  var jours by remember { mutableStateOf("7") }
  var dateDebut by remember { mutableStateOf(AlgiersCalendar.todayIso()) }
  var dateNaissance by remember { mutableStateOf("") }
  var traitement1 by remember { mutableStateOf("") }
  var traitement2 by remember { mutableStateOf("") }
  var dateConsult by remember { mutableStateOf(AlgiersCalendar.todayIso()) }
  var medSearch by remember { mutableStateOf("") }

  // Corps du texte librement éditable par le praticien + flag si l'utilisateur a personnalisé manuellement
  var editableBodyText by remember { mutableStateOf("") }
  var userCustomizedBody by remember { mutableStateOf(false) }
  var showStationeryPreview by remember { mutableStateOf(false) }
  var previewWebViewRef by remember { mutableStateOf<WebView?>(null) }

  // Charge le dossier complet dès sélection d'un patient
  LaunchedEffect(selectedPatient?.id) {
    selectedPatient?.id?.let(onLoadPatientWorkspace)
  }

  // Synchronise les coordonnées / traitements du dossier dès que patientWorkspace correspond
  val activeWs = patientWorkspace?.takeIf { it.id == selectedPatient?.id }
  LaunchedEffect(activeWs?.id) {
    if (activeWs != null) {
      idNum = activeWs.idDocumentNumber.orEmpty()
      mairie = activeWs.idDocumentIssuer?.removePrefix("APC ")?.trim()
        ?: activeWs.address?.substringAfterLast(",")?.trim().orEmpty()
      dateNaissance = activeWs.birthDate.orEmpty()
      val activeMeds = activeWs.activeTreatments.orEmpty()
      traitement1 = activeMeds.getOrNull(0)?.let { tr ->
        val name = listOfNotNull(tr.brandName ?: tr.inn, tr.strength).joinToString(" ")
        val pos = tr.frequency?.takeIf { it.isNotBlank() }?.let { " : $it" }.orEmpty()
        "$name$pos"
      }.orEmpty()
      traitement2 = activeMeds.getOrNull(1)?.let { tr ->
        val name = listOfNotNull(tr.brandName ?: tr.inn, tr.strength).joinToString(" ")
        val pos = tr.frequency?.takeIf { it.isNotBlank() }?.let { " : $it" }.orEmpty()
        "$name$pos"
      }.orEmpty()
      userCustomizedBody = false
    }
  }

  LaunchedEffect(docType, jours) {
    if (docType == "suivi_medical") {
      jours.toIntOrNull()?.takeIf { it > 0 }?.let(onRequestWords)
    }
  }

  fun regenerateTemplate(): String {
    val pat = selectedPatient
    val last = pat?.lastName ?: activeWs?.lastName ?: ""
    val first = pat?.firstName ?: activeWs?.firstName ?: ""
    val age = activeWs?.age ?: pat?.age
    val birthFr = ClinicalFormatters.formatDateFr(dateNaissance.ifBlank { activeWs?.birthDate ?: pat?.birthDate })
    val ordLines = listOfNotNull(
      traitement1.takeIf { it.isNotBlank() },
      traitement2.takeIf { it.isNotBlank() },
    )
    return DocumentPrinterHelper.buildEditableTemplateText(
      docType = docType,
      patientLastName = last,
      patientFirstName = first,
      patientAge = age,
      birthDateFr = birthFr,
      idDocumentNumber = idNum,
      mairie = mairie,
      jours = jours,
      joursLettres = frenchWordsPreview.orEmpty(),
      dateDebutFr = ClinicalFormatters.formatDateFr(dateDebut),
      traitement1 = traitement1,
      traitement2 = traitement2,
      dateConsultationFr = ClinicalFormatters.formatDateFr(dateConsult),
      ordonnanceLines = ordLines,
    )
  }

  // Re-génère automatiquement le texte officiel dès changement de type/patient/variables si non modifié à la main
  LaunchedEffect(
    selectedPatient?.id,
    activeWs?.id,
    docType,
    idNum,
    mairie,
    jours,
    frenchWordsPreview,
    dateDebut,
    dateNaissance,
    traitement1,
    traitement2,
    dateConsult,
  ) {
    if (!userCustomizedBody) {
      editableBodyText = regenerateTemplate()
    }
  }

  val pat = selectedPatient
  val renderedA5Html = remember(
    pat?.id,
    activeWs?.age,
    docType,
    docDateIso,
    editableBodyText,
  ) {
    DocumentPrinterHelper.renderFullStationeryHtml(
      context = context,
      docType = docType,
      patientLastName = pat?.lastName ?: "",
      patientFirstName = pat?.firstName ?: "",
      patientAge = activeWs?.age ?: pat?.age,
      displayedDateFr = ClinicalFormatters.formatDateFr(docDateIso),
      bodyText = editableBodyText,
    )
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MindCarePalette.CardPure,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 680.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 28.dp)
        .testTag("document_studio_sheet"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // ---- En-tête Studio Document ----
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "Nouvel acte — Feuille A5 Dr. LARBI. N",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MindCarePalette.Brand800,
          )
          Text(
            "Modèle prérempli automatiquement selon le dossier • Chaque ligne est modifiable",
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink500,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Fermer")
        }
      }

      // ---- Sélection du patient ----
      Text("Patient(e)", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink500)
      if (patients.isEmpty()) {
        Text("Aucun patient disponible.", style = MaterialTheme.typography.bodySmall, color = MindCarePalette.Critical)
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          patients.take(15).forEach { p ->
            FilterChip(
              selected = selectedPatient?.id == p.id,
              onClick = {
                selectedPatient = p
                userCustomizedBody = false
              },
              label = { Text(p.fullName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MindCarePalette.Brand100,
                selectedLabelColor = MindCarePalette.Brand800,
              ),
            )
          }
        }
      }

      // ---- Type d'acte médical ----
      Text("Type de document", style = MaterialTheme.typography.labelMedium, color = MindCarePalette.Ink500)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DOCUMENT_TYPES.forEach { (code, label) ->
          FilterChip(
            selected = docType == code,
            onClick = {
              docType = code
              userCustomizedBody = false
            },
            label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MindCarePalette.Brand700,
              selectedLabelColor = Color.White,
            ),
            modifier = Modifier.testTag("studio_type_$code"),
          )
        }
      }

      // ---- Date & Champs structurés selon le type ----
      OutlinedTextField(
        value = docDateIso,
        onValueChange = { docDateIso = it },
        label = { Text("Date affichée en haut à droite (AAAA-MM-JJ)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      when (docType) {
        "bonne_sante_mentale" -> {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = idNum,
              onValueChange = { idNum = it },
              label = { Text("N° CNI / Passeport *") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = mairie,
              onValueChange = { mairie = it },
              label = { Text("Mairie / APC *") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
        "suivi_medical" -> {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = jours,
              onValueChange = { jours = it.filter(Char::isDigit) },
              label = { Text("Durée (jours) *") },
              singleLine = true,
              modifier = Modifier.weight(0.7f),
            )
            OutlinedTextField(
              value = dateDebut,
              onValueChange = { dateDebut = it },
              label = { Text("Date début *") },
              singleLine = true,
              modifier = Modifier.weight(1.3f),
            )
          }
          if (!frenchWordsPreview.isNullOrBlank()) {
            Text(
              "En lettres : $frenchWordsPreview jours",
              style = MaterialTheme.typography.labelMedium,
              color = MindCarePalette.Brand700,
            )
          }
        }
        "certificat_medical" -> {
          OutlinedTextField(
            value = dateNaissance,
            onValueChange = { dateNaissance = it },
            label = { Text("Date de naissance (AAAA-MM-JJ) *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = traitement1,
            onValueChange = { traitement1 = it },
            label = { Text("Traitement 1 *") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = traitement2,
            onValueChange = { traitement2 = it },
            label = { Text("Traitement 2 (optionnel)") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        "justification" -> {
          OutlinedTextField(
            value = dateConsult,
            onValueChange = { dateConsult = it },
            label = { Text("Date de consultation (AAAA-MM-JJ) *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        "ordonnance" -> {
          // Sélecteur rapide depuis le catalogue DCI pour insérer des lignes dans l'ordonnance
          OutlinedTextField(
            value = medSearch,
            onValueChange = {
              medSearch = it
              onSearchMedication(it)
            },
            leadingIcon = { Icon(Icons.Rounded.Medication, contentDescription = null, tint = MindCarePalette.Brand600) },
            placeholder = { Text("Ajouter un médicament du catalogue DCI (ex: Sertraline, Xanax)…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("studio_med_search"),
          )
          if (medicationResults.isNotEmpty() && medSearch.isNotBlank()) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              medicationResults.take(8).forEach { m ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MindCarePalette.Brand050,
                  border = BorderStroke(1.dp, MindCarePalette.Brand500.copy(alpha = 0.35f)),
                  modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      val nextNum = editableBodyText.lines().count { it.trim().firstOrNull()?.isDigit() == true } + 1
                      val line = "$nextNum. ${m.brandName ?: m.inn} ${m.strength.orEmpty()} (${m.inn}) : 1 comprimé/jour pendant 30 jours."
                      editableBodyText = if (editableBodyText.isBlank()) line else "$editableBodyText\n\n$line"
                      userCustomizedBody = true
                      medSearch = ""
                      onSearchMedication("")
                    },
                ) {
                  Text(
                    text = "+ ${m.brandName ?: m.inn} ${m.strength.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MindCarePalette.Brand800,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      // ---- Texte officiel prérempli & 100% éditable par le médecin ----
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          "Texte officiel (éditable directement)",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = MindCarePalette.Brand800,
        )
        TextButton(
          onClick = {
            userCustomizedBody = false
            editableBodyText = regenerateTemplate()
          },
          modifier = Modifier.testTag("studio_reset_template_btn"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Réinitialiser modèle")
        }
      }

      OutlinedTextField(
        value = editableBodyText,
        onValueChange = {
          editableBodyText = it
          userCustomizedBody = true
        },
        label = { Text("Contenu du certificat / ordonnance *") },
        minLines = 6,
        modifier = Modifier.fillMaxWidth().testTag("doc_template_body_input"),
      )

      // ---- Bascule Aperçu feuille A5 papier en direct ----
      OutlinedButton(
        onClick = { showStationeryPreview = !showStationeryPreview },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("doc_stationery_preview_toggle"),
      ) {
        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (showStationeryPreview) "Masquer l'aperçu feuille A5" else "Aperçu feuille A5 officielle Dr. LARBI. N")
      }

      if (showStationeryPreview) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MindCarePalette.Brand600.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().height(340.dp),
          color = Color.White,
        ) {
          AndroidView(
            factory = { ctx ->
              WebView(ctx).apply {
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = WebViewClient()
                loadDataWithBaseURL(null, renderedA5Html, "text/html", "UTF-8", null)
                previewWebViewRef = this
              }
            },
            update = { wv ->
              wv.loadDataWithBaseURL(null, renderedA5Html, "text/html", "UTF-8", null)
            },
          )
        }
      }

      // ---- Boutons d'action ----
      val varsMap: Map<String, Any> = buildMap {
        put("body_text", editableBodyText.trim())
        put("document_date", docDateIso.trim())
        when (docType) {
          "ordonnance" -> put("ordonnance", editableBodyText.trim())
          "bonne_sante_mentale" -> {
            put("id_document_number", idNum.trim())
            put("mairie", mairie.trim())
          }
          "suivi_medical" -> {
            val j = jours.toIntOrNull() ?: 7
            put("jours", j)
            put("jours_lettres", frenchWordsPreview ?: "$j")
            put("date_debut", dateDebut.trim())
          }
          "certificat_medical" -> {
            put("date_naissance", dateNaissance.trim())
            put("traitement_1", traitement1.trim())
            put("traitement_2", traitement2.trim())
          }
          "justification" -> put("date_consultation", dateConsult.trim())
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = {
            if (pat != null) {
              val strMap = varsMap.mapValues { it.value.toString() }
              onCreateDraft(pat.id, docType, strMap)
            }
          },
          enabled = pat != null && editableBodyText.isNotBlank(),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
        ) {
          Text("Brouillon")
        }
        OutlinedButton(
          onClick = {
            if (previewWebViewRef != null && showStationeryPreview) {
              DocumentPrinterHelper.printWebView(context, previewWebViewRef!!, "APERCU_${docType}")
            } else {
              DocumentPrinterHelper.printHtmlDirectly(context, "APERCU_${docType}", renderedA5Html)
            }
          },
          enabled = editableBodyText.isNotBlank(),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Imprimer")
        }
        Button(
          onClick = {
            if (pat != null && editableBodyText.isNotBlank()) {
              onIssueDirect(pat.id, docType, varsMap)
            }
          },
          enabled = pat != null && editableBodyText.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand700),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dialog_issue_document_btn"),
        ) {
          Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Émettre")
        }
      }
    }
  }
}
