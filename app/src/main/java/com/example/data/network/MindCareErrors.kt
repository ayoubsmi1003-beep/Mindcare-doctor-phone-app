package com.example.data.network

enum class MindCareErrorCode {
  NonAuthentifie,
  Interdit,
  PosteRevoque,
  Introuvable,
  Conflit,
  RegleMetier,
  RateLimit,
  Indisponible,
  HorsLigne,
  Inattendu,
}

data class MindCareError(
  val code: MindCareErrorCode,
  val message: String,
  val technical: String? = null,
  val context: String? = null,
)

sealed interface MindCareResult<out T> {
  data class Ok<T>(val data: T) : MindCareResult<T>
  data class Err(val error: MindCareError) : MindCareResult<Nothing>
}

inline fun <T, R> MindCareResult<T>.map(transform: (T) -> R): MindCareResult<R> = when (this) {
  is MindCareResult.Ok -> MindCareResult.Ok(transform(data))
  is MindCareResult.Err -> this
}

fun mapServerCode(rawCode: String?, httpStatus: Int): MindCareErrorCode {
  return when (rawCode) {
    "non-authentifie" -> MindCareErrorCode.NonAuthentifie
    "interdit" -> MindCareErrorCode.Interdit
    "introuvable" -> MindCareErrorCode.Introuvable
    "conflit" -> MindCareErrorCode.Conflit
    "regle-metier" -> if (httpStatus == 429) MindCareErrorCode.RateLimit else MindCareErrorCode.RegleMetier
    "identifiants-refuses" -> MindCareErrorCode.NonAuthentifie
    "indisponible" -> MindCareErrorCode.Indisponible
    "hors-ligne" -> MindCareErrorCode.HorsLigne
    else -> when (httpStatus) {
      401 -> MindCareErrorCode.NonAuthentifie
      403 -> MindCareErrorCode.Interdit
      404 -> MindCareErrorCode.Introuvable
      409 -> MindCareErrorCode.Conflit
      422, 400 -> MindCareErrorCode.RegleMetier
      429 -> MindCareErrorCode.RateLimit
      503, 502, 504 -> MindCareErrorCode.Indisponible
      else -> MindCareErrorCode.Inattendu
    }
  }
}

fun defaultFrenchMessage(code: MindCareErrorCode): String = when (code) {
  MindCareErrorCode.NonAuthentifie -> "Votre session a expiré ou vos identifiants sont refusés."
  MindCareErrorCode.Interdit -> "Ce geste n'est pas autorisé pour votre profil."
  MindCareErrorCode.PosteRevoque -> "Cet appareil a été révoqué par le cabinet."
  MindCareErrorCode.Introuvable -> "Élément introuvable ou hors de votre périmètre."
  MindCareErrorCode.Conflit -> "Conflit détecté : une modification concurrente ou un doublon existe."
  MindCareErrorCode.RegleMetier -> "La saisie ou l'opération ne respecte pas les règles cliniques."
  MindCareErrorCode.RateLimit -> "Trop de tentatives. Patientez quelques instants avant de réessayer."
  MindCareErrorCode.Indisponible -> "Le poste serveur MindCare est momentanément indisponible."
  MindCareErrorCode.HorsLigne -> "Impossible de joindre le serveur sur le réseau local."
  MindCareErrorCode.Inattendu -> "Erreur technique inattendue lors de la communication."
}
