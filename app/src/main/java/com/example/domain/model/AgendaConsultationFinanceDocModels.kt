package com.example.domain.model

data class AgendaEntry(
  val id: String,
  val startsAt: String,
  val endsAt: String,
  val durationMinutes: Int,
  val status: String,
  val source: String?,
  val kind: String?,
  val notesAdmin: String?,
  val arrivedAt: String?,
  val patientId: String?,
  val recordNumber: String?,
  val firstName: String?,
  val lastName: String?,
  val phone: String?,
  val practitionerId: String,
  val practitionerName: String?,
) {
  val patientFullName: String
    get() = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { "Patient" }
}

data class CreateAppointmentInput(
  val patientId: String,
  val practitionerId: String,
  val startsAt: String,
  val durationMinutes: Int,
  val notesAdmin: String? = null,
  val kind: String? = null,
)

data class NoteSoap(
  val subjective: String,
  val objective: String,
  val assessment: String,
  val plan: String,
)

data class ClinicalNote(
  val id: String,
  val status: String, // "draft" | "signed"
  val soap: NoteSoap,
  val signedAt: String?,
  val signerName: String?,
  val lockAfter: String?,
)

data class NoteAmendment(
  val id: String,
  val authorName: String?,
  val reason: String,
  val body: String,
  val createdAt: String,
)

data class ConsultationDetail(
  val id: String,
  val status: String, // "open" | "closed"
  val startedAt: String,
  val endedAt: String?,
  val rawNotes: String,
  val appointmentId: String?,
  val appointmentKind: String?,
  val patientId: String?,
  val recordNumber: String?,
  val firstName: String?,
  val lastName: String?,
  val practitionerId: String,
  val practitionerName: String?,
  val note: ClinicalNote?,
) {
  val patientFullName: String
    get() = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { "Patient" }
}

data class ConsultationPayment(
  val id: String,
  val receiptNumber: String,
  val amountDzd: Long,
  val collectedAt: String?,
  val createdAt: String,
)

data class ClinicalDocument(
  val id: String,
  val docType: String,
  val docNumber: String,
  val renderedHtml: String?,
  val issuedAt: String,
  val printedCount: Int,
  val consultationId: String?,
  val patientId: String?,
  val patientFirstName: String?,
  val patientLastName: String?,
  val recordNumber: String?,
  val practitionerName: String?,
  val status: String, // "issued" | "voided"
  val voidReason: String?,
) {
  val patientFullName: String
    get() = listOfNotNull(patientFirstName, patientLastName).joinToString(" ").ifBlank { "Patient" }
}

data class DocumentReadiness(
  val canIssue: Boolean,
  val canPrint: Boolean,
  val missingLabels: List<String>,
)

data class FinanceDayPoint(
  val date: String,
  val encaisse: Long,
  val charges: Long,
)

data class FinanceSessionRow(
  val id: String,
  val date: String,
  val patientName: String,
  val kind: String,
  val amountDzd: Long,
  val mode: String,
  val receiptNumber: String,
  val paid: Boolean,
)

data class FinanceChargeRow(
  val id: String,
  val title: String,
  val category: String,
  val amountDzd: Long,
  val type: String, // "recurrente" | "ponctuelle"
  val frequency: String?,
  val dateCharge: String,
)

data class FinanceMonthPoint(
  val monthLabel: String,
  val monthIso: String,
  val revenu: Long,
  val charges: Long,
  val resultatNet: Long,
)

data class FinanceBreakdownPart(
  val key: String,
  val label: String,
  val amountDzd: Long,
  val pct: Double,
)

data class UpcomingChargeDue(
  val title: String,
  val amountDzd: Long,
  val dueDate: String,
  val daysRemaining: Int,
)

data class FinanceOverview(
  val encaisseDzd: Long,
  val aEncaisserDzd: Long,
  val chargesTotalDzd: Long,
  val resultatNetDzd: Long = 0L,
  val revenuAujourdHuiDzd: Long = 0L,
  val revenuSemaineDzd: Long = 0L,
  val revenuMoisDzd: Long = 0L,
  val panierMoyenDzd: Long? = null,
  val seancesCount: Int,
  val impayesCount: Int,
  val impayesTotalDzd: Long,
  val plusAncienImpayeJours: Int = 0,
  val calendrier: List<FinanceDayPoint>,
  val evolution: List<FinanceMonthPoint> = emptyList(),
  val revenusParType: List<FinanceBreakdownPart> = emptyList(),
  val chargesParCategorie: List<FinanceBreakdownPart> = emptyList(),
  val echeancesAVenir: List<UpcomingChargeDue> = emptyList(),
)

data class AnalysisScaleStat(
  val code: String,
  val name: String,
  val count: Int,
  val patients: Int,
  val bands: List<Pair<String, Int>>,
  val latestBands: List<Pair<String, Int>>,
  val repeatedCount: Int,
)

data class AnalysisAgeBand(
  val band: String,
  val female: Int,
  val male: Int,
  val unspecified: Int,
) {
  val total: Int get() = female + male + unspecified
}

data class AnalysisContinuityPoint(
  val horizonDays: Int,
  val cohort: Int,
  val returned: Int,
  val pct: Double?,
)

data class AnalysisDiagStockPoint(
  val key: String,
  val active: Int,
  val newlyRecorded: Int,
  val resolved: Int,
)

data class AnalysisOverview(
  val seances: Int,
  val patientesVues: Int,
  val nouveauxPatients: Int,
  val absences: Int,
  val annulations: Int,
  val notesSignees: Int,
  val notesManquantes: Int,
  val echellesAdministrees: Int,
  val traitementsActifs: Int,
  val patientsTotal: Int,
  val rdvAVenir: Int,
  val encaisseMontant: Long?,
  val encaissePerimetre: String? = null,
  val topDiagnostics: List<Pair<String, Int>>,
  val buckets: List<Triple<String, Int, Int>>, // label, seances, absences
  val statuts: List<Pair<String, Int>> = emptyList(),
  val types: List<Pair<String, Int>> = emptyList(),
  val retours: Int = 0,
  val changementsTraitement: Int = 0,
  val patientsSuivis: Int = 0,
  val rdvNonClotures: Int = 0,
  val prevSeances: Int = 0,
  val prevPatientesVues: Int = 0,
  val prevNouveaux: Int = 0,
  val prevRetours: Int = 0,
  val prevAbsences: Int = 0,
  val prevNotesSignees: Int = 0,
  val firstActivityDate: String? = null,
  val lastActivityDate: String? = null,
  val weekdays: List<Pair<String, Int>> = emptyList(),
  val hours: List<Pair<String, Int>> = emptyList(),
  val delays: List<Pair<String, Int>> = emptyList(),
  val scaleStats: List<AnalysisScaleStat> = emptyList(),
  val ageBands: List<AnalysisAgeBand> = emptyList(),
  val durationBuckets: List<Pair<String, Int>> = emptyList(),
  val durationMedianMinutes: Int? = null,
  val continuityPoints: List<AnalysisContinuityPoint> = emptyList(),
  val diagStockPoints: List<AnalysisDiagStockPoint> = emptyList(),
)

data class AnalysisDrilldownRow(
  val patientId: String,
  val name: String,
  val recordNumber: String?,
  val occurredAt: String,
  val consultationId: String?,
  val appointmentId: String?,
  val value: String?,
)

data class AnalysisDrilldownResult(
  val total: Int,
  val rows: List<AnalysisDrilldownRow>,
)

data class EditableDocumentDraft(
  val id: String,
  val patientId: String,
  val patientName: String,
  val kind: String,
  val title: String,
  val documentDate: String,
  val revision: Int,
  val variables: Map<String, String>,
  val bodyText: String,
  val issuedDocumentId: String?,
  val archivedAt: String?,
)

data class EditableDraftPreview(
  val draftId: String,
  val revision: Int,
  val contentHash: String,
  val identityVersion: String,
  val html: String,
  val canIssue: Boolean,
  val reasons: List<String>,
)
