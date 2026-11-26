package com.example.data.network

import com.example.core.security.ClinicCertificatePinning
import com.example.core.security.PairedClinicState
import com.example.core.security.SecureClinicStore
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject

class HttpDbPort(
  private val clinicStore: SecureClinicStore,
) : DbPort {

  @Volatile
  private var cachedOrigin: String? = null
  @Volatile
  private var cachedCertPem: String? = null
  @Volatile
  private var cachedResolvedIp: String? = null
  @Volatile
  private var cachedClient: OkHttpClient? = null

  fun buildClientForState(state: PairedClinicState, readTimeoutSeconds: Long = 35L): OkHttpClient {
    val originHost = URI(state.origin).host ?: "127.0.0.1"
    val pinnedIp = state.resolvedIp?.takeIf { it.isNotBlank() && isValidIpv4OrLoopback(it) }
    val customDns = object : okhttp3.Dns {
      override fun lookup(hostname: String): List<java.net.InetAddress> {
        return if (pinnedIp != null && hostname.equals(originHost, ignoreCase = true)) {
          val primary = java.net.InetAddress.getByName(pinnedIp)
          val systemFallback = runCatching { okhttp3.Dns.SYSTEM.lookup(hostname) }
            .getOrDefault(emptyList())
            .filter { it.hostAddress != primary.hostAddress }
          listOf(primary) + systemFallback
        } else {
          okhttp3.Dns.SYSTEM.lookup(hostname)
        }
      }
    }

    val builder = OkHttpClient.Builder()
      .dns(customDns)
      .connectTimeout(8, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
      .followRedirects(false)
      .followSslRedirects(false)

    if (state.certificatePem.isNotBlank()) {
      ClinicCertificatePinning.configurePinnedTls(builder, state.certificatePem, originHost)
    }
    return builder.build()
  }

  private fun isValidIpv4OrLoopback(ip: String): Boolean {
    if (ip == "::1" || ip == "localhost") return true
    val parts = ip.split('.')
    return parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 }
  }

  private fun getClient(state: PairedClinicState): OkHttpClient {
    val current = cachedClient
    if (
      current != null &&
      cachedOrigin == state.origin &&
      cachedCertPem == state.certificatePem &&
      cachedResolvedIp == state.resolvedIp
    ) {
      return current
    }
    return synchronized(this) {
      val existing = cachedClient
      if (
        existing != null &&
        cachedOrigin == state.origin &&
        cachedCertPem == state.certificatePem &&
        cachedResolvedIp == state.resolvedIp
      ) {
        existing
      } else {
        buildClientForState(state).also {
          cachedClient = it
          cachedOrigin = state.origin
          cachedCertPem = state.certificatePem
          cachedResolvedIp = state.resolvedIp
        }
      }
    }
  }

  /**
   * Équivalent Android de `remappage-cabinet.ts` : si l'IP DHCP du PC Windows a changé,
   * redécouvre le cabinet via UDP par `clinicId` et met à jour `resolvedIp` sans relâcher
   * l'épinglage TLS ni le nom d'hôte d'origine.
   */
  suspend fun tryRemapLanIp(state: PairedClinicState): PairedClinicState? {
    val discovered = runCatching {
      com.example.core.security.LanDiscoveryAndPairing.discoverClinics(timeoutMs = 1200L)
    }.getOrDefault(emptyList())
    val match = discovered.firstOrNull { candidate ->
      candidate.id == state.clinicId ||
        candidate.origin.equals(state.origin, ignoreCase = true)
    } ?: return null
    val newIp = com.example.core.security.LanDiscoveryAndPairing.cleanAddress(match.address)
    if (newIp.isBlank() || newIp == state.resolvedIp) return null
    clinicStore.updateResolvedIp(newIp)
    return clinicStore.read()
  }

  override suspend fun checkHealth(): MindCareResult<Boolean> = withContext(Dispatchers.IO) {
    val state = clinicStore.read() ?: return@withContext MindCareResult.Err(
      MindCareError(MindCareErrorCode.NonAuthentifie, "Cabinet non appairé."),
    )
    executeRequest(state, path = "/api/health", method = "GET", body = null) { json ->
      json.optBoolean("ok", false)
    }
  }

  override suspend fun signIn(email: String, password: String): MindCareResult<String> = withContext(Dispatchers.IO) {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || password.isEmpty()) {
      return@withContext MindCareResult.Err(
        MindCareError(MindCareErrorCode.RegleMetier, "Veuillez saisir votre identifiant et votre mot de passe."),
      )
    }
    if (password.toByteArray(Charsets.UTF_8).size > 72) {
      return@withContext MindCareResult.Err(
        MindCareError(MindCareErrorCode.RegleMetier, "Le mot de passe dépasse 72 octets."),
      )
    }
    var state = clinicStore.read() ?: return@withContext MindCareResult.Err(
      MindCareError(MindCareErrorCode.NonAuthentifie, "Cabinet non appairé."),
    )

    val payload = JSONObject()
      .put("email", cleanEmail)
      .put("password", password)

    var lastException: IOException? = null
    for (attempt in 0..1) {
      val request = buildAuthorizedRequest(state, "/api/auth/sign-in", "POST", payload.toString())
      try {
        getClient(state).newCall(request).execute().use { response ->
          val rawBody = response.body?.string().orEmpty()
          val parsed = parseEnvelopeError(response.code, rawBody, "auth.signIn")
          if (parsed != null) return@withContext MindCareResult.Err(parsed)

          val json = JSONObject(rawBody)
          if (!json.optBoolean("ok", false)) {
            val code = mapServerCode(json.optString("code"), response.code)
            return@withContext MindCareResult.Err(MindCareError(code, defaultFrenchMessage(code), context = "auth.signIn"))
          }

          val sessionToken = extractCookieValue(response, "mc_session")
          val userId = json.optJSONObject("data")?.optString("userId").orEmpty()
          if (userId.isBlank() || sessionToken.isNullOrBlank()) {
            return@withContext MindCareResult.Err(
              MindCareError(MindCareErrorCode.Inattendu, "Réponse de session incomplète."),
            )
          }
          clinicStore.updateSession(sessionToken, userId)
          return@withContext MindCareResult.Ok(userId)
        }
      } catch (e: IOException) {
        lastException = e
        if (attempt == 0) {
          val remapped = tryRemapLanIp(state)
          if (remapped != null) {
            state = remapped
            continue
          }
        }
      }
    }
    MindCareResult.Err(
      MindCareError(
        MindCareErrorCode.HorsLigne,
        defaultFrenchMessage(MindCareErrorCode.HorsLigne),
        technical = lastException?.javaClass?.simpleName ?: "IOException",
        context = "auth.signIn",
      ),
    )
  }

  override suspend fun getSession(): MindCareResult<String?> = withContext(Dispatchers.IO) {
    val state = clinicStore.read() ?: return@withContext MindCareResult.Ok(null)
    if (state.sessionCookie.isNullOrBlank()) return@withContext MindCareResult.Ok(null)
    executeRequest(state, "/api/auth/session", "GET", null) { json ->
      val data = json.opt("data")
      if (data is JSONObject) {
        data.optString("userId").takeIf { it.isNotBlank() }
      } else {
        null
      }
    }.also { result ->
      if (result is MindCareResult.Ok && result.data == null) {
        clinicStore.clearSessionOnly()
      }
    }
  }

  override suspend fun signOut(): MindCareResult<Unit> = withContext(Dispatchers.IO) {
    val state = clinicStore.read()
    if (state != null && !state.sessionCookie.isNullOrBlank()) {
      runCatching {
        val req = buildAuthorizedRequest(state, "/api/auth/sign-out", "POST", "{}")
        getClient(state).newCall(req).execute().close()
      }
    }
    clinicStore.clearSessionOnly()
    MindCareResult.Ok(Unit)
  }

  override suspend fun select(spec: SelectSpec): MindCareResult<JSONArray> = withContext(Dispatchers.IO) {
    val state = clinicStore.read() ?: return@withContext MindCareResult.Err(
      MindCareError(MindCareErrorCode.NonAuthentifie, defaultFrenchMessage(MindCareErrorCode.NonAuthentifie)),
    )
    val body = JSONObject().apply {
      put("relation", spec.relation)
      put("columns", JSONArray(spec.columns))
      if (spec.filters != null) {
        put(
          "filters",
          JSONArray().apply {
            spec.filters.forEach { f ->
              put(
                JSONObject()
                  .put("column", f.column)
                  .put("op", f.op)
                  .put("value", f.value ?: JSONObject.NULL),
              )
            }
          },
        )
      }
      if (spec.order != null) {
        put(
          "order",
          JSONArray().apply {
            spec.order.forEach { o ->
              put(JSONObject().put("column", o.column).put("ascending", o.ascending))
            }
          },
        )
      }
      if (spec.limit != null) put("limit", spec.limit)
      if (spec.offset != null) put("offset", spec.offset)
    }

    executeRequest(state, "/api/db/select", "POST", body.toString()) { json ->
      json.optJSONArray("data") ?: JSONArray()
    }
  }

  override suspend fun rpc(name: String, args: Map<String, Any?>): MindCareResult<JSONArray> =
    withContext(Dispatchers.IO) {
      val state = clinicStore.read() ?: return@withContext MindCareResult.Err(
        MindCareError(MindCareErrorCode.NonAuthentifie, defaultFrenchMessage(MindCareErrorCode.NonAuthentifie)),
      )
      val argsJson = JSONObject().apply {
        args.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) }
      }
      val body = JSONObject()
        .put("name", name)
        .put("args", argsJson)

      executeRequest(state, "/api/db/rpc", "POST", body.toString(), timeoutOverrideSeconds = if (name.startsWith("get_analysis")) 35L else null) { json ->
        json.optJSONArray("data") ?: JSONArray()
      }
    }

  override suspend fun rpcObject(name: String, args: Map<String, Any?>): MindCareResult<JSONObject?> {
    return rpc(name, args).map { arr ->
      if (arr.length() == 0 || arr.isNull(0)) null else arr.optJSONObject(0)
    }
  }

  fun buildAuthorizedRequest(
    state: PairedClinicState,
    path: String,
    method: String,
    jsonBody: String?,
  ): Request {
    val cleanOrigin = state.origin.removeSuffix("/")
    val uri = URI(cleanOrigin)
    val hostHeader = if (uri.port > 0) "${uri.host}:${uri.port}" else uri.host

    val builder = Request.Builder()
      .url("$cleanOrigin$path")
      .header("Host", hostHeader)
      .header("Accept", "application/json")

    // proxy-cabinet.ts exige Origin === origin sur toute mutation (POST/PATCH/DELETE)
    if (method != "GET" && method != "HEAD" && method != "OPTIONS") {
      builder.header("Origin", cleanOrigin)
    }
    if (!state.deviceToken.isNullOrBlank()) {
      builder.header("x-mindcare-device", state.deviceToken)
    }
    if (!state.sessionCookie.isNullOrBlank()) {
      builder.header("Cookie", "mc_session=${state.sessionCookie}")
    }

    if (method == "POST") {
      val body = (jsonBody ?: "{}").toRequestBody(JSON_MEDIA)
      builder.post(body)
    } else {
      builder.get()
    }
    return builder.build()
  }

  private suspend fun <T> executeRequest(
    initialState: PairedClinicState,
    path: String,
    method: String,
    body: String?,
    timeoutOverrideSeconds: Long? = null,
    decode: (JSONObject) -> T,
  ): MindCareResult<T> {
    var state = initialState
    var lastException: IOException? = null
    for (attempt in 0..1) {
      val req = buildAuthorizedRequest(state, path, method, body)
      val client = if (timeoutOverrideSeconds != null) {
        getClient(state).newBuilder().readTimeout(timeoutOverrideSeconds, TimeUnit.SECONDS).build()
      } else {
        getClient(state)
      }

      try {
        client.newCall(req).execute().use { response ->
          val raw = response.body?.string().orEmpty()
          val envError = parseEnvelopeError(response.code, raw, path)
          if (envError != null) return MindCareResult.Err(envError)

          val json = runCatching { JSONObject(raw) }.getOrNull()
            ?: return MindCareResult.Err(
              MindCareError(MindCareErrorCode.Inattendu, defaultFrenchMessage(MindCareErrorCode.Inattendu), context = path),
            )
          if (!json.optBoolean("ok", false)) {
            val errCode = mapServerCode(json.optString("code").takeIf { it.isNotBlank() }, response.code)
            return MindCareResult.Err(
              MindCareError(errCode, defaultFrenchMessage(errCode), context = path),
            )
          }
          return MindCareResult.Ok(decode(json))
        }
      } catch (e: IOException) {
        lastException = e
        if (attempt == 0) {
          val remapped = tryRemapLanIp(state)
          if (remapped != null) {
            state = remapped
            continue
          }
        }
      }
    }
    return MindCareResult.Err(
      MindCareError(
        MindCareErrorCode.HorsLigne,
        defaultFrenchMessage(MindCareErrorCode.HorsLigne),
        technical = lastException?.javaClass?.simpleName ?: "IOException",
        context = path,
      ),
    )
  }

  private fun parseEnvelopeError(statusCode: Int, rawBody: String, context: String): MindCareError? {
    if (statusCode in 200..299) return null
    val json = runCatching { JSONObject(rawBody) }.getOrNull()
    val proxyError = json?.optString("error")
    if (statusCode == 403 && proxyError == "cabinet-indisponible") {
      return MindCareError(
        code = MindCareErrorCode.PosteRevoque,
        message = defaultFrenchMessage(MindCareErrorCode.PosteRevoque),
        technical = "proxy:403",
        context = context,
      )
    }
    val rawCode = json?.optString("code")?.takeIf { it.isNotBlank() }
    val mapped = mapServerCode(rawCode, statusCode)
    return MindCareError(
      code = mapped,
      message = defaultFrenchMessage(mapped),
      technical = "http:$statusCode",
      context = context,
    )
  }

  private fun extractCookieValue(response: Response, cookieName: String): String? {
    val cookies = response.headers("Set-Cookie")
    for (header in cookies) {
      val firstPart = header.substringBefore(';').trim()
      val eqIndex = firstPart.indexOf('=')
      if (eqIndex > 0) {
        val name = firstPart.substring(0, eqIndex).trim()
        val value = firstPart.substring(eqIndex + 1).trim()
        if (name == cookieName && value.isNotEmpty()) return value
      }
    }
    return null
  }

  private companion object {
    val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
  }
}
