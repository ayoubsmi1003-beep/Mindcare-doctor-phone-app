package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@JsonClass(generateAdapter = true)
data class PairedClinicState(
  val clinicId: String,
  val origin: String,
  val certificatePem: String,
  val certificateFingerprint: String,
  val deviceId: String?,
  val deviceToken: String?,
  val sessionCookie: String? = null,
  val lastUserId: String? = null,
  val deviceLabel: String = "Téléphone médecin",
  val resolvedIp: String? = null,
)

interface SecureClinicStore {
  val stateFlow: Flow<PairedClinicState?>
  suspend fun read(): PairedClinicState?
  suspend fun save(state: PairedClinicState)
  suspend fun updateSession(sessionCookie: String?, userId: String?)
  suspend fun updateResolvedIp(ip: String?)
  suspend fun clearSessionOnly()
  suspend fun clearAll()
}

private val Context.clinicDataStore by preferencesDataStore(name = "mindcare_secure_vault")

class KeystoreSecureClinicStore(
  private val context: Context,
) : SecureClinicStore {

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val adapter = moshi.adapter(PairedClinicState::class.java)
  private val prefKey = stringPreferencesKey("sealed_clinic_state_v1")

  override val stateFlow: Flow<PairedClinicState?> =
    context.clinicDataStore.data.map { prefs ->
      val sealed = prefs[prefKey] ?: return@map null
      decrypt(sealed)
    }

  override suspend fun read(): PairedClinicState? = stateFlow.first()

  override suspend fun save(state: PairedClinicState) {
    val json = adapter.toJson(state)
    val sealed = encrypt(json)
    context.clinicDataStore.edit { prefs ->
      prefs[prefKey] = sealed
    }
  }

  override suspend fun updateSession(sessionCookie: String?, userId: String?) {
    val current = read() ?: return
    save(current.copy(sessionCookie = sessionCookie, lastUserId = userId))
  }

  override suspend fun updateResolvedIp(ip: String?) {
    val current = read() ?: return
    if (current.resolvedIp == ip) return
    save(current.copy(resolvedIp = ip))
  }

  override suspend fun clearSessionOnly() {
    val current = read() ?: return
    save(current.copy(sessionCookie = null, lastUserId = null))
  }

  override suspend fun clearAll() {
    context.clinicDataStore.edit { it.clear() }
  }

  private fun getOrCreateMasterKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec = KeyGenParameterSpec.Builder(
      KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    generator.init(spec)
    return generator.generateKey()
  }

  private fun encrypt(plainText: String): String {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
    val combined = ByteArray(1 + iv.size + encrypted.size)
    combined[0] = iv.size.toByte()
    System.arraycopy(iv, 0, combined, 1, iv.size)
    System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
    return Base64.encodeToString(combined, Base64.NO_WRAP)
  }

  private fun decrypt(encoded: String): PairedClinicState? {
    return runCatching {
      val combined = Base64.decode(encoded, Base64.NO_WRAP)
      if (combined.size < 14) return null
      val ivLen = combined[0].toInt() and 0xFF
      if (ivLen !in 12..16 || combined.size <= 1 + ivLen) return null
      val iv = combined.copyOfRange(1, 1 + ivLen)
      val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
      val plainJson = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
      adapter.fromJson(plainJson)
    }.getOrNull()
  }

  private companion object {
    const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    const val KEY_ALIAS = "mindcare_clinic_vault_key_v1"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
  }
}

class InMemorySecureClinicStore(
  initial: PairedClinicState? = null,
) : SecureClinicStore {
  private val state = MutableStateFlow(initial)
  override val stateFlow: Flow<PairedClinicState?> = state
  override suspend fun read(): PairedClinicState? = state.value
  override suspend fun save(state: PairedClinicState) {
    this.state.value = state
  }
  override suspend fun updateSession(sessionCookie: String?, userId: String?) {
    state.value = state.value?.copy(sessionCookie = sessionCookie, lastUserId = userId)
  }
  override suspend fun updateResolvedIp(ip: String?) {
    state.value = state.value?.copy(resolvedIp = ip)
  }
  override suspend fun clearSessionOnly() {
    state.value = state.value?.copy(sessionCookie = null, lastUserId = null)
  }
  override suspend fun clearAll() {
    state.value = null
  }
}
