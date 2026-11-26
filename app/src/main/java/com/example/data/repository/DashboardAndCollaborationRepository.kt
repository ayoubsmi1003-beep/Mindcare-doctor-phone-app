package com.example.data.repository

import com.example.data.network.DbPort
import com.example.data.network.MindCareResult
import com.example.data.network.SelectOrder
import com.example.data.network.SelectSpec
import com.example.data.network.map
import com.example.domain.model.AssistantCallInfo
import com.example.domain.model.DashboardToday
import com.example.domain.model.InternalMessage
import com.example.domain.model.NotificationItem
import com.example.domain.model.OpenConsultationSummary
import com.example.domain.model.TodayCash
import com.example.domain.model.TodaySlot
import org.json.JSONArray
import org.json.JSONObject

class DashboardAndCollaborationRepository(
  private val dbPort: DbPort,
) {
  suspend fun getDashboardToday(dayIso: String = AlgiersCalendar.todayIso()): MindCareResult<DashboardToday?> {
    return dbPort.rpcObject("dashboard_today", mapOf("p_day" to dayIso)).map { row ->
      if (row == null) return@map null

      val openObj = row.optJSONObject("consultation_ouverte")
      val seanceOuverte = openObj?.let {
        OpenConsultationSummary(
          id = it.optString("id"),
          startedAt = it.optString("started_at"),
          patientId = it.optString("patient_id"),
          recordNumber = it.optString("record_number"),
          firstName = it.optString("first_name"),
          lastName = it.optString("last_name"),
        )
      }

      val journeeArr = row.optJSONArray("journee") ?: JSONArray()
      val journee = buildList {
        for (i in 0 until journeeArr.length()) {
          val obj = journeeArr.optJSONObject(i) ?: continue
          add(parseTodaySlot(obj))
        }
      }

      val suivant = row.optJSONObject("suivant")?.let(::parseTodaySlot)

      val encaisseObj = row.optJSONObject("encaisse")
      val encaisse = encaisseObj?.let {
        TodayCash(
          montantDzd = it.optLongNum("montant_dzd"),
          seances = it.optIntNullable("seances") ?: 0,
          perimetre = it.optString("perimetre", "praticienne"),
        )
      }

      DashboardToday(
        seanceOuverte = seanceOuverte,
        journee = journee,
        suivant = suivant,
        attenteNombre = row.optIntNullable("attente_nombre") ?: 0,
        encaisse = encaisse,
        nouveauxPatientsMois = row.optIntNullable("nouveaux_patients_mois") ?: 0,
        genereA = row.optString("genere_a", ""),
      )
    }
  }

  private fun parseTodaySlot(obj: JSONObject): TodaySlot = TodaySlot(
    id = obj.optString("id"),
    startsAt = obj.optString("starts_at"),
    endsAt = obj.optString("ends_at"),
    status = obj.optString("status", "confirmed"),
    kind = obj.optStr("kind"),
    arrivedAt = obj.optStr("arrived_at"),
    patientId = obj.optStr("patient_id"),
    recordNumber = obj.optStr("record_number"),
    firstName = obj.optStr("first_name"),
    lastName = obj.optStr("last_name"),
  )

  suspend fun listNotifications(): MindCareResult<List<NotificationItem>> {
    return dbPort.select(
      SelectSpec(
        relation = "notifications",
        columns = listOf("id", "kind", "payload", "read_at", "created_at"),
        order = listOf(SelectOrder("created_at", ascending = false)),
        limit = 50,
      ),
    ).map { array ->
      val rawItems = buildList {
        for (i in 0 until array.length()) {
          val row = array.optJSONObject(i) ?: continue
          val payload = row.optJSONObject("payload") ?: JSONObject()
          val kind = row.optString("kind")
          val receipt = payload.optStr("receipt_number")
          val amount = payload.optLongNullable("amount_dzd")
          val title = when (kind) {
            "payment_due" -> "Encaissement en attente"
            "assistant_call" -> "Appel de l'accueil"
            else -> "Signal cabinet"
          }
          val detail = when {
            receipt != null && amount != null -> "Reçu $receipt — $amount DZD"
            receipt != null -> "Reçu $receipt"
            else -> kind
          }
          add(
            NotificationItem(
              id = row.optString("id"),
              kind = kind,
              title = title,
              detail = detail,
              receiptNumber = receipt,
              amountDzd = amount,
              readAt = row.optStr("read_at"),
              createdAt = row.optString("created_at"),
            ),
          )
        }
      }
      // Regroupement par reçu (etatParRecu de notifications.ts)
      val byReceipt = LinkedHashMap<String, NotificationItem>()
      val withoutReceipt = mutableListOf<NotificationItem>()
      for (item in rawItems) {
        val r = item.receiptNumber
        if (r == null) {
          withoutReceipt.add(item)
        } else {
          val known = byReceipt[r]
          if (known == null || (known.readAt != null && item.readAt == null)) {
            byReceipt[r] = item
          }
        }
      }
      (byReceipt.values + withoutReceipt).sortedByDescending { it.createdAt }
    }
  }

  suspend fun markNotificationRead(id: String): MindCareResult<Boolean> {
    return dbPort.rpc("mark_notification_read", mapOf("p_id" to id)).map { arr ->
      arr.length() > 0 && !arr.isNull(0)
    }
  }

  suspend fun callAssistant(clientCallId: String): MindCareResult<AssistantCallInfo?> {
    return dbPort.rpcObject("call_assistant", mapOf("p_client_call_id" to clientCallId)).map { row ->
      row?.let {
        AssistantCallInfo(
          callId = it.optString("call_id"),
          callerName = null,
          status = it.optString("etat"),
          createdAt = it.optString("cree_le"),
          expiresAt = it.optString("expire_le"),
        )
      }
    }
  }

  suspend fun getActiveAssistantCall(): MindCareResult<AssistantCallInfo?> {
    return dbPort.rpcObject("get_active_assistant_call").map { row ->
      row?.let {
        AssistantCallInfo(
          callId = it.optString("call_id"),
          callerName = it.optStr("caller_name"),
          status = it.optString("etat"),
          createdAt = it.optString("cree_le"),
          expiresAt = it.optString("expire_le"),
        )
      }
    }
  }

  suspend fun listInternalMessages(limit: Int = 100): MindCareResult<List<InternalMessage>> {
    return dbPort.rpc("list_internal_messages", mapOf("p_limit" to limit)).map { arr ->
      buildList {
        for (i in 0 until arr.length()) {
          val row = arr.optJSONObject(i) ?: continue
          add(
            InternalMessage(
              id = row.optString("id"),
              senderId = row.optString("sender_id"),
              senderRole = row.optString("sender_role"),
              senderName = row.optStr("sender_name"),
              body = row.optString("corps"),
              createdAt = row.optString("cree_le"),
              readAt = row.optStr("lu_le"),
              unread = row.optBoolean("non_lu", false),
            ),
          )
        }
      }
    }
  }

  suspend fun sendInternalMessage(clientMsgId: String, body: String): MindCareResult<Boolean> {
    return dbPort.rpcObject(
      "send_internal_message",
      mapOf("p_client_msg_id" to clientMsgId, "p_body" to body.trim()),
    ).map { it != null }
  }

  suspend fun markInternalMessagesRead(): MindCareResult<Unit> {
    return dbPort.rpc("mark_internal_messages_read").map { Unit }
  }
}
