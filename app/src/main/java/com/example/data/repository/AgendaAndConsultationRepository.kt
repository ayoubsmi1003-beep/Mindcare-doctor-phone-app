package com.example.data.repository

import com.example.data.network.DbPort
import com.example.data.network.MindCareError
import com.example.data.network.MindCareErrorCode
import com.example.data.network.MindCareResult
import com.example.data.network.map
import com.example.domain.model.AgendaEntry
import com.example.domain.model.ClinicalNote
import com.example.domain.model.ConsultationDetail
import com.example.domain.model.CreateAppointmentInput
import com.example.domain.model.NoteAmendment
import com.example.domain.model.NoteSoap
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

class AgendaAndConsultationRepository(
  private val dbPort: DbPort,
) {
  // ---- Agenda ----

  suspend fun listAgenda(
    fromIso: String,
    toIso: String,
    practitionerId: String? = null,
    statuses: List<String>? = null,
  ): MindCareResult<List<AgendaEntry>> {
    val statutsArg = statuses?.takeIf { it.isNotEmpty() }?.let { "{${it.joinToString(",")}}" }
    return dbPort.rpc(
      "list_agenda",
      mapOf(
        "p_from" to fromIso,
        "p_to" to toIso,
        "p_practitioner" to practitionerId,
        "p_statuts" to statutsArg,
      ),
    ).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val row = arr.optJSONObject(i) ?: continue
          add(parseAgendaRow(row))
        }
      }
    }
  }

  suspend fun getAppointment(id: String): MindCareResult<AgendaEntry?> {
    return dbPort.rpcObject("get_appointment", mapOf("p_id" to id)).map { row ->
      row?.let(::parseAgendaRow)
    }
  }

  suspend fun createAppointment(input: CreateAppointmentInput): MindCareResult<String> {
    return when (
      val res = dbPort.rpc(
        "create_appointment",
        mapOf(
          "p_patient_id" to input.patientId,
          "p_practitioner_id" to input.practitionerId,
          "p_starts_at" to input.startsAt,
          "p_duration_minutes" to input.durationMinutes,
          "p_notes_admin" to input.notesAdmin?.trim()?.takeIf { it.isNotEmpty() },
          "p_kind" to input.kind?.trim()?.takeIf { it.isNotEmpty() },
        ),
      )
    ) {
      is MindCareResult.Err -> res
      is MindCareResult.Ok -> {
        val id = extractScalarString(res.data)
        if (id == null) {
          MindCareResult.Err(MindCareError(MindCareErrorCode.Interdit, "Création refusée sur ce créneau."))
        } else {
          MindCareResult.Ok(id)
        }
      }
    }
  }

  suspend fun updateAppointment(
    id: String,
    startsAt: String? = null,
    durationMinutes: Int? = null,
    notesAdmin: String? = null,
    clearNotesAdmin: Boolean = false,
    kind: String? = null,
  ): MindCareResult<Boolean> {
    val doc = JSONObject()
    startsAt?.let { doc.put("starts_at", it) }
    durationMinutes?.let { doc.put("duration_minutes", it) }
    when {
      clearNotesAdmin -> doc.put("notes_admin", JSONObject.NULL)
      notesAdmin != null -> doc.put("notes_admin", notesAdmin.trim())
    }
    kind?.let { doc.put("kind", it.ifBlank { JSONObject.NULL }) }
    if (doc.length() == 0) return MindCareResult.Ok(false)

    return dbPort.rpc(
      "update_appointment",
      mapOf("p_id" to id, "p_changes" to doc.toString()),
    ).map { arr -> arr.length() > 0 && !arr.isNull(0) }
  }

  suspend fun confirmAppointment(id: String): MindCareResult<Boolean> {
    return dbPort.rpc("confirmer_apres_reverification", mapOf("p_appointment_id" to id)).map { arr ->
      arr.length() > 0 && arr.optBoolean(0, false)
    }
  }

  suspend fun cancelAppointment(id: String, reason: String): MindCareResult<Boolean> {
    return dbPort.rpc(
      "cancel_appointment",
      mapOf("p_id" to id, "p_motif" to reason.trim()),
    ).map { arr -> arr.length() > 0 && !arr.isNull(0) }
  }

  suspend fun markAppointmentArrived(id: String): MindCareResult<Boolean> {
    return dbPort.rpc("mark_appointment_arrived", mapOf("p_id" to id)).map { arr ->
      arr.length() > 0 && !arr.isNull(0)
    }
  }

  suspend fun markAppointmentNoShow(id: String): MindCareResult<Boolean> {
    return dbPort.rpc("mark_appointment_no_show", mapOf("p_id" to id)).map { arr ->
      arr.length() > 0 && !arr.isNull(0)
    }
  }

  // ---- Consultations & Notes SOAP immuables ----

  suspend fun getOpenConsultationId(): MindCareResult<String?> {
    return dbPort.rpc("get_open_consultation").map { arr -> extractScalarString(arr) }
  }

  suspend fun startConsultation(patientId: String, appointmentId: String): MindCareResult<String> {
    return when (
      val res = dbPort.rpc(
        "start_consultation",
        mapOf("p_patient_id" to patientId, "p_appointment_id" to appointmentId),
      )
    ) {
      is MindCareResult.Err -> res
      is MindCareResult.Ok -> {
        val id = extractScalarString(res.data)
        if (id == null) {
          MindCareResult.Err(MindCareError(MindCareErrorCode.Interdit, "Ouverture de séance refusée."))
        } else {
          MindCareResult.Ok(id)
        }
      }
    }
  }

  suspend fun getConsultation(id: String): MindCareResult<ConsultationDetail?> {
    return dbPort.rpcObject("get_consultation", mapOf("p_id" to id)).map { row ->
      if (row == null) return@map null
      val noteId = row.optStr("note_id")
      val noteStatus = row.optStr("note_status")
      val note = if (noteId != null && noteStatus != null) {
        ClinicalNote(
          id = noteId,
          status = noteStatus,
          soap = NoteSoap(
            subjective = row.optStr("subjective").orEmpty(),
            objective = row.optStr("objective").orEmpty(),
            assessment = row.optStr("assessment").orEmpty(),
            plan = row.optStr("plan").orEmpty(),
          ),
          signedAt = row.optStr("signed_at"),
          signerName = row.optStr("signer_name"),
          lockAfter = row.optStr("lock_after"),
        )
      } else {
        null
      }

      ConsultationDetail(
        id = row.optString("id"),
        status = row.optString("status", "open"),
        startedAt = row.optString("started_at"),
        endedAt = row.optStr("ended_at"),
        rawNotes = row.optStr("raw_notes").orEmpty(),
        appointmentId = row.optStr("appointment_id"),
        appointmentKind = row.optStr("appointment_kind"),
        patientId = row.optStr("patient_id"),
        recordNumber = row.optStr("record_number"),
        firstName = row.optStr("first_name"),
        lastName = row.optStr("last_name"),
        practitionerId = row.optString("practitioner_id"),
        practitionerName = row.optStr("practitioner_name"),
        note = note,
      )
    }
  }

  suspend fun saveRawNotes(consultationId: String, text: String): MindCareResult<Boolean> {
    return dbPort.rpc(
      "save_raw_notes",
      mapOf("p_id" to consultationId, "p_texte" to text),
    ).map { arr -> arr.length() > 0 && !arr.isNull(0) }
  }

  suspend fun saveSoapNote(consultationId: String, soap: NoteSoap): MindCareResult<String?> {
    val doc = JSONObject()
      .put("subjective", soap.subjective.trim().ifEmpty { JSONObject.NULL })
      .put("objective", soap.objective.trim().ifEmpty { JSONObject.NULL })
      .put("assessment", soap.assessment.trim().ifEmpty { JSONObject.NULL })
      .put("plan", soap.plan.trim().ifEmpty { JSONObject.NULL })
    return dbPort.rpc(
      "save_note",
      mapOf("p_consultation_id" to consultationId, "p_changes" to doc.toString()),
    ).map { arr -> extractScalarString(arr) }
  }

  suspend fun signNote(noteId: String): MindCareResult<Boolean> {
    return dbPort.rpc("sign_note", mapOf("p_id" to noteId)).map { arr ->
      arr.length() > 0 && !arr.isNull(0)
    }
  }

  suspend fun amendNote(noteId: String, reason: String, body: String): MindCareResult<String?> {
    return dbPort.rpc(
      "amend_note",
      mapOf(
        "p_note_id" to noteId,
        "p_motif" to reason.trim(),
        "p_corps" to body.trim(),
      ),
    ).map { arr -> extractScalarString(arr) }
  }

  suspend fun listAmendments(noteId: String): MindCareResult<List<NoteAmendment>> {
    return dbPort.rpc("list_amendments", mapOf("p_note_id" to noteId)).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val r = arr.optJSONObject(i) ?: continue
          add(
            NoteAmendment(
              id = r.optString("id"),
              authorName = r.optStr("author_name"),
              reason = r.optString("reason"),
              body = r.optString("body"),
              createdAt = r.optString("created_at"),
            ),
          )
        }
      }
    }
  }

  suspend fun closeConsultation(consultationId: String): MindCareResult<Boolean> {
    return dbPort.rpc("close_consultation", mapOf("p_id" to consultationId)).map { arr ->
      arr.length() > 0 && !arr.isNull(0)
    }
  }

  private fun parseAgendaRow(row: JSONObject): AgendaEntry {
    val startsAt = row.optString("starts_at")
    val endsAt = row.optString("ends_at")
    val durationMin = computeDurationMinutes(startsAt, endsAt)
    return AgendaEntry(
      id = row.optString("id"),
      startsAt = startsAt,
      endsAt = endsAt,
      durationMinutes = durationMin,
      status = row.optString("status", "confirmed"),
      source = row.optStr("source"),
      kind = row.optStr("kind"),
      notesAdmin = row.optStr("notes_admin"),
      arrivedAt = row.optStr("arrived_at"),
      patientId = row.optStr("patient_id"),
      recordNumber = row.optStr("record_number"),
      firstName = row.optStr("first_name"),
      lastName = row.optStr("last_name"),
      phone = row.optStr("phone"),
      practitionerId = row.optString("practitioner_id"),
      practitionerName = row.optStr("practitioner_name"),
    )
  }

  private fun computeDurationMinutes(startsIso: String, endsIso: String): Int {
    val startMin = parseHhMmMinutes(startsIso)
    val endMin = parseHhMmMinutes(endsIso)
    if (startMin != null && endMin != null && endMin >= startMin) {
      return endMin - startMin
    }
    return 45
  }

  private fun parseHhMmMinutes(iso: String): Int? {
    val idx = iso.indexOf('T')
    if (idx < 0 || iso.length < idx + 6) return null
    val hh = iso.substring(idx + 1, idx + 3).toIntOrNull() ?: return null
    val mm = iso.substring(idx + 4, idx + 6).toIntOrNull() ?: return null
    return hh * 60 + mm
  }
}
