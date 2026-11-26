package com.example

import com.example.core.security.DiscoveredClinic
import com.example.core.security.LanDiscoveryAndPairing
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanCryptoAndPinningTest {

  @Test
  fun `validateLanClinicOrigin accepts RFC1918, Windows hostnames, local suffixes and rejects internet or cleartext http`() {
    assertEquals(
      "https://192.168.1.42:43118",
      LanDiscoveryAndPairing.validateLanClinicOrigin("https://192.168.1.42:43118/"),
    )
    assertEquals(
      "https://10.0.0.5:43118",
      LanDiscoveryAndPairing.validateLanClinicOrigin("https://10.0.0.5"),
    )
    assertEquals(
      "https://cabinet.local:43118",
      LanDiscoveryAndPairing.validateLanClinicOrigin("https://cabinet.local:43118"),
    )
    assertEquals(
      "https://cabinet-pc:43118",
      LanDiscoveryAndPairing.validateLanClinicOrigin("https://CABINET-PC:43118"),
    )
    assertEquals(
      "https://poste1.lan",
      LanDiscoveryAndPairing.validateLanClinicOrigin("https://POSTE1.lan:443"),
    )
    assertTrue(LanDiscoveryAndPairing.isPrivateOrLocalHost("desktop-ab12"))
    assertTrue(LanDiscoveryAndPairing.isPrivateOrLocalHost("srv.clinic.internal"))
    assertTrue(LanDiscoveryAndPairing.isPrivateOrLocalHost("box.home.arpa"))

    // Pendant la saisie par groupes de 4, '-' et '_' base64url doivent être strictement préservés
    assertEquals("ab-d_f", LanDiscoveryAndPairing.normalizeInvitationSecret("ab-d _f"))
    assertEquals(
      "AbCd-EfGh_JkLmNpQrStUvWx",
      LanDiscoveryAndPairing.normalizeInvitationSecret("AbCd -EfGh _JkLm NpQr StUv Wx"),
    )

    assertFalse(LanDiscoveryAndPairing.isPrivateOrLocalHost("example.com"))
    assertFalse(LanDiscoveryAndPairing.isPrivateOrLocalHost("8.8.8.8"))

    val httpRejected = runCatching {
      LanDiscoveryAndPairing.validateLanClinicOrigin("http://192.168.1.42:43118")
    }
    assertTrue(httpRejected.isFailure)

    val publicRejected = runCatching {
      LanDiscoveryAndPairing.validateLanClinicOrigin("https://mindcare-cloud.example.com:443")
    }
    assertTrue(publicRejected.isFailure)
  }

  @Test
  fun `AES-256-GCM invitation packet roundtrip verifies MC-PAIR-1 format and rejects wrong secret`() {
    val secret = "AbCdEfGhJkLmNpQrStUvWxYz"
    val payload = JSONObject()
      .put("kind", "request")
      .put("id", UUID.randomUUID().toString())
      .put("challenge", "testChallenge0123456789")
      .put("label", "Pixel Médecin")

    val sealed = LanDiscoveryAndPairing.sealInvitationPacket(secret, payload)
    val prefix = String(sealed.copyOfRange(0, 10), Charsets.US_ASCII)
    assertEquals("MC-PAIR-1:", prefix)

    val opened = LanDiscoveryAndPairing.openInvitationPacket(secret, sealed)
    assertEquals("request", opened.getString("kind"))
    assertEquals("Pixel Médecin", opened.getString("label"))

    val wrongSecretResult = runCatching {
      LanDiscoveryAndPairing.openInvitationPacket("WrongSecret1234567890123", sealed)
    }
    assertTrue(wrongSecretResult.isFailure)
  }

  @Test
  fun `UDP discovery finds loopback clinic responder on custom port`() = runBlocking {
    val clinicId = UUID.randomUUID().toString()
    val serverSocket = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
    serverSocket.soTimeout = 3000
    val responderPort = serverSocket.localPort

    val responderJob = async(kotlinx.coroutines.Dispatchers.IO) {
      serverSocket.use { sock ->
        val buf = ByteArray(2048)
        while (true) {
          val rx = DatagramPacket(buf, buf.size)
          sock.receive(rx)
          val text = String(rx.data, 0, rx.length, Charsets.UTF_8)
          val req = runCatching { JSONObject(text) }.getOrNull() ?: continue
          if (req.optString("service") == LanDiscoveryAndPairing.SERVICE_NAME) {
            val reply = JSONObject()
              .put("service", LanDiscoveryAndPairing.SERVICE_NAME)
              .put("challenge", req.optString("challenge"))
              .put("id", clinicId)
              .put("origin", "https://127.0.0.1:43118")
              .toString()
              .toByteArray(Charsets.UTF_8)
            sock.send(DatagramPacket(reply, reply.size, rx.address, rx.port))
            break
          }
        }
      }
    }

    val clinics: List<DiscoveredClinic> = LanDiscoveryAndPairing.discoverClinics(
      context = null,
      timeoutMs = 1100L,
      port = responderPort,
    )
    responderJob.await()

    assertEquals(1, clinics.size)
    assertEquals(clinicId, clinics.first().id)
    assertEquals("https://127.0.0.1:43118", clinics.first().origin)
  }
}
