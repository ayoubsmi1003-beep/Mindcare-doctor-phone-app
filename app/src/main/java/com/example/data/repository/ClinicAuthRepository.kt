package com.example.data.repository

import android.content.Context
import com.example.core.security.DiscoveredClinic
import com.example.core.security.LanDiscoveryAndPairing
import com.example.core.security.PairedClinicState
import com.example.core.security.SecureClinicStore
import com.example.data.network.DbPort
import com.example.data.network.MindCareError
import com.example.data.network.MindCareErrorCode
import com.example.data.network.MindCareResult
import com.example.data.network.SelectFilter
import com.example.data.network.SelectSpec
import com.example.data.network.map
import com.example.domain.model.CabinetInfo
import com.example.domain.model.PractitionerProfile
import org.json.JSONObject

class ClinicAuthRepository(
  private val clinicStore: SecureClinicStore,
  private val dbPort: DbPort,
) {
  val pairedStateFlow = clinicStore.stateFlow

  suspend fun getPairedState(): PairedClinicState? = clinicStore.read()

  suspend fun discoverClinics(
    context: Context? = null,
    targetHosts: List<String> = emptyList(),
  ): List<DiscoveredClinic> =
    LanDiscoveryAndPairing.discoverClinics(context = context, targetHosts = targetHosts)

  suspend fun discoverClinicAtHost(
    hostOrIp: String,
    context: Context? = null,
  ): List<DiscoveredClinic> {
    val clean = hostOrIp.trim()
    if (clean.isEmpty()) return emptyList()
    return LanDiscoveryAndPairing.discoverClinics(
      context = context,
      timeoutMs = 1800L,
      targetHosts = listOf(clean),
    )
  }

  suspend fun pairWithClinic(
    clinic: DiscoveredClinic,
    invitationSecret: String,
    deviceLabel: String,
  ): Result<PairedClinicState> {
    return LanDiscoveryAndPairing.pairWithClinic(
      clinic = clinic,
      rawSecret = invitationSecret,
      deviceLabel = deviceLabel,
    ).map { paired ->
      val cleanIp = LanDiscoveryAndPairing.cleanAddress(clinic.address).takeIf { it.isNotBlank() }
      val state = PairedClinicState(
        clinicId = paired.clinicId,
        origin = paired.origin,
        certificatePem = paired.certificatePem,
        certificateFingerprint = paired.certificateFingerprint,
        deviceId = paired.deviceId,
        deviceToken = paired.deviceToken,
        sessionCookie = null,
        lastUserId = null,
        deviceLabel = deviceLabel,
        resolvedIp = cleanIp,
      )
      clinicStore.save(state)
      state
    }
  }

  suspend fun configureManualClinic(
    rawOrigin: String,
    clinicId: String,
    certificatePem: String,
    deviceToken: String?,
    resolvedIp: String? = null,
  ): Result<PairedClinicState> = runCatching {
    val validOrigin = LanDiscoveryAndPairing.validateLanClinicOrigin(rawOrigin)
    val certFingerprint = if (certificatePem.isNotBlank()) {
      val cert = com.example.core.security.ClinicCertificatePinning.parsePemCertificate(certificatePem)
      com.example.core.security.ClinicCertificatePinning.sha256Fingerprint(cert)
    } else {
      "Configuration manuelle"
    }
    val hostFromOrigin = runCatching { java.net.URI(validOrigin).host }.getOrNull()
    val effectiveIp = LanDiscoveryAndPairing.cleanAddress(resolvedIp).takeIf { it.isNotBlank() }
      ?: hostFromOrigin?.takeIf { Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(it) }
    val state = PairedClinicState(
      clinicId = clinicId.ifBlank { "manual-clinic" },
      origin = validOrigin,
      certificatePem = certificatePem.trim(),
      certificateFingerprint = certFingerprint,
      deviceId = null,
      deviceToken = deviceToken?.trim()?.takeIf { it.isNotBlank() },
      resolvedIp = effectiveIp,
    )
    clinicStore.save(state)
    state
  }

  suspend fun checkHealth(): MindCareResult<Boolean> = dbPort.checkHealth()

  suspend fun signIn(email: String, password: String): MindCareResult<String> =
    dbPort.signIn(email, password)

  suspend fun verifySession(): MindCareResult<String?> = dbPort.getSession()

  suspend fun signOut(): MindCareResult<Unit> = dbPort.signOut()

  suspend fun unpairClinic() {
    runCatching { dbPort.signOut() }
    clinicStore.clearAll()
  }

  suspend fun getMyCabinet(): MindCareResult<CabinetInfo?> {
    return dbPort.rpcObject("get_my_cabinet").map { row ->
      row?.let {
        CabinetInfo(
          id = it.optString("id"),
          name = it.optString("name", "Cabinet MindCare"),
          address = it.optStr("address"),
          phone = it.optStr("phone"),
        )
      }
    }
  }

  suspend fun updateCabinet(name: String, address: String?, phone: String?): MindCareResult<Unit> {
    val patch = JSONObject().apply {
      put("name", name.trim())
      put("address", address?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
      put("phone", phone?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
    }
    return dbPort.rpc("update_cabinet", mapOf("p_patch" to patch.toString())).map { Unit }
  }

  suspend fun getMyProfile(): MindCareResult<PractitionerProfile?> {
    val sessionUserId = clinicStore.read()?.lastUserId
    val profileRes = dbPort.rpcObject("get_my_profile")
    val role = if (!sessionUserId.isNullOrBlank()) {
      when (
        val sel = dbPort.select(
          SelectSpec(
            relation = "profiles",
            columns = listOf("id", "role", "full_name"),
            filters = listOf(SelectFilter("id", "eq", sessionUserId)),
            limit = 1,
          ),
        )
      ) {
        is MindCareResult.Ok -> sel.data.optJSONObject(0)?.optStr("role") ?: "practitioner"
        is MindCareResult.Err -> "practitioner"
      }
    } else {
      "practitioner"
    }

    return profileRes.map { row ->
      if (row == null) null
      else {
        val sig = row.optJSONObject("signature_block")
        PractitionerProfile(
          id = row.optString("id"),
          fullName = row.optString("full_name", "Médecin"),
          role = role,
          title = row.optStr("title"),
          specialityFr = row.optStr("speciality_fr"),
          specialityAr = row.optStr("speciality_ar"),
          orderNumber = row.optStr("order_number"),
          phone = row.optStr("phone"),
          fullNameAr = sig?.optStr("full_name_ar"),
        )
      }
    }
  }

  suspend fun updateProfile(
    fullName: String,
    title: String?,
    specialityFr: String?,
    orderNumber: String?,
    phone: String?,
  ): MindCareResult<Unit> {
    val patch = JSONObject().apply {
      put("full_name", fullName.trim())
      put("title", title?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
      put("speciality_fr", specialityFr?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
      put("order_number", orderNumber?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
      put("phone", phone?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
    }
    return dbPort.rpc("update_profile", mapOf("p_patch" to patch.toString())).map { Unit }
  }
}
