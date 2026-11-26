package com.example.core.security

import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import okhttp3.OkHttpClient

/**
 * Épinglage strict sur le certificat X.509 du cabinet (`clinic-public.cer`),
 * miroir de `electron/main/confiance-cabinet.ts`.
 * Aucun certificat inconnu ou auto-signé arbitraire n'est accepté.
 */
object ClinicCertificatePinning {

  fun parsePemCertificate(pem: String): X509Certificate {
    val factory = CertificateFactory.getInstance("X.509")
    val bytes = pem.trim().toByteArray(Charsets.UTF_8)
    return factory.generateCertificate(ByteArrayInputStream(bytes)) as X509Certificate
  }

  fun sha256Fingerprint(cert: X509Certificate): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
    return digest.joinToString(":") { "%02X".format(it) }
  }

  fun verifyCertificateMatchesExpected(candidatePem: String, expectedPem: String): Boolean {
    return runCatching {
      val candidate = parsePemCertificate(candidatePem)
      val expected = parsePemCertificate(expectedPem)
      MessageDigest.isEqual(candidate.encoded, expected.encoded)
    }.getOrDefault(false)
  }

  fun configurePinnedTls(
    builder: OkHttpClient.Builder,
    pinnedPem: String,
    expectedHost: String,
  ): OkHttpClient.Builder {
    val pinnedCert = parsePemCertificate(pinnedPem)
    val pinnedEncoded = pinnedCert.encoded

    val trustManager = object : X509TrustManager {
      override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        throw CertificateException("Client auth non pris en charge.")
      }

      override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        if (chain.isNullOrEmpty()) {
          throw CertificateException("Chaîne de certificats vide.")
        }
        val leaf = chain[0]
        leaf.checkValidity()
        if (!MessageDigest.isEqual(leaf.encoded, pinnedEncoded)) {
          throw CertificateException("Le certificat du serveur ne correspond pas au cabinet appairé.")
        }
      }

      override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf(pinnedCert)
    }

    val sslContext = SSLContext.getInstance("TLS").apply {
      init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
    }

    val normalizedExpectedHost = expectedHost.removePrefix("[").removeSuffix("]").lowercase()
    val hostnameVerifier = HostnameVerifier { hostname, session ->
      val hostMatch = hostname.removePrefix("[").removeSuffix("]").lowercase() == normalizedExpectedHost
      val peerCerts = runCatching { session.peerCertificates }.getOrNull()
      val leaf = peerCerts?.firstOrNull() as? X509Certificate
      hostMatch && leaf != null && MessageDigest.isEqual(leaf.encoded, pinnedEncoded)
    }

    return builder
      .sslSocketFactory(sslContext.socketFactory, trustManager)
      .hostnameVerifier(hostnameVerifier)
  }
}
