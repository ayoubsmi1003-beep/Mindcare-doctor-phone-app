package com.example.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.FinanceAndDocumentsRepository
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.domain.model.ClinicalDocument
import com.example.domain.model.DocumentReadiness
import com.example.domain.model.EditableDocumentDraft
import com.example.domain.model.EditableDraftPreview
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.PatientListItem
import com.example.domain.model.PatientWorkspace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DocumentsTab(val label: String) {
  Emis("Documents émis"),
  Brouillons("Brouillons"),
}

data class DocumentsUiState(
  val activeTab: DocumentsTab = DocumentsTab.Emis,
  val query: String = "",
  val selectedTypeFilter: String? = null,
  val statusFilter: String? = null, // null | "issued" | "voided"
  val documents: List<ClinicalDocument> = emptyList(),
  val drafts: List<EditableDocumentDraft> = emptyList(),
  val patients: List<PatientListItem> = emptyList(),
  val selectedPatientWorkspace: PatientWorkspace? = null,
  val medicationResults: List<MedicationCatalogItem> = emptyList(),
  val readiness: DocumentReadiness? = null,
  val selectedDocument: ClinicalDocument? = null,
  val editingDraft: EditableDocumentDraft? = null,
  val draftPreview: EditableDraftPreview? = null,
  val frenchWordsPreview: String? = null,
  val isLoading: Boolean = true,
  val isSubmitting: Boolean = false,
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class DocumentsViewModel(
  private val financeDocsRepo: FinanceAndDocumentsRepository,
  private val patientsRepo: PatientsAndClinicalRepository,
  private val realtimeClient: ClinicRealtimeClient? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(DocumentsUiState())
  val uiState: StateFlow<DocumentsUiState> = _uiState.asStateFlow()

  init {
    refresh()
    realtimeClient?.let { rt ->
      viewModelScope.launch {
        rt.events.collect { sig ->
          when (sig) {
            is CabinetStreamSignal.ResyncRequired -> refresh(silent = true)
            is CabinetStreamSignal.Event -> {
              if (sig.kind.contains("document")) {
                refresh(silent = true)
              }
            }
          }
        }
      }
    }
  }

  fun selectTab(tab: DocumentsTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun updateQuery(query: String) {
    _uiState.update { it.copy(query = query) }
    refresh(silent = true)
  }

  fun selectTypeFilter(docType: String?) {
    _uiState.update { it.copy(selectedTypeFilter = docType) }
    refresh(silent = true)
  }

  fun selectStatusFilter(status: String?) {
    _uiState.update { it.copy(statusFilter = status) }
    refresh(silent = true)
  }

  fun refresh(silent: Boolean = false) {
    val st = _uiState.value
    viewModelScope.launch {
      if (!silent) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val docsRes = financeDocsRepo.listDocuments(
        query = st.query,
        docType = st.selectedTypeFilter,
        status = st.statusFilter,
        limit = 50,
        offset = 0,
      )
      val draftsRes = financeDocsRepo.listDocumentDrafts(patientId = null, archived = false)
      val readinessRes = financeDocsRepo.getDocumentReadiness()
      val patientsRes = patientsRepo.searchPatients(query = null, limit = 50, offset = 0)

      when (docsRes) {
        is MindCareResult.Ok -> {
          val pats = (patientsRes as? MindCareResult.Ok)?.data ?: st.patients
          _uiState.update { cur ->
            cur.copy(
              isLoading = false,
              documents = docsRes.data,
              drafts = (draftsRes as? MindCareResult.Ok)?.data ?: cur.drafts,
              readiness = (readinessRes as? MindCareResult.Ok)?.data ?: cur.readiness,
              patients = pats,
              errorMessage = null,
            )
          }
          if (st.selectedPatientWorkspace == null) {
            pats.firstOrNull()?.id?.let { loadPatientWorkspace(it) }
          }
        }
        is MindCareResult.Err -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = docsRes.error.message,
            )
          }
        }
      }
    }
  }

  fun loadPatientWorkspace(patientId: String) {
    viewModelScope.launch {
      when (val res = patientsRepo.getPatientWorkspace(patientId)) {
        is MindCareResult.Ok -> {
          res.data?.let { ws ->
            _uiState.update { it.copy(selectedPatientWorkspace = ws) }
          }
        }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun searchMedicationCatalog(query: String) {
    val q = query.trim()
    if (q.isEmpty()) {
      _uiState.update { it.copy(medicationResults = emptyList()) }
      return
    }
    viewModelScope.launch {
      when (val res = patientsRepo.searchMedicationsPage(query = q, limit = 15, offset = 0)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(medicationResults = res.data.rows) }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun openDocument(documentId: String) {
    viewModelScope.launch {
      when (val res = financeDocsRepo.getDocument(documentId)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(selectedDocument = res.data) }
        is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
      }
    }
  }

  fun closeDocumentPreview() {
    _uiState.update { it.copy(selectedDocument = null) }
  }

  fun markDocumentPrinted(documentId: String) {
    viewModelScope.launch {
      when (val res = financeDocsRepo.markDocumentPrinted(documentId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(feedbackMessage = "Impression enregistrée dans l'historique du document.") }
          refresh(silent = true)
          if (_uiState.value.selectedDocument?.id == documentId) {
            openDocument(documentId)
          }
        }
        is MindCareResult.Err -> _uiState.update { it.copy(feedbackMessage = res.error.message) }
      }
    }
  }

  fun voidDocument(documentId: String, reason: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.voidDocument(documentId, reason)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isSubmitting = false,
              selectedDocument = null,
              feedbackMessage = "Document annulé et archivé.",
            )
          }
          refresh(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun computeFrenchDaysWords(days: Int) {
    viewModelScope.launch {
      when (val res = financeDocsRepo.numberInFrenchWords(days)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(frenchWordsPreview = res.data) }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun issueQuickDocument(patientId: String, docType: String, variables: Map<String, Any>) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.issueDocument(patientId, docType, variables)) {
        is MindCareResult.Ok -> {
          val issuedId = res.data
          _uiState.update {
            it.copy(
              isSubmitting = false,
              feedbackMessage = "Document officiel émis et prêt à imprimer.",
            )
          }
          refresh(silent = true)
          if (issuedId != null) {
            openDocument(issuedId)
          }
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun createAndOpenDraft(patientId: String, kind: String, initialVars: Map<String, String> = emptyMap()) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.createDocumentDraft(patientId, kind, initialVars)) {
        is MindCareResult.Ok -> {
          val draft = res.data
          _uiState.update {
            it.copy(
              isSubmitting = false,
              activeTab = DocumentsTab.Brouillons,
              editingDraft = draft,
              draftPreview = null,
              feedbackMessage = if (draft != null) "Brouillon créé avec modèle prérempli." else null,
            )
          }
          refresh(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun openDraftEditor(draft: EditableDocumentDraft) {
    _uiState.update { it.copy(editingDraft = draft, draftPreview = null) }
  }

  fun closeDraftEditor() {
    _uiState.update { it.copy(editingDraft = null, draftPreview = null) }
  }

  fun saveAndPreviewDraft(
    draft: EditableDocumentDraft,
    bodyText: String,
    variables: Map<String, String>,
    documentDate: String = AlgiersCalendar.todayIso(),
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val saved = financeDocsRepo.saveDocumentDraft(draft, bodyText, variables, documentDate)) {
        is MindCareResult.Ok -> {
          val updatedDraft = saved.data ?: draft
          when (val prev = financeDocsRepo.previewDocumentDraft(updatedDraft.id, updatedDraft.revision)) {
            is MindCareResult.Ok -> {
              _uiState.update {
                it.copy(
                  isSubmitting = false,
                  editingDraft = updatedDraft,
                  draftPreview = prev.data,
                  feedbackMessage = "Brouillon enregistré et aperçu A5 actualisé.",
                )
              }
              refresh(silent = true)
            }
            is MindCareResult.Err -> _uiState.update {
              it.copy(isSubmitting = false, editingDraft = updatedDraft, feedbackMessage = prev.error.message)
            }
          }
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = saved.error.message) }
      }
    }
  }

  fun issueEditingDraft(preview: EditableDraftPreview) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.issueDocumentDraft(preview)) {
        is MindCareResult.Ok -> {
          val docId = res.data
          _uiState.update {
            it.copy(
              isSubmitting = false,
              editingDraft = null,
              draftPreview = null,
              activeTab = DocumentsTab.Emis,
              feedbackMessage = "Document officiel émis et prêt à imprimer.",
            )
          }
          refresh(silent = true)
          if (docId != null) openDocument(docId)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun duplicateDraft(draftId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.duplicateDocumentDraft(draftId)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isSubmitting = false,
              editingDraft = res.data,
              draftPreview = null,
              feedbackMessage = "Brouillon dupliqué.",
            )
          }
          refresh(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun archiveDraft(draftId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.archiveDocumentDraft(draftId, true)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Brouillon archivé.") }
          refresh(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun reviseDocument(documentId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.reviseIssuedDocument(documentId)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isSubmitting = false,
              selectedDocument = null,
              activeTab = DocumentsTab.Brouillons,
              editingDraft = res.data,
              draftPreview = null,
              feedbackMessage = "Copie de révision ouverte en brouillon.",
            )
          }
          refresh(silent = true)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedbackMessage = null) }
  }
}
