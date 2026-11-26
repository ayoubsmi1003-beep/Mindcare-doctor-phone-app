package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.BuildConfig
import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.preview.DevPreviewDbPort
import com.example.core.security.InMemorySecureClinicStore
import com.example.core.security.KeystoreSecureClinicStore
import com.example.core.security.PairedClinicState
import com.example.core.security.SecureClinicStore
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.DbPort
import com.example.data.network.HttpDbPort
import com.example.data.network.MindCareResult
import com.example.data.network.SelectSpec
import com.example.data.repository.AgendaAndConsultationRepository
import com.example.data.repository.ClinicAuthRepository
import com.example.data.repository.DashboardAndCollaborationRepository
import com.example.data.repository.FinanceAndDocumentsRepository
import com.example.data.repository.PatientsAndClinicalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject

private class SwitchableDbPort(
  private val livePort: DbPort,
  private val previewPortProvider: () -> DbPort?,
) : DbPort {
  private fun active(): DbPort = previewPortProvider() ?: livePort
  override suspend fun checkHealth(): MindCareResult<Boolean> = active().checkHealth()
  override suspend fun signIn(email: String, password: String): MindCareResult<String> = active().signIn(email, password)
  override suspend fun getSession(): MindCareResult<String?> = active().getSession()
  override suspend fun signOut(): MindCareResult<Unit> = active().signOut()
  override suspend fun select(spec: SelectSpec): MindCareResult<JSONArray> = active().select(spec)
  override suspend fun rpc(name: String, args: Map<String, Any?>): MindCareResult<JSONArray> = active().rpc(name, args)
  override suspend fun rpcObject(name: String, args: Map<String, Any?>): MindCareResult<JSONObject?> =
    active().rpcObject(name, args)
}

private class SwitchableClinicStore(
  private val realStore: SecureClinicStore,
) : SecureClinicStore {
  @Volatile var previewStore: InMemorySecureClinicStore? = null
  private fun active(): SecureClinicStore = previewStore ?: realStore
  override val stateFlow = realStore.stateFlow
  override suspend fun read() = active().read()
  override suspend fun save(state: PairedClinicState) = active().save(state)
  override suspend fun updateSession(sessionCookie: String?, userId: String?) = active().updateSession(sessionCookie, userId)
  override suspend fun updateResolvedIp(ip: String?) = active().updateResolvedIp(ip)
  override suspend fun clearSessionOnly() = active().clearSessionOnly()
  override suspend fun clearAll() {
    if (previewStore != null) {
      previewStore = null
    } else {
      realStore.clearAll()
    }
  }
}

class MindCareAppContainer(
  val appContext: Context,
  storeOverride: SecureClinicStore? = null,
) {
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val realClinicStore: SecureClinicStore = storeOverride ?: KeystoreSecureClinicStore(appContext)
  private val switchableStore = SwitchableClinicStore(realClinicStore)
  val clinicStore: SecureClinicStore = switchableStore

  val httpDbPort: HttpDbPort = HttpDbPort(clinicStore)
  private val _isPreviewMode = MutableStateFlow(false)
  val isPreviewMode: StateFlow<Boolean> = _isPreviewMode.asStateFlow()

  private var devPreviewDbPort: DevPreviewDbPort? = null

  val dbPort: DbPort = SwitchableDbPort(
    livePort = httpDbPort,
    previewPortProvider = { if (BuildConfig.DEBUG && _isPreviewMode.value) devPreviewDbPort else null },
  )

  val realtimeClient = ClinicRealtimeClient(
    clinicStore = clinicStore,
    httpDbPort = httpDbPort,
    scope = appScope,
  )

  val authRepository = ClinicAuthRepository(clinicStore, dbPort)
  val dashboardRepository = DashboardAndCollaborationRepository(dbPort)
  val patientsRepository = PatientsAndClinicalRepository(dbPort)
  val agendaRepository = AgendaAndConsultationRepository(dbPort)
  val financeDocsRepository = FinanceAndDocumentsRepository(dbPort)

  private val _isWifiConnected = MutableStateFlow(checkCurrentWifiConnected())
  val isWifiConnected: StateFlow<Boolean> = _isWifiConnected

  val connectionStatus: StateFlow<LanUiConnectionStatus> = combine(
    _isWifiConnected,
    realtimeClient.connectionState,
    _isPreviewMode,
  ) { wifiUp, sseState, preview ->
    when {
      BuildConfig.DEBUG && preview -> LanUiConnectionStatus.Connected
      !wifiUp -> LanUiConnectionStatus.WifiDisconnected
      else -> sseState
    }
  }.stateIn(
    scope = appScope,
    started = SharingStarted.Eagerly,
    initialValue = LanUiConnectionStatus.Connecting,
  )

  fun enterLocalPreviewMode(): Boolean {
    if (!BuildConfig.DEBUG) return false
    realtimeClient.stop()
    devPreviewDbPort = DevPreviewDbPort()
    switchableStore.previewStore = InMemorySecureClinicStore(
      PairedClinicState(
        clinicId = "preview-local",
        origin = "https://cabinet-apercu.local:43118",
        certificatePem = "",
        certificateFingerprint = "MODE APERÇU LOCAL",
        deviceId = "preview-device",
        deviceToken = null,
        sessionCookie = "preview-session",
        lastUserId = "prev-doc-1",
        deviceLabel = "Aperçu Dev",
      ),
    )
    _isPreviewMode.value = true
    return true
  }

  fun exitLocalPreviewMode() {
    _isPreviewMode.value = false
    switchableStore.previewStore = null
    devPreviewDbPort = null
  }

  private var networkCallback: ConnectivityManager.NetworkCallback? = null

  fun startNetworkMonitoring() {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    if (networkCallback != null) return

    val request = NetworkRequest.Builder()
      .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
      .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
      .build()

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        _isWifiConnected.value = true
        realtimeClient.reconnectNow()
      }

      override fun onLost(network: Network) {
        val stillConnected = checkCurrentWifiConnected()
        _isWifiConnected.value = stillConnected
        if (!stillConnected) {
          realtimeClient.markWifiLost()
        }
      }
    }
    networkCallback = callback
    runCatching { cm.registerNetworkCallback(request, callback) }
    _isWifiConnected.value = checkCurrentWifiConnected()
  }

  private fun checkCurrentWifiConnected(): Boolean {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
  }
}
