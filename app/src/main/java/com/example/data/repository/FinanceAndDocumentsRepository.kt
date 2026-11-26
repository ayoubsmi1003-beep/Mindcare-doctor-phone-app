package com.example.data.repository

import com.example.data.network.DbPort
import com.example.data.network.MindCareResult
import com.example.data.network.map
import com.example.domain.model.AnalysisAgeBand
import com.example.domain.model.AnalysisContinuityPoint
import com.example.domain.model.AnalysisDiagStockPoint
import com.example.domain.model.AnalysisDrilldownResult
import com.example.domain.model.AnalysisDrilldownRow
import com.example.domain.model.AnalysisOverview
import com.example.domain.model.AnalysisScaleStat
import com.example.domain.model.ClinicalDocument
import com.example.domain.model.ConsultationPayment
import com.example.domain.model.DocumentReadiness
import com.example.domain.model.EditableDocumentDraft
import com.example.domain.model.EditableDraftPreview
import com.example.domain.model.FinanceBreakdownPart
import com.example.domain.model.FinanceChargeRow
import com.example.domain.model.FinanceDayPoint
import com.example.domain.model.FinanceMonthPoint
import com.example.domain.model.FinanceOverview
import com.example.domain.model.FinanceSessionRow
import com.example.domain.model.UpcomingChargeDue
import org.json.JSONArray
import org.json.JSONObject

class FinanceAndDocumentsRepository(
  private val dbPort: DbPort,
) {
  // ---- Honoraires & Encaissement de séance ----

  suspend fun setConsultationPrice(consultationId: String, amountDzd: Long): MindCareResult<Unit> {
    return dbPort.rpc(
      "set_consultation_price",
      mapOf("p_consultation_id" to consultationId, "p_amount_dzd" to amountDzd),
    ).map { Unit }
  }

  suspend fun getConsultationPayment(consultationId: String): MindCareResult<ConsultationPayment?> {
    return dbPort.rpcObject(
      "get_consultation_payment",
      mapOf("p_consultation_id" to consultationId),
    ).map { r ->
      r?.let {
        ConsultationPayment(
          id = it.optString("payment_id", it.optString("id")),
          receiptNumber = it.optString("receipt_number"),
          amountDzd = it.optLongNum("amount_dzd"),
          collectedAt = it.optStr("collected_at"),
          createdAt = it.optString("created_at"),
        )
      }
    }
  }

  suspend fun recordPaymentCollected(paymentId: String): MindCareResult<Unit> {
    return dbPort.rpc("record_payment_collected", mapOf("p_payment_id" to paymentId)).map { Unit }
  }

  // ---- Comptabilité de caisse & Charges ----

  suspend fun getFinanceOverview(periodStart: String, periodEnd: String): MindCareResult<FinanceOverview?> {
    return dbPort.rpcObject(
      "get_finance_overview",
      mapOf("p_period_start" to periodStart, "p_period_end" to periodEnd),
    ).map { root ->
      if (root == null) return@map null
      val pulse = root.optJSONObject("pulse") ?: return@map null
      val composition = root.optJSONObject("composition") ?: JSONObject()
      val attention = root.optJSONObject("attention") ?: JSONObject()

      val calendrier = buildList {
        val arr = root.optJSONArray("calendrier") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val j = arr.optJSONObject(i) ?: continue
          add(
            FinanceDayPoint(
              date = j.optString("jour_iso"),
              encaisse = j.optLongNum("montant"),
              charges = 0L,
            ),
          )
        }
      }

      val evolution = buildList {
        val arr = root.optJSONArray("evolution") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val m = arr.optJSONObject(i) ?: continue
          add(
            FinanceMonthPoint(
              monthLabel = m.optString("mois_label"),
              monthIso = m.optString("mois_iso"),
              revenu = m.optLongNum("revenu"),
              charges = m.optLongNum("charges"),
              resultatNet = m.optLongNum("resultat_net"),
            ),
          )
        }
      }

      val revenusParType = parseBreakdown(composition.optJSONArray("revenus_par_type"))
      val chargesParCat = parseBreakdown(composition.optJSONArray("charges_par_categorie"))

      val echeances = buildList {
        val arr = attention.optJSONArray("echeances_a_venir") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val e = arr.optJSONObject(i) ?: continue
          add(
            UpcomingChargeDue(
              title = e.optString("intitule"),
              amountDzd = e.optLongNum("montant"),
              dueDate = e.optString("date_echeance"),
              daysRemaining = e.optIntNullable("jours_restants") ?: 0,
            ),
          )
        }
      }

      FinanceOverview(
        encaisseDzd = pulse.optLongNum("revenu_periode"),
        aEncaisserDzd = pulse.optLongNum("impayes_total"),
        chargesTotalDzd = pulse.optLongNum("charges_periode"),
        resultatNetDzd = pulse.optLongNum("resultat_net_periode"),
        revenuAujourdHuiDzd = pulse.optLongNum("revenu_aujourdhui"),
        revenuSemaineDzd = pulse.optLongNum("revenu_semaine"),
        revenuMoisDzd = pulse.optLongNum("revenu_mois"),
        panierMoyenDzd = pulse.optLongNullable("panier_moyen"),
        seancesCount = pulse.optIntNullable("nb_seances_periode") ?: 0,
        impayesCount = pulse.optIntNullable("impayes_count") ?: 0,
        impayesTotalDzd = pulse.optLongNum("impayes_total"),
        plusAncienImpayeJours = attention.optIntNullable("plus_ancien_impaye_jours") ?: 0,
        calendrier = calendrier,
        evolution = evolution,
        revenusParType = revenusParType,
        chargesParCategorie = chargesParCat,
        echeancesAVenir = echeances,
      )
    }
  }

  suspend fun getChargesList(periodStart: String, periodEnd: String): MindCareResult<List<FinanceChargeRow>> {
    return dbPort.rpcObject(
      "get_charges_list",
      mapOf("p_period_start" to periodStart, "p_period_end" to periodEnd),
    ).map { root ->
      val arr = root?.optJSONArray("lignes") ?: return@map emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val c = arr.optJSONObject(i) ?: continue
          add(
            FinanceChargeRow(
              id = c.optString("id"),
              title = c.optString("intitule"),
              category = c.optString("categorie"),
              amountDzd = c.optLongNum("montant"),
              type = c.optString("type", "ponctuelle"),
              frequency = c.optStr("frequence"),
              dateCharge = c.optString("date_charge"),
            ),
          )
        }
      }
    }
  }

  suspend fun getSessionsPaymentsList(
    periodStart: String,
    periodEnd: String,
    limit: Int = 50,
    offset: Int = 0,
  ): MindCareResult<List<FinanceSessionRow>> {
    return dbPort.rpcObject(
      "get_sessions_payments_list",
      mapOf(
        "p_period_start" to periodStart,
        "p_period_end" to periodEnd,
        "p_limit" to limit,
        "p_offset" to offset,
      ),
    ).map { root ->
      val arr = root?.optJSONArray("lignes") ?: return@map emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val s = arr.optJSONObject(i) ?: continue
          add(
            FinanceSessionRow(
              id = s.optString("id"),
              date = s.optString("date"),
              patientName = s.optString("patient"),
              kind = s.optString("type"),
              amountDzd = s.optLongNum("montant"),
              mode = s.optString("mode"),
              receiptNumber = s.optString("receipt_number"),
              paid = s.optBoolean("paye", false),
            ),
          )
        }
      }
    }
  }

  suspend fun createCharge(
    title: String,
    amountDzd: Long,
    category: String,
    type: String,
    frequency: String?,
    dateCharge: String,
  ): MindCareResult<String?> {
    return dbPort.rpc(
      "create_charge",
      mapOf(
        "p_intitule" to title.trim(),
        "p_montant_dzd" to amountDzd,
        "p_categorie" to category,
        "p_type" to type,
        "p_frequence" to if (type == "recurrente") frequency else null,
        "p_date_charge" to dateCharge,
      ),
    ).map(::extractScalarString)
  }

  suspend fun deactivateCharge(id: String): MindCareResult<Unit> {
    return dbPort.rpc("delete_charge", mapOf("p_id" to id)).map { Unit }
  }

  // ---- Statistiques cliniques & Drilldown ----

  suspend fun getAnalysisOverview(du: String, au: String): MindCareResult<AnalysisOverview?> {
    return dbPort.rpcObject(
      "get_analysis_overview",
      mapOf("p_from" to du, "p_to" to au),
    ).map { root ->
      if (root == null) return@map null
      val pulse = root.optJSONObject("pulse") ?: root
      val comp = root.optJSONObject("comparaison")
      val encaisse = root.optJSONObject("encaisse")
      val charts = root.optJSONObject("charts")
      val couverture = root.optJSONObject("couverture")

      val topDiags = buildList {
        val arr = root.optJSONArray("diagnostics") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val d = arr.optJSONObject(i) ?: continue
          add(d.optString("label") to (d.optIntNullable("total") ?: 0))
        }
      }

      val buckets = buildList {
        val arr = root.optJSONArray("serie") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val s = arr.optJSONObject(i) ?: continue
          add(
            Triple(
              s.optString("cle"),
              s.optIntNullable("seances") ?: 0,
              s.optIntNullable("absences") ?: 0,
            ),
          )
        }
      }

      val statuts = parseCountParts(root.optJSONArray("statuts"))
      val types = parseCountParts(root.optJSONArray("types"))
      val weekdays = parseCountParts(root.optJSONArray("jours_semaine"))
      val hours = parseCountParts(root.optJSONArray("heures"))
      val delays = parseCountParts(root.optJSONArray("delais"))

      val scaleStats = buildList {
        val arr = root.optJSONArray("echelles") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val e = arr.optJSONObject(i) ?: continue
          add(
            AnalysisScaleStat(
              code = e.optString("code"),
              name = e.optString("nom", e.optString("code")),
              count = e.optIntNullable("n") ?: 0,
              patients = e.optIntNullable("patientes") ?: 0,
              bands = parseCountParts(e.optJSONArray("bandes")),
              latestBands = parseCountParts(e.optJSONArray("derniers")),
              repeatedCount = e.optIntNullable("repetes") ?: 0,
            ),
          )
        }
      }

      val ageBands = buildList {
        val arr = charts?.optJSONArray("ages") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val b = arr.optJSONObject(i) ?: continue
          add(
            AnalysisAgeBand(
              band = b.optString("bande"),
              female = b.optIntNullable("f") ?: 0,
              male = b.optIntNullable("m") ?: 0,
              unspecified = b.optIntNullable("nr") ?: 0,
            ),
          )
        }
      }

      val durationBuckets = parseCountParts(charts?.optJSONArray("durees"))
      val durationMedian = charts?.optIntNullable("duree_mediane")

      val continuity = buildList {
        val arr = charts?.optJSONArray("continuite") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val c = arr.optJSONObject(i) ?: continue
          add(
            AnalysisContinuityPoint(
              horizonDays = c.optIntNullable("horizon") ?: 0,
              cohort = c.optIntNullable("cohorte") ?: 0,
              returned = c.optIntNullable("revenus") ?: 0,
              pct = c.optDoubleNullable("pct"),
            ),
          )
        }
      }

      val diagStock = buildList {
        val arr = charts?.optJSONArray("diag_stock") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val d = arr.optJSONObject(i) ?: continue
          add(
            AnalysisDiagStockPoint(
              key = d.optString("cle"),
              active = d.optIntNullable("actifs") ?: 0,
              newlyRecorded = d.optIntNullable("nouveaux") ?: 0,
              resolved = d.optIntNullable("resolus") ?: 0,
            ),
          )
        }
      }

      AnalysisOverview(
        seances = pulse.optIntNullable("seances") ?: 0,
        patientesVues = pulse.optIntNullable("patientes_vues") ?: 0,
        nouveauxPatients = pulse.optIntNullable("nouveaux")
          ?: (pulse.optIntNullable("nouveaux_patients") ?: 0),
        absences = pulse.optIntNullable("absences") ?: 0,
        annulations = pulse.optIntNullable("annulations") ?: 0,
        notesSignees = pulse.optIntNullable("notes_signees") ?: 0,
        notesManquantes = pulse.optIntNullable("notes_manquantes") ?: 0,
        echellesAdministrees = pulse.optIntNullable("echelles")
          ?: (pulse.optIntNullable("echelles_administrees") ?: 0),
        traitementsActifs = pulse.optIntNullable("traitements_actifs") ?: 0,
        patientsTotal = pulse.optIntNullable("patients_total") ?: 0,
        rdvAVenir = pulse.optIntNullable("rdv_a_venir") ?: 0,
        encaisseMontant = encaisse?.optLongNullable("montant"),
        encaissePerimetre = encaisse?.optStr("perimetre"),
        topDiagnostics = topDiags,
        buckets = buckets,
        statuts = statuts,
        types = types,
        retours = pulse.optIntNullable("retours") ?: 0,
        changementsTraitement = pulse.optIntNullable("changements_traitement") ?: 0,
        patientsSuivis = pulse.optIntNullable("patients_suivis") ?: 0,
        rdvNonClotures = pulse.optIntNullable("rdv_non_clotures") ?: 0,
        prevSeances = comp?.optIntNullable("seances") ?: 0,
        prevPatientesVues = comp?.optIntNullable("patientes_vues") ?: 0,
        prevNouveaux = comp?.optIntNullable("nouveaux") ?: 0,
        prevRetours = comp?.optIntNullable("retours") ?: 0,
        prevAbsences = comp?.optIntNullable("absences") ?: 0,
        prevNotesSignees = comp?.optIntNullable("notes_signees") ?: 0,
        firstActivityDate = couverture?.optStr("premiere_activite"),
        lastActivityDate = couverture?.optStr("derniere_activite"),
        weekdays = weekdays,
        hours = hours,
        delays = delays,
        scaleStats = scaleStats,
        ageBands = ageBands,
        durationBuckets = durationBuckets,
        durationMedianMinutes = durationMedian,
        continuityPoints = continuity,
        diagStockPoints = diagStock,
      )
    }
  }

  suspend fun getAnalysisDrilldown(
    kind: String,
    key: String?,
    from: String,
    to: String,
    offset: Int = 0,
    limit: Int = 50,
    grain: String = "jour",
  ): MindCareResult<AnalysisDrilldownResult> {
    return dbPort.rpcObject(
      "get_analysis_drilldown",
      mapOf(
        "p_kind" to kind,
        "p_cle" to key,
        "p_from" to from,
        "p_to" to to,
        "p_offset" to offset,
        "p_limit" to limit,
        "p_grain" to grain,
      ),
    ).map { obj ->
      if (obj == null) return@map AnalysisDrilldownResult(0, emptyList())
      val total = obj.optIntNullable("total") ?: 0
      val arr = obj.optJSONArray("lignes") ?: JSONArray()
      val rows = buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            AnalysisDrilldownRow(
              patientId = r.optString("patient_id"),
              name = r.optString("nom"),
              recordNumber = r.optStr("numero"),
              occurredAt = r.optString("evenement_le"),
              consultationId = r.optStr("consultation_id"),
              appointmentId = r.optStr("rendez_vous_id"),
              value = r.optStr("valeur"),
            ),
          )
        }
      }
      AnalysisDrilldownResult(total = total, rows = rows)
    }
  }

  // ---- Documents médico-légaux & Ordonnances ----

  suspend fun getDocumentReadiness(): MindCareResult<DocumentReadiness> {
    return dbPort.rpcObject("document_readiness").map { obj ->
      if (obj == null) {
        DocumentReadiness(canIssue = false, canPrint = false, missingLabels = emptyList())
      } else {
        val arr = obj.optJSONArray("missing") ?: JSONArray()
        val missing = buildList {
          for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.optStr("label")?.let(::add)
          }
        }
        DocumentReadiness(
          canIssue = obj.optBoolean("canIssue", false),
          canPrint = obj.optBoolean("canPrint", false),
          missingLabels = missing,
        )
      }
    }
  }

  suspend fun listPatientDocuments(patientId: String): MindCareResult<List<ClinicalDocument>> {
    return dbPort.rpc("list_patient_documents", mapOf("p_patient_id" to patientId)).map(::parseDocumentArray)
  }

  suspend fun listDocuments(
    query: String? = null,
    docType: String? = null,
    status: String? = null,
    limit: Int = 30,
    offset: Int = 0,
  ): MindCareResult<List<ClinicalDocument>> {
    return dbPort.rpc(
      "list_documents",
      mapOf(
        "p_query" to query?.trim()?.takeIf { it.isNotEmpty() },
        "p_type" to docType,
        "p_status" to status,
        "p_limit" to limit,
        "p_offset" to offset,
      ),
    ).map(::parseDocumentArray)
  }

  suspend fun getDocument(documentId: String): MindCareResult<ClinicalDocument?> {
    return dbPort.rpcObject("get_document", mapOf("p_id" to documentId)).map { obj ->
      obj?.let(::parseDocumentRow)
    }
  }

  suspend fun numberInFrenchWords(n: Int): MindCareResult<String> {
    return dbPort.rpc("nombre_en_lettres", mapOf("p_n" to n)).map { arr ->
      extractScalarString(arr) ?: n.toString()
    }
  }

  suspend fun issueDocument(
    patientId: String,
    docType: String,
    variables: Map<String, Any>,
    consultationId: String? = null,
  ): MindCareResult<String?> {
    val jsonVars = JSONObject().apply {
      variables.forEach { (k, v) -> put(k, v) }
    }
    return dbPort.rpc(
      "issue_document",
      mapOf(
        "p_patient_id" to patientId,
        "p_doc_type" to docType,
        "p_variables" to jsonVars.toString(),
        "p_consultation_id" to consultationId,
      ),
    ).map(::extractScalarString)
  }

  suspend fun markDocumentPrinted(documentId: String): MindCareResult<Unit> {
    return dbPort.rpc("mark_document_printed", mapOf("p_id" to documentId)).map { Unit }
  }

  suspend fun voidDocument(documentId: String, reason: String): MindCareResult<Unit> {
    return dbPort.rpc(
      "void_document",
      mapOf("p_id" to documentId, "p_reason" to reason.trim()),
    ).map { Unit }
  }

  // ---- Brouillons éditables & Révisions (Parité Bureau) ----

  suspend fun listDocumentDrafts(
    patientId: String? = null,
    archived: Boolean = false,
  ): MindCareResult<List<EditableDocumentDraft>> {
    return dbPort.rpc(
      "list_editable_document_drafts",
      mapOf("p_patient_id" to patientId, "p_archived" to archived),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          arr.optJSONObject(i)?.let { add(parseDraftRow(it)) }
        }
      }
    }
  }

  suspend fun createDocumentDraft(
    patientId: String,
    kind: String,
    variables: Map<String, String> = emptyMap(),
  ): MindCareResult<EditableDocumentDraft?> {
    val varsObj = JSONObject().apply { variables.forEach { (k, v) -> put(k, v) } }
    return dbPort.rpcObject(
      "create_editable_document_draft",
      mapOf(
        "p_patient_id" to patientId,
        "p_type" to kind,
        "p_variables" to varsObj.toString(),
      ),
    ).map { it?.let(::parseDraftRow) }
  }

  suspend fun saveDocumentDraft(
    draft: EditableDocumentDraft,
    bodyText: String,
    variables: Map<String, String>,
    documentDate: String,
  ): MindCareResult<EditableDocumentDraft?> {
    val varsObj = JSONObject().apply { variables.forEach { (k, v) -> put(k, v) } }
    val contentObj = JSONObject()
      .put("type", "doc")
      .put(
        "content",
        JSONArray().put(
          JSONObject()
            .put("type", "paragraph")
            .put(
              "content",
              JSONArray().put(JSONObject().put("type", "text").put("text", bodyText)),
            ),
        ),
      )
    return dbPort.rpcObject(
      "save_editable_document_draft",
      mapOf(
        "p_id" to draft.id,
        "p_revision" to draft.revision,
        "p_content" to contentObj.toString(),
        "p_variables" to varsObj.toString(),
        "p_date" to documentDate,
      ),
    ).map { it?.let(::parseDraftRow) }
  }

  suspend fun previewDocumentDraft(draftId: String, revision: Int): MindCareResult<EditableDraftPreview?> {
    return dbPort.rpcObject(
      "preview_editable_document_draft",
      mapOf("p_id" to draftId, "p_revision" to revision),
    ).map { obj ->
      if (obj == null) return@map null
      val readiness = obj.optJSONObject("readiness")
      val reasonsArr = readiness?.optJSONArray("reasons") ?: JSONArray()
      val reasons = buildList {
        for (i in 0 until reasonsArr.length()) {
          reasonsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
        }
      }
      EditableDraftPreview(
        draftId = obj.optString("draftId", obj.optString("id", draftId)),
        revision = obj.optInt("revision", revision),
        contentHash = obj.optString("contentHash"),
        identityVersion = obj.optString("identityVersion"),
        html = obj.optString("html"),
        canIssue = readiness?.optBoolean("canIssue", true) ?: true,
        reasons = reasons,
      )
    }
  }

  suspend fun issueDocumentDraft(preview: EditableDraftPreview): MindCareResult<String?> {
    val manifest = JSONObject()
      .put("rendererVersion", "1")
      .put("contentHash", preview.contentHash)
      .put("revision", preview.revision)
      .put(
        "pages",
        JSONArray().put(
          JSONArray().put(
            JSONObject()
              .put("path", JSONArray().put(0))
              .put("from", 0)
              .put("to", 1),
          ),
        ),
      )
    return dbPort.rpcObject(
      "issue_editable_document_draft",
      mapOf(
        "p_id" to preview.draftId,
        "p_revision" to preview.revision,
        "p_content_hash" to preview.contentHash,
        "p_identity_version" to preview.identityVersion,
        "p_manifest" to manifest.toString(),
      ),
    ).map { obj -> obj?.optStr("documentId") ?: obj?.optStr("document_id") }
  }

  suspend fun duplicateDocumentDraft(draftId: String): MindCareResult<EditableDocumentDraft?> {
    return dbPort.rpcObject("duplicate_editable_document_draft", mapOf("p_id" to draftId))
      .map { it?.let(::parseDraftRow) }
  }

  suspend fun archiveDocumentDraft(draftId: String, archived: Boolean = true): MindCareResult<Unit> {
    return dbPort.rpc("archive_editable_document_draft", mapOf("p_id" to draftId, "p_archived" to archived))
      .map { Unit }
  }

  suspend fun reviseIssuedDocument(documentId: String): MindCareResult<EditableDocumentDraft?> {
    return dbPort.rpcObject("revise_issued_document", mapOf("p_id" to documentId))
      .map { it?.let(::parseDraftRow) }
  }

  private fun parseDraftRow(row: JSONObject): EditableDocumentDraft {
    val varsObj = row.optJSONObject("variables") ?: JSONObject()
    val varsMap = buildMap {
      val keys = varsObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        put(k, varsObj.optString(k))
      }
    }
    val contentObj = row.optJSONObject("content")
    val bodyText = extractPlainTextFromDoc(contentObj)
    return EditableDocumentDraft(
      id = row.optString("id"),
      patientId = row.optString("patientId", row.optString("patient_id")),
      patientName = row.optString("patientName", row.optString("patient_name", "Patient")),
      kind = row.optString("kind", "certificat_medical"),
      title = row.optString("title", "Document"),
      documentDate = row.optString("documentDate", row.optString("document_date")),
      revision = row.optInt("revision", 1),
      variables = varsMap,
      bodyText = bodyText,
      issuedDocumentId = row.optStr("issuedDocumentId") ?: row.optStr("issued_document_id"),
      archivedAt = row.optStr("archivedAt") ?: row.optStr("archived_at"),
    )
  }

  private fun extractPlainTextFromDoc(node: JSONObject?): String {
    if (node == null) return ""
    val sb = StringBuilder()
    fun walk(n: JSONObject) {
      if (n.optString("type") == "medication") {
        val attrs = n.optJSONObject("attrs") ?: JSONObject()
        val des = attrs.optString("designation").trim()
        val strength = attrs.optString("strength").trim()
        val pos = attrs.optString("posology").trim()
        val freq = attrs.optString("frequency").trim()
        val dur = attrs.optString("duration").trim()
        val instr = attrs.optString("instructions").trim()
        val line = listOf(des, strength, pos, freq, dur, instr)
          .filter { it.isNotBlank() }
          .joinToString(" • ")
        if (line.isNotBlank()) {
          sb.append("• ").append(line).append('\n')
        }
        return
      }
      val t = n.optStr("text")
      if (!t.isNullOrEmpty()) sb.append(t)
      val arr = n.optJSONArray("content")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          arr.optJSONObject(i)?.let { walk(it) }
        }
        if ((n.optString("type") == "paragraph" || n.optString("type") == "listItem") &&
          sb.isNotEmpty() && !sb.endsWith("\n")
        ) {
          sb.append('\n')
        }
      }
    }
    walk(node)
    return sb.toString().trim()
  }

  private fun parseDocumentArray(arr: JSONArray): List<ClinicalDocument> = buildList {
    for (i in 0 until arr.length()) {
      arr.optJSONObject(i)?.let { add(parseDocumentRow(it)) }
    }
  }

  private fun parseDocumentRow(row: JSONObject): ClinicalDocument = ClinicalDocument(
    id = row.optString("document_id"),
    docType = row.optString("doc_type"),
    docNumber = row.optString("doc_number"),
    renderedHtml = row.optStr("rendered_html"),
    issuedAt = row.optString("issued_at"),
    printedCount = row.optIntNullable("printed_count") ?: 0,
    consultationId = row.optStr("consultation_id"),
    patientId = row.optStr("patient_id"),
    patientFirstName = row.optStr("patient_first_name"),
    patientLastName = row.optStr("patient_last_name"),
    recordNumber = row.optStr("record_number"),
    practitionerName = row.optStr("practitioner_name"),
    status = row.optString("status", "issued"),
    voidReason = row.optStr("void_reason"),
  )

  private fun parseBreakdown(arr: JSONArray?): List<FinanceBreakdownPart> {
    if (arr == null) return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          FinanceBreakdownPart(
            key = o.optString("cle"),
            label = o.optString("libelle"),
            amountDzd = o.optLongNum("montant"),
            pct = o.optDoubleNullable("part_pct") ?: 0.0,
          ),
        )
      }
    }
  }

  private fun parseCountParts(arr: JSONArray?): List<Pair<String, Int>> {
    if (arr == null) return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(o.optString("cle") to (o.optIntNullable("n") ?: 0))
      }
    }
  }
}
