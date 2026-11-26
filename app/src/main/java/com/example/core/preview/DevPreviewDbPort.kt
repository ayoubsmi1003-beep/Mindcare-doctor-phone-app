package com.example.core.preview

import com.example.core.designsystem.ClinicalFormatters
import com.example.data.network.DbPort
import com.example.data.network.MindCareResult
import com.example.data.network.SelectSpec
import com.example.data.repository.AlgiersCalendar
import com.example.ui.documents.DocumentPrinterHelper
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * Moteur local d'aperçu UI (strictement activé en build Debug sur action explicite de
 * l'utilisateur lorsque le PC Windows du cabinet n'est pas joignable).
 * Jeu de données réaliste pour le cabinet Dr. LARBI. N (Mahelma Zéralda) :
 * 10 dossiers patients algériens complets, analyses 15 panneaux, traitements et documents A5 officiels.
 */
class DevPreviewDbPort : DbPort {

  private val today = AlgiersCalendar.todayIso()
  private var signedNoteLocked = false
  private var rawNotesText =
    "Patiente coopérante, bon contact clinique. Amélioration progressive de la qualité du sommeil et réduction des ruminations anxieuses depuis 14 jours."
  private var soapSubj = "Diminution nette des réveils nocturnes, anxiété matinale modérée mais mieux tolérée."
  private var soapObj = "Discours fluide, humeur euthymique, posture calme, absence d'idées noires."
  private var soapAssess = "Évolution favorable sous ISRS à J+25 (F41.1 — Anxiété généralisée)."
  private var soapPlan = "Poursuivre Sertraline 50 mg/j le matin et réévaluer dans 3 semaines avec passation GAD-7."
  private var consultStatus = "open"
  private var consultFeeDzd = 4000L
  private var consultPaid = false

  private var profileName = "Dr Larbi"
  private var profileSpeciality = "Médecin Spécialiste en Psychiatrie et Psychothérapie"
  private var profileOrder = "16 / 16780"
  private var profilePhone = "0554813911"
  private var cabName = "Cabinet Dr. LARBI. N — MindCare"
  private var cabAddress = "Rue frères Merzoug N° 36 Mahelma Zéralda"
  private var cabPhone = "0554813911"
  private var activeCall: JSONObject? = null
  private val amendments = mutableListOf<JSONObject>()

  private val medicationsCatalog = listOf(
    JSONObject().put("id", "med-1").put("raw_name", "Sertraline 50 mg comprimé").put("inn", "Sertraline").put("brand_name", "Zoloft").put("form", "Comprimé").put("strength", "50 mg"),
    JSONObject().put("id", "med-2").put("raw_name", "Escitalopram 10 mg comprimé").put("inn", "Escitalopram").put("brand_name", "Seroplex").put("form", "Comprimé").put("strength", "10 mg"),
    JSONObject().put("id", "med-3").put("raw_name", "Venlafaxine LP 75 mg gélule").put("inn", "Venlafaxine").put("brand_name", "Effexor LP").put("form", "Gélule LP").put("strength", "75 mg"),
    JSONObject().put("id", "med-4").put("raw_name", "Fluoxétine 20 mg gélule").put("inn", "Fluoxétine").put("brand_name", "Prozac").put("form", "Gélule").put("strength", "20 mg"),
    JSONObject().put("id", "med-5").put("raw_name", "Alprazolam 0.50 mg comprimé").put("inn", "Alprazolam").put("brand_name", "Xanax").put("form", "Comprimé sécable").put("strength", "0.50 mg"),
    JSONObject().put("id", "med-6").put("raw_name", "Quétiapine LP 50 mg comprimé").put("inn", "Quétiapine").put("brand_name", "Xeroquel LP").put("form", "Comprimé LP").put("strength", "50 mg"),
    JSONObject().put("id", "med-7").put("raw_name", "Lamotrigine 100 mg comprimé").put("inn", "Lamotrigine").put("brand_name", "Lamictal").put("form", "Comprimé").put("strength", "100 mg"),
    JSONObject().put("id", "med-8").put("raw_name", "Olanzapine 5 mg comprimé").put("inn", "Olanzapine").put("brand_name", "Zyprexa").put("form", "Comprimé").put("strength", "5 mg"),
    JSONObject().put("id", "med-9").put("raw_name", "Paroxétine 20 mg comprimé").put("inn", "Paroxétine").put("brand_name", "Deroxat").put("form", "Comprimé").put("strength", "20 mg"),
    JSONObject().put("id", "med-10").put("raw_name", "Mirtazapine 15 mg comprimé").put("inn", "Mirtazapine").put("brand_name", "Norset").put("form", "Comprimé").put("strength", "15 mg"),
  )

  private val patients = mutableListOf(
    patientObj("prev-pat-1", "MC-2026-011", "Meriem", "Khelifi", "1997-03-14", 29, "F", "0552 84 19 30", "109970314004281509", "Mahelma", "Cité 20 Août, Mahelma", "celibataire"),
    patientObj("prev-pat-2", "MC-2026-012", "Yacine", "Benhamou", "1985-08-22", 41, "M", "0661 47 82 15", "109850822001937412", "Chéraga", "Résidence Les Dunes, Chéraga", "marie"),
    patientObj("prev-pat-3", "MC-2026-013", "Kahina", "Ouali", "1992-11-05", 34, "F", "0770 93 26 44", "109921105003184920", "Zéralda", "Rue Didouche Mourad, Zéralda", "marie"),
    patientObj("prev-pat-4", "MC-2026-014", "Sofiane", "Mansouri", "1974-01-19", 52, "M", "0556 31 09 78", "109740119002491033", "Staouéli", "Lotissement Sahel, Staouéli", "marie"),
    patientObj("prev-pat-5", "MC-2026-015", "Ines", "Haddadi", "2002-06-08", 24, "F", "0664 15 73 91", "110020608005129844", "Sidi Abdellah", "Pôle Universitaire, Sidi Abdellah", "celibataire"),
    patientObj("prev-pat-6", "MC-2026-016", "Nabil", "Zerrouki", "1989-09-27", 37, "M", "0773 62 40 18", "109890927001872365", "Draria", "Quartier Ouled Mendil, Draria", "marie"),
    patientObj("prev-pat-7", "MC-2026-017", "Lina", "Bouakkaz", "1980-12-03", 45, "F", "0559 78 51 06", "109801203003940217", "Ouled Fayet", "Cité Chaïbia, Ouled Fayet", "divorce"),
    patientObj("prev-pat-8", "MC-2026-018", "Mehdi", "Belkacem", "1998-04-30", 28, "M", "0668 29 64 53", "109980430004610982", "Dely Ibrahim", "Rue Ahmed Ouaked, Dely Ibrahim", "celibataire"),
    patientObj("prev-pat-9", "MC-2026-019", "Salima", "Rahmani", "1967-07-11", 59, "F", "0778 14 88 27", "109670711002735140", "Hydra", "Chemin Sidi Yahia, Hydra", "veuf"),
    patientObj("prev-pat-10", "MC-2026-020", "Riad", "Toumi", "1994-02-25", 32, "M", "0550 67 93 12", "109940225001509476", "Birkhadem", "Cité Zouaghi, Birkhadem", "celibataire"),
  )

  private val patientDiagnosesMap = mutableMapOf(
    "prev-pat-1" to Pair("F41.1", "Anxiété généralisée"),
    "prev-pat-2" to Pair("F32.1", "Épisode dépressif modéré"),
    "prev-pat-3" to Pair("F41.0", "Trouble panique"),
    "prev-pat-4" to Pair("G47.0", "Insomnie non organique"),
    "prev-pat-5" to Pair("F42.2", "Trouble obsessionnel compulsif"),
    "prev-pat-6" to Pair("F31.8", "Trouble bipolaire type II"),
    "prev-pat-7" to Pair("F43.1", "État de stress post-traumatique"),
    "prev-pat-8" to Pair("F40.1", "Phobie sociale"),
    "prev-pat-9" to Pair("F33.1", "Trouble dépressif récurrent"),
    "prev-pat-10" to Pair("F43.2", "Trouble de l'adaptation"),
  )

  private val diagnoses = mutableListOf(
    JSONObject().put("id", "prev-diag-1").put("patient_id", "prev-pat-1").put("code_system", "ICD-10").put("code", "F41.1").put("label", "Anxiété généralisée").put("is_primary", true).put("onset_date", "2026-09-12"),
    JSONObject().put("id", "prev-diag-2").put("patient_id", "prev-pat-2").put("code_system", "ICD-10").put("code", "F32.1").put("label", "Épisode dépressif modéré").put("is_primary", true).put("onset_date", "2026-08-20"),
    JSONObject().put("id", "prev-diag-3").put("patient_id", "prev-pat-3").put("code_system", "ICD-10").put("code", "F41.0").put("label", "Trouble panique").put("is_primary", true).put("onset_date", "2026-10-04"),
    JSONObject().put("id", "prev-diag-4").put("patient_id", "prev-pat-4").put("code_system", "ICD-10").put("code", "G47.0").put("label", "Insomnie non organique").put("is_primary", true).put("onset_date", "2026-07-15"),
    JSONObject().put("id", "prev-diag-5").put("patient_id", "prev-pat-5").put("code_system", "ICD-10").put("code", "F42.2").put("label", "Trouble obsessionnel compulsif").put("is_primary", true).put("onset_date", "2026-06-11"),
    JSONObject().put("id", "prev-diag-6").put("patient_id", "prev-pat-6").put("code_system", "ICD-10").put("code", "F31.8").put("label", "Trouble bipolaire type II").put("is_primary", true).put("onset_date", "2025-11-18"),
    JSONObject().put("id", "prev-diag-7").put("patient_id", "prev-pat-7").put("code_system", "ICD-10").put("code", "F43.1").put("label", "État de stress post-traumatique").put("is_primary", true).put("onset_date", "2026-05-03"),
    JSONObject().put("id", "prev-diag-8").put("patient_id", "prev-pat-8").put("code_system", "ICD-10").put("code", "F40.1").put("label", "Phobie sociale").put("is_primary", true).put("onset_date", "2026-09-29"),
    JSONObject().put("id", "prev-diag-9").put("patient_id", "prev-pat-9").put("code_system", "ICD-10").put("code", "F33.1").put("label", "Trouble dépressif récurrent").put("is_primary", true).put("onset_date", "2025-04-02"),
    JSONObject().put("id", "prev-diag-10").put("patient_id", "prev-pat-10").put("code_system", "ICD-10").put("code", "F43.2").put("label", "Trouble de l'adaptation").put("is_primary", true).put("onset_date", "2026-10-22"),
  )

  private val treatments = mutableListOf(
    treatmentObj("prev-tr-1", "prev-pat-1", "active", "50", "mg", "1x/jour matin", "matin", -25, 5, "med-1", "Zoloft", "50 mg", "Sertraline", 0),
    treatmentObj("prev-tr-2", "prev-pat-2", "active", "10", "mg", "1x/jour", "matin", -40, -2, "med-2", "Seroplex", "10 mg", "Escitalopram", -3),
    treatmentObj("prev-tr-3", "prev-pat-3", "active", "", "mg", "", null, -12, 18, "med-3", "Effexor LP", "75 mg", "Venlafaxine", -1),
    treatmentObj("prev-tr-4", "prev-pat-4", "paused", "100", "mg", "1x/soir", "soir", -60, 3, "med-7", "Lamictal", "100 mg", "Lamotrigine", -4),
    treatmentObj("prev-tr-5", "prev-pat-5", "active", "20", "mg", "1x/jour matin", "matin", -18, 12, "med-4", "Prozac", "20 mg", "Fluoxétine", -2),
    treatmentObj("prev-tr-6", "prev-pat-6", "active", "50", "mg", "1x/soir", "soir", -35, 25, "med-6", "Xeroquel LP", "50 mg", "Quétiapine", -5),
    treatmentObj("prev-tr-7", "prev-pat-7", "active", "0.50", "mg", "1/2 cp si besoin", "soir", -10, 4, "med-5", "Xanax", "0.50 mg", "Alprazolam", -1),
    treatmentObj("prev-tr-8", "prev-pat-8", "active", "20", "mg", "1x/jour matin", "matin", -21, 9, "med-9", "Deroxat", "20 mg", "Paroxétine", -2),
    treatmentObj("prev-tr-9", "prev-pat-9", "active", "15", "mg", "1x/soir au coucher", "soir", -28, 2, "med-10", "Norset", "15 mg", "Mirtazapine", -3),
    treatmentObj("prev-tr-10", "prev-pat-10", "stopped", "5", "mg", "1x/soir", "soir", -50, -10, "med-8", "Zyprexa", "5 mg", "Olanzapine", -10),
  )

  private val agenda = mutableListOf(
    agendaObj("prev-rdv-1", today, "09:30", "10:15", "arrived", "suivi", "Ordonnance à renouveler", patients[0], arrivedAt = "${today}T09:24:00+01:00"),
    agendaObj("prev-rdv-2", today, "10:30", "11:15", "confirmed", "premiere_consultation", "Premier bilan clinique", patients[1]),
    agendaObj("prev-rdv-3", today, "11:30", "12:15", "confirmed", "suivi", "Passation GAD-7 prévue", patients[2]),
    agendaObj("prev-rdv-4", today, "14:15", "15:00", "confirmed", "bilan_psychologique", "Suivi troubles du sommeil", patients[3]),
    agendaObj("prev-rdv-5", today, "15:30", "16:15", "confirmed", "suivi", "Réévaluation posologie", patients[4]),
    agendaObj("prev-rdv-6", AlgiersCalendar.dateIsoOffset(1), "09:45", "10:30", "confirmed", "suivi", "Contrôle thymique", patients[5]),
    agendaObj("prev-rdv-7", AlgiersCalendar.dateIsoOffset(1), "11:00", "11:45", "confirmed", "suivi", "Bilan psychothérapie", patients[6]),
    agendaObj("prev-rdv-8", AlgiersCalendar.dateIsoOffset(2), "10:00", "10:45", "confirmed", "suivi", "Exposition progressive", patients[7]),
  )

  private val documents = mutableListOf(
    issuedDocObj(
      id = "prev-docu-1",
      docType = "ordonnance",
      docNum = "ORD-2026-104",
      issuedIso = "${today}T09:35:00+01:00",
      printedCount = 1,
      patient = patients[0],
      body = DocumentPrinterHelper.buildEditableTemplateText(
        docType = "ordonnance",
        patientLastName = "Khelifi",
        patientFirstName = "Meriem",
        patientAge = 29,
        birthDateFr = "14/03/1997",
        idDocumentNumber = "109970314004281509",
        mairie = "Mahelma",
        jours = "",
        joursLettres = "",
        dateDebutFr = "",
        traitement1 = "",
        traitement2 = "",
        dateConsultationFr = "",
        ordonnanceLines = listOf(
          "Zoloft 50 mg (Sertraline) — 1 comprimé le matin pendant 30 jours.",
          "Xanax 0,25 mg (Alprazolam) — 1/2 comprimé le soir si besoin (max 14 jours).",
        ),
      ),
    ),
    issuedDocObj(
      id = "prev-docu-2",
      docType = "bonne_sante_mentale",
      docNum = "BSM-2026-048",
      issuedIso = "${AlgiersCalendar.dateIsoOffset(-1)}T11:20:00+01:00",
      printedCount = 2,
      patient = patients[1],
      body = DocumentPrinterHelper.buildEditableTemplateText(
        docType = "bonne_sante_mentale",
        patientLastName = "Benhamou",
        patientFirstName = "Yacine",
        patientAge = 41,
        birthDateFr = "22/08/1985",
        idDocumentNumber = "109850822001937412",
        mairie = "Chéraga",
        jours = "",
        joursLettres = "",
        dateDebutFr = "",
        traitement1 = "",
        traitement2 = "",
        dateConsultationFr = "",
      ),
    ),
    issuedDocObj(
      id = "prev-docu-3",
      docType = "suivi_medical",
      docNum = "SUV-2026-062",
      issuedIso = "${AlgiersCalendar.dateIsoOffset(-3)}T15:10:00+01:00",
      printedCount = 1,
      patient = patients[2],
      body = DocumentPrinterHelper.buildEditableTemplateText(
        docType = "suivi_medical",
        patientLastName = "Ouali",
        patientFirstName = "Kahina",
        patientAge = 34,
        birthDateFr = "05/11/1992",
        idDocumentNumber = "109921105003184920",
        mairie = "Zéralda",
        jours = "7",
        joursLettres = "sept",
        dateDebutFr = ClinicalFormatters.formatDateFr(AlgiersCalendar.dateIsoOffset(-3)),
        traitement1 = "",
        traitement2 = "",
        dateConsultationFr = "",
      ),
    ),
    issuedDocObj(
      id = "prev-docu-4",
      docType = "justification",
      docNum = "JST-2026-039",
      issuedIso = "${AlgiersCalendar.dateIsoOffset(-4)}T10:45:00+01:00",
      printedCount = 1,
      patient = patients[4],
      body = DocumentPrinterHelper.buildEditableTemplateText(
        docType = "justification",
        patientLastName = "Haddadi",
        patientFirstName = "Ines",
        patientAge = 24,
        birthDateFr = "08/06/2002",
        idDocumentNumber = "110020608005129844",
        mairie = "Sidi Abdellah",
        jours = "",
        joursLettres = "",
        dateDebutFr = "",
        traitement1 = "",
        traitement2 = "",
        dateConsultationFr = ClinicalFormatters.formatDateFr(AlgiersCalendar.dateIsoOffset(-4)),
      ),
    ),
  )

  private val drafts = mutableListOf(
    JSONObject()
      .put("id", "prev-draft-1")
      .put("patientId", "prev-pat-4")
      .put("patientName", "Mansouri Sofiane")
      .put("kind", "certificat_medical")
      .put("title", "Certificat médical — Mansouri Sofiane")
      .put("documentDate", today)
      .put("revision", 1)
      .put("variables", JSONObject().put("date_naissance", "19/01/1974").put("traitement_1", "Lamictal 100 mg : 1 cp le soir").put("traitement_2", ""))
      .put(
        "content",
        textDocNode(
          DocumentPrinterHelper.buildEditableTemplateText(
            docType = "certificat_medical",
            patientLastName = "Mansouri",
            patientFirstName = "Sofiane",
            patientAge = 52,
            birthDateFr = "19/01/1974",
            idDocumentNumber = "109740119002491033",
            mairie = "Staouéli",
            jours = "",
            joursLettres = "",
            dateDebutFr = "",
            traitement1 = "Lamictal 100 mg : 1 comprimé le soir",
            traitement2 = "",
            dateConsultationFr = "",
          ),
        ),
      )
      .put("issuedDocumentId", JSONObject.NULL)
      .put("archivedAt", JSONObject.NULL),
  )

  private val messages = mutableListOf(
    JSONObject()
      .put("id", "prev-msg-1")
      .put("sender_id", "prev-ass-1")
      .put("sender_role", "assistant")
      .put("sender_name", "Samira (Accueil Mahelma)")
      .put("corps", "Bonjour Dr Larbi, Mme Meriem Khelifi est installée en salle d'attente avec son bilan.")
      .put("cree_le", "${today}T09:25:00+01:00")
      .put("lu_le", JSONObject.NULL)
      .put("non_lu", true),
    JSONObject()
      .put("id", "prev-msg-2")
      .put("sender_id", "prev-ass-1")
      .put("sender_role", "assistant")
      .put("sender_name", "Samira (Accueil Mahelma)")
      .put("corps", "M. Yacine Benhamou a confirmé son rendez-vous de 10h30.")
      .put("cree_le", "${today}T09:10:00+01:00")
      .put("lu_le", "${today}T09:12:00+01:00")
      .put("non_lu", false),
  )

  private val notifications = mutableListOf(
    JSONObject()
      .put("id", "prev-notif-1")
      .put("kind", "payment_due")
      .put("payload", JSONObject().put("receipt_number", "REC-2026-108").put("amount_dzd", 4000))
      .put("read_at", JSONObject.NULL)
      .put("created_at", "${today}T09:20:00+01:00"),
  )

  private val payments = mutableListOf(
    JSONObject().put("id", "prev-pay-1").put("date", today).put("patient", "Meriem Khelifi").put("type", "suivi").put("montant", 4000).put("mode", "especes").put("receipt_number", "REC-2026-108").put("paye", false),
    JSONObject().put("id", "prev-pay-2").put("date", today).put("patient", "Yacine Benhamou").put("type", "premiere_consultation").put("montant", 5000).put("mode", "especes").put("receipt_number", "REC-2026-107").put("paye", true),
    JSONObject().put("id", "prev-pay-3").put("date", AlgiersCalendar.dateIsoOffset(-1)).put("patient", "Kahina Ouali").put("type", "suivi").put("montant", 4500).put("mode", "cheque").put("receipt_number", "REC-2026-106").put("paye", true),
    JSONObject().put("id", "prev-pay-4").put("date", AlgiersCalendar.dateIsoOffset(-2)).put("patient", "Sofiane Mansouri").put("type", "bilan_psychologique").put("montant", 5500).put("mode", "especes").put("receipt_number", "REC-2026-105").put("paye", true),
    JSONObject().put("id", "prev-pay-5").put("date", AlgiersCalendar.dateIsoOffset(-2)).put("patient", "Ines Haddadi").put("type", "suivi").put("montant", 4000).put("mode", "especes").put("receipt_number", "REC-2026-104").put("paye", true),
  )

  private val charges = mutableListOf(
    JSONObject().put("id", "prev-chg-1").put("intitule", "Loyer cabinet Mahelma Zéralda").put("categorie", "loyer").put("montant", 55000).put("type", "recurrente").put("frequence", "mensuelle").put("date_charge", today),
    JSONObject().put("id", "prev-chg-2").put("intitule", "Fibre & Serveur cabinet").put("categorie", "telecom").put("montant", 6500).put("type", "recurrente").put("frequence", "mensuelle").put("date_charge", AlgiersCalendar.dateIsoOffset(-5)),
  )

  private val measurements = mutableListOf(
    JSONObject().put("id", "prev-m-1").put("kind", "poids").put("value", "63.5").put("unit", "kg").put("measured_at", "${today}T09:28:00+01:00"),
    JSONObject().put("id", "prev-m-2").put("kind", "tension_systolique").put("value", "118").put("unit", "mmHg").put("measured_at", "${today}T09:28:00+01:00"),
    JSONObject().put("id", "prev-m-3").put("kind", "frequence_cardiaque").put("value", "74").put("unit", "bpm").put("measured_at", "${today}T09:28:00+01:00"),
  )

  private val allergies = mutableListOf(
    JSONObject().put("id", "prev-alg-1").put("substance", "Pénicilline").put("severity", "élevée").put("reaction", "Urticaire généralisée").put("recorded_at", "2026-10-12T10:00:00+01:00"),
  )

  private val adverseEvents = mutableListOf(
    JSONObject().put("id", "prev-ae-1").put("symptom", "Somnolence diurne légère").put("severity", "légère").put("description", "Zoloft 50 mg (Sertraline)").put("recorded_at", "2026-11-02T11:00:00+01:00"),
  )

  override suspend fun checkHealth(): MindCareResult<Boolean> = MindCareResult.Ok(true)
  override suspend fun signIn(email: String, password: String): MindCareResult<String> = MindCareResult.Ok("prev-doc-1")
  override suspend fun getSession(): MindCareResult<String?> = MindCareResult.Ok("prev-doc-1")
  override suspend fun signOut(): MindCareResult<Unit> = MindCareResult.Ok(Unit)

  override suspend fun select(spec: SelectSpec): MindCareResult<JSONArray> {
    return when (spec.relation) {
      "profiles" -> MindCareResult.Ok(
        JSONArray().put(
          JSONObject()
            .put("id", "prev-doc-1")
            .put("role", "practitioner")
            .put("full_name", profileName),
        ),
      )
      "notifications" -> MindCareResult.Ok(JSONArray(notifications.map { JSONObject(it.toString()) }))
      else -> MindCareResult.Ok(JSONArray())
    }
  }

  override suspend fun rpc(name: String, args: Map<String, Any?>): MindCareResult<JSONArray> {
    return when (name) {
      "search_patients" -> {
        val q = (args["p_query"] as? String).orEmpty().lowercase()
        val arr = JSONArray()
        patients.filter {
          q.isEmpty() ||
            it.optString("first_name").lowercase().contains(q) ||
            it.optString("last_name").lowercase().contains(q) ||
            it.optString("record_number").lowercase().contains(q) ||
            it.optString("phone").lowercase().contains(q)
        }.forEach { arr.put(JSONObject(it.toString())) }
        MindCareResult.Ok(arr)
      }
      "create_patient" -> {
        val charge = runCatching { JSONObject(args["p_charge"] as? String ?: "{}") }.getOrDefault(JSONObject())
        val id = "prev-pat-${patients.size + 1}"
        val num = "MC-2026-0${21 + patients.size}"
        patients.add(
          0,
          patientObj(
            id = id,
            recordNumber = num,
            firstName = charge.optString("first_name", "Nouveau"),
            lastName = charge.optString("last_name", "Patient"),
            birthDate = charge.optString("birth_date", "1990-01-01"),
            age = 36,
            sex = charge.optString("sex", "F"),
            phone = charge.optString("phone", "0550 00 00 00"),
            idNumber = "109900101001122334",
            apc = "Mahelma",
            address = charge.optString("address", "Mahelma, Zéralda"),
            marital = charge.optString("marital_status", "celibataire"),
          ),
        )
        MindCareResult.Ok(JSONArray().put(id))
      }
      "nombre_en_lettres" -> {
        val n = (args["p_n"] as? Number)?.toInt() ?: 1
        MindCareResult.Ok(JSONArray().put(frenchNumberWords(n)))
      }
      "issue_document" -> {
        val pId = args["p_patient_id"] as? String ?: patients.first().optString("id")
        val docType = args["p_doc_type"] as? String ?: "certificat_medical"
        val pat = patients.find { it.optString("id") == pId } ?: patients.first()
        val id = "prev-docu-${documents.size + 1}"
        val num = "DOC-2026-1${10 + documents.size}"
        val varsJson = runCatching { JSONObject(args["p_variables"] as? String ?: "{}") }.getOrDefault(JSONObject())
        val customBody = varsJson.optString("body_text").trim()
        val bodyText = if (customBody.isNotBlank()) {
          customBody
        } else {
          buildEditableBodyForPatient(pat, docType, varsJson)
        }
        val docRow = issuedDocObj(
          id = id,
          docType = docType,
          docNum = num,
          issuedIso = "${today}T10:30:00+01:00",
          printedCount = 0,
          patient = pat,
          body = bodyText,
        )
        documents.add(0, docRow)
        MindCareResult.Ok(JSONArray().put(id))
      }
      "mark_document_printed" -> {
        val docId = args["p_id"] as? String
        documents.find { it.optString("document_id") == docId }?.apply {
          put("printed_count", optInt("printed_count", 0) + 1)
        }
        MindCareResult.Ok(JSONArray().put(true))
      }
      "void_document" -> {
        val docId = args["p_id"] as? String
        documents.find { it.optString("document_id") == docId }?.apply {
          put("status", "voided")
          put("void_reason", args["p_reason"] as? String ?: "Annulé")
        }
        MindCareResult.Ok(JSONArray().put(true))
      }
      "list_documents", "list_patient_documents" -> {
        val pId = args["p_patient_id"] as? String
        val q = (args["p_query"] as? String).orEmpty().lowercase()
        val typeFilter = args["p_type"] as? String
        val statusFilter = args["p_status"] as? String
        val arr = JSONArray()
        documents.filter { d ->
          (pId == null || d.optString("patient_id") == pId) &&
            (typeFilter == null || d.optString("doc_type") == typeFilter) &&
            (statusFilter == null || d.optString("status") == statusFilter) &&
            (q.isEmpty() ||
              d.optString("doc_number").lowercase().contains(q) ||
              d.optString("patient_first_name").lowercase().contains(q) ||
              d.optString("patient_last_name").lowercase().contains(q) ||
              d.optString("record_number").lowercase().contains(q))
        }.forEach { arr.put(JSONObject(it.toString())) }
        MindCareResult.Ok(arr)
      }
      "list_editable_document_drafts" -> {
        val pId = args["p_patient_id"] as? String
        val archived = args["p_archived"] as? Boolean ?: false
        val arr = JSONArray()
        drafts.filter { d ->
          (pId == null || d.optString("patientId") == pId) &&
            (archived || d.isNull("archivedAt")) &&
            d.isNull("issuedDocumentId")
        }.forEach { arr.put(JSONObject(it.toString())) }
        MindCareResult.Ok(arr)
      }
      "archive_editable_document_draft" -> {
        val dId = args["p_id"] as? String
        val archived = args["p_archived"] as? Boolean ?: true
        drafts.find { it.optString("id") == dId }?.put(
          "archivedAt",
          if (archived) "${today}T12:00:00+01:00" else JSONObject.NULL,
        )
        MindCareResult.Ok(JSONArray().put(true))
      }
      "update_patient", "save_raw_notes", "sign_note", "close_consultation",
      "record_payment_collected", "set_consultation_price",
      "mark_notification_read", "mark_internal_messages_read",
      "resolve_diagnosis", "pause_treatment", "resume_treatment", "stop_treatment", "renew_treatment",
      "update_appointment",
      -> {
        when (name) {
          "save_raw_notes" -> rawNotesText = args["p_texte"] as? String ?: rawNotesText
          "sign_note" -> signedNoteLocked = true
          "close_consultation" -> consultStatus = "closed"
          "set_consultation_price" -> consultFeeDzd = (args["p_amount_dzd"] as? Number)?.toLong() ?: consultFeeDzd
          "record_payment_collected" -> {
            consultPaid = true
            val pId = args["p_payment_id"] as? String
            payments.find { it.optString("id") == pId }?.put("paye", true)
          }
          "mark_internal_messages_read" -> messages.forEach { it.put("non_lu", false) }
          "mark_notification_read" -> {
            val nId = args["p_id"] as? String
            notifications.find { it.optString("id") == nId }?.put("read_at", "${today}T12:00:00+01:00")
          }
          "resolve_diagnosis" -> {
            val dId = args["p_id"] as? String
            diagnoses.find { it.optString("id") == dId }?.put("resolved_at", "${today}T12:00:00+01:00")
          }
          "pause_treatment" -> {
            val tId = args["p_treatment_id"] as? String
            treatments.find { it.optString("id") == tId }?.apply {
              put("status", "paused")
              put("current_version", optInt("current_version", 1) + 1)
            }
          }
          "resume_treatment" -> {
            val tId = args["p_treatment_id"] as? String
            treatments.find { it.optString("id") == tId }?.apply {
              put("status", "active")
              put("current_version", optInt("current_version", 1) + 1)
            }
          }
          "stop_treatment" -> {
            val tId = args["p_treatment_id"] as? String
            treatments.find { it.optString("id") == tId }?.apply {
              put("status", "stopped")
              put("stopped_at", "${today}T12:00:00+01:00")
              put("stopped_reason", args["p_reason"] as? String ?: "tolerance")
              put("current_version", optInt("current_version", 1) + 1)
            }
          }
          "renew_treatment" -> {
            val tId = args["p_treatment_id"] as? String
            treatments.find { it.optString("id") == tId }?.apply {
              put("status", "active")
              put("end_date", args["p_end_date"] as? String ?: AlgiersCalendar.dateIsoOffset(30))
              put("current_version", optInt("current_version", 1) + 1)
            }
          }
          "update_patient" -> {
            val pId = args["p_id"] as? String
            val ch = runCatching { JSONObject(args["p_changes"] as? String ?: "{}") }.getOrDefault(JSONObject())
            val p = patients.find { it.optString("id") == pId }
            ch.keys().forEach { k -> p?.put(k, ch.get(k)) }
          }
        }
        MindCareResult.Ok(JSONArray().put(true))
      }
      "find_similar_patients" -> MindCareResult.Ok(JSONArray())
      "record_diagnosis" -> {
        val id = "prev-diag-${diagnoses.size + 1}"
        diagnoses.add(
          0,
          JSONObject()
            .put("id", id)
            .put("patient_id", args["p_patient_id"] as? String ?: "prev-pat-1")
            .put("code_system", args["p_code_system"] as? String ?: "ICD-10")
            .put("code", args["p_code"] ?: JSONObject.NULL)
            .put("label", args["p_label"] as? String ?: "Diagnostic")
            .put("is_primary", args["p_is_primary"] as? Boolean ?: false)
            .put("onset_date", args["p_onset_date"] ?: today),
        )
        MindCareResult.Ok(JSONArray().put(id))
      }
      "get_open_consultation" -> {
        if (consultStatus == "open") MindCareResult.Ok(JSONArray().put("prev-cons-1"))
        else MindCareResult.Ok(JSONArray())
      }
      "list_agenda" -> {
        val arr = JSONArray()
        agenda.forEach { arr.put(JSONObject(it.toString())) }
        MindCareResult.Ok(arr)
      }
      "create_appointment" -> {
        val id = "prev-rdv-${agenda.size + 1}"
        val pId = args["p_patient_id"] as? String
        val pat = patients.find { it.optString("id") == pId } ?: patients.first()
        val starts = args["p_starts_at"] as? String ?: "${today}T16:30:00+01:00"
        agenda.add(
          JSONObject()
            .put("id", id)
            .put("starts_at", starts)
            .put("ends_at", starts)
            .put("status", "confirmed")
            .put("kind", args["p_kind"] as? String ?: "suivi")
            .put("notes_admin", args["p_notes_admin"] as? String ?: "")
            .put("patient_id", pat.optString("id"))
            .put("record_number", pat.optString("record_number"))
            .put("first_name", pat.optString("first_name"))
            .put("last_name", pat.optString("last_name"))
            .put("phone", pat.optString("phone"))
            .put("practitioner_id", "prev-doc-1")
            .put("practitioner_name", profileName),
        )
        MindCareResult.Ok(JSONArray().put(id))
      }
      "confirmer_apres_reverification", "mark_appointment_arrived", "mark_appointment_no_show", "cancel_appointment" -> {
        val id = (args["p_id"] ?: args["p_appointment_id"]) as? String
        val newStatus = when (name) {
          "confirmer_apres_reverification" -> "confirmed"
          "mark_appointment_arrived" -> "arrived"
          "mark_appointment_no_show" -> "no_show"
          else -> "cancelled"
        }
        agenda.find { it.optString("id") == id }?.put("status", newStatus)
        MindCareResult.Ok(JSONArray().put(true))
      }
      "start_consultation" -> MindCareResult.Ok(JSONArray().put("prev-cons-1"))
      "save_note" -> {
        val ch = runCatching { JSONObject(args["p_changes"] as? String ?: "{}") }.getOrDefault(JSONObject())
        soapSubj = ch.optString("subjective", soapSubj)
        soapObj = ch.optString("objective", soapObj)
        soapAssess = ch.optString("assessment", soapAssess)
        soapPlan = ch.optString("plan", soapPlan)
        MindCareResult.Ok(JSONArray().put("prev-note-1"))
      }
      "amend_note" -> {
        val id = UUID.randomUUID().toString()
        amendments.add(
          0,
          JSONObject()
            .put("id", id)
            .put("author_name", profileName)
            .put("reason", args["p_motif"] as? String ?: "Précision clinique")
            .put("body", args["p_corps"] as? String ?: "")
            .put("created_at", "${today}T10:20:00+01:00"),
        )
        MindCareResult.Ok(JSONArray().put(id))
      }
      "list_amendments" -> MindCareResult.Ok(JSONArray(amendments.map { JSONObject(it.toString()) }))
      "list_internal_messages" -> MindCareResult.Ok(JSONArray(messages.map { JSONObject(it.toString()) }))
      "list_patient_allergies" -> MindCareResult.Ok(JSONArray(allergies.map { JSONObject(it.toString()) }))
      "record_patient_allergy" -> {
        allergies.add(
          0,
          JSONObject()
            .put("id", "prev-alg-${allergies.size + 1}")
            .put("substance", args["p_substance"] as? String ?: "Substance")
            .put("severity", args["p_severity"] as? String ?: "modérée")
            .put("reaction", args["p_reaction"] as? String ?: "Réaction notée")
            .put("recorded_at", "${today}T12:00:00+01:00"),
        )
        MindCareResult.Ok(JSONArray().put(true))
      }
      "list_patient_adverse_events" -> MindCareResult.Ok(JSONArray(adverseEvents.map { JSONObject(it.toString()) }))
      "record_adverse_event" -> {
        adverseEvents.add(
          0,
          JSONObject()
            .put("id", "prev-ae-${adverseEvents.size + 1}")
            .put("symptom", args["p_symptom"] as? String ?: "Symptôme")
            .put("severity", args["p_severity"] as? String ?: "modérée")
            .put("description", args["p_description"] as? String ?: "")
            .put("recorded_at", "${today}T12:00:00+01:00"),
        )
        MindCareResult.Ok(JSONArray().put(true))
      }
      "list_patient_measurements" -> MindCareResult.Ok(JSONArray(measurements.map { JSONObject(it.toString()) }))
      "record_measurement" -> {
        measurements.add(
          0,
          JSONObject()
            .put("id", "prev-m-${measurements.size + 1}")
            .put("kind", args["p_kind"] as? String ?: "poids")
            .put("value", (args["p_value"] ?: "70").toString())
            .put("unit", args["p_unit"] as? String ?: "kg")
            .put("measured_at", args["p_measured_at"] as? String ?: "${today}T12:00:00+01:00"),
        )
        MindCareResult.Ok(JSONArray().put(true))
      }
      "list_scales" -> MindCareResult.Ok(
        JSONArray()
          .put(
            JSONObject()
              .put("code", "PHQ-9")
              .put("name_fr", "PHQ-9 — Dépression")
              .put("scoring", JSONObject().put("consigne", "Au cours des 2 dernières semaines").put("max", 27))
              .put(
                "items",
                JSONArray()
                  .put(scaleQuestion("q1", "Peu d'intérêt ou de plaisir à faire les choses"))
                  .put(scaleQuestion("q2", "Sentiment d'abattement, de dépression ou de désespoir"))
                  .put(scaleQuestion("q3", "Difficultés à s'endormir ou sommeil trop agité")),
              ),
          )
          .put(
            JSONObject()
              .put("code", "GAD-7")
              .put("name_fr", "GAD-7 — Anxiété généralisée")
              .put("scoring", JSONObject().put("consigne", "Au cours des 2 dernières semaines").put("max", 21))
              .put(
                "items",
                JSONArray()
                  .put(scaleQuestion("g1", "Sentiment de nervosité, d'anxiété ou de tension"))
                  .put(scaleQuestion("g2", "Incapacité à arrêter de s'inquiéter"))
                  .put(scaleQuestion("g3", "Inquiétude excessive à propos de différentes choses")),
              ),
          ),
      )
      "get_scale_history" -> MindCareResult.Ok(
        JSONArray()
          .put(
            JSONObject()
              .put("id", "prev-sc-1")
              .put("scale_code", "GAD-7")
              .put("scale_name", "GAD-7 — Anxiété")
              .put("total", 8)
              .put("interpretation", "Anxiété légère")
              .put("administered_at", "${AlgiersCalendar.dateIsoOffset(-7)}T10:00:00+01:00"),
          )
          .put(
            JSONObject()
              .put("id", "prev-sc-2")
              .put("scale_code", "PHQ-9")
              .put("scale_name", "PHQ-9 — Dépression")
              .put("total", 9)
              .put("interpretation", "Symptomatologie légère")
              .put("administered_at", "${AlgiersCalendar.dateIsoOffset(-14)}T10:00:00+01:00"),
          ),
      )
      "list_patient_timeline" -> MindCareResult.Ok(
        JSONArray()
          .put(
            JSONObject()
              .put("occurred_at", "${today}T09:30:00+01:00")
              .put("event_id", "prev-ev-1")
              .put("event_type", "consultation")
              .put("label_key", "Consultation de suivi ouverte")
              .put("practitioner_name", profileName)
              .put("detail", "Suivi thérapeutique & sommeil"),
          )
          .put(
            JSONObject()
              .put("occurred_at", "${AlgiersCalendar.dateIsoOffset(-7)}T10:00:00+01:00")
              .put("event_id", "prev-ev-2")
              .put("event_type", "scale")
              .put("label_key", "Passation GAD-7 : score 8")
              .put("practitioner_name", profileName)
              .put("detail", "Évolution favorable (-4 points)"),
          ),
      )
      "search_medications_page" -> {
        val q = (args["p_query"] as? String).orEmpty().lowercase()
        val matching = medicationsCatalog.filter {
          q.isEmpty() ||
            it.optString("raw_name").lowercase().contains(q) ||
            it.optString("inn").lowercase().contains(q) ||
            it.optString("brand_name").lowercase().contains(q)
        }
        val arr = JSONArray()
        matching.forEach { m ->
          arr.put(JSONObject(m.toString()).put("total_count", matching.size))
        }
        MindCareResult.Ok(arr)
      }
      "get_medication_variants" -> {
        val mId = args["p_medication_id"] as? String ?: "med-1"
        val base = medicationsCatalog.find { it.optString("id") == mId } ?: medicationsCatalog.first()
        val arr = JSONArray().put(JSONObject(base.toString()))
        if (base.optString("inn") == "Sertraline") {
          arr.put(
            JSONObject()
              .put("id", "med-1b")
              .put("raw_name", "Sertraline 25 mg comprimé")
              .put("inn", "Sertraline")
              .put("brand_name", "Zoloft")
              .put("form", "Comprimé")
              .put("strength", "25 mg"),
          )
        }
        MindCareResult.Ok(arr)
      }
      "create_charge" -> {
        val id = "prev-chg-${charges.size + 1}"
        charges.add(
          0,
          JSONObject()
            .put("id", id)
            .put("intitule", args["p_intitule"] as? String ?: "Charge")
            .put("categorie", args["p_categorie"] as? String ?: "autre")
            .put("montant", (args["p_montant_dzd"] as? Number)?.toLong() ?: 0L)
            .put("type", args["p_type"] as? String ?: "ponctuelle")
            .put("frequence", args["p_frequence"] ?: JSONObject.NULL)
            .put("date_charge", args["p_date_charge"] as? String ?: today),
        )
        MindCareResult.Ok(JSONArray().put(id))
      }
      "delete_charge" -> {
        val cId = args["p_id"] as? String
        charges.removeAll { it.optString("id") == cId }
        MindCareResult.Ok(JSONArray().put(true))
      }
      "update_cabinet" -> {
        val patch = runCatching { JSONObject(args["p_patch"] as? String ?: "{}") }.getOrDefault(JSONObject())
        cabName = patch.optString("name", cabName)
        cabAddress = patch.optString("address", cabAddress)
        cabPhone = patch.optString("phone", cabPhone)
        MindCareResult.Ok(JSONArray().put(true))
      }
      "update_profile" -> {
        val patch = runCatching { JSONObject(args["p_patch"] as? String ?: "{}") }.getOrDefault(JSONObject())
        profileName = patch.optString("full_name", profileName)
        profileSpeciality = patch.optString("speciality_fr", profileSpeciality)
        profileOrder = patch.optString("order_number", profileOrder)
        profilePhone = patch.optString("phone", profilePhone)
        MindCareResult.Ok(JSONArray().put(true))
      }
      else -> {
        val obj = rpcObject(name, args)
        when (obj) {
          is MindCareResult.Ok -> MindCareResult.Ok(JSONArray().apply { if (obj.data != null) put(obj.data) })
          is MindCareResult.Err -> obj
        }
      }
    }
  }

  override suspend fun rpcObject(name: String, args: Map<String, Any?>): MindCareResult<JSONObject?> {
    return when (name) {
      "get_my_profile" -> MindCareResult.Ok(
        JSONObject()
          .put("id", "prev-doc-1")
          .put("full_name", profileName)
          .put("title", "Dr")
          .put("speciality_fr", profileSpeciality)
          .put("order_number", profileOrder)
          .put("phone", profilePhone),
      )
      "get_my_cabinet" -> MindCareResult.Ok(
        JSONObject()
          .put("id", "prev-cab-1")
          .put("name", cabName)
          .put("address", cabAddress)
          .put("phone", cabPhone),
      )
      "dashboard_today" -> {
        val lead = patients.first()
        MindCareResult.Ok(
          JSONObject()
            .put(
              "consultation_ouverte",
              JSONObject()
                .put("id", "prev-cons-1")
                .put("started_at", "${today}T09:32:00+01:00")
                .put("patient_id", lead.optString("id"))
                .put("record_number", lead.optString("record_number"))
                .put("first_name", lead.optString("first_name"))
                .put("last_name", lead.optString("last_name")),
            )
            .put("journee", JSONArray(agenda.take(5).map { JSONObject(it.toString()) }))
            .put("suivant", JSONObject(agenda[1].toString()))
            .put("attente_nombre", 1)
            .put("encaisse", JSONObject().put("montant_dzd", 19000).put("seances", 4).put("perimetre", "praticienne"))
            .put("nouveaux_patients_mois", 10)
            .put("genere_a", "${today}T10:00:00+01:00"),
        )
      }
      "get_document" -> {
        val docId = args["p_id"] as? String
        val found = documents.find { it.optString("document_id") == docId } ?: documents.firstOrNull()
        MindCareResult.Ok(found?.let { JSONObject(it.toString()) })
      }
      "create_editable_document_draft" -> {
        val pId = args["p_patient_id"] as? String ?: patients.first().optString("id")
        val kind = args["p_type"] as? String ?: "certificat_medical"
        val pat = patients.find { it.optString("id") == pId } ?: patients.first()
        val id = "prev-draft-${drafts.size + 1}"
        val patName = "${pat.optString("last_name")} ${pat.optString("first_name")}"
        val varsObj = runCatching { JSONObject(args["p_variables"] as? String ?: "{}") }.getOrDefault(JSONObject())
        val initialBody = varsObj.optString("body_text").takeIf { it.isNotBlank() }
          ?: buildEditableBodyForPatient(pat, kind, varsObj)
        val row = JSONObject()
          .put("id", id)
          .put("patientId", pat.optString("id"))
          .put("patientName", patName)
          .put("kind", kind)
          .put("title", "${ClinicalFormatters.documentTypeLabelFr(kind)} — $patName")
          .put("documentDate", today)
          .put("revision", 1)
          .put("variables", varsObj)
          .put("content", textDocNode(initialBody))
          .put("issuedDocumentId", JSONObject.NULL)
          .put("archivedAt", JSONObject.NULL)
        drafts.add(0, row)
        MindCareResult.Ok(JSONObject(row.toString()))
      }
      "save_editable_document_draft" -> {
        val dId = args["p_id"] as? String
        val target = drafts.find { it.optString("id") == dId } ?: return MindCareResult.Ok(null)
        val vars = runCatching { JSONObject(args["p_variables"] as? String ?: "{}") }.getOrNull()
        val content = runCatching { JSONObject(args["p_content"] as? String ?: "{}") }.getOrNull()
        val date = args["p_date"] as? String ?: today
        if (vars != null) target.put("variables", vars)
        if (content != null) target.put("content", content)
        target.put("documentDate", date)
        target.put("revision", target.optInt("revision", 1) + 1)
        MindCareResult.Ok(JSONObject(target.toString()))
      }
      "preview_editable_document_draft" -> {
        val dId = args["p_id"] as? String
        val d = drafts.find { it.optString("id") == dId } ?: return MindCareResult.Ok(null)
        val pat = patients.find { it.optString("id") == d.optString("patientId") } ?: patients.first()
        val body = extractText(d.optJSONObject("content"))
        val html = DocumentPrinterHelper.renderFullStationeryHtml(
          context = null,
          docType = d.optString("kind"),
          patientLastName = pat.optString("last_name"),
          patientFirstName = pat.optString("first_name"),
          patientAge = pat.optInt("age", 30),
          displayedDateFr = ClinicalFormatters.formatDateFr(d.optString("documentDate").ifBlank { today }),
          bodyText = body,
        )
        MindCareResult.Ok(
          JSONObject()
            .put("draftId", d.optString("id"))
            .put("revision", d.optInt("revision", 1))
            .put("contentHash", "a".repeat(64))
            .put("identityVersion", "b".repeat(64))
            .put("rendererVersion", "1")
            .put("content", d.optJSONObject("content"))
            .put("readiness", JSONObject().put("canIssue", true).put("reasons", JSONArray()))
            .put("html", html),
        )
      }
      "issue_editable_document_draft" -> {
        val dId = args["p_id"] as? String
        val d = drafts.find { it.optString("id") == dId } ?: return MindCareResult.Ok(null)
        val pat = patients.find { it.optString("id") == d.optString("patientId") } ?: patients.first()
        val newDocId = "prev-docu-${documents.size + 1}"
        val num = "DOC-2026-1${10 + documents.size}"
        val body = extractText(d.optJSONObject("content"))
        val row = issuedDocObj(
          id = newDocId,
          docType = d.optString("kind"),
          docNum = num,
          issuedIso = "${today}T10:40:00+01:00",
          printedCount = 0,
          patient = pat,
          body = body,
        )
        documents.add(0, row)
        d.put("issuedDocumentId", newDocId)
        MindCareResult.Ok(
          JSONObject()
            .put("documentId", newDocId)
            .put("draftId", dId)
            .put("revision", d.optInt("revision", 1))
            .put("contentHash", "a".repeat(64))
            .put("rendererVersion", "1")
            .put("html", row.optString("rendered_html"))
            .put("docNumber", num),
        )
      }
      "duplicate_editable_document_draft" -> {
        val dId = args["p_id"] as? String
        val orig = drafts.find { it.optString("id") == dId } ?: return MindCareResult.Ok(null)
        val copy = JSONObject(orig.toString())
          .put("id", "prev-draft-${drafts.size + 1}")
          .put("revision", 1)
          .put("issuedDocumentId", JSONObject.NULL)
          .put("title", "${orig.optString("title")} (copie)")
        drafts.add(0, copy)
        MindCareResult.Ok(JSONObject(copy.toString()))
      }
      "revise_issued_document" -> {
        val docId = args["p_id"] as? String
        val doc = documents.find { it.optString("document_id") == docId } ?: documents.first()
        val pId = doc.optString("patient_id", patients.first().optString("id"))
        val pat = patients.find { it.optString("id") == pId } ?: patients.first()
        val id = "prev-draft-${drafts.size + 1}"
        val patName = "${pat.optString("last_name")} ${pat.optString("first_name")}"
        val body = buildEditableBodyForPatient(pat, doc.optString("doc_type", "certificat_medical"), JSONObject())
        val row = JSONObject()
          .put("id", id)
          .put("patientId", pId)
          .put("patientName", patName)
          .put("kind", doc.optString("doc_type", "certificat_medical"))
          .put("title", "Révision ${doc.optString("doc_number")}")
          .put("documentDate", today)
          .put("revision", 1)
          .put("variables", JSONObject())
          .put("content", textDocNode(body))
          .put("issuedDocumentId", JSONObject.NULL)
          .put("archivedAt", JSONObject.NULL)
        drafts.add(0, row)
        MindCareResult.Ok(JSONObject(row.toString()))
      }
      "list_medication_workload" -> {
        val q = (args["p_query"] as? String).orEmpty().lowercase()
        val attention = args["p_attention"] as? String
        val rowsArr = JSONArray()
        patients.forEach { p ->
          val pId = p.optString("id")
          val pMeds = treatments.filter { it.optString("patient_id") == pId }
          if (pMeds.isEmpty()) return@forEach
          val overdue = pMeds.any { !it.optString("end_date").isNullOrBlank() && it.optString("end_date") < today }
          val missingPosology = pMeds.any { it.optString("dose").isNullOrBlank() || it.optString("frequency").isNullOrBlank() }
          val nearEnd = pMeds.any { !it.optString("end_date").isNullOrBlank() && it.optString("end_date") <= AlgiersCalendar.dateIsoOffset(14) }

          val matchQuery = q.isEmpty() ||
            p.optString("first_name").lowercase().contains(q) ||
            p.optString("last_name").lowercase().contains(q) ||
            p.optString("record_number").lowercase().contains(q) ||
            pMeds.any { it.optString("brand_name").lowercase().contains(q) || it.optString("inn").lowercase().contains(q) }

          val matchAttention = when (attention) {
            "revue" -> overdue || missingPosology || nearEnd
            "fin" -> overdue || nearEnd
            else -> true
          }
          if (!matchQuery || !matchAttention) return@forEach

          val medsJson = JSONArray()
          pMeds.forEach { m ->
            medsJson.put(
              JSONObject()
                .put("treatment_id", m.optString("id"))
                .put("medication_name", "${m.optString("brand_name")} (${m.optString("inn")})")
                .put("dose", m.optString("dose").ifBlank { JSONObject.NULL })
                .put("dose_unit", m.optString("dose_unit").ifBlank { JSONObject.NULL })
                .put("frequency", m.optString("frequency").ifBlank { JSONObject.NULL })
                .put("start_date", m.optString("start_date"))
                .put("end_date", m.optString("end_date").ifBlank { JSONObject.NULL })
                .put("status", m.optString("status"))
                .put("updated_at", m.optString("updated_at")),
            )
          }

          rowsArr.put(
            JSONObject()
              .put("patient_id", pId)
              .put("first_name", p.optString("first_name"))
              .put("last_name", p.optString("last_name"))
              .put("record_number", p.optString("record_number"))
              .put("active_count", pMeds.count { it.optString("status") == "active" })
              .put("has_missing_posology", missingPosology)
              .put("has_overdue_end_date", overdue)
              .put("next_end_date", pMeds.mapNotNull { it.optString("end_date").takeIf { d -> d.isNotBlank() } }.minOrNull() ?: JSONObject.NULL)
              .put("last_consultation_at", "${AlgiersCalendar.dateIsoOffset(-7)}T10:00:00+01:00")
              .put("next_appointment_at", "${AlgiersCalendar.dateIsoOffset(7)}T10:30:00+01:00")
              .put("meds", medsJson),
          )
        }
        MindCareResult.Ok(
          JSONObject()
            .put("total", rowsArr.length())
            .put(
              "resume",
              JSONObject()
                .put("patients", patients.size)
                .put("actifs", treatments.count { it.optString("status") == "active" })
                .put("revue", 4)
                .put("changements", 6),
            )
            .put("rows", rowsArr),
        )
      }
      "send_internal_message" -> {
        messages.add(
          JSONObject()
            .put("id", "prev-msg-${messages.size + 1}")
            .put("sender_id", "prev-doc-1")
            .put("sender_role", "practitioner")
            .put("sender_name", profileName)
            .put("corps", args["p_body"] as? String ?: "")
            .put("cree_le", "${today}T10:05:00+01:00")
            .put("lu_le", JSONObject.NULL)
            .put("non_lu", false),
        )
        MindCareResult.Ok(JSONObject().put("id", "ok"))
      }
      "call_assistant" -> {
        val call = JSONObject()
          .put("call_id", "prev-call-1")
          .put("caller_name", profileName)
          .put("etat", "pending")
          .put("cree_le", "${today}T10:05:00+01:00")
          .put("expire_le", "${today}T10:07:00+01:00")
        activeCall = call
        MindCareResult.Ok(JSONObject(call.toString()))
      }
      "get_active_assistant_call" -> MindCareResult.Ok(activeCall?.let { JSONObject(it.toString()) })
      "start_treatment" -> {
        val mId = args["p_medication_id"] as? String ?: "med-1"
        val med = medicationsCatalog.find { it.optString("id") == mId }
        val row = JSONObject()
          .put("id", "prev-tr-${treatments.size + 1}")
          .put("patient_id", args["p_patient_id"] as? String ?: "prev-pat-1")
          .put("status", "active")
          .put("dose", args["p_dose"] ?: "50")
          .put("dose_unit", args["p_dose_unit"] ?: "mg")
          .put("frequency", args["p_frequency"] ?: "1x/jour")
          .put("timing", JSONArray().put("matin"))
          .put("start_date", args["p_start_date"] ?: today)
          .put("end_date", args["p_end_date"] ?: AlgiersCalendar.dateIsoOffset(30))
          .put("medication_id", mId)
          .put("brand_name", med?.optString("brand_name") ?: "Nouveau traitement")
          .put("inn", med?.optString("inn") ?: "Sertraline")
          .put("practitioner_name", profileName)
          .put("updated_at", "${today}T12:00:00+01:00")
          .put("current_version", 1)
        treatments.add(0, row)
        MindCareResult.Ok(JSONObject(row.toString()))
      }
      "get_patient_workspace" -> {
        val pId = args["p_id"] as? String ?: "prev-pat-1"
        val pat = patients.find { it.optString("id") == pId } ?: patients.first()
        val pTr = treatments.filter { it.optString("patient_id") == pId }
        val pDiag = diagnoses.filter { it.optString("patient_id") == pId }.ifEmpty {
          val (code, lbl) = patientDiagnosesMap[pId] ?: ("F41.1" to "Anxiété généralisée")
          listOf(JSONObject().put("id", "diag-$pId").put("code_system", "ICD-10").put("code", code).put("label", lbl).put("is_primary", true).put("onset_date", "2026-09-10"))
        }
        val activeList = JSONArray(pTr.filter { it.optString("status") == "active" }.map { JSONObject(it.toString()) })
        val pausedList = JSONArray(pTr.filter { it.optString("status") == "paused" }.map { JSONObject(it.toString()) })
        val stoppedList = JSONArray(pTr.filter { it.optString("status") == "stopped" }.map { JSONObject(it.toString()) })
        MindCareResult.Ok(
          JSONObject()
            .put("identite", JSONObject(pat.toString()))
            .put("contact", JSONObject().put("phone", pat.optString("phone")).put("address", pat.optString("address")))
            .put(
              "identification",
              JSONObject()
                .put("id_document_number", pat.optString("id_document_number"))
                .put("id_document_issuer", "APC ${pat.optString("apc")}"),
            )
            .put("admin", JSONObject().put("notes_admin", "Suivi psychiatrique régulier — Cabinet Dr. LARBI. N (Mahelma)"))
            .put(
              "clinique",
              JSONObject()
                .put("diagnostics", JSONArray(pDiag.map { JSONObject(it.toString()) }))
                .put(
                  "echelles",
                  JSONArray().put(
                    JSONObject()
                      .put("scale_code", "PHQ-9")
                      .put("scale_name", "PHQ-9 — Dépression")
                      .put(
                        "dernier",
                        JSONObject()
                          .put("score", 9)
                          .put("date", "${AlgiersCalendar.dateIsoOffset(-14)}T10:00:00+01:00")
                          .put("interpretation", "Symptomatologie légère"),
                      )
                      .put("precedent", JSONObject().put("score", 13))
                      .put("delta", -4),
                  ),
                )
                .put("nombre_consultations", 4),
            )
            .put(
              "traitements_v2",
              JSONObject()
                .put("actifs", activeList)
                .put("en_pause", pausedList)
                .put("arretes_recents", stoppedList),
            )
            .put(
              "agenda",
              JSONObject()
                .put("nombre_rendez_vous", 4)
                .put(
                  "prochain_rendez_vous",
                  JSONObject()
                    .put("id", "prev-rdv-6")
                    .put("starts_at", "${AlgiersCalendar.dateIsoOffset(14)}T10:00:00+01:00")
                    .put("ends_at", "${AlgiersCalendar.dateIsoOffset(14)}T10:45:00+01:00")
                    .put("status", "confirmed")
                    .put("kind", "suivi")
                    .put("practitioner_name", profileName),
                ),
            )
            .put("documents", JSONObject().put("nombre", documents.count { it.optString("patient_id") == pId })),
        )
      }
      "get_consultation" -> {
        val lead = patients.first()
        MindCareResult.Ok(
          JSONObject()
            .put("id", args["p_id"] as? String ?: "prev-cons-1")
            .put("status", consultStatus)
            .put("started_at", "${today}T09:32:00+01:00")
            .put("raw_notes", rawNotesText)
            .put("appointment_id", "prev-rdv-1")
            .put("appointment_kind", "suivi")
            .put("patient_id", lead.optString("id"))
            .put("record_number", lead.optString("record_number"))
            .put("first_name", lead.optString("first_name"))
            .put("last_name", lead.optString("last_name"))
            .put("practitioner_id", "prev-doc-1")
            .put("practitioner_name", profileName)
            .put("note_id", "prev-note-1")
            .put("note_status", if (signedNoteLocked) "signed" else "draft")
            .put("subjective", soapSubj)
            .put("objective", soapObj)
            .put("assessment", soapAssess)
            .put("plan", soapPlan)
            .put("signed_at", if (signedNoteLocked) "${today}T10:12:00+01:00" else JSONObject.NULL)
            .put("signer_name", if (signedNoteLocked) profileName else JSONObject.NULL),
        )
      }
      "get_consultation_payment" -> MindCareResult.Ok(
        JSONObject()
          .put("payment_id", "prev-pay-1")
          .put("receipt_number", "REC-2026-108")
          .put("amount_dzd", consultFeeDzd)
          .put("collected_at", if (consultPaid) "${today}T10:15:00+01:00" else JSONObject.NULL)
          .put("created_at", "${today}T09:32:00+01:00"),
      )
      "get_finance_overview" -> {
        val chargesSum = charges.sumOf { it.optLong("montant", 0L) }
        val collected = payments.filter { it.optBoolean("paye", false) }.sumOf { it.optLong("montant", 0L) } + 178000L
        val unpaidRows = payments.filter { !it.optBoolean("paye", false) }
        MindCareResult.Ok(
          JSONObject()
            .put(
              "pulse",
              JSONObject()
                .put("revenu_periode", collected)
                .put("charges_periode", chargesSum)
                .put("resultat_net_periode", collected - chargesSum)
                .put("revenu_aujourdhui", 9000)
                .put("revenu_semaine", 54500)
                .put("revenu_mois", collected)
                .put("panier_moyen", 4400)
                .put("nb_seances_periode", 44)
                .put("impayes_count", unpaidRows.size)
                .put("impayes_total", unpaidRows.sumOf { it.optLong("montant", 0L) }),
            )
            .put(
              "composition",
              JSONObject()
                .put(
                  "revenus_par_type",
                  JSONArray()
                    .put(JSONObject().put("cle", "suivi").put("libelle", "Consultations de suivi").put("montant", 118000).put("part_pct", 60.0))
                    .put(JSONObject().put("cle", "premiere_consultation").put("libelle", "Premières consultations").put("montant", 55000).put("part_pct", 28.0))
                    .put(JSONObject().put("cle", "bilan_psychologique").put("libelle", "Bilan psychologique").put("montant", 24000).put("part_pct", 12.0)),
                )
                .put(
                  "charges_par_categorie",
                  JSONArray()
                    .put(JSONObject().put("cle", "loyer").put("libelle", "Loyer cabinet").put("montant", 55000).put("part_pct", 89.4))
                    .put(JSONObject().put("cle", "telecom").put("libelle", "Télécom & serveur").put("montant", 6500).put("part_pct", 10.6)),
                ),
            )
            .put(
              "attention",
              JSONObject()
                .put("plus_ancien_impaye_jours", 1)
                .put(
                  "echeances_a_venir",
                  JSONArray().put(
                    JSONObject()
                      .put("intitule", "Loyer Mahelma Zéralda")
                      .put("montant", 55000)
                      .put("date_echeance", AlgiersCalendar.dateIsoOffset(6))
                      .put("jours_restants", 6),
                  ),
                ),
            )
            .put(
              "calendrier",
              JSONArray()
                .put(JSONObject().put("jour_iso", AlgiersCalendar.dateIsoOffset(-4)).put("montant", 20000))
                .put(JSONObject().put("jour_iso", AlgiersCalendar.dateIsoOffset(-3)).put("montant", 24500))
                .put(JSONObject().put("jour_iso", AlgiersCalendar.dateIsoOffset(-2)).put("montant", 18000))
                .put(JSONObject().put("jour_iso", AlgiersCalendar.dateIsoOffset(-1)).put("montant", 28500))
                .put(JSONObject().put("jour_iso", today).put("montant", 19000)),
            )
            .put(
              "evolution",
              JSONArray()
                .put(JSONObject().put("mois_label", "Août").put("mois_iso", "2026-08").put("revenu", 156000).put("charges", 55000).put("resultat_net", 101000))
                .put(JSONObject().put("mois_label", "Sept").put("mois_iso", "2026-09").put("revenu", 174000).put("charges", 55000).put("resultat_net", 119000))
                .put(JSONObject().put("mois_label", "Oct").put("mois_iso", "2026-10").put("revenu", 188000).put("charges", 61500).put("resultat_net", 126500))
                .put(JSONObject().put("mois_label", "Nov").put("mois_iso", "2026-11").put("revenu", collected).put("charges", chargesSum).put("resultat_net", collected - chargesSum)),
            ),
        )
      }
      "get_sessions_payments_list" -> MindCareResult.Ok(JSONObject().put("lignes", JSONArray(payments.map { JSONObject(it.toString()) })))
      "get_charges_list" -> MindCareResult.Ok(JSONObject().put("lignes", JSONArray(charges.map { JSONObject(it.toString()) })))
      "get_analysis_overview" -> MindCareResult.Ok(
        JSONObject()
          .put(
            "pulse",
            JSONObject()
              .put("seances", 56)
              .put("patientes_vues", 42)
              .put("retours", 32)
              .put("nouveaux", 10)
              .put("absences", 3)
              .put("annulations", 2)
              .put("notes_signees", 52)
              .put("notes_manquantes", 4)
              .put("echelles", 21)
              .put("changements_traitement", 13)
              .put("traitements_actifs", 39)
              .put("patients_total", 164)
              .put("patients_suivis", 98)
              .put("rdv_a_venir", 22)
              .put("rdv_non_clotures", 3),
          )
          .put(
            "comparaison",
            JSONObject()
              .put("seances", 47)
              .put("patientes_vues", 36)
              .put("nouveaux", 8)
              .put("retours", 28)
              .put("absences", 4)
              .put("notes_signees", 43),
          )
          .put(
            "couverture",
            JSONObject()
              .put("premiere_activite", AlgiersCalendar.dateIsoOffset(-140))
              .put("derniere_activite", today),
          )
          .put("encaisse", JSONObject().put("montant", 216500).put("perimetre", "praticienne"))
          .put(
            "diagnostics",
            JSONArray()
              .put(JSONObject().put("label", "F41.1 — Anxiété généralisée").put("code", "F41.1").put("total", 24).put("actifs", 20))
              .put(JSONObject().put("label", "F32.1 — Épisode dépressif modéré").put("code", "F32.1").put("total", 18).put("actifs", 15))
              .put(JSONObject().put("label", "G47.0 — Insomnie non organique").put("code", "G47.0").put("total", 11).put("actifs", 9))
              .put(JSONObject().put("label", "F43.1 — Stress post-traumatique").put("code", "F43.1").put("total", 8).put("actifs", 7))
              .put(JSONObject().put("label", "F41.0 — Trouble panique").put("code", "F41.0").put("total", 6).put("actifs", 5))
              .put(JSONObject().put("label", "F42.2 — Trouble obsessionnel compulsif").put("code", "F42.2").put("total", 5).put("actifs", 4)),
          )
          .put(
            "serie",
            JSONArray()
              .put(JSONObject().put("cle", "Sem 1").put("seances", 11).put("nouveaux", 2).put("absences", 1).put("couvert", true))
              .put(JSONObject().put("cle", "Sem 2").put("seances", 14).put("nouveaux", 3).put("absences", 0).put("couvert", true))
              .put(JSONObject().put("cle", "Sem 3").put("seances", 15).put("nouveaux", 2).put("absences", 1).put("couvert", true))
              .put(JSONObject().put("cle", "Sem 4").put("seances", 16).put("nouveaux", 3).put("absences", 1).put("couvert", true)),
          )
          .put(
            "statuts",
            JSONArray()
              .put(JSONObject().put("cle", "completed").put("n", 46))
              .put(JSONObject().put("cle", "arrived").put("n", 3))
              .put(JSONObject().put("cle", "confirmed").put("n", 7))
              .put(JSONObject().put("cle", "no_show").put("n", 3))
              .put(JSONObject().put("cle", "cancelled").put("n", 2)),
          )
          .put(
            "types",
            JSONArray()
              .put(JSONObject().put("cle", "suivi").put("n", 33))
              .put(JSONObject().put("cle", "premiere_consultation").put("n", 13))
              .put(JSONObject().put("cle", "bilan_psychologique").put("n", 6))
              .put(JSONObject().put("cle", "urgence").put("n", 4)),
          )
          .put(
            "jours_semaine",
            JSONArray()
              .put(JSONObject().put("cle", "1").put("n", 11))
              .put(JSONObject().put("cle", "2").put("n", 10))
              .put(JSONObject().put("cle", "3").put("n", 9))
              .put(JSONObject().put("cle", "4").put("n", 10))
              .put(JSONObject().put("cle", "5").put("n", 2))
              .put(JSONObject().put("cle", "6").put("n", 4))
              .put(JSONObject().put("cle", "7").put("n", 10)),
          )
          .put(
            "heures",
            JSONArray()
              .put(JSONObject().put("cle", "08").put("n", 3))
              .put(JSONObject().put("cle", "09").put("n", 10))
              .put(JSONObject().put("cle", "10").put("n", 13))
              .put(JSONObject().put("cle", "11").put("n", 9))
              .put(JSONObject().put("cle", "14").put("n", 11))
              .put(JSONObject().put("cle", "15").put("n", 7))
              .put(JSONObject().put("cle", "16").put("n", 3)),
          )
          .put(
            "delais",
            JSONArray()
              .put(JSONObject().put("cle", "0-7").put("n", 14))
              .put(JSONObject().put("cle", "8-30").put("n", 32))
              .put(JSONObject().put("cle", "31-90").put("n", 18))
              .put(JSONObject().put("cle", "91-180").put("n", 6))
              .put(JSONObject().put("cle", "181+").put("n", 3)),
          )
          .put(
            "echelles",
            JSONArray()
              .put(
                JSONObject()
                  .put("code", "PHQ-9")
                  .put("nom", "PHQ-9 — Dépression")
                  .put("n", 13)
                  .put("patientes", 10)
                  .put("repetes", 5)
                  .put("bandes", JSONArray().put(JSONObject().put("cle", "Minimale").put("n", 2)).put(JSONObject().put("cle", "Légère").put("n", 5)).put(JSONObject().put("cle", "Modérée").put("n", 4)).put(JSONObject().put("cle", "Sévère").put("n", 2)))
                  .put("derniers", JSONArray().put(JSONObject().put("cle", "Minimale").put("n", 3)).put(JSONObject().put("cle", "Légère").put("n", 5)).put(JSONObject().put("cle", "Modérée").put("n", 2))),
              )
              .put(
                JSONObject()
                  .put("code", "GAD-7")
                  .put("nom", "GAD-7 — Anxiété")
                  .put("n", 8)
                  .put("patientes", 8)
                  .put("repetes", 3)
                  .put("bandes", JSONArray().put(JSONObject().put("cle", "Minimale").put("n", 3)).put(JSONObject().put("cle", "Légère").put("n", 3)).put(JSONObject().put("cle", "Modérée").put("n", 2)))
                  .put("derniers", JSONArray().put(JSONObject().put("cle", "Minimale").put("n", 4)).put(JSONObject().put("cle", "Légère").put("n", 3)).put(JSONObject().put("cle", "Modérée").put("n", 1))),
              ),
          )
          .put(
            "charts",
            JSONObject()
              .put(
                "ages",
                JSONArray()
                  .put(JSONObject().put("bande", "18-24").put("f", 11).put("m", 6).put("nr", 0))
                  .put(JSONObject().put("bande", "25-34").put("f", 20).put("m", 14).put("nr", 0))
                  .put(JSONObject().put("bande", "35-44").put("f", 16).put("m", 12).put("nr", 0))
                  .put(JSONObject().put("bande", "45-59").put("f", 9).put("m", 7).put("nr", 0))
                  .put(JSONObject().put("bande", "60+").put("f", 5).put("m", 4).put("nr", 0)),
              )
              .put(
                "durees",
                JSONArray()
                  .put(JSONObject().put("cle", "0-15").put("n", 3))
                  .put(JSONObject().put("cle", "16-30").put("n", 13))
                  .put(JSONObject().put("cle", "31-45").put("n", 23))
                  .put(JSONObject().put("cle", "46-60").put("n", 14))
                  .put(JSONObject().put("cle", "61-90").put("n", 3)),
              )
              .put("duree_mediane", 45)
              .put(
                "continuite",
                JSONArray()
                  .put(JSONObject().put("horizon", 30).put("cohorte", 44).put("revenus", 38).put("pct", 86.4))
                  .put(JSONObject().put("horizon", 60).put("cohorte", 39).put("revenus", 31).put("pct", 79.5))
                  .put(JSONObject().put("horizon", 90).put("cohorte", 33).put("revenus", 25).put("pct", 75.8)),
              )
              .put(
                "diag_stock",
                JSONArray()
                  .put(JSONObject().put("cle", "Août").put("actifs", 42).put("nouveaux", 7).put("resolus", 3))
                  .put(JSONObject().put("cle", "Sept").put("actifs", 46).put("nouveaux", 8).put("resolus", 4))
                  .put(JSONObject().put("cle", "Oct").put("actifs", 51).put("nouveaux", 9).put("resolus", 4))
                  .put(JSONObject().put("cle", "Nov").put("actifs", 56).put("nouveaux", 10).put("resolus", 5)),
              ),
          ),
      )
      "get_analysis_drilldown" -> {
        val kind = args["p_kind"] as? String
        val cle = args["p_cle"] as? String
        val subset = when (kind) {
          "nouveaux" -> patients.take(4)
          "absences" -> patients.drop(7)
          "diagnostic" -> patients.filter {
            val code = patientDiagnosesMap[it.optString("id")]?.first
            cle.isNullOrBlank() || code?.contains(cle, ignoreCase = true) == true
          }.ifEmpty { patients.take(4) }
          else -> patients
        }
        val arr = JSONArray()
        subset.forEachIndexed { idx, p ->
          val patDiag = patientDiagnosesMap[p.optString("id")]?.let { "${it.first} — ${it.second}" }
          arr.put(
            JSONObject()
              .put("patient_id", p.optString("id"))
              .put("nom", "${p.optString("first_name")} ${p.optString("last_name")}")
              .put("numero", p.optString("record_number"))
              .put("evenement_le", "${AlgiersCalendar.dateIsoOffset(-idx)}T10:30:00+01:00")
              .put("consultation_id", if (idx == 0) "prev-cons-1" else JSONObject.NULL)
              .put("rendez_vous_id", "prev-rdv-${(idx % 5) + 1}")
              .put("valeur", cle ?: patDiag ?: "Consultation de suivi"),
          )
        }
        MindCareResult.Ok(JSONObject().put("total", arr.length()).put("lignes", arr))
      }
      "preview_scale_score" -> MindCareResult.Ok(
        JSONObject()
          .put("total", 7)
          .put("interpretation", "Symptomatologie légère")
          .put("alertes", JSONArray()),
      )
      "record_scale_administration" -> MindCareResult.Ok(
        JSONObject()
          .put("id", "prev-sc-${System.currentTimeMillis()}")
          .put("scale_code", args["p_scale_code"] as? String ?: "PHQ-9")
          .put("scale_name", "PHQ-9 — Dépression")
          .put("total", 7)
          .put("interpretation", "Symptomatologie légère")
          .put("administered_at", "${today}T10:15:00+01:00"),
      )
      "document_readiness" -> MindCareResult.Ok(
        JSONObject().put("canIssue", true).put("canPrint", true).put("missing", JSONArray()),
      )
      else -> MindCareResult.Ok(null)
    }
  }

  private fun patientObj(
    id: String,
    recordNumber: String,
    firstName: String,
    lastName: String,
    birthDate: String,
    age: Int,
    sex: String,
    phone: String,
    idNumber: String,
    apc: String,
    address: String,
    marital: String,
  ): JSONObject = JSONObject()
    .put("id", id)
    .put("record_number", recordNumber)
    .put("first_name", firstName)
    .put("last_name", lastName)
    .put("birth_date", birthDate)
    .put("age", age)
    .put("sex", sex)
    .put("phone", phone)
    .put("id_document_number", idNumber)
    .put("apc", apc)
    .put("address", address)
    .put("marital_status", marital)
    .put("is_active", true)

  private fun treatmentObj(
    id: String,
    patientId: String,
    status: String,
    dose: String,
    unit: String,
    frequency: String,
    timing: String?,
    startOffsetDays: Int,
    endOffsetDays: Int,
    medicationId: String,
    brandName: String,
    strength: String,
    inn: String,
    updatedOffsetDays: Int,
  ): JSONObject = JSONObject()
    .put("id", id)
    .put("patient_id", patientId)
    .put("status", status)
    .put("dose", dose)
    .put("dose_unit", unit)
    .put("frequency", frequency)
    .put("timing", JSONArray().apply { if (timing != null) put(timing) })
    .put("start_date", AlgiersCalendar.dateIsoOffset(startOffsetDays))
    .put("end_date", AlgiersCalendar.dateIsoOffset(endOffsetDays))
    .put("medication_id", medicationId)
    .put("brand_name", brandName)
    .put("strength", strength)
    .put("inn", inn)
    .put("practitioner_name", profileName)
    .put("updated_at", "${AlgiersCalendar.dateIsoOffset(updatedOffsetDays)}T10:15:00+01:00")
    .put("current_version", 1)

  private fun agendaObj(
    id: String,
    dayIso: String,
    startHHmm: String,
    endHHmm: String,
    status: String,
    kind: String,
    notes: String,
    patient: JSONObject,
    arrivedAt: String? = null,
  ): JSONObject = JSONObject()
    .put("id", id)
    .put("starts_at", "${dayIso}T$startHHmm:00+01:00")
    .put("ends_at", "${dayIso}T$endHHmm:00+01:00")
    .put("status", status)
    .apply { if (arrivedAt != null) put("arrived_at", arrivedAt) }
    .put("kind", kind)
    .put("notes_admin", notes)
    .put("patient_id", patient.optString("id"))
    .put("record_number", patient.optString("record_number"))
    .put("first_name", patient.optString("first_name"))
    .put("last_name", patient.optString("last_name"))
    .put("phone", patient.optString("phone"))
    .put("practitioner_id", "prev-doc-1")
    .put("practitioner_name", profileName)

  private fun issuedDocObj(
    id: String,
    docType: String,
    docNum: String,
    issuedIso: String,
    printedCount: Int,
    patient: JSONObject,
    body: String,
  ): JSONObject {
    val html = DocumentPrinterHelper.renderFullStationeryHtml(
      context = null,
      docType = docType,
      patientLastName = patient.optString("last_name"),
      patientFirstName = patient.optString("first_name"),
      patientAge = patient.optIntNullable("age"),
      displayedDateFr = ClinicalFormatters.formatDateFr(issuedIso),
      bodyText = body,
    )
    return JSONObject()
      .put("document_id", id)
      .put("doc_type", docType)
      .put("doc_number", docNum)
      .put("issued_at", issuedIso)
      .put("printed_count", printedCount)
      .put("patient_id", patient.optString("id"))
      .put("patient_first_name", patient.optString("first_name"))
      .put("patient_last_name", patient.optString("last_name"))
      .put("record_number", patient.optString("record_number"))
      .put("practitioner_name", "Dr. LARBI. N")
      .put("status", "issued")
      .put("rendered_html", html)
  }

  private fun textDocNode(body: String): JSONObject = JSONObject()
    .put("type", "doc")
    .put(
      "content",
      JSONArray().put(
        JSONObject()
          .put("type", "paragraph")
          .put("content", JSONArray().put(JSONObject().put("type", "text").put("text", body))),
      ),
    )

  private fun buildEditableBodyForPatient(pat: JSONObject, docType: String, vars: JSONObject): String {
    val pId = pat.optString("id")
    val pTr = treatments.filter { it.optString("patient_id") == pId && it.optString("status") == "active" }
    val medLines = pTr.map { tr ->
      "${tr.optString("brand_name")} ${tr.optString("strength")} (${tr.optString("inn")}) : ${tr.optString("frequency").ifBlank { "selon prescription" }}"
    }
    val birthIso = vars.optString("date_naissance").ifBlank { pat.optString("birth_date") }
    val joursStr = vars.opt("jours")?.toString().orEmpty().ifBlank { "7" }
    val joursInt = joursStr.toIntOrNull() ?: 7
    return DocumentPrinterHelper.buildEditableTemplateText(
      docType = docType,
      patientLastName = pat.optString("last_name"),
      patientFirstName = pat.optString("first_name"),
      patientAge = pat.optIntNullable("age"),
      birthDateFr = ClinicalFormatters.formatDateFr(birthIso),
      idDocumentNumber = vars.optString("id_document_number").ifBlank { pat.optString("id_document_number") },
      mairie = vars.optString("mairie").ifBlank { pat.optString("apc") },
      jours = joursStr,
      joursLettres = vars.optString("jours_lettres").ifBlank { frenchNumberWords(joursInt) },
      dateDebutFr = ClinicalFormatters.formatDateFr(vars.optString("date_debut").ifBlank { today }),
      traitement1 = vars.optString("traitement_1").ifBlank { medLines.getOrNull(0).orEmpty() },
      traitement2 = vars.optString("traitement_2").ifBlank { medLines.getOrNull(1).orEmpty() },
      dateConsultationFr = ClinicalFormatters.formatDateFr(vars.optString("date_consultation").ifBlank { today }),
      ordonnanceLines = if (vars.optString("ordonnance").isNotBlank()) {
        vars.optString("ordonnance").lines().filter { it.isNotBlank() }
      } else {
        medLines
      },
    )
  }

  private fun scaleQuestion(id: String, text: String): JSONObject =
    JSONObject()
      .put("id", id)
      .put("texte", text)
      .put(
        "options",
        JSONArray()
          .put(JSONObject().put("libelle", "Jamais").put("valeur", 0))
          .put(JSONObject().put("libelle", "Plusieurs jours").put("valeur", 1))
          .put(JSONObject().put("libelle", "Plus de la moitié du temps").put("valeur", 2))
          .put(JSONObject().put("libelle", "Presque tous les jours").put("valeur", 3)),
      )

  private fun frenchNumberWords(n: Int): String = when (n) {
    1 -> "un"
    2 -> "deux"
    3 -> "trois"
    4 -> "quatre"
    5 -> "cinq"
    6 -> "six"
    7 -> "sept"
    8 -> "huit"
    9 -> "neuf"
    10 -> "dix"
    12 -> "douze"
    14 -> "quatorze"
    15 -> "quinze"
    21 -> "vingt-et-un"
    30 -> "trente"
    else -> "$n"
  }

  private fun extractText(content: JSONObject?): String {
    if (content == null) return ""
    val sb = StringBuilder()
    fun walk(n: JSONObject) {
      n.optString("text").takeIf { it.isNotEmpty() }?.let { sb.append(it) }
      val arr = n.optJSONArray("content") ?: return
      for (i in 0 until arr.length()) {
        arr.optJSONObject(i)?.let { walk(it) }
      }
    }
    walk(content)
    return sb.toString()
  }

  private fun JSONObject.optIntNullable(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)
}
