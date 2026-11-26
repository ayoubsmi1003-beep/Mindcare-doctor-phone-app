package com.example.core.security

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Base64
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class DiscoveredClinic(
  val id: String,
  val origin: String,
  val address: String,
)

data class PairingResult(
  val clinicId: String,
  val origin: String,
  val certificatePem: String,
  val certificateFingerprint: String,
  val deviceId: String?,
  val deviceToken: String?,
)

/**
 * Protocole exact de découverte et d'appairage MindCare OS (`electron/main/decouverte-cabinet.ts`) :
 * - UDP port 43119, multicast 239.255.77.67 + broadcast LAN
 * - Chiffrement d'invitation AES-256-GCM préfixé `MC-PAIR-1:` (nonce 12o + tag 16o + JSON)
 * - Dérivation de clé : SHA-256("mindcare-invitation-v1:" + secret24)
 */
object LanDiscoveryAndPairing {

  const val DISCOVERY_PORT = 43119
  const val MULTICAST_GROUP = "239.255.77.67"
  const val SERVICE_NAME = "mindcare-clinic-v1"
  private val PAIRING_PREFIX = "MC-PAIR-1:".toByteArray(Charsets.US_ASCII)
  private val SECRET_REGEX = Regex("^[A-Za-z0-9_-]{24}$")
  private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
  private val DEVICE_TOKEN_REGEX = Regex("^[A-Za-z0-9_-]{43}$")
  private val secureRandom = SecureRandom()

  fun isValidInvitationSecret(secret: String): Boolean = SECRET_REGEX.matches(secret.trim())

  /**
   * Supprime uniquement les espaces/retours (ex: "ABCD EFGH ...") tout en
   * préservant impérativement '-' et '_' qui font partie de base64url.
   */
  fun normalizeInvitationSecret(rawInput: String): String =
    rawInput.trim().replace("\\s+".toRegex(), "")

  fun cleanAddress(raw: String?): String =
    raw.orEmpty()
      .substringBefore('%')
      .removePrefix("::ffff:")
      .removePrefix("::FFFF:")
      .trim()

  /**
   * Valide que l'origine cible reste exclusivement locale (HTTPS + RFC1918 / nom Windows local /
   * .local / .lan / .internal / .home.arpa / loopback).
   * Refuse tout domaine public Internet ou HTTP en clair.
   */
  fun validateLanClinicOrigin(rawOrigin: String): String {
    val trimmed = rawOrigin.trim().removeSuffix("/")
    val uri = URI(trimmed)
    require(uri.scheme.equals("https", ignoreCase = true)) {
      "Protocole HTTPS obligatoire sur le réseau du cabinet."
    }
    require(uri.userInfo == null && (uri.rawPath.isNullOrEmpty() || uri.rawPath == "/") && uri.rawQuery == null && uri.rawFragment == null) {
      "Origine du cabinet invalide."
    }
    val host = uri.host?.lowercase() ?: throw IllegalArgumentException("Adresse serveur invalide.")
    require(isPrivateOrLocalHost(host)) {
      "Seules les adresses du réseau local (LAN) de la clinique sont autorisées."
    }
    val port = if (uri.port > 0) uri.port else 43118
    return if (port == 443) "https://$host" else "https://$host:$port"
  }

  private val SINGLE_LABEL_HOST_REGEX = Regex("^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$")
  private val LOCAL_SUFFIX_REGEX = Regex("^(?:[a-z0-9-]+\\.)+(?:lan|local|internal)$")
  private val HOME_ARPA_REGEX = Regex("^(?:[a-z0-9-]+\\.)+home\\.arpa$")
  private val IPV6_ULA_REGEX = Regex("^f[cd][0-9a-f]{2}:.*")

  fun isPrivateOrLocalHost(host: String): Boolean {
    val clean = cleanAddress(host).removePrefix("[").removeSuffix("]").lowercase()
    if (clean.isEmpty()) return false
    if (clean == "localhost" || clean == "::1" || IPV6_ULA_REGEX.matches(clean)) {
      return true
    }
    val octets = clean.split(".")
    if (octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }) {
      val a = octets[0].toInt()
      val b = octets[1].toInt()
      return a == 10 ||
        a == 127 ||
        (a == 172 && b in 16..31) ||
        (a == 192 && b == 168) ||
        (a == 169 && b == 254)
    }
    // Rejeter toute adresse IPv4 invalide ou nom FQDN public (ex: example.com, sub.domain.fr)
    if (clean.contains(':')) return false
    return SINGLE_LABEL_HOST_REGEX.matches(clean) ||
      LOCAL_SUFFIX_REGEX.matches(clean) ||
      HOME_ARPA_REGEX.matches(clean)
  }

  fun deriveInvitationKey(secret: String): SecretKeySpec {
    require(SECRET_REGEX.matches(secret)) { "Code d'invitation invalide (24 caractères attendus)." }
    val digest = MessageDigest.getInstance("SHA-256").apply {
      update("mindcare-invitation-v1:".toByteArray(Charsets.UTF_8))
      update(secret.toByteArray(Charsets.UTF_8))
    }.digest()
    return SecretKeySpec(digest, "AES")
  }

  fun sealInvitationPacket(secret: String, payload: JSONObject): ByteArray {
    val key = deriveInvitationKey(secret)
    val nonce = ByteArray(12).also { secureRandom.nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
    cipher.updateAAD(PAIRING_PREFIX)
    val encryptedWithTag = cipher.doFinal(payload.toString().toByteArray(Charsets.UTF_8))
    // Java AES-GCM appends the 16-byte tag at the end; Node expects prefix + nonce(12) + tag(16) + ciphertext
    val cipherLen = encryptedWithTag.size - 16
    val ciphertext = encryptedWithTag.copyOfRange(0, cipherLen)
    val authTag = encryptedWithTag.copyOfRange(cipherLen, encryptedWithTag.size)

    return ByteArray(PAIRING_PREFIX.size + 12 + 16 + ciphertext.size).apply {
      var pos = 0
      System.arraycopy(PAIRING_PREFIX, 0, this, pos, PAIRING_PREFIX.size); pos += PAIRING_PREFIX.size
      System.arraycopy(nonce, 0, this, pos, 12); pos += 12
      System.arraycopy(authTag, 0, this, pos, 16); pos += 16
      System.arraycopy(ciphertext, 0, this, pos, ciphertext.size)
    }
  }

  fun openInvitationPacket(secret: String, bytes: ByteArray): JSONObject {
    require(bytes.size >= PAIRING_PREFIX.size + 29 && bytes.size <= 12000) {
      "Paquet d'invitation invalide."
    }
    for (i in PAIRING_PREFIX.indices) {
      require(bytes[i] == PAIRING_PREFIX[i]) { "Préfixe d'invitation invalide." }
    }
    val offset = PAIRING_PREFIX.size
    val nonce = bytes.copyOfRange(offset, offset + 12)
    val authTag = bytes.copyOfRange(offset + 12, offset + 28)
    val ciphertext = bytes.copyOfRange(offset + 28, bytes.size)

    val combinedForJava = ByteArray(ciphertext.size + authTag.size).apply {
      System.arraycopy(ciphertext, 0, this, 0, ciphertext.size)
      System.arraycopy(authTag, 0, this, ciphertext.size, authTag.size)
    }

    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, deriveInvitationKey(secret), GCMParameterSpec(128, nonce))
    cipher.updateAAD(PAIRING_PREFIX)
    val plain = cipher.doFinal(combinedForJava)
    return JSONObject(String(plain, Charsets.UTF_8))
  }

  fun randomChallenge24(): String {
    val raw = ByteArray(18).also { secureRandom.nextBytes(it) }
    return Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
  }

  suspend fun discoverClinics(
    context: Context? = null,
    timeoutMs: Long = 2200L,
    port: Int = DISCOVERY_PORT,
    targetHosts: List<String> = emptyList(),
  ): List<DiscoveredClinic> = withContext(Dispatchers.IO) {
    val wifiManager = context?.applicationContext?.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val multicastLock = runCatching {
      wifiManager?.createMulticastLock("mindcare_discovery")?.apply {
        setReferenceCounted(false)
        acquire()
      }
    }.getOrNull()

    val challenge = randomChallenge24()
    val found = LinkedHashMap<String, DiscoveredClinic>()
    val conflicts = HashSet<String>()
    val queryBytes = JSONObject()
      .put("service", SERVICE_NAME)
      .put("challenge", challenge)
      .toString()
      .toByteArray(Charsets.UTF_8)

    var socket: DatagramSocket? = null
    try {
      socket = DatagramSocket(0).apply {
        broadcast = true
        soTimeout = 350
      }

      val targets = buildDiscoveryTargets(targetHosts)
      val deadline = System.currentTimeMillis() + timeoutMs
      var nextSendAt = 0L
      val rxBuffer = ByteArray(2048)

      while (System.currentTimeMillis() < deadline) {
        val now = System.currentTimeMillis()
        if (now >= nextSendAt) {
          targets.forEach { target ->
            runCatching {
              socket.send(DatagramPacket(queryBytes, queryBytes.size, target, port))
            }
          }
          nextSendAt = now + 400L
        }

        try {
          val rxPacket = DatagramPacket(rxBuffer, rxBuffer.size)
          socket.receive(rxPacket)
          val remoteIp = cleanAddress(rxPacket.address?.hostAddress)
          if (rxPacket.port != port || !isPrivateOrLocalHost(remoteIp)) continue

          val text = String(rxPacket.data, 0, rxPacket.length, Charsets.UTF_8)
          val json = runCatching { JSONObject(text) }.getOrNull() ?: continue
          if (json.optString("service") != SERVICE_NAME) continue
          if (json.optString("challenge") != challenge) continue

          val id = json.optString("id")
          val originRaw = json.optString("origin")
          if (!UUID_REGEX.matches(id)) continue
          val validOrigin = runCatching { validateLanClinicOrigin(originRaw) }.getOrNull() ?: continue

          val existing = found[id]
          if (existing != null && existing.origin != validOrigin) {
            conflicts.add(id)
          } else if (existing == null || existing.address == "127.0.0.1") {
            found[id] = DiscoveredClinic(id = id, origin = validOrigin, address = remoteIp)
          }
        } catch (_: SocketTimeoutException) {
          // Attente jusqu'à échéance
        }
      }
    } catch (_: Exception) {
      // Certains environnements émulateur restreignent le broadcast UDP ; retour propre en liste vide
    } finally {
      runCatching { socket?.close() }
      runCatching {
        if (multicastLock?.isHeld == true) multicastLock.release()
      }
    }

    found.values.filterNot { conflicts.contains(it.id) }
  }

  suspend fun pairWithClinic(
    clinic: DiscoveredClinic,
    rawSecret: String,
    deviceLabel: String = "Android Médecin",
    port: Int = DISCOVERY_PORT,
    timeoutMs: Long = 3500L,
  ): Result<PairingResult> = withContext(Dispatchers.IO) {
    runCatching {
      val secret = normalizeInvitationSecret(rawSecret)
      require(SECRET_REGEX.matches(secret)) {
        "Le code d'invitation doit contenir 24 caractères valides."
      }
      val expectedIp = cleanAddress(clinic.address)
      require(isPrivateOrLocalHost(expectedIp)) {
        "Adresse du cabinet hors réseau local."
      }

      val challenge = randomChallenge24()
      val requestJson = JSONObject()
        .put("kind", "request")
        .put("id", clinic.id)
        .put("challenge", challenge)
        .put("label", deviceLabel.take(80))

      val sealedRequest = sealInvitationPacket(secret, requestJson)
      val targetAddress = InetAddress.getByName(expectedIp)

      DatagramSocket(0).use { socket ->
        socket.soTimeout = 450
        val deadline = System.currentTimeMillis() + timeoutMs
        var nextSendAt = 0L
        val rxBuffer = ByteArray(12000)

        while (System.currentTimeMillis() < deadline) {
          val now = System.currentTimeMillis()
          if (now >= nextSendAt) {
            socket.send(DatagramPacket(sealedRequest, sealedRequest.size, targetAddress, port))
            nextSendAt = now + 450L
          }

          try {
            val rxPacket = DatagramPacket(rxBuffer, rxBuffer.size)
            socket.receive(rxPacket)
            val senderIp = cleanAddress(rxPacket.address?.hostAddress)
            if (senderIp != expectedIp || rxPacket.port != port) continue
            val payloadBytes = rxPacket.data.copyOf(rxPacket.length)
            val response = runCatching { openInvitationPacket(secret, payloadBytes) }.getOrNull()
              ?: continue

            if (response.optString("kind") != "response") continue
            if (response.optString("id") != clinic.id) continue
            if (response.optString("challenge") != challenge) continue

            val origin = validateLanClinicOrigin(response.optString("origin"))
            if (origin != clinic.origin) continue

            val certPem = response.optString("certificate")
            require(certPem.isNotBlank() && certPem.length <= 8192) {
              "Certificat du cabinet invalide."
            }
            val parsedCert = ClinicCertificatePinning.parsePemCertificate(certPem)
            val fingerprint = ClinicCertificatePinning.sha256Fingerprint(parsedCert)

            val rawDeviceId = response.optString("deviceId").takeIf { UUID_REGEX.matches(it) }
            val rawDeviceToken = response.optString("deviceToken").takeIf { DEVICE_TOKEN_REGEX.matches(it) }

            return@runCatching PairingResult(
              clinicId = clinic.id,
              origin = origin,
              certificatePem = certPem,
              certificateFingerprint = fingerprint,
              deviceId = rawDeviceId,
              deviceToken = rawDeviceToken,
            )
          } catch (_: SocketTimeoutException) {
            // Re-tentative jusqu'à échéance
          }
        }
        error("Invitation expirée, déjà utilisée ou code incorrect.")
      }
    }
  }

  private fun buildDiscoveryTargets(explicitHosts: List<String>): List<InetAddress> {
    val addresses = LinkedHashSet<InetAddress>()
    explicitHosts.forEach { raw ->
      val clean = raw.trim()
      if (clean.isEmpty()) return@forEach
      val candidates = if (clean.contains('.')) listOf(clean) else listOf(clean, "$clean.local")
      candidates.forEach { candidate ->
        runCatching {
          InetAddress.getAllByName(candidate).forEach { resolved ->
            val hostIp = cleanAddress(resolved.hostAddress)
            if (resolved is Inet4Address && isPrivateOrLocalHost(hostIp)) {
              addresses.add(resolved)
            }
          }
        }
      }
    }
    runCatching { addresses.add(InetAddress.getByName(MULTICAST_GROUP)) }
    runCatching { addresses.add(InetAddress.getByName("255.255.255.255")) }
    runCatching { addresses.add(InetAddress.getByName("127.0.0.1")) }
    runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces()
      while (interfaces.hasMoreElements()) {
        val iface = interfaces.nextElement()
        if (!iface.isUp || iface.isLoopback) continue
        iface.interfaceAddresses.forEach { ifAddr ->
          val addr = ifAddr.address
          if (addr is Inet4Address && isPrivateOrLocalHost(addr.hostAddress ?: "")) {
            ifAddr.broadcast?.let { addresses.add(it) }
          }
        }
      }
    }
    // Emulator host loopback IP
    runCatching { addresses.add(InetSocketAddress("10.0.2.2", DISCOVERY_PORT).address) }
    return addresses.toList()
  }
}
