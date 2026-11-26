package com.example.ui.consultation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.MindCareResult
import com.example.data.repository.AgendaAndConsultationRepository
import com.example.data.repository.FinanceAndDocumentsRepository
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.data.repository.ScaleScorePreview
import com.example.domain.model.AllergyEvent
import com.example.domain.model.ConsultationDetail
import com.example.domain.model.ConsultationPayment
import com.example.domain.model.NoteAmendment
import com.example.domain.model.NoteSoap
import com.example.domain.model.ScaleDefinition
import com.example.domain.model.TreatmentItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConsultationUiState(
  val consultationId: String = "",
  val consultation: ConsultationDetail? = null,
  val allergies: List<AllergyEvent> = emptyList(),
  val activeTreatments: List<TreatmentItem> = emptyList(),
  val availableScales: List<ScaleDefinition> = emptyList(),
  val scalePreview: ScaleScorePreview? = null,
  val rawNotesDraft: String = "",
  val soapSubjective: String = "",
  val soapObjective: String = "",
  val soapAssessment: String = "",
  val soapPlan: String = "",
  val amendments: List<NoteAmendment> = emptyList(),
  val payment: ConsultationPayment? = null,
  val feeInputDzd: String = "",
  val isLoading: Boolean = true,
  val isSavingDraft: Boolean = false,
  val isSubmitting: Boolean = false,
  val isSavedSynced: Boolean = true,
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class ConsultationViewModel(
  private val consultationId: String,
  private val agendaRepo: AgendaAndConsultationRepository,
  private val financeRepo: FinanceAndDocumentsRepository,
  private val patientsRepo: PatientsAndClinicalRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ConsultationUiState(consultationId = consultationId))
  val uiState: StateFlow<ConsultationUiState> = _uiState.asStateFlow()

  private var rawSaveJob: Job? = null

  init {
    refresh()
  }

  fun refresh() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      when (val res = agendaRepo.getConsultation(consultationId)) {
        is MindCareResult.Ok -> {
          val detail = res.data
          if (detail == null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "Séance introuvable ou hors périmètre.") }
            return@launch
          }
          val noteId = detail.note?.id
          val amends = if (noteId != null) {
            (agendaRepo.listAmendments(noteId) as? MindCareResult.Ok)?.data ?: emptyList()
          } else {
            emptyList()
          }
          val pay = (financeRepo.getConsultationPayment(consultationId) as? MindCareResult.Ok)?.data
          val pId = detail.patientId
          val allergiesList = if (pId != null && patientsRepo != null) {
            (patientsRepo.listAllergies(pId) as? MindCareResult.Ok)?.data ?: emptyList()
          } else {
            emptyList()
          }
          val ws = if (pId != null && patientsRepo != null) {
            (patientsRepo.getPatientWorkspace(pId) as? MindCareResult.Ok)?.data
          } else {
            null
          }
          val scales = if (patientsRepo != null) {
            (patientsRepo.listScales() as? MindCareResult.Ok)?.data ?: emptyList()
          } else {
            emptyList()
          }

          _uiState.update {
            it.copy(
              isLoading = false,
              consultation = detail,
              allergies = allergiesList,
              activeTreatments = ws?.activeTreatments.orEmpty(),
              availableScales = scales.ifEmpty { it.availableScales },
              rawNotesDraft = detail.rawNotes,
              soapSubjective = detail.note?.soap?.subjective.orEmpty(),
              soapObjective = detail.note?.soap?.objective.orEmpty(),
              soapAssessment = detail.note?.soap?.assessment.orEmpty(),
              soapPlan = detail.note?.soap?.plan.orEmpty(),
              amendments = amends,
              payment = pay,
              feeInputDzd = pay?.amountDzd?.toString() ?: it.feeInputDzd,
              isSavedSynced = true,
              errorMessage = null,
            )
          }
        }
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
        }
      }
    }
  }

  fun onRawNotesChange(text: String) {
    _uiState.update { it.copy(rawNotesDraft = text, isSavedSynced = false) }
    rawSaveJob?.cancel()
    rawSaveJob = viewModelScope.launch {
      delay(650)
      saveRawNotesNow()
    }
  }

  fun saveRawNotesNow() {
    val text = _uiState.value.rawNotesDraft
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingDraft = true) }
      when (val res = agendaRepo.saveRawNotes(consultationId, text)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(isSavingDraft = false, isSavedSynced = res.data) }
        is MindCareResult.Err -> _uiState.update { it.copy(isSavingDraft = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun onSoapChange(s: String? = null, o: String? = null, a: String? = null, p: String? = null) {
    _uiState.update {
      it.copy(
        soapSubjective = s ?: it.soapSubjective,
        soapObjective = o ?: it.soapObjective,
        soapAssessment = a ?: it.soapAssessment,
        soapPlan = p ?: it.soapPlan,
      )
    }
  }

  fun saveSoapNote() {
    val st = _uiState.value
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      val soap = NoteSoap(st.soapSubjective, st.soapObjective, st.soapAssessment, st.soapPlan)
      when (val res = agendaRepo.saveSoapNote(consultationId, soap)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Note SOAP enregistrée.") }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun signNote() {
    val st = _uiState.value
    val soap = NoteSoap(st.soapSubjective, st.soapObjective, st.soapAssessment, st.soapPlan)
    if (soap.subjective.isBlank() && soap.objective.isBlank() && soap.assessment.isBlank() && soap.plan.isBlank()) {
      _uiState.update { it.copy(feedbackMessage = "Une note vide ne peut pas être signée.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      val noteId = st.consultation?.note?.id ?: when (val saved = agendaRepo.saveSoapNote(consultationId, soap)) {
        is MindCareResult.Ok -> saved.data
        is MindCareResult.Err -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = saved.error.message) }
          return@launch
        }
      }
      if (noteId.isNullOrBlank()) {
        _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Impossible d'enregistrer la note avant signature.") }
        return@launch
      }
      // Save latest SOAP edits before signing if still draft
      if (st.consultation?.note?.status != "signed") {
        agendaRepo.saveSoapNote(consultationId, soap)
      }
      when (val signRes = agendaRepo.signNote(noteId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Note signée et scellée.") }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = signRes.error.message) }
      }
    }
  }

  fun amendNote(reason: String, body: String) {
    val noteId = _uiState.value.consultation?.note?.id ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = agendaRepo.amendNote(noteId, reason, body)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Amendement append-only ajouté.") }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun onFeeChange(raw: String) {
    _uiState.update { it.copy(feeInputDzd = raw.filter(Char::isDigit)) }
  }

  fun saveFee() {
    val amount = _uiState.value.feeInputDzd.toLongOrNull() ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeRepo.setConsultationPrice(consultationId, amount)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Honoraires fixés.") }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun collectPayment() {
    val payId = _uiState.value.payment?.id ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = financeRepo.recordPaymentCollected(payId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Encaissement enregistré.") }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun closeConsultation(onClosed: () -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      saveRawNotesNow()
      when (val res = agendaRepo.closeConsultation(consultationId)) {
        is MindCareResult.Ok -> {
          _uiState.update { it.copy(isSubmitting = false) }
          onClosed()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun previewScale(scaleCode: String, responses: Map<String, Int>) {
    val repo = patientsRepo ?: return
    viewModelScope.launch {
      when (val res = repo.previewScaleScore(scaleCode, responses)) {
        is MindCareResult.Ok -> _uiState.update { it.copy(scalePreview = res.data) }
        is MindCareResult.Err -> Unit
      }
    }
  }

  fun clearScalePreview() {
    _uiState.update { it.copy(scalePreview = null) }
  }

  fun submitScale(scaleCode: String, responses: Map<String, Int>) {
    val repo = patientsRepo ?: return
    val pId = _uiState.value.consultation?.patientId ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true) }
      when (val res = repo.recordScaleAdministration(pId, scaleCode, responses, consultationId = consultationId)) {
        is MindCareResult.Ok -> {
          _uiState.update {
            it.copy(
              isSubmitting = false,
              scalePreview = null,
              feedbackMessage = "Échelle $scaleCode enregistrée pour cette séance.",
            )
          }
          refresh()
        }
        is MindCareResult.Err -> _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.error.message) }
      }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(feedbackMessage = null) }
  }
}
