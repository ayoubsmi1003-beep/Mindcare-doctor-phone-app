package com.example.data.repository

import com.example.data.network.DbPort
import com.example.data.network.MindCareError
import com.example.data.network.MindCareErrorCode
import com.example.data.network.MindCareResult
import com.example.data.network.map
import com.example.domain.model.AdverseEvent
import com.example.domain.model.AllergyEvent
import com.example.domain.model.AppointmentSummary
import com.example.domain.model.ClinicalMeasurement
import com.example.domain.model.ConsultationSummary
import com.example.domain.model.CreatePatientInput
import com.example.domain.model.Diagnosis
import com.example.domain.model.EmergencyContact
import com.example.domain.model.MedicationCatalogItem
import com.example.domain.model.MedicationVariant
import com.example.domain.model.MedicationWorkload
import com.example.domain.model.MedicationWorkloadFilter
import com.example.domain.model.MedicationWorkloadRow
import com.example.domain.model.MedicationWorkloadSummary
import com.example.domain.model.PatientChanges
import com.example.domain.model.PatientListItem
import com.example.domain.model.PatientWorkspace
import com.example.domain.model.ScaleAdministration
import com.example.domain.model.ScaleDefinition
import com.example.domain.model.ScaleQuestion
import com.example.domain.model.ScaleQuestionOption
import com.example.domain.model.ScaleSummary
import com.example.domain.model.SimilarPatientCandidate
import com.example.domain.model.TimelineEvent
import com.example.domain.model.TreatmentItem
import com.example.domain.model.WorkloadMed
import org.json.JSONArray
import org.json.JSONObject

data class ScaleScorePreview(
  val total: Int,
  val interpretation: String,
  val alertMessages: List<String>,
)

data class MedicationSearchResultPage(
  val rows: List<MedicationCatalogItem>,
  val total: Int,
)

class PatientsAndClinicalRepository(
  private val dbPort: DbPort,
) {
  suspend fun searchPatients(
    query: String? = null,
    limit: Int = 50,
    offset: Int = 0,
  ): MindCareResult<List<PatientListItem>> {
    return dbPort.rpc(
      "search_patients",
      mapOf(
        "p_query" to query?.trim()?.takeIf { it.isNotEmpty() },
        "p_limit" to limit.coerceIn(1, 100),
        "p_offset" to offset.coerceAtLeast(0),
      ),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val row = arr.optJSONObject(i) ?: continue
          add(
            PatientListItem(
              id = row.optString("id"),
              recordNumber = row.optString("record_number"),
              firstName = row.optString("first_name"),
              lastName = row.optString("last_name"),
              birthDate = row.optStr("birth_date"),
              age = row.optIntNullable("age"),
              phone = row.optString("phone"),
              isActive = row.optBoolean("is_active", true),
            ),
          )
        }
      }
    }
  }

  suspend fun findSimilarPatients(
    firstName: String?,
    lastName: String?,
    phone: String?,
    birthDate: String?,
    limit: Int = 8,
  ): MindCareResult<List<SimilarPatientCandidate>> {
    return dbPort.rpc(
      "find_similar_patients",
      mapOf(
        "p_prenom" to firstName?.trim()?.takeIf { it.isNotEmpty() },
        "p_nom" to lastName?.trim()?.takeIf { it.isNotEmpty() },
        "p_telephone" to phone?.trim()?.takeIf { it.isNotEmpty() },
        "p_naissance" to birthDate?.trim()?.takeIf { it.isNotEmpty() },
        "p_limit" to limit,
      ),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val row = arr.optJSONObject(i) ?: continue
          add(
            SimilarPatientCandidate(
              id = row.optString("id"),
              recordNumber = row.optString("record_number"),
              firstName = row.optString("first_name"),
              lastName = row.optString("last_name"),
              birthDate = row.optStr("birth_date"),
              phone = row.optString("phone"),
              score = row.optDoubleNullable("score") ?: 0.0,
              reasonName = row.optBoolean("motif_nom", false),
              reasonPhone = row.optBoolean("motif_telephone", false),
              reasonBirth = row.optBoolean("motif_naissance", false),
            ),
          )
        }
      }
    }
  }

  suspend fun createPatient(input: CreatePatientInput): MindCareResult<String> {
    val payload = JSONObject().apply {
      put("first_name", input.firstName.trim())
      put("last_name", input.lastName.trim())
      put("phone", input.phone.trim())
      input.birthDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("birth_date", it) }
      input.sex?.trim()?.takeIf { it.isNotEmpty() }?.let { put("sex", it) }
      input.maritalStatus?.trim()?.takeIf { it.isNotEmpty() }?.let { put("marital_status", it) }
      input.phoneAlt?.trim()?.takeIf { it.isNotEmpty() }?.let { put("phone_alt", it) }
      input.address?.trim()?.takeIf { it.isNotEmpty() }?.let { put("address", it) }
      input.notesAdmin?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes_admin", it) }
    }
    return when (val res = dbPort.rpc("create_patient", mapOf("p_charge" to payload.toString()))) {
      is MindCareResult.Err -> res
      is MindCareResult.Ok -> {
        val id = extractScalarString(res.data)
        if (id == null) {
          MindCareResult.Err(MindCareError(MindCareErrorCode.Interdit, "Création refusée par le cabinet."))
        } else {
          MindCareResult.Ok(id)
        }
      }
    }
  }

  suspend fun updatePatient(patientId: String, changes: PatientChanges): MindCareResult<Boolean> {
    val doc = JSONObject()
    changes.firstName?.let { doc.put("first_name", it.trim()) }
    changes.lastName?.let { doc.put("last_name", it.trim()) }
    changes.phone?.let { doc.put("phone", it.trim()) }
    changes.birthDate?.let { doc.put("birth_date", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.sex?.let { doc.put("sex", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.phoneAlt?.let { doc.put("phone_alt", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.address?.let { doc.put("address", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.idDocumentNumber?.let { doc.put("id_document_number", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.idDocumentIssuer?.let { doc.put("id_document_issuer", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.notesAdmin?.let { doc.put("notes_admin", it.trim().ifEmpty { JSONObject.NULL }) }
    changes.maritalStatus?.let { doc.put("marital_status", it.trim().ifEmpty { JSONObject.NULL }) }
    if (doc.length() == 0) return MindCareResult.Ok(false)

    return dbPort.rpc(
      "update_patient",
      mapOf("p_id" to patientId, "p_changes" to doc.toString()),
    ).map { arr -> arr.length() > 0 && !arr.isNull(0) }
  }

  suspend fun getPatientWorkspace(patientId: String): MindCareResult<PatientWorkspace?> {
    return dbPort.rpcObject("get_patient_workspace", mapOf("p_id" to patientId)).map { root ->
      if (root == null) return@map null
      val ident = root.optJSONObject("identite") ?: return@map null
      val contact = root.optJSONObject("contact") ?: JSONObject()
      val identification = root.optJSONObject("identification") ?: JSONObject()
      val admin = root.optJSONObject("admin") ?: JSONObject()
      val clinique = root.optJSONObject("clinique")
      val treatmentsV2 = root.optJSONObject("traitements_v2")
      val agenda = root.optJSONObject("agenda") ?: JSONObject()
      val documents = root.optJSONObject("documents") ?: JSONObject()

      val ecObj = contact.optJSONObject("emergency_contact")
      val ec = ecObj?.let {
        val n = it.optStr("name")
        val r = it.optStr("relation")
        val p = it.optStr("phone")
        if (n == null && r == null && p == null) null else EmergencyContact(n, r, p)
      }

      val diagnostics = clinique?.optJSONArray("diagnostics")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            val d = arr.optJSONObject(i) ?: continue
            add(
              Diagnosis(
                id = d.optString("id"),
                codeSystem = d.optString("code_system", "ICD-10"),
                code = d.optStr("code"),
                label = d.optString("label"),
                isPrimary = d.optBoolean("is_primary", false),
                onsetDate = d.optStr("onset_date"),
                resolvedAt = d.optStr("resolved_at"),
              ),
            )
          }
        }
      }

      val scales = clinique?.optJSONArray("echelles")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val last = s.optJSONObject("dernier") ?: continue
            val prev = s.optJSONObject("precedent")
            add(
              ScaleSummary(
                scaleCode = s.optString("scale_code"),
                scaleName = s.optString("scale_name"),
                lastScore = last.optDoubleNullable("score"),
                lastDate = last.optString("date"),
                lastInterpretation = last.optStr("interpretation"),
                previousScore = prev?.optDoubleNullable("score"),
                delta = s.optDoubleNullable("delta"),
              ),
            )
          }
        }
      }

      val lastConsult = clinique?.optJSONObject("derniere_consultation")?.let { c ->
        ConsultationSummary(
          id = c.optString("id"),
          startedAt = c.optString("started_at"),
          endedAt = c.optStr("ended_at"),
          status = c.optString("status"),
          kind = c.optStr("kind"),
          practitionerName = c.optStr("practitioner_name"),
        )
      }

      val activeTr = treatmentsV2?.optJSONArray("actifs")?.let(::parseTreatmentList)
      val pausedTr = treatmentsV2?.optJSONArray("en_pause")?.let(::parseTreatmentList)
      val stoppedTr = treatmentsV2?.optJSONArray("arretes_recents")?.let(::parseTreatmentList)

      val todayAppts = root.optJSONArray("rendez_vous_du_jour")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { add(parseAppointmentSummary(it)) }
          }
        }
      } ?: emptyList()

      PatientWorkspace(
        id = ident.optString("id"),
        recordNumber = ident.optString("record_number"),
        firstName = ident.optString("first_name"),
        lastName = ident.optString("last_name"),
        birthDate = ident.optStr("birth_date"),
        age = ident.optIntNullable("age"),
        sex = ident.optStr("sex"),
        maritalStatus = ident.optStr("marital_status"),
        isActive = ident.optBoolean("is_active", true),
        phone = contact.optString("phone"),
        phoneAlt = contact.optStr("phone_alt"),
        address = contact.optStr("address"),
        emergencyContact = ec,
        idDocumentNumber = identification.optStr("id_document_number"),
        idDocumentIssuer = identification.optStr("id_document_issuer"),
        notesAdmin = admin.optStr("notes_admin"),
        diagnostics = diagnostics,
        scales = scales,
        lastConsultation = lastConsult,
        consultationCount = clinique?.optIntNullable("nombre_consultations"),
        activeTreatments = activeTr,
        pausedTreatments = pausedTr,
        stoppedTreatments = stoppedTr,
        nextAppointment = agenda.optJSONObject("prochain_rendez_vous")?.let(::parseAppointmentSummary),
        lastAppointment = agenda.optJSONObject("dernier_rendez_vous")?.let(::parseAppointmentSummary),
        appointmentCount = agenda.optIntNullable("nombre_rendez_vous") ?: 0,
        documentCount = documents.optIntNullable("nombre") ?: 0,
        todayAppointments = todayAppts,
      )
    }
  }

  suspend fun listPatientTimeline(
    patientId: String,
    beforeAt: String? = null,
    beforeId: String? = null,
    limit: Int = 30,
  ): MindCareResult<List<TimelineEvent>> {
    return dbPort.rpc(
      "list_patient_timeline",
      mapOf(
        "p_id" to patientId,
        "p_before_at" to beforeAt,
        "p_before_id" to beforeId,
        "p_limit" to limit.coerceIn(1, 50),
      ),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            TimelineEvent(
              occurredAt = r.optString("occurred_at"),
              eventId = r.optString("event_id"),
              eventType = r.optString("event_type"),
              labelKey = r.optString("label_key"),
              practitionerName = r.optStr("practitioner_name"),
              detail = r.optStr("detail"),
            ),
          )
        }
      }
    }
  }

  // ---- Diagnostics ----

  suspend fun recordDiagnosis(
    patientId: String,
    label: String,
    codeSystem: String = "ICD-10",
    code: String? = null,
    isPrimary: Boolean = false,
    onsetDate: String? = null,
  ): MindCareResult<String> {
    return when (
      val res = dbPort.rpc(
        "record_diagnosis",
        mapOf(
          "p_patient_id" to patientId,
          "p_label" to label.trim(),
          "p_code_system" to codeSystem,
          "p_code" to code?.trim()?.takeIf { it.isNotEmpty() },
          "p_is_primary" to isPrimary,
          "p_onset_date" to onsetDate?.trim()?.takeIf { it.isNotEmpty() },
        ),
      )
    ) {
      is MindCareResult.Err -> res
      is MindCareResult.Ok -> {
        val id = extractScalarString(res.data)
        if (id == null) {
          MindCareResult.Err(MindCareError(MindCareErrorCode.Interdit, "Action non autorisée."))
        } else {
          MindCareResult.Ok(id)
        }
      }
    }
  }

  suspend fun resolveDiagnosis(diagnosisId: String, resolvedAt: String? = null): MindCareResult<Boolean> {
    return dbPort.rpc(
      "resolve_diagnosis",
      mapOf("p_id" to diagnosisId, "p_resolved_at" to resolvedAt),
    ).map { arr -> arr.length() > 0 && !arr.isNull(0) }
  }

  // ---- Échelles cliniques ----

  suspend fun listScales(): MindCareResult<List<ScaleDefinition>> {
    return dbPort.rpc("list_scales").map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          val scoring = r.optJSONObject("scoring")
          val itemsArr = r.optJSONArray("items") ?: JSONArray()
          val questions = buildList {
            for (j in 0 until itemsArr.length()) {
              val item = itemsArr.optJSONObject(j) ?: continue
              val optsArr = item.optJSONArray("options") ?: JSONArray()
              val options = buildList {
                for (k in 0 until optsArr.length()) {
                  val opt = optsArr.optJSONObject(k) ?: continue
                  add(
                    ScaleQuestionOption(
                      label = opt.optString("libelle"),
                      score = opt.optInt("valeur"),
                    ),
                  )
                }
              }
              add(
                ScaleQuestion(
                  id = item.optString("id"),
                  text = item.optString("texte"),
                  options = options,
                ),
              )
            }
          }
          add(
            ScaleDefinition(
              code = r.optString("code"),
              name = r.optString("name_fr", r.optString("code")),
              description = scoring?.optStr("consigne"),
              maxScore = scoring?.optIntNullable("max"),
              questions = questions,
            ),
          )
        }
      }
    }
  }

  suspend fun previewScaleScore(
    scaleCode: String,
    responses: Map<String, Int>,
  ): MindCareResult<ScaleScorePreview?> {
    val jsonResp = JSONObject().apply {
      responses.forEach { (k, v) -> put(k, v) }
    }
    return dbPort.rpcObject(
      "preview_scale_score",
      mapOf("p_code" to scaleCode, "p_responses" to jsonResp.toString()),
    ).map { obj ->
      obj?.let {
        val alertesArr = it.optJSONArray("alertes") ?: JSONArray()
        val alertes = buildList {
          for (i in 0 until alertesArr.length()) {
            val a = alertesArr.optJSONObject(i) ?: continue
            a.optStr("message")?.let(::add)
          }
        }
        ScaleScorePreview(
          total = it.optInt("total", 0),
          interpretation = it.optString("interpretation", ""),
          alertMessages = alertes,
        )
      }
    }
  }

  suspend fun recordScaleAdministration(
    patientId: String,
    scaleCode: String,
    responses: Map<String, Int>,
    consultationId: String? = null,
  ): MindCareResult<ScaleAdministration?> {
    val jsonResp = JSONObject().apply {
      responses.forEach { (k, v) -> put(k, v) }
    }
    return dbPort.rpcObject(
      "record_scale_administration",
      mapOf(
        "p_patient_id" to patientId,
        "p_consultation_id" to consultationId,
        "p_scale_code" to scaleCode,
        "p_responses" to jsonResp.toString(),
      ),
    ).map { row -> row?.let(::parseScaleAdministration) }
  }

  suspend fun getScaleHistory(
    patientId: String,
    scaleCode: String? = null,
  ): MindCareResult<List<ScaleAdministration>> {
    return dbPort.rpc(
      "get_scale_history",
      mapOf("p_patient_id" to patientId, "p_scale_code" to scaleCode),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val row = arr.optJSONObject(i) ?: continue
          add(parseScaleAdministration(row))
        }
      }
    }
  }

  // ---- Traitements & Catalogue Médicaments ----

  suspend fun searchMedicationsPage(
    query: String,
    limit: Int = 30,
    offset: Int = 0,
  ): MindCareResult<MedicationSearchResultPage> {
    val q = query.trim()
    if (q.isEmpty()) return MindCareResult.Ok(MedicationSearchResultPage(emptyList(), 0))
    return dbPort.rpc(
      "search_medications_page",
      mapOf("p_query" to q, "p_limit" to limit.coerceIn(1, 100), "p_offset" to offset.coerceAtLeast(0)),
    ).map { arr ->
      var total = 0
      val items = buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          if (i == 0) total = r.optIntNullable("total_count") ?: 0
          add(
            MedicationCatalogItem(
              id = r.optString("id"),
              rawName = r.optString("raw_name"),
              inn = r.optString("inn"),
              brandName = r.optStr("brand_name"),
              form = r.optStr("form"),
              strength = r.optStr("strength"),
            ),
          )
        }
      }
      MedicationSearchResultPage(rows = items, total = total)
    }
  }

  suspend fun getMedicationVariants(medicationId: String): MindCareResult<List<MedicationVariant>> {
    return dbPort.rpc("get_medication_variants", mapOf("p_medication_id" to medicationId)).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            MedicationVariant(
              id = r.optString("id"),
              rawName = r.optString("raw_name"),
              inn = r.optString("inn"),
              brandName = r.optStr("brand_name"),
              form = r.optStr("form"),
              strength = r.optStr("strength"),
            ),
          )
        }
      }
    }
  }

  suspend fun getMedicationWorkload(
    query: String,
    limit: Int = 30,
    offset: Int = 0,
    filter: MedicationWorkloadFilter = MedicationWorkloadFilter.Tout,
  ): MindCareResult<MedicationWorkload> {
    return dbPort.rpcObject(
      "list_medication_workload",
      mapOf(
        "p_query" to query.trim(),
        "p_limit" to limit.coerceIn(1, 100),
        "p_offset" to offset.coerceAtLeast(0),
        "p_attention" to filter.rpcValue,
      ),
    ).map { root ->
      if (root == null) {
        return@map MedicationWorkload(
          rows = emptyList(),
          total = 0,
          resume = MedicationWorkloadSummary(0, 0, 0, 0),
          restricted = true,
        )
      }
      val resumeObj = root.optJSONObject("resume") ?: JSONObject()
      val summary = MedicationWorkloadSummary(
        patients = resumeObj.optIntNullable("patients") ?: 0,
        actifs = resumeObj.optIntNullable("actifs") ?: 0,
        revue = resumeObj.optIntNullable("revue") ?: 0,
        changements = resumeObj.optIntNullable("changements") ?: 0,
      )
      val rowsArr = root.optJSONArray("rows") ?: JSONArray()
      val rows = buildList {
        for (i in 0 until rowsArr.length()) {
          val r = rowsArr.optJSONObject(i) ?: continue
          val medsArr = r.optJSONArray("meds") ?: JSONArray()
          val meds = buildList {
            for (j in 0 until medsArr.length()) {
              val m = medsArr.optJSONObject(j) ?: continue
              add(
                WorkloadMed(
                  treatmentId = m.optString("treatment_id"),
                  medicationName = m.optString("medication_name"),
                  dose = m.optStr("dose"),
                  doseUnit = m.optStr("dose_unit"),
                  frequency = m.optStr("frequency"),
                  startDate = m.optString("start_date"),
                  endDate = m.optStr("end_date"),
                  status = m.optString("status", "active"),
                  updatedAt = m.optString("updated_at"),
                ),
              )
            }
          }
          add(
            MedicationWorkloadRow(
              patientId = r.optString("patient_id"),
              firstName = r.optString("first_name"),
              lastName = r.optString("last_name"),
              recordNumber = r.optString("record_number"),
              activeCount = r.optIntNullable("active_count") ?: 0,
              hasMissingPosology = r.optBoolean("has_missing_posology", false),
              hasOverdueEndDate = r.optBoolean("has_overdue_end_date", false),
              nextEndDate = r.optStr("next_end_date"),
              lastConsultationAt = r.optStr("last_consultation_at"),
              nextAppointmentAt = r.optStr("next_appointment_at"),
              meds = meds,
            ),
          )
        }
      }
      MedicationWorkload(
        rows = rows,
        total = root.optIntNullable("total") ?: rows.size,
        resume = summary,
        restricted = false,
      )
    }
  }

  suspend fun startTreatment(
    patientId: String,
    medicationId: String,
    dose: String?,
    doseUnit: String?,
    frequency: String?,
    timing: List<String>?,
    instructions: String?,
    startDate: String?,
    endDate: String?,
    consultationId: String? = null,
  ): MindCareResult<TreatmentItem?> {
    val timingJson = timing?.takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() }
    return dbPort.rpcObject(
      "start_treatment",
      mapOf(
        "p_patient_id" to patientId,
        "p_medication_id" to medicationId,
        "p_dose" to dose?.trim()?.takeIf { it.isNotEmpty() },
        "p_dose_unit" to doseUnit?.trim()?.takeIf { it.isNotEmpty() },
        "p_frequency" to frequency?.trim()?.takeIf { it.isNotEmpty() },
        "p_timing" to timingJson,
        "p_instructions" to instructions?.trim()?.takeIf { it.isNotEmpty() },
        "p_start_date" to startDate?.trim()?.takeIf { it.isNotEmpty() },
        "p_end_date" to endDate?.trim()?.takeIf { it.isNotEmpty() },
        "p_consultation_id" to consultationId,
      ),
    ).map { row -> row?.let(::parseTreatmentRow) }
  }

  suspend fun pauseTreatment(
    treatmentId: String,
    expectedVersion: Int,
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "pause_treatment",
      mapOf(
        "p_treatment_id" to treatmentId,
        "p_expected_version" to expectedVersion,
        "p_consultation_id" to consultationId,
      ),
    ).map { Unit }
  }

  suspend fun resumeTreatment(
    treatmentId: String,
    expectedVersion: Int,
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "resume_treatment",
      mapOf(
        "p_treatment_id" to treatmentId,
        "p_expected_version" to expectedVersion,
        "p_consultation_id" to consultationId,
      ),
    ).map { Unit }
  }

  suspend fun stopTreatment(
    treatmentId: String,
    expectedVersion: Int,
    reason: String,
    notes: String? = null,
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "stop_treatment",
      mapOf(
        "p_treatment_id" to treatmentId,
        "p_expected_version" to expectedVersion,
        "p_reason" to reason,
        "p_consultation_id" to consultationId,
        "p_notes" to notes?.trim()?.takeIf { it.isNotEmpty() },
      ),
    ).map { Unit }
  }

  suspend fun renewTreatment(
    treatmentId: String,
    expectedVersion: Int,
    endDate: String?,
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "renew_treatment",
      mapOf(
        "p_treatment_id" to treatmentId,
        "p_expected_version" to expectedVersion,
        "p_end_date" to endDate?.trim()?.takeIf { it.isNotEmpty() },
        "p_consultation_id" to consultationId,
      ),
    ).map { Unit }
  }

  // ---- Allergies, Effets indésirables & Mesures ----

  suspend fun listAllergies(patientId: String): MindCareResult<List<AllergyEvent>> {
    return dbPort.rpc("list_patient_allergies", mapOf("p_id" to patientId)).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            AllergyEvent(
              id = r.optString("id"),
              substance = r.optString("substance"),
              severity = r.optStr("severity"),
              reaction = r.optStr("reaction"),
              recordedAt = r.optString("recorded_at"),
            ),
          )
        }
      }
    }
  }

  suspend fun recordAllergy(
    patientId: String,
    substance: String,
    reaction: String?,
    severity: String?,
    eventKind: String = "noted",
    notes: String? = null,
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "record_patient_allergy",
      mapOf(
        "p_patient_id" to patientId,
        "p_substance" to substance.trim(),
        "p_reaction" to reaction?.trim()?.takeIf { it.isNotEmpty() },
        "p_severity" to severity?.takeIf { it.isNotBlank() },
        "p_event_kind" to eventKind,
        "p_notes" to notes?.trim()?.takeIf { it.isNotEmpty() },
        "p_consultation_id" to consultationId,
      ),
    ).map { Unit }
  }

  suspend fun listAdverseEvents(patientId: String): MindCareResult<List<AdverseEvent>> {
    return dbPort.rpc("list_patient_adverse_events", mapOf("p_id" to patientId, "p_limit" to 100)).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            AdverseEvent(
              id = r.optString("id"),
              medicationName = r.optStr("description"),
              symptom = r.optString("symptom"),
              severity = r.optStr("severity"),
              recordedAt = r.optString("recorded_at"),
            ),
          )
        }
      }
    }
  }

  suspend fun recordAdverseEvent(
    patientId: String,
    symptom: String,
    severity: String,
    treatmentId: String? = null,
    description: String? = null,
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "record_adverse_event",
      mapOf(
        "p_patient_id" to patientId,
        "p_symptom" to symptom.trim(),
        "p_severity" to severity,
        "p_treatment_id" to treatmentId,
        "p_onset_date" to null,
        "p_resolved_date" to null,
        "p_action_taken" to null,
        "p_description" to description?.trim()?.takeIf { it.isNotEmpty() },
        "p_consultation_id" to consultationId,
      ),
    ).map { Unit }
  }

  suspend fun listMeasurements(patientId: String, kind: String? = null): MindCareResult<List<ClinicalMeasurement>> {
    return dbPort.rpc(
      "list_patient_measurements",
      mapOf("p_id" to patientId, "p_kind" to kind, "p_limit" to 200),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            ClinicalMeasurement(
              id = r.optString("id"),
              kind = r.optString("kind"),
              value = r.optString("value"),
              unit = r.optStr("unit"),
              measuredAt = r.optString("measured_at"),
            ),
          )
        }
      }
    }
  }

  suspend fun recordMeasurement(
    patientId: String,
    kind: String,
    value: Double,
    unit: String,
    measuredAtIso: String,
    source: String = "consultation",
    consultationId: String? = null,
  ): MindCareResult<Unit> {
    return dbPort.rpc(
      "record_measurement",
      mapOf(
        "p_patient_id" to patientId,
        "p_kind" to kind.trim(),
        "p_value" to value,
        "p_unit" to unit.trim(),
        "p_measured_at" to measuredAtIso,
        "p_source" to source,
        "p_reference_low" to null,
        "p_reference_high" to null,
        "p_notes" to null,
        "p_consultation_id" to consultationId,
      ),
    ).map { Unit }
  }

  private fun parseScaleAdministration(row: JSONObject): ScaleAdministration = ScaleAdministration(
    id = row.optString("id"),
    scaleCode = row.optString("scale_code"),
    scaleName = row.optString("scale_name"),
    score = row.optDoubleNullable("total"),
    interpretation = row.optStr("interpretation"),
    administeredAt = row.optString("administered_at"),
  )

  private fun parseTreatmentList(arr: JSONArray): List<TreatmentItem> = buildList {
    for (i in 0 until arr.length()) {
      arr.optJSONObject(i)?.let { add(parseTreatmentRow(it)) }
    }
  }

  private fun parseTreatmentRow(r: JSONObject): TreatmentItem {
    val timing = r.optJSONArray("timing")?.toStringList() ?: emptyList()
    return TreatmentItem(
      id = r.optString("id"),
      status = r.optString("status", "active"),
      dose = r.optStr("dose"),
      doseUnit = r.optStr("dose_unit"),
      frequency = r.optStr("frequency"),
      timing = timing,
      instructions = r.optStr("instructions"),
      startDate = r.optString("start_date"),
      endDate = r.optStr("end_date"),
      stoppedAt = r.optStr("stopped_at"),
      stoppedReason = r.optStr("stopped_reason"),
      currentVersion = r.optIntNullable("current_version") ?: 1,
      medicationId = r.optString("medication_id"),
      medicationRaw = r.optStr("medication_raw"),
      brandName = r.optStr("brand_name"),
      form = r.optStr("form"),
      strength = r.optStr("strength"),
      inn = r.optStr("inn"),
      practitionerName = r.optStr("practitioner_name"),
    )
  }

  private fun parseAppointmentSummary(obj: JSONObject): AppointmentSummary = AppointmentSummary(
    id = obj.optString("id"),
    startsAt = obj.optString("starts_at"),
    endsAt = obj.optString("ends_at"),
    status = obj.optString("status"),
    kind = obj.optStr("kind"),
    practitionerName = obj.optStr("practitioner_name"),
  )
}

internal fun extractScalarString(arr: JSONArray): String? {
  if (arr.length() == 0 || arr.isNull(0)) return null
  return when (val v = arr.opt(0)) {
    is String -> v.takeIf { it.isNotBlank() }
    is JSONObject -> {
      val keys = v.keys()
      if (keys.hasNext()) v.optStr(keys.next()) else null
    }
    else -> null
  }
}
