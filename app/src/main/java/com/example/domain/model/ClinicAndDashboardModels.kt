package com.example.domain.model

data class CabinetInfo(
  val id: String,
  val name: String,
  val address: String?,
  val phone: String?,
)

data class PractitionerProfile(
  val id: String,
  val fullName: String,
  val role: String,
  val title: String?,
  val specialityFr: String?,
  val specialityAr: String?,
  val orderNumber: String?,
  val phone: String?,
  val fullNameAr: String?,
) {
  val initials: String
    get() {
      val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
      return when {
        parts.isEmpty() -> "DR"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
      }
    }
}

data class OpenConsultationSummary(
  val id: String,
  val startedAt: String,
  val patientId: String,
  val recordNumber: String,
  val firstName: String,
  val lastName: String,
)

data class TodaySlot(
  val id: String,
  val startsAt: String,
  val endsAt: String,
  val status: String,
  val kind: String?,
  val arrivedAt: String?,
  val patientId: String?,
  val recordNumber: String?,
  val firstName: String?,
  val lastName: String?,
) {
  val patientFullName: String
    get() = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { "Patient non rattaché" }
}

data class TodayCash(
  val montantDzd: Long,
  val seances: Int,
  val perimetre: String,
)

data class DashboardToday(
  val seanceOuverte: OpenConsultationSummary?,
  val journee: List<TodaySlot>,
  val suivant: TodaySlot?,
  val attenteNombre: Int,
  val encaisse: TodayCash?,
  val nouveauxPatientsMois: Int,
  val genereA: String,
)

data class NotificationItem(
  val id: String,
  val kind: String,
  val title: String,
  val detail: String,
  val receiptNumber: String?,
  val amountDzd: Long?,
  val readAt: String?,
  val createdAt: String,
)

data class InternalMessage(
  val id: String,
  val senderId: String,
  val senderRole: String,
  val senderName: String?,
  val body: String,
  val createdAt: String,
  val readAt: String?,
  val unread: Boolean,
)

data class AssistantCallInfo(
  val callId: String,
  val callerName: String?,
  val status: String,
  val createdAt: String,
  val expiresAt: String,
)
