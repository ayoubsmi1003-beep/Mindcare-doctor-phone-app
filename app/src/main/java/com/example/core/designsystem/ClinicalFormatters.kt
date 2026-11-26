package com.example.core.designsystem

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Port fidèle de `formaterDzd()` de `src/services/finance.ts`.
 * Dinars ENTIERS (ADR-018), séparateur des milliers par espace insécable U+00A0.
 */
object ClinicalFormatters {

  fun formatDzd(amount: Double?): String {
    if (amount == null || amount.isNaN() || amount.isInfinite()) return "— DZD"
    return formatDzd(amount.roundToLong())
  }

  fun formatDzd(amount: Long?): String {
    if (amount == null) return "— DZD"
    val sign = if (amount < 0L) "-" else ""
    val digits = abs(amount).toString()
    val sb = StringBuilder(digits.length + 6)
    for (i in digits.indices) {
      if (i > 0 && (digits.length - i) % 3 == 0) {
        sb.append('\u00A0')
      }
      sb.append(digits[i])
    }
    return "$sign${sb} DZD"
  }

  fun formatDzd(amount: Int?): String = formatDzd(amount?.toLong())

  fun formatTimeHHmm(isoString: String?): String {
    if (isoString.isNullOrBlank()) return "--:--"
    val tIndex = isoString.indexOf('T')
    if (tIndex >= 0 && isoString.length >= tIndex + 6) {
      return isoString.substring(tIndex + 1, tIndex + 6)
    }
    if (isoString.length >= 5 && isoString[2] == ':') {
      return isoString.substring(0, 5)
    }
    return isoString
  }

  fun formatDateFr(isoString: String?): String {
    if (isoString.isNullOrBlank()) return "Non renseignée"
    val datePart = isoString.substringBefore('T')
    val parts = datePart.split('-')
    if (parts.size != 3) return isoString
    return "${parts[2]}/${parts[1]}/${parts[0]}"
  }

  fun formatDateTimeFr(isoString: String?): String {
    if (isoString.isNullOrBlank()) return "—"
    return "${formatDateFr(isoString)} à ${formatTimeHHmm(isoString)}"
  }

  fun appointmentStatusLabelFr(status: String): String = when (status) {
    "requested" -> "En attente"
    "confirmed" -> "Confirmé"
    "arrived" -> "Arrivé"
    "in_session", "in_progress" -> "En séance"
    "completed" -> "Terminé"
    "cancelled" -> "Annulé"
    "no_show" -> "Absent"
    else -> status
  }

  fun consultationKindLabelFr(kind: String?): String = when (kind) {
    "premiere_consultation" -> "1re consultation"
    "suivi" -> "Suivi"
    "urgence" -> "Urgence"
    "certificat" -> "Certificat"
    "bilan_psychologique" -> "Bilan psychologique"
    "entretien_famille" -> "Entretien famille"
    "entretien_tiers" -> "Entretien tiers"
    "autre" -> "Autre"
    null -> "Consultation"
    else -> kind
  }

  fun documentTypeLabelFr(docType: String): String = when (docType) {
    "bonne_sante_mentale" -> "Certificat de bonne santé mentale"
    "suivi_medical" -> "Certificat de suivi médical"
    "certificat_medical" -> "Certificat médical"
    "justification" -> "Justification médicale"
    "ordonnance" -> "Ordonnance"
    else -> docType
  }

  fun maritalStatusLabelFr(status: String?): String = when (status) {
    "celibataire" -> "Célibataire"
    "en_couple" -> "En couple"
    "marie" -> "Marié(e)"
    "divorce" -> "Divorcé(e)"
    "veuf" -> "Veuf / Veuve"
    else -> "Non renseignée"
  }

  fun treatmentStatusLabelFr(status: String): String = when (status) {
    "active" -> "Actif"
    "paused" -> "En pause"
    "stopped" -> "Arrêté"
    else -> status
  }

  fun stoppedReasonLabelFr(reason: String?): String = when (reason) {
    "inefficacite" -> "Inefficacité"
    "effets_indesirables" -> "Effets indésirables"
    "amelioration" -> "Amélioration clinique"
    "decision_clinique" -> "Décision clinique"
    "autre" -> "Autre motif"
    else -> "—"
  }
}
