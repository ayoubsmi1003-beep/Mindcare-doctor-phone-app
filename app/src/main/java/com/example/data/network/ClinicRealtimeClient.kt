package com.example.data.network

import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.security.SecureClinicStore
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import org.json.JSONObject

sealed interface CabinetStreamSignal {
  data class Event(
    val seq: Long,
    val kind: String,
    val targetRole: String?,
    val entityId: String?,
    val occurredAt: String,
  ) : CabinetStreamSignal

  data class ResyncRequired(val maxSeq: Long) : CabinetStreamSignal
}

/**
 * Client SSE temps réel pour `GET /api/cabinet/evenements?depuisSeq=<n>`.
 * - Respecte la règle MindCare : le flux SSE ne remplace jamais une lecture DB autorisée ;
 *   il indique uniquement quelle zone doit se rafraîchir.
 * - Déduplication stricte sur `seq <= lastSeenSeq`.
 * - Reconnexion exponentielle bornée (1s, 2s, 5s, 10s, 30s).
 */
class ClinicRealtimeClient(
  private val clinicStore: SecureClinicStore,
  private val httpDbPort: HttpDbPort,
  private val scope: CoroutineScope,
) {
  private val _events = MutableSharedFlow<CabinetStreamSignal>(extraBufferCapacity = 64)
  val events: SharedFlow<CabinetStreamSignal> = _events.asSharedFlow()

  private val _connectionState = MutableStateFlow<LanUiConnectionStatus>(LanUiConnectionStatus.Connecting)
  val connectionState: StateFlow<LanUiConnectionStatus> = _connectionState.asStateFlow()

  @Volatile
  private var lastSeq: Long = 0L
  private var streamJob: Job? = null

  fun start() {
    if (streamJob?.isActive == true) return
    streamJob = scope.launch(Dispatchers.IO) {
      val backoffs = longArrayOf(1000L, 2000L, 5000L, 10_000L, 30_000L)
      var attempt = 0

      while (isActive) {
        val state = clinicStore.read()
        if (state == null || state.sessionCookie.isNullOrBlank()) {
          _connectionState.value = LanUiConnectionStatus.SessionExpired
          break
        }

        _connectionState.value = if (attempt == 0) {
          LanUiConnectionStatus.Connecting
        } else {
          LanUiConnectionStatus.ServerUnavailable
        }

        val outcome = runSseLoop(state)
        when (outcome) {
          StreamStopReason.Unauthorized -> {
            _connectionState.value = LanUiConnectionStatus.SessionExpired
            break
          }
          StreamStopReason.DeviceRevoked -> {
            _connectionState.value = LanUiConnectionStatus.DeviceRevoked
            break
          }
          StreamStopReason.Disconnected -> {
            httpDbPort.tryRemapLanIp(state)
            val waitMs = backoffs[attempt.coerceAtMost(backoffs.lastIndex)]
            attempt++
            _connectionState.value = LanUiConnectionStatus.ServerUnavailable
            delay(waitMs)
          }
          StreamStopReason.ResetAttempt -> {
            attempt = 0
            delay(800L)
          }
        }
      }
    }
  }

  fun stop() {
    streamJob?.cancel()
    streamJob = null
  }

  fun reconnectNow() {
    stop()
    start()
  }

  fun markWifiLost() {
    _connectionState.value = LanUiConnectionStatus.WifiDisconnected
  }

  private enum class StreamStopReason {
    Unauthorized,
    DeviceRevoked,
    Disconnected,
    ResetAttempt,
  }

  private fun runSseLoop(state: com.example.core.security.PairedClinicState): StreamStopReason {
    val cleanOrigin = state.origin.removeSuffix("/")
    val request = httpDbPort
      .buildAuthorizedRequest(state, "/api/cabinet/evenements?depuisSeq=$lastSeq", "GET", null)
      .newBuilder()
      .header("Accept", "text/event-stream")
      .header("Cache-Control", "no-cache")
      .build()

    val sseClient = httpDbPort.buildClientForState(state, readTimeoutSeconds = 0L)
      .newBuilder()
      .readTimeout(0L, TimeUnit.MILLISECONDS)
      .build()

    return try {
      sseClient.newCall(request).execute().use { response ->
        if (response.code == 401) return StreamStopReason.Unauthorized
        if (response.code == 403) {
          val raw = response.body?.string().orEmpty()
          if (raw.contains("cabinet-indisponible")) return StreamStopReason.DeviceRevoked
          return StreamStopReason.Unauthorized
        }
        if (!response.isSuccessful) return StreamStopReason.Disconnected

        _connectionState.value = LanUiConnectionStatus.Connected
        val source = response.body?.source() ?: return StreamStopReason.Disconnected

        var currentEvent = "message"
        var currentId: String? = null
        val dataBuilder = StringBuilder()

        while (true) {
          val line = source.readUtf8Line() ?: break
          if (line.isEmpty()) {
            dispatchFrame(currentEvent, currentId, dataBuilder.toString())
            currentEvent = "message"
            currentId = null
            dataBuilder.setLength(0)
            continue
          }
          if (line.startsWith(":")) continue
          val colon = line.indexOf(':')
          val field = if (colon >= 0) line.substring(0, colon) else line
          val rawVal = if (colon >= 0) line.substring(colon + 1).removePrefix(" ") else ""
          when (field) {
            "event" -> currentEvent = rawVal
            "id" -> currentId = rawVal
            "data" -> {
              if (dataBuilder.isNotEmpty()) dataBuilder.append('\n')
              dataBuilder.append(rawVal)
            }
          }
        }
        StreamStopReason.ResetAttempt
      }
    } catch (_: IOException) {
      StreamStopReason.Disconnected
    }
  }

  private fun dispatchFrame(eventName: String, eventId: String?, data: String) {
    if (data.isBlank()) return
    val json = runCatching { JSONObject(data) }.getOrNull() ?: return
    when (eventName) {
      "cabinet" -> {
        val seq = json.optLong("seq", eventId?.toLongOrNull() ?: 0L)
        if (seq <= lastSeq) return
        lastSeq = seq
        _events.tryEmit(
          CabinetStreamSignal.Event(
            seq = seq,
            kind = json.optString("kind"),
            targetRole = json.optString("target_role").takeIf { it.isNotBlank() && it != "null" },
            entityId = json.optString("entity_id").takeIf { it.isNotBlank() && it != "null" },
            occurredAt = json.optString("occurred_at"),
          ),
        )
      }
      "resync" -> {
        val maxSeq = json.optLong("max_seq", 0L)
        if (maxSeq > lastSeq) lastSeq = maxSeq
        _events.tryEmit(CabinetStreamSignal.ResyncRequired(maxSeq))
      }
    }
  }
}
