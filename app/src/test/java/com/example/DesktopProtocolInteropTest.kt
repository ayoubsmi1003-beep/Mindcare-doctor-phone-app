package com.example

import com.example.core.security.InMemorySecureClinicStore
import com.example.core.security.LanDiscoveryAndPairing
import com.example.data.network.HttpDbPort
import com.example.data.network.MindCareResult
import com.example.data.repository.ClinicAuthRepository
import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.KeyStore
import java.util.UUID
import java.util.concurrent.Executors
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test bout-en-bout sur vrais sockets UDP + TLS contre le contrat exact de MindCare Desktop :
 * - Hôte Windows utilisant un nom court NetBIOS (`CABINET-PC`, non résolu par DNS public Android)
 * - Secret base64url à 24 caractères contenant '-' et '_' groupés par espaces
 * - Vérification stricte côté serveur proxy-cabinet.ts :
 *   Host == cabinet-pc:<port>, Origin == https://cabinet-pc:<port>, x-mindcare-device, mc_session
 * - Épinglage X.509 réel + résolution IP locale via `resolvedIp`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DesktopProtocolInteropTest {

  @Test
  fun `end to end UDP pairing and pinned TLS requests succeed for Windows NetBIOS hostname CABINET-PC`() = runBlocking {
    val tmpDir = kotlin.io.path.createTempDirectory("mindcare_tls_test").toFile()
    try {
      val keystoreFile = File(tmpDir, "clinic.p12")
      val certPemFile = File(tmpDir, "clinic-public.cer")
      val pass = "mindcaretest"

      val genProc = ProcessBuilder(
        "keytool", "-genkeypair",
        "-alias", "clinic",
        "-keyalg", "RSA",
        "-keysize", "2048",
        "-validity", "30",
        "-storetype", "PKCS12",
        "-keystore", keystoreFile.absolutePath,
        "-storepass", pass,
        "-dname", "CN=CABINET-PC",
        "-ext", "SAN=dns:CABINET-PC,dns:cabinet-pc",
      ).redirectErrorStream(true).start()
      assertEquals(0, genProc.waitFor())

      val exportProc = ProcessBuilder(
        "keytool", "-exportcert", "-rfc",
        "-alias", "clinic",
        "-keystore", keystoreFile.absolutePath,
        "-storepass", pass,
        "-file", certPemFile.absolutePath,
      ).redirectErrorStream(true).start()
      assertEquals(0, exportProc.waitFor())
      val certPem = certPemFile.readText(Charsets.UTF_8)

      val keyStore = KeyStore.getInstance("PKCS12").apply {
        keystoreFile.inputStream().use { load(it, pass.toCharArray()) }
      }
      val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
        init(keyStore, pass.toCharArray())
      }
      val sslContext = SSLContext.getInstance("TLS").apply {
        init(kmf.keyManagers, null, null)
      }

      val httpsServer = HttpsServer.create(InetSocketAddress("127.0.0.1", 0), 0)
      httpsServer.httpsConfigurator = HttpsConfigurator(sslContext)
      val tlsPort = httpsServer.address.port
      val expectedOrigin = "https://cabinet-pc:$tlsPort"
      val expectedHost = "cabinet-pc:$tlsPort"
      val issuedDeviceId = UUID.randomUUID().toString()
      val issuedDeviceToken = "DeviceTok-0123456789abcdef_ABCDEF-012345678"
      assertEquals(43, issuedDeviceToken.length)
      val clinicId = UUID.randomUUID().toString()

      httpsServer.executor = Executors.newCachedThreadPool()
      httpsServer.createContext("/") { ex ->
        val hostHdr = ex.requestHeaders.getFirst("Host")?.lowercase()
        val originHdr = ex.requestHeaders.getFirst("Origin")
        val method = ex.requestMethod.uppercase()
        val isRead = method == "GET" || method == "HEAD"
        if (hostHdr != expectedHost) {
          val b = """{"ok":false,"error":"cabinet-indisponible"}""".toByteArray()
          ex.sendResponseHeaders(421, b.size.toLong())
          ex.responseBody.use { it.write(b) }
          return@createContext
        }
        if ((originHdr != null && originHdr != expectedOrigin) || (!isRead && originHdr != expectedOrigin)) {
          val b = """{"ok":false,"error":"cabinet-indisponible"}""".toByteArray()
          ex.sendResponseHeaders(403, b.size.toLong())
          ex.responseBody.use { it.write(b) }
          return@createContext
        }
        val path = ex.requestURI.path
        if (path != "/api/health" && ex.requestHeaders.getFirst("x-mindcare-device") != issuedDeviceToken) {
          val b = """{"ok":false,"error":"cabinet-indisponible"}""".toByteArray()
          ex.sendResponseHeaders(403, b.size.toLong())
          ex.responseBody.use { it.write(b) }
          return@createContext
        }

        when (path) {
          "/api/health" -> {
            val b = """{"ok":true}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
          }
          "/api/auth/sign-in" -> {
            ex.responseHeaders.add("Set-Cookie", "mc_session=session_tok_xyz; HttpOnly; SameSite=Lax; Path=/")
            val b = """{"ok":true,"data":{"userId":"dr-123"}}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
          }
          "/api/db/rpc" -> {
            val cookie = ex.requestHeaders.getFirst("Cookie").orEmpty()
            if (!cookie.contains("mc_session=session_tok_xyz")) {
              val b = """{"ok":false,"code":"non-authentifie"}""".toByteArray()
              ex.sendResponseHeaders(401, b.size.toLong())
              ex.responseBody.use { it.write(b) }
              return@createContext
            }
            val b = """{"ok":true,"data":[{"status":"ready"}]}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
          }
          else -> {
            val b = """{"ok":false,"code":"introuvable"}""".toByteArray()
            ex.sendResponseHeaders(404, b.size.toLong())
            ex.responseBody.use { it.write(b) }
          }
        }
      }
      httpsServer.start()

      try {
        val secretWithHyphenAndUnderscore = "AbCd-EfGh_JkLmNpQrStUvWx"
        val udpServer = DatagramSocket(0, InetAddress.getByName("127.0.0.1")).apply { soTimeout = 4000 }
        val udpPort = udpServer.localPort

        val udpResponder = async(Dispatchers.IO) {
          udpServer.use { sock ->
            val buf = ByteArray(4096)
            var paired = false
            while (!paired) {
              val rx = DatagramPacket(buf, buf.size)
              sock.receive(rx)
              val data = rx.data.copyOf(rx.length)
              val prefix = "MC-PAIR-1:".toByteArray(Charsets.US_ASCII)
              val isPair = data.size > prefix.size && data.copyOfRange(0, prefix.size).contentEquals(prefix)
              if (!isPair) {
                val q = JSONObject(String(data, Charsets.UTF_8))
                if (q.optString("service") == LanDiscoveryAndPairing.SERVICE_NAME) {
                  val reply = JSONObject()
                    .put("service", LanDiscoveryAndPairing.SERVICE_NAME)
                    .put("id", clinicId)
                    .put("origin", "https://CABINET-PC:$tlsPort")
                    .put("challenge", q.optString("challenge"))
                    .toString()
                    .toByteArray(Charsets.UTF_8)
                  sock.send(DatagramPacket(reply, reply.size, rx.address, rx.port))
                }
              } else {
                val req = LanDiscoveryAndPairing.openInvitationPacket(secretWithHyphenAndUnderscore, data)
                assertEquals("request", req.getString("kind"))
                val respJson = JSONObject()
                  .put("kind", "response")
                  .put("id", clinicId)
                  .put("origin", "https://CABINET-PC:$tlsPort")
                  .put("certificate", certPem)
                  .put("challenge", req.getString("challenge"))
                  .put("deviceId", issuedDeviceId)
                  .put("deviceToken", issuedDeviceToken)
                val sealed = LanDiscoveryAndPairing.sealInvitationPacket(secretWithHyphenAndUnderscore, respJson)
                sock.send(DatagramPacket(sealed, sealed.size, rx.address, rx.port))
                paired = true
              }
            }
          }
        }

        val discovered = LanDiscoveryAndPairing.discoverClinics(
          context = null,
          timeoutMs = 1200L,
          port = udpPort,
          targetHosts = listOf("127.0.0.1"),
        )
        assertEquals(1, discovered.size)
        val clinic = discovered.first()
        assertEquals("https://cabinet-pc:$tlsPort", clinic.origin)

        val formattedInputByDoctor = "AbCd -EfGh _JkLm NpQr StUv Wx"
        val normalized = LanDiscoveryAndPairing.normalizeInvitationSecret(formattedInputByDoctor)
        val pairingRes = LanDiscoveryAndPairing.pairWithClinic(
          clinic = clinic,
          rawSecret = normalized,
          deviceLabel = "Pixel Praticienne",
          port = udpPort,
        )
        udpResponder.await()
        assertTrue(pairingRes.isSuccess)
        val paired = pairingRes.getOrThrow()
        assertEquals(issuedDeviceToken, paired.deviceToken)

        val store = InMemorySecureClinicStore()
        val dbPort = HttpDbPort(store)
        val authRepo = ClinicAuthRepository(store, dbPort)
        store.save(
          com.example.core.security.PairedClinicState(
            clinicId = paired.clinicId,
            origin = paired.origin,
            certificatePem = paired.certificatePem,
            certificateFingerprint = paired.certificateFingerprint,
            deviceId = paired.deviceId,
            deviceToken = paired.deviceToken,
            resolvedIp = clinic.address,
          ),
        )

        val healthRes = authRepo.checkHealth()
        assertTrue(healthRes is MindCareResult.Ok && healthRes.data)

        val signInRes = authRepo.signIn("docteur@cabinet.dz", "MotDePasse123")
        assertTrue(signInRes is MindCareResult.Ok)
        assertEquals("dr-123", (signInRes as MindCareResult.Ok).data)

        val rpcRes = dbPort.rpc("dashboard_today", mapOf("p_day" to "2026-11-16"))
        assertTrue(rpcRes is MindCareResult.Ok)
        assertEquals("ready", (rpcRes as MindCareResult.Ok).data.getJSONObject(0).getString("status"))
      } finally {
        httpsServer.stop(0)
      }
    } finally {
      tmpDir.deleteRecursively()
    }
  }
}
