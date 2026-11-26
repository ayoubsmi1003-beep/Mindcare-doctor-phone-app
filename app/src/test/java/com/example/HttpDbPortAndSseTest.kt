package com.example

import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.security.InMemorySecureClinicStore
import com.example.core.security.PairedClinicState
import com.example.data.network.CabinetStreamSignal
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.HttpDbPort
import com.example.data.network.MindCareErrorCode
import com.example.data.network.MindCareResult
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HttpDbPortAndSseTest {

  private lateinit var server: HttpServer
  private var port: Int = 0
  private val recordedHeaders = CopyOnWriteArrayList<Map<String, String>>()
  @Volatile private var nextRpcStatus = 200
  @Volatile private var nextRpcBody = """{"ok":true,"data":[{"id":"p-1","first_name":"Leila","last_name":"Mansouri"}]}"""

  @Before
  fun setUp() {
    server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    port = server.address.port
    server.executor = Executors.newCachedThreadPool()

    server.createContext("/api/auth/sign-in") { ex ->
      val headers = ex.requestHeaders.entries.associate { it.key.lowercase() to it.value.firstOrNull().orEmpty() }
      recordedHeaders.add(headers)
      val resp = """{"ok":true,"data":{"userId":"doc-1"}}""".toByteArray()
      ex.responseHeaders.add("Set-Cookie", "mc_session=tok_abc123; HttpOnly; Path=/")
      ex.sendResponseHeaders(200, resp.size.toLong())
      ex.responseBody.use { it.write(resp) }
    }

    server.createContext("/api/db/rpc") { ex ->
      val headers = ex.requestHeaders.entries.associate { it.key.lowercase() to it.value.firstOrNull().orEmpty() }
      recordedHeaders.add(headers)
      val resp = nextRpcBody.toByteArray()
      ex.sendResponseHeaders(nextRpcStatus, resp.size.toLong())
      ex.responseBody.use { it.write(resp) }
    }

    server.createContext("/api/cabinet/evenements") { ex ->
      ex.responseHeaders.add("Content-Type", "text/event-stream; charset=utf-8")
      ex.sendResponseHeaders(200, 0)
      ex.responseBody.use { out ->
        val frames = buildString {
          append(": heartbeat\n\n")
          append("event: cabinet\nid: 5\ndata: {\"seq\":5,\"kind\":\"appointment_arrived\",\"target_role\":\"practitioner\",\"entity_id\":\"rdv-1\",\"occurred_at\":\"2026-11-16T10:00:00Z\"}\n\n")
          // Duplicate seq should be ignored by ClinicRealtimeClient
          append("event: cabinet\nid: 5\ndata: {\"seq\":5,\"kind\":\"appointment_arrived\",\"target_role\":\"practitioner\",\"entity_id\":\"rdv-1\",\"occurred_at\":\"2026-11-16T10:00:00Z\"}\n\n")
          append("event: cabinet\nid: 6\ndata: {\"seq\":6,\"kind\":\"internal_message_created\",\"target_role\":\"practitioner\",\"entity_id\":\"msg-1\",\"occurred_at\":\"2026-11-16T10:01:00Z\"}\n\n")
        }
        out.write(frames.toByteArray())
        out.flush()
      }
    }

    server.start()
  }

  @After
  fun tearDown() {
    server.stop(0)
  }

  @Test
  fun `HttpDbPort enforces Host, Origin, x-mindcare-device, cookie persistence and detects device revocation`() = runBlocking {
    val origin = "http://127.0.0.1:$port"
    val store = InMemorySecureClinicStore(
      PairedClinicState(
        clinicId = "clinic-1",
        origin = origin,
        certificatePem = "",
        certificateFingerprint = "test",
        deviceId = "dev-1",
        deviceToken = "tok_device_xyz",
      ),
    )
    val dbPort = HttpDbPort(store)

    val signInRes = dbPort.signIn("dr@cabinet.dz", "secret123")
    assertTrue(signInRes is MindCareResult.Ok)
    assertEquals("doc-1", (signInRes as MindCareResult.Ok).data)
    assertEquals("tok_abc123", store.read()?.sessionCookie)

    val rpcRes = dbPort.rpc("search_patients", mapOf("p_query" to "Leila"))
    assertTrue(rpcRes is MindCareResult.Ok)
    val rows: JSONArray = (rpcRes as MindCareResult.Ok).data
    assertEquals("Leila", rows.getJSONObject(0).getString("first_name"))

    val rpcHeaders = recordedHeaders.last()
    assertEquals("127.0.0.1:$port", rpcHeaders["host"])
    assertEquals(origin, rpcHeaders["origin"])
    assertEquals("tok_device_xyz", rpcHeaders["x-mindcare-device"])
    assertEquals("mc_session=tok_abc123", rpcHeaders["cookie"])

    // Simulate revoked device 403 cabinet-indisponible
    nextRpcStatus = 403
    nextRpcBody = """{"ok":false,"error":"cabinet-indisponible"}"""
    val revokedRes = dbPort.rpc("dashboard_today")
    assertTrue(revokedRes is MindCareResult.Err)
    assertEquals(MindCareErrorCode.PosteRevoque, (revokedRes as MindCareResult.Err).error.code)
  }

  @Test
  fun `ClinicRealtimeClient parses SSE frames and deduplicates sequence numbers`() = runBlocking {
    val origin = "http://127.0.0.1:$port"
    val store = InMemorySecureClinicStore(
      PairedClinicState(
        clinicId = "clinic-1",
        origin = origin,
        certificatePem = "",
        certificateFingerprint = "test",
        deviceId = "dev-1",
        deviceToken = "tok_device_xyz",
        sessionCookie = "tok_abc123",
        lastUserId = "doc-1",
      ),
    )
    val dbPort = HttpDbPort(store)
    val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val sseClient = ClinicRealtimeClient(store, dbPort, testScope)
    val received = CopyOnWriteArrayList<CabinetStreamSignal>()
    val collector = testScope.launch {
      sseClient.events.collect { received.add(it) }
    }

    sseClient.start()
    delay(650L)
    sseClient.stop()
    collector.cancel()
    testScope.cancel()

    val events = received.filterIsInstance<CabinetStreamSignal.Event>()
    assertTrue(events.size >= 2)
    assertEquals(listOf(5L, 6L), events.take(2).map { it.seq })
    assertEquals("appointment_arrived", events[0].kind)
    assertTrue(
      sseClient.connectionState.value is LanUiConnectionStatus.Connected ||
        sseClient.connectionState.value is LanUiConnectionStatus.ServerUnavailable ||
        sseClient.connectionState.value is LanUiConnectionStatus.Connecting,
    )
  }
}
