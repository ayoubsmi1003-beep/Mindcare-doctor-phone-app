package com.example.ui.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.MindCareResult
import com.example.data.repository.AgendaAndConsultationRepository
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.FinanceAndDocumentsRepository
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.data.repository.ScaleScorePreview
import com.example.domain.model.AdverseEvent
import com.example.domain.model.AllergyEvent
import com.example.domain.model.ClinicalDocument
import com.example.domain.model.ClinicalMeasurement
import com.example.domain.model.DocumentReadiness
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.PatientChanges
import com.example.domain.model.PatientWorkspace
import com.example.domain.model.ScaleAdministration
import com.example.domain.model.ScaleDefinition
import com.example.domain.model.TimelineEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PatientDetailTab(val label: String) {
  Apercu("Aperçu"),
  Clinique("Clinique"),
  Traitements("Traitements"),
  Documents("Documents"),
  Chronologie("Chronologie"),
}

data class PatientDetailUiState(
  val patientId: String = "",
  val selectedTab: PatientDetailTab = PatientDetailTab.Apercu,
  val workspace: PatientWorkspace? = null,
  val availableScales: List<ScaleDefinition> = emptyList(),
  val scaleHistory: List<ScaleAdministration> = emptyList(),
  val scalePreview: ScaleScorePreview? = null,
  val allergies: List<AllergyEvent> = emptyList(),
  val adverseEvents: List<AdverseEvent> = emptyList(),
  val measurements: List<ClinicalMeasurement> = emptyList(),
  val documents: List<ClinicalDocument> = emptyList(),
  val documentReadiness: DocumentReadiness? = null,
  val viewingDocument: ClinicalDocument? = null,
  val timeline: List<TimelineEvent> = emptyList(),
  val hasMoreTimeline: Boolean = true,
  val medicationResults: List<MedicationCatalogItem> = emptyList(),
  val medicationTotal: Int = 0,
  val isLoading: Boolean = true,
  val isSubmitting: Boolean = false,
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class PatientDetailViewModel(
  private val patientId: String,
  private val patientsRepo: PatientsAndClinicalRepository,
  private val financeDocsRepo: FinanceAndDocumentsRepository,
  private val agendaRepo: AgendaAndConsultationRepository,
  private val realtimeClient: ClinicRealtimeClient? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PatientDetailUiState(patientId = patientId))
  val uiState: StateFlow<PatientDetailUiState> = _uiState.asStateFlow()

  private var medSearchJob: Job? = null

  init {
    refreshAll()
    realtimeClient?.let { rt ->
      viewModelScope.launch {
        rt.events.collect { sig ->
          when (sig) {
            is CabinetStreamSignal.ResyncRequired -> refreshAll()
            is CabinetStreamSignal.Event -> {
              if (sig.entityId == patientId ||
                sig.kind.contains("patient") ||
                sig.kind.contains("consultation") ||
                sig.kind.contains("document") ||
                sig.kind.contains("treatment")
              ) {
                refreshAll()
              }
            }
          }
        }
      }
    }
  }

  fun selectTab(tab: PatientDetailTab) {
    _uiState.update { it.copy(selectedTab = tab) }
  }

  fun refreshAll() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (val wsRes = patientsRepo.getPatientWorkspace(patientId)) {
        is MindCareResult.Ok -> {
          val scalesRes = patientsRepo.listScales()
          val scaleHistRes = patientsRepo.getScaleHistory(patientId)
          val allergiesRes = patientsRepo.listAllergies(patientId)
          val adverseRes = patientsRepo.listAdverseEvents(patientId)
          val measRes = patientsRepo.listMeasurements(patientId)
          val docsRes = financeDocsRepo.listPatientDocuments(patientId)
          val readinessRes = financeDocsRepo.getDocumentReadiness()
          val timelineRes = patientsRepo.listPatientTimeline(patientId, limit = 30)

          _uiState.update { state ->
            val timelineList = (timelineRes as? MindCareResult.Ok)?.data ?: emptyList()
            state.copy(
              isLoading = false,
              workspace = wsRes.data,
              availableScales = (scalesRes as? MindCareResult.Ok)?.data ?: state.availableScales,
              scaleHistory = (scaleHistRes as? MindCareResult.Ok)?.data ?: emptyList(),
              allergies = (allergiesRes as? MindCareResult.Ok)?.data ?: emptyList(),
              adverseEvents = (adverseRes as? MindCareResult.Ok)?.data ?: emptyList(),
              measurements = (measRes as? MindCareResult.Ok)?.data ?: emptyList(),
              documents = (docsRes as? MindCareResult.Ok)?.data ?: emptyList(),
              documentReadiness = (readinessRes as? MindCareResult.Ok)?.data,
              timeline = timelineList,
              hasMoreTimeline = timelineList.size >= 30,
              errorMessage = if (wsRes.data == null) "Dossier introuvable." else null,
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = wsRes.error.message) }
        }
      }
    }
  }

  fun loadMoreTimeline() {
    val last = _uiState.value.timeline.lastOrNull() ?: return
    if (!_uiState.value.hasMoreTimeline) return
    viewModelScope.launch {
      when (val res = patientsRepo.listPatientTimeline(patientId, beforeAt = last.occurredAt, beforeId = last.eventId, limit = 30)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              timeline = it.timeline + res.data,
              hasMoreTimeline = res.data.size >= 30,
            )
          }
        }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun updatePatientProfile(
    phone: String,
    phoneAlt: String?,
    birthDate: String?,
    maritalStatus: String?,
    idDocumentNumber: String?,
    idDocumentIssuer: String?,
    address: String?,
    notesAdmin: String?,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (
        val res = patientsRepo.updatePatient(
          patientId,
          PatientChanges(
            phone = phone,
            phoneAlt = phoneAlt.orEmpty(),
            birthDate = birthDate.orEmpty(),
            maritalStatus = maritalStatus.orEmpty(),
            idDocumentNumber = idDocumentNumber.orEmpty(),
            idDocumentIssuer = idDocumentIssuer.orEmpty(),
            address = address.orEmpty(),
            notesAdmin = notesAdmin.orEmpty(),
          ),
        )
      ) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Fiche patient enregistrée.") }
          refreshAll()
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
        }
      }
    }
  }

  fun updatePatientNotes(phone: String, address: String?, notesAdmin: String?) {
    updatePatientProfile(
      phone = phone,
      phoneAlt = null,
      birthDate = null,
      maritalStatus = null,
      idDocumentNumber = null,
      idDocumentIssuer = null,
      address = address,
      notesAdmin = notesAdmin,
    )
  }

  fun recordDiagnosis(label: String, code: String?, isPrimary: Boolean) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = patientsRepo.recordDiagnosis(patientId, label = label, code = code, isPrimary = isPrimary)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Diagnostic enregistré.") }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun resolveDiagnosis(diagnosisId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = patientsRepo.resolveDiagnosis(diagnosisId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Diagnostic marqué résolu.") }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun previewScale(scaleCode: String, responses: Map<String, Int>) {
    viewModelScope.launch {
      when (val res = patientsRepo.previewScaleScore(scaleCode, responses)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(scalePreview = res.data) }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun clearScalePreview() {
    _uiState.update { it.copy(scalePreview = null) }
  }

  fun submitScale(scaleCode: String, responses: Map<String, Int>, consultationId: String? = null) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = patientsRepo.recordScaleAdministration(patientId, scaleCode, responses, consultationId)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isSubmitting = false,
              scalePreview = null,
              feedbackMessage = "Échelle $scaleCode enregistrée.",
            )
          }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun searchMedications(query: String) {
    medSearchJob?.cancel()
    medSearchJob = viewModelScope.launch {
      delay(250)
      when (val res = patientsRepo.searchMedicationsPage(query, limit = 25, offset = 0)) {
        is MindCareResult.Ok -> _uiState.update {
          it.copy(medicationResults = res.data.rows, medicationTotal = res.data.total)
        }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun startTreatment(
    medicationId: String,
    dose: String?,
    doseUnit: String?,
    frequency: String?,
    instructions: String?,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (
        val res = patientsRepo.startTreatment(
          patientId = patientId,
          medicationId = medicationId,
          dose = dose,
          doseUnit = doseUnit,
          frequency = frequency,
          timing = null,
          instructions = instructions,
          startDate = null,
          endDate = null,
        )
      ) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Traitement initié.") }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun pauseTreatment(treatmentId: String, version: Int) = runSimpleMutation("Traitement mis en pause.") {
    patientsRepo.pauseTreatment(treatmentId, version)
  }

  fun resumeTreatment(treatmentId: String, version: Int) = runSimpleMutation("Traitement repris.") {
    patientsRepo.resumeTreatment(treatmentId, version)
  }

  fun stopTreatment(treatmentId: String, version: Int, reason: String, notes: String?) = runSimpleMutation("Traitement arrêté.") {
    patientsRepo.stopTreatment(treatmentId, version, reason, notes)
  }

  fun renewTreatment(treatmentId: String, version: Int, endDate: String?) = runSimpleMutation("Traitement renouvelé.") {
    patientsRepo.renewTreatment(treatmentId, version, endDate)
  }

  fun recordAllergy(substance: String, reaction: String?, severity: String) = runSimpleMutation("Allergie enregistrée.") {
    patientsRepo.recordAllergy(patientId, substance, reaction, severity)
  }

  fun recordAdverseEvent(symptom: String, severity: String, description: String?) = runSimpleMutation("Effet indésirable enregistré.") {
    patientsRepo.recordAdverseEvent(patientId, symptom, severity, description = description)
  }

  fun recordMeasurement(kind: String, value: Double, unit: String) = runSimpleMutation("Mesure clinique enregistrée.") {
    patientsRepo.recordMeasurement(
      patientId = patientId,
      kind = kind,
      value = value,
      unit = unit,
      measuredAtIso = "${AlgiersCalendar.todayIso()}T12:00:00+01:00",
    )
  }

  fun openDocument(documentId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeDocsRepo.getDocument(documentId)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(isSubmitting = false, viewingDocument = res.data) }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun closeDocumentPreview() {
    _uiState.update { it.copy(viewingDocument = null) }
  }

  fun markDocumentPrinted(documentId: String) {
    viewModelScope.launch {
      financeDocsRepo.markDocumentPrinted(documentId)
      refreshAll()
    }
  }

  fun voidDocument(documentId: String, reason: String) = runSimpleMutation("Document annulé.") {
    val res = financeDocsRepo.voidDocument(documentId, reason)
    if (res is MindCareResult.Ok) {
      _uiState.update { it.copy(viewingDocument = null) }
    }
    res
  }

  fun issueDocument(
    docType: String,
    variables: Map<String, Any>,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      val finalVars = LinkedHashMap<String, Any>(variables)
      if (docType == "suivi_medical") {
        val days = (variables["jours"] as? Int) ?: variables["jours"]?.toString()?.toIntOrNull() ?: 1
        when (val wRes = financeDocsRepo.numberInFrenchWords(days)) {
          is MindCareResult.Ok -> finalVars["jours_lettres"] = wRes.data
          is MindCareResult.Err -> finalVars["jours_lettres"] = days.toString()
        }
      }
      when (val res = financeDocsRepo.issueDocument(patientId, docType, finalVars, consultationId = null)) {
        is MindCareResult.Ok -> {
          val newId = res.data
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Document émis.") }
          refreshAll()
          if (newId != null) openDocument(newId)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun startConsultationFromAppointment(appointmentId: String, onOpened: (String) -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = agendaRepo.startConsultation(patientId, appointmentId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false) }
          onOpened(res.data)
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedbackMessage = null) }
  }

  private fun runSimpleMutation(successMsg: String, block: suspend () -> MindCareResult<Unit>) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = block()) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = successMsg) }
          refreshAll()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }
}
