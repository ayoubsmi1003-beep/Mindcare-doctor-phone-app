package com.example.domain.model

data class EmergencyContact(
  val name: String?,
  val relation: String?,
  val phone: String?,
)

data class PatientListItem(
  val id: String,
  val recordNumber: String,
  val firstName: String,
  val lastName: String,
  val birthDate: String?,
  val age: Int?,
  val phone: String,
  val isActive: Boolean,
) {
  val fullName: String get() = "$firstName $lastName".trim()
  val initials: String
    get() = "${firstName.firstOrNull() ?: ""}${lastName.firstOrNull() ?: ""}".uppercase().ifBlank { "PT" }
}

data class Diagnosis(
  val id: String,
  val codeSystem: String,
  val code: String?,
  val label: String,
  val isPrimary: Boolean,
  val onsetDate: String?,
  val resolvedAt: String?,
)

data class ScaleSummary(
  val scaleCode: String,
  val scaleName: String,
  val lastScore: Double?,
  val lastDate: String,
  val lastInterpretation: String?,
  val previousScore: Double?,
  val delta: Double?,
)

data class ConsultationSummary(
  val id: String,
  val startedAt: String,
  val endedAt: String?,
  val status: String,
  val kind: String?,
  val practitionerName: String?,
)

data class AppointmentSummary(
  val id: String,
  val startsAt: String,
  val endsAt: String,
  val status: String,
  val kind: String?,
  val practitionerName: String?,
)

data class TreatmentItem(
  val id: String,
  val status: String,
  val dose: String?,
  val doseUnit: String?,
  val frequency: String?,
  val timing: List<String>,
  val instructions: String?,
  val startDate: String,
  val endDate: String?,
  val stoppedAt: String?,
  val stoppedReason: String?,
  val currentVersion: Int,
  val medicationId: String,
  val medicationRaw: String?,
  val brandName: String?,
  val form: String?,
  val strength: String?,
  val inn: String?,
  val practitionerName: String?,
) {
  val displayName: String
    get() = brandName?.takeIf { it.isNotBlank() }
      ?: medicationRaw?.takeIf { it.isNotBlank() }
      ?: inn?.takeIf { it.isNotBlank() }
      ?: "Traitement"
}

data class PatientWorkspace(
  val id: String,
  val recordNumber: String,
  val firstName: String,
  val lastName: String,
  val birthDate: String?,
  val age: Int?,
  val sex: String?,
  val maritalStatus: String?,
  val isActive: Boolean,
  val phone: String,
  val phoneAlt: String?,
  val address: String?,
  val emergencyContact: EmergencyContact?,
  val idDocumentNumber: String?,
  val idDocumentIssuer: String?,
  val notesAdmin: String?,
  val diagnostics: List<Diagnosis>?,
  val scales: List<ScaleSummary>?,
  val lastConsultation: ConsultationSummary?,
  val consultationCount: Int?,
  val activeTreatments: List<TreatmentItem>?,
  val pausedTreatments: List<TreatmentItem>?,
  val stoppedTreatments: List<TreatmentItem>?,
  val nextAppointment: AppointmentSummary?,
  val lastAppointment: AppointmentSummary?,
  val appointmentCount: Int,
  val documentCount: Int,
  val todayAppointments: List<AppointmentSummary>,
) {
  val fullName: String get() = "$firstName $lastName".trim()
}

data class TimelineEvent(
  val occurredAt: String,
  val eventId: String,
  val eventType: String,
  val labelKey: String,
  val practitionerName: String?,
  val detail: String?,
)

data class SimilarPatientCandidate(
  val id: String,
  val recordNumber: String,
  val firstName: String,
  val lastName: String,
  val birthDate: String?,
  val phone: String,
  val score: Double,
  val reasonName: Boolean,
  val reasonPhone: Boolean,
  val reasonBirth: Boolean,
) {
  val isStrongDuplicate: Boolean get() = (reasonPhone && reasonBirth) || score >= 0.62
}

data class CreatePatientInput(
  val firstName: String,
  val lastName: String,
  val phone: String,
  val birthDate: String? = null,
  val sex: String? = null,
  val maritalStatus: String? = null,
  val phoneAlt: String? = null,
  val address: String? = null,
  val notesAdmin: String? = null,
)

data class PatientChanges(
  val firstName: String? = null,
  val lastName: String? = null,
  val birthDate: String? = null,
  val sex: String? = null,
  val phone: String? = null,
  val phoneAlt: String? = null,
  val address: String? = null,
  val idDocumentNumber: String? = null,
  val idDocumentIssuer: String? = null,
  val notesAdmin: String? = null,
  val maritalStatus: String? = null,
)

data class MedicationCatalogItem(
  val id: String,
  val rawName: String,
  val inn: String,
  val brandName: String?,
  val form: String?,
  val strength: String?,
)

data class ScaleQuestionOption(
  val label: String,
  val score: Int,
)

data class ScaleQuestion(
  val id: String,
  val text: String,
  val options: List<ScaleQuestionOption>,
)

data class ScaleDefinition(
  val code: String,
  val name: String,
  val description: String?,
  val maxScore: Int?,
  val questions: List<ScaleQuestion>,
)

data class ScaleAdministration(
  val id: String,
  val scaleCode: String,
  val scaleName: String,
  val score: Double?,
  val interpretation: String?,
  val administeredAt: String,
)

data class AllergyEvent(
  val id: String,
  val substance: String,
  val severity: String?,
  val reaction: String?,
  val recordedAt: String,
)

data class AdverseEvent(
  val id: String,
  val medicationName: String?,
  val symptom: String,
  val severity: String?,
  val recordedAt: String,
)

data class ClinicalMeasurement(
  val id: String,
  val kind: String,
  val value: String,
  val unit: String?,
  val measuredAt: String,
)

data class MedicationVariant(
  val id: String,
  val rawName: String,
  val inn: String,
  val brandName: String?,
  val form: String?,
  val strength: String?,
)

enum class MedicationWorkloadFilter(val rpcValue: String?, val label: String) {
  Tout(null, "Tous"),
  Revue("revue", "À revoir"),
  FinProche("fin", "Fin proche"),
}

data class WorkloadMed(
  val treatmentId: String,
  val medicationName: String,
  val dose: String?,
  val doseUnit: String?,
  val frequency: String?,
  val startDate: String,
  val endDate: String?,
  val status: String, // "active" | "paused" | "stopped"
  val updatedAt: String,
)

data class MedicationWorkloadRow(
  val patientId: String,
  val firstName: String,
  val lastName: String,
  val recordNumber: String,
  val activeCount: Int,
  val hasMissingPosology: Boolean,
  val hasOverdueEndDate: Boolean,
  val nextEndDate: String?,
  val lastConsultationAt: String?,
  val nextAppointmentAt: String?,
  val meds: List<WorkloadMed>,
) {
  val patientFullName: String get() = "$firstName $lastName".trim()
}

data class MedicationWorkloadSummary(
  val patients: Int,
  val actifs: Int,
  val revue: Int,
  val changements: Int,
)

data class MedicationWorkload(
  val rows: List<MedicationWorkloadRow>,
  val total: Int,
  val resume: MedicationWorkloadSummary,
  val restricted: Boolean = false,
)
