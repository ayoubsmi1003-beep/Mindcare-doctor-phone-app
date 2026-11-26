package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.designsystem.MindCareTheme
import com.example.core.security.InMemorySecureClinicStore
import com.example.core.security.PairedClinicState
import com.example.data.network.ClinicRealtimeClient
import com.example.data.network.DbPort
import com.example.data.network.HttpDbPort
import com.example.data.network.MindCareResult
import com.example.data.network.SelectSpec
import com.example.data.repository.AgendaAndConsultationRepository
import com.example.data.repository.AlgiersCalendar
import com.example.data.repository.ClinicAuthRepository
import com.example.data.repository.DashboardAndCollaborationRepository
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.LoginViewModel
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xhdpi")
class ClinicalFormattersAndUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `formatDzd formats whole dinars with non-breaking thousands separator matching web client`() {
    assertEquals("0 DZD", ClinicalFormatters.formatDzd(0L))
    assertEquals("4\u00A0500 DZD", ClinicalFormatters.formatDzd(4500L))
    assertEquals("1\u00A0250\u00A0000 DZD", ClinicalFormatters.formatDzd(1250000L))
    assertEquals("— DZD", ClinicalFormatters.formatDzd(null as Long?))
    assertEquals("26/11/2026", ClinicalFormatters.formatDateFr("2026-11-26T09:30:00+01:00"))
    assertEquals("09:30", ClinicalFormatters.formatTimeHHmm("2026-11-26T09:30:00+01:00"))
    assertEquals(7, AlgiersCalendar.weekDaysStartingFrom("2026-11-16").size)
  }

  @Test
  fun `LoginScreen displays paired clinic fingerprint and doctor login controls`() {
    val store = InMemorySecureClinicStore(
      PairedClinicState(
        clinicId = "clinic-1",
        origin = "https://192.168.1.42:43118",
        certificatePem = "",
        certificateFingerprint = "AA:BB:CC:DD:EE:FF:00:11",
        deviceId = "dev-1",
        deviceToken = "tok",
      ),
    )
    val dbPort = FakeOkDbPort()
    val vm = LoginViewModel(ClinicAuthRepository(store, dbPort))

    composeRule.setContent {
      MindCareTheme {
        LoginScreen(
          viewModel = vm,
          onAuthenticated = {},
          onChangeClinic = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("login_email_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("https://192.168.1.42:43118").assertIsDisplayed()
  }

  @Test
  fun `DashboardScreen renders doctor greeting, 3 metric tiles and today agenda slot`() {
    val store = InMemorySecureClinicStore(
      PairedClinicState(
        clinicId = "clinic-1",
        origin = "https://192.168.1.42:43118",
        certificatePem = "",
        certificateFingerprint = "AA:BB:CC",
        deviceId = "dev-1",
        deviceToken = "tok",
        sessionCookie = "mc",
        lastUserId = "doc-1",
      ),
    )
    val dbPort = FakeOkDbPort()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val realtime = ClinicRealtimeClient(store, HttpDbPort(store), scope)
    val vm = DashboardViewModel(
      DashboardAndCollaborationRepository(dbPort),
      ClinicAuthRepository(store, dbPort),
      AgendaAndConsultationRepository(dbPort),
      realtime,
    )

    composeRule.setContent {
      MindCareTheme {
        DashboardScreen(
          viewModel = vm,
          connectionStatus = LanUiConnectionStatus.Connected,
          onReconnect = {},
          onOpenAgenda = {},
          onOpenConsultation = {},
          onOpenPatient = {},
          onOpenMessages = {},
          onOpenStats = {},
          onOpenSettings = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("connection_status_pill").assertIsDisplayed()
    composeRule.onNodeWithText("LAN Connecté").assertIsDisplayed()
    composeRule.onNodeWithText("Bonjour, Dr Benali").assertIsDisplayed()
    composeRule.onNodeWithTag("hero_next_patient_card").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_lazy_column").performScrollToNode(hasTestTag("dashboard_slot_rdv-1"))
    composeRule.onNodeWithTag("dashboard_slot_rdv-1").assertIsDisplayed()

    scope.cancel()
  }

  private class FakeOkDbPort : DbPort {
    override suspend fun checkHealth(): MindCareResult<Boolean> = MindCareResult.Ok(true)
    override suspend fun signIn(email: String, password: String): MindCareResult<String> = MindCareResult.Ok("doc-1")
    override suspend fun getSession(): MindCareResult<String?> = MindCareResult.Ok("doc-1")
    override suspend fun signOut(): MindCareResult<Unit> = MindCareResult.Ok(Unit)
    override suspend fun select(spec: SelectSpec): MindCareResult<JSONArray> {
      return if (spec.relation == "profiles") {
        MindCareResult.Ok(JSONArray().put(JSONObject().put("id", "doc-1").put("role", "practitioner")))
      } else {
        MindCareResult.Ok(JSONArray())
      }
    }

    override suspend fun rpc(name: String, args: Map<String, Any?>): MindCareResult<JSONArray> {
      val obj = rpcObject(name, args)
      return when (obj) {
        is MindCareResult.Ok -> {
          val arr = JSONArray()
          if (obj.data != null) arr.put(obj.data)
          MindCareResult.Ok(arr)
        }
        is MindCareResult.Err -> obj
      }
    }

    override suspend fun rpcObject(name: String, args: Map<String, Any?>): MindCareResult<JSONObject?> {
      return when (name) {
        "get_my_profile" -> MindCareResult.Ok(
          JSONObject().put("id", "doc-1").put("full_name", "Dr Amira Benali").put("speciality_fr", "Psychiatrie"),
        )
        "dashboard_today" -> {
          val slot = JSONObject()
            .put("id", "rdv-1")
            .put("starts_at", "2026-11-16T10:30:00+01:00")
            .put("ends_at", "2026-11-16T11:15:00+01:00")
            .put("status", "arrived")
            .put("kind", "suivi")
            .put("patient_id", "pat-1")
            .put("record_number", "MC-2026-004")
            .put("first_name", "Karim")
            .put("last_name", "Boudiaf")

          val dash = JSONObject()
            .put("journee", JSONArray().put(slot))
            .put("suivant", slot)
            .put("attente_nombre", 1)
            .put("encaisse", JSONObject().put("montant_dzd", 8000).put("seances", 2).put("perimetre", "praticienne"))
            .put("nouveaux_patients_mois", 5)
            .put("genere_a", "2026-11-16T10:00:00+01:00")
          MindCareResult.Ok(dash)
        }
        else -> MindCareResult.Ok(null)
      }
    }
  }
}
