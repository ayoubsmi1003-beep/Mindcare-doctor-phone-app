package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
import com.example.data.repository.FinanceAndDocumentsRepository
import com.example.data.repository.PatientsAndClinicalRepository
import com.example.ui.agenda.AgendaScreen
import com.example.ui.agenda.AgendaViewModel
import com.example.ui.consultation.ConsultationScreen
import com.example.ui.consultation.ConsultationViewModel
import com.example.ui.finance.FinanceScreen
import com.example.ui.finance.FinanceViewModel
import com.example.ui.patients.PatientDetailScreen
import com.example.ui.patients.PatientDetailViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import com.example.core.MindCareAppContainer
import com.example.core.designsystem.MindCareTab
import com.example.core.preview.DevPreviewDbPort
import com.example.ui.alex.AlexDemoScreen
import com.example.ui.documents.DocumentsScreen
import com.example.ui.documents.DocumentsViewModel
import com.example.ui.finance.StatistiquesScreen
import com.example.ui.medications.MedicationsScreen
import com.example.ui.medications.MedicationsViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xhdpi")
class ClinicalScreensFlowTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `PatientDetailScreen switches across Apercu, Clinique measurements and Traitements adverse events`() {
    val dbPort = RichClinicalFakeDbPort()
    val vm = PatientDetailViewModel(
      patientId = "pat-1",
      patientsRepo = PatientsAndClinicalRepository(dbPort),
      financeDocsRepo = FinanceAndDocumentsRepository(dbPort),
      agendaRepo = AgendaAndConsultationRepository(dbPort),
    )

    composeRule.setContent {
      MindCareTheme {
        PatientDetailScreen(
          viewModel = vm,
          onBack = {},
          onOpenConsultation = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("Karim Boudiaf").assertIsDisplayed()
    composeRule.onNodeWithTag("patient_edit_button").assertIsDisplayed()

    composeRule.onNodeWithTag("patient_tab_clinique").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_add_measurement").assertIsDisplayed()
    composeRule.onNodeWithText("Constantes & mesures").assertIsDisplayed()
    composeRule.onNodeWithText("72.5 kg").assertIsDisplayed()

    composeRule.onNodeWithTag("patient_tab_traitements").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_add_adverse_event").assertIsDisplayed()
    composeRule.onNodeWithText("Effets indésirables déclarés").assertIsDisplayed()
    composeRule.onNodeWithText("Allergies déclarées").assertIsDisplayed()
  }

  @Test
  fun `ConsultationScreen displays safety context, SOAP fields and scale trigger`() {
    val dbPort = RichClinicalFakeDbPort()
    val vm = ConsultationViewModel(
      consultationId = "cons-1",
      agendaRepo = AgendaAndConsultationRepository(dbPort),
      financeRepo = FinanceAndDocumentsRepository(dbPort),
      patientsRepo = PatientsAndClinicalRepository(dbPort),
    )

    composeRule.setContent {
      MindCareTheme {
        ConsultationScreen(
          viewModel = vm,
          onBack = {},
          onOpenPatient = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("consultation_clinical_context").assertIsDisplayed()
    composeRule.onNodeWithText("Allergies : Pénicilline").assertIsDisplayed()
    composeRule.onNodeWithTag("consultation_run_scale_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("consultation_raw_notes").assertIsDisplayed()
  }

  @Test
  fun `AgendaScreen renders week ribbon, timeline entry and opens detail sheet on click`() {
    val store = InMemorySecureClinicStore(
      PairedClinicState(
        clinicId = "clinic-1",
        origin = "https://192.168.1.42:43118",
        certificatePem = "",
        certificateFingerprint = "AA:BB",
        deviceId = "dev-1",
        deviceToken = "tok",
        sessionCookie = "mc",
        lastUserId = "doc-1",
      ),
    )
    val dbPort = RichClinicalFakeDbPort()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val realtime = ClinicRealtimeClient(store, HttpDbPort(store), scope)
    val vm = AgendaViewModel(
      AgendaAndConsultationRepository(dbPort),
      ClinicAuthRepository(store, dbPort),
      PatientsAndClinicalRepository(dbPort),
      realtime,
    )

    composeRule.setContent {
      MindCareTheme {
        AgendaScreen(
          viewModel = vm,
          onOpenConsultation = {},
          onOpenPatient = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("agenda_today_button").assertIsDisplayed()
    composeRule.onNodeWithTag("agenda_card_rdv-1").assertIsDisplayed()
    composeRule.onNodeWithTag("agenda_card_rdv-1").performClick()
    composeRule.waitForIdle()
    composeRule.onAllNodesWithText("Karim Boudiaf").assertCountEquals(2)

    scope.cancel()
  }

  @Test
  fun `FinanceScreen renders KPIs, animated chart, breakdowns and filters unpaid on click`() {
    val dbPort = RichClinicalFakeDbPort()
    val vm = FinanceViewModel(FinanceAndDocumentsRepository(dbPort))

    composeRule.setContent {
      MindCareTheme {
        FinanceScreen(
          viewModel = vm,
          onOpenStats = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("finance_kpi_impayes").assertIsDisplayed()
    composeRule.onNodeWithTag("finance_daily_chart").assertIsDisplayed()
    composeRule.onNodeWithTag("finance_lazy_column").performScrollToNode(hasTestTag("finance_daily_chart"))
    composeRule.onNodeWithText("Échéances à venir").assertIsDisplayed()

    composeRule.onNodeWithTag("finance_kpi_impayes").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Impayés (1)").assertIsDisplayed()
  }

  @Test
  fun `Preview mode lets user enter from PairingScreen, browse tabs, and exit back without erasing pairing store`() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val store = InMemorySecureClinicStore(null)
    val container = MindCareAppContainer(appContext = context, storeOverride = store)

    composeRule.setContent {
      MindCareTheme {
        MindCareAppRoot(container = container)
      }
    }
    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeRule.onNodeWithTag("pairing_enter_preview_button").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }

    composeRule.onNodeWithTag("pairing_enter_preview_button").performClick()
    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeRule.onNodeWithTag("dev_preview_mode_banner").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    assertTrue(container.isPreviewMode.value)
    composeRule.waitForIdle()

    // Vérifie que le tableau de bord d'aperçu charge bien les données locales
    composeRule.onNodeWithTag("dashboard_lazy_column").assertIsDisplayed()
    composeRule.onNodeWithTag(MindCareTab.Agenda.testTag).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("agenda_lazy_column").assertIsDisplayed()

    composeRule.onNodeWithTag(MindCareTab.Patients.testTag).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Meriem Khelifi").assertIsDisplayed()

    composeRule.onNodeWithTag(MindCareTab.Finances.testTag).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("finance_lazy_column").assertIsDisplayed()

    // Quitter le mode aperçu ramène vers PairingScreen
    composeRule.onNodeWithTag("exit_preview_mode_button").performClick()
    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeRule.onNodeWithTag("pairing_enter_preview_button").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    assertFalse(container.isPreviewMode.value)
  }

  @Test
  fun `StatistiquesScreen renders charts and opens nominative drilldown sheet on KPI click`() {
    val dbPort = DevPreviewDbPort()
    val vm = FinanceViewModel(FinanceAndDocumentsRepository(dbPort))

    composeRule.setContent {
      MindCareTheme {
        StatistiquesScreen(
          viewModel = vm,
          onBack = {},
          onOpenPatient = {},
          onOpenConsultation = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("stats_kpi_seances").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_sessions_chart"))
    composeRule.onNodeWithTag("stats_sessions_chart").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_new_returning_card"))
    composeRule.onNodeWithTag("stats_new_returning_card").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_weekdays_chart"))
    composeRule.onNodeWithTag("stats_weekdays_chart").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_quality_card"))
    composeRule.onNodeWithTag("stats_quality_card").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_delays_chart"))
    composeRule.onNodeWithTag("stats_delays_chart").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_methode_card"))
    composeRule.onNodeWithTag("stats_methode_card").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Fenêtre active & comparaison").assertIsDisplayed()

    composeRule.onNodeWithTag("stats_lazy_column").performScrollToNode(hasTestTag("stats_kpi_seances"))
    composeRule.onNodeWithTag("stats_kpi_seances").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("stats_drilldown_sheet").assertIsDisplayed()
  }

  @Test
  fun `MedicationsScreen displays workload KPIs, review filter and DCI catalog`() {
    val dbPort = DevPreviewDbPort()
    val vm = MedicationsViewModel(PatientsAndClinicalRepository(dbPort))

    composeRule.setContent {
      MindCareTheme {
        MedicationsScreen(
          viewModel = vm,
          onBack = {},
          onOpenPatient = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("meds_kpi_review").assertIsDisplayed()
    composeRule.onNodeWithTag("meds_filter_revue").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("meds_tab_catalogue").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("meds_catalog_search_input").assertIsDisplayed()
    composeRule.onNodeWithTag("catalog_card_med-1").assertIsDisplayed()
  }

  @Test
  fun `DocumentsScreen displays issued docs, drafts tab and editable A5 stationery studio`() {
    val dbPort = DevPreviewDbPort()
    val vm = DocumentsViewModel(
      financeDocsRepo = FinanceAndDocumentsRepository(dbPort),
      patientsRepo = PatientsAndClinicalRepository(dbPort),
    )

    composeRule.setContent {
      MindCareTheme {
        DocumentsScreen(
          viewModel = vm,
          onBack = {},
          onOpenPatient = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("documents_create_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("documents_tab_brouillons").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("documents_tab_emis").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("documents_search_input").assertIsDisplayed()

    composeRule.onNodeWithTag("documents_create_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("document_studio_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("doc_template_body_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("studio_type_suivi_medical").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("doc_stationery_preview_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dialog_issue_document_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("document_preview_print_btn").assertIsDisplayed()
  }

  @Test
  fun `AlexDemoScreen renders local Lune orb and responds offline for Dr Larbi`() {
    composeRule.setContent {
      MindCareTheme {
        AlexDemoScreen(
          practitionerName = "Dr Larbi",
          dashboard = null,
          onBack = {},
          onNavigateModule = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("alex_readiness_card").assertIsDisplayed()
    composeRule.onNodeWithText("Serveur IA en attente").assertIsDisplayed()
    composeRule.onNodeWithTag("alex_prompt_0").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("alex_feed_list").performScrollToNode(hasTestTag("alex_prompt_0"))
    composeRule.onNodeWithText("Brief local du jour pour Dr Larbi", substring = true).assertIsDisplayed()
  }

  @Test
  fun `Preview mode greets Dr Larbi and opens Analyses, Traitements, Documents and Alex IA`() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val store = InMemorySecureClinicStore(null)
    val container = MindCareAppContainer(appContext = context, storeOverride = store)

    composeRule.setContent {
      MindCareTheme {
        MindCareAppRoot(container = container)
      }
    }
    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeRule.onNodeWithTag("pairing_enter_preview_button").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeRule.onNodeWithTag("pairing_enter_preview_button").performClick()
    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        composeRule.onNodeWithText("Bonjour, Dr Larbi").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }

    // Scroll jusqu'aux actions rapides pour dégager entièrement la grille Outils du cabinet au-dessus de la barre flottante
    composeRule.onNodeWithTag("dashboard_lazy_column").performScrollToNode(hasTestTag("quick_call_assistant"))
    composeRule.onNodeWithTag("dashboard_tile_stats").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("stats_lazy_column").assertIsDisplayed()
    composeRule.onNodeWithTag("stats_back_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("dashboard_lazy_column").performScrollToNode(hasTestTag("quick_call_assistant"))
    composeRule.onNodeWithTag("dashboard_tile_meds").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("medications_lazy_column").assertIsDisplayed()
    composeRule.onNodeWithTag("meds_back_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("dashboard_lazy_column").performScrollToNode(hasTestTag("quick_call_assistant"))
    composeRule.onNodeWithTag("dashboard_tile_docs").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("documents_lazy_column").assertIsDisplayed()
    composeRule.onNodeWithTag("documents_back_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("dashboard_lazy_column").performScrollToNode(hasTestTag("quick_call_assistant"))
    composeRule.onNodeWithTag("dashboard_tile_alex").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("alex_demo_root").assertIsDisplayed()
  }

  private class RichClinicalFakeDbPort : DbPort {
    override suspend fun checkHealth(): MindCareResult<Boolean> = MindCareResult.Ok(true)
    override suspend fun signIn(email: String, password: String): MindCareResult<String> = MindCareResult.Ok("doc-1")
    override suspend fun getSession(): MindCareResult<String?> = MindCareResult.Ok("doc-1")
    override suspend fun signOut(): MindCareResult<Unit> = MindCareResult.Ok(Unit)

    override suspend fun select(spec: SelectSpec): MindCareResult<JSONArray> {
      return when (spec.relation) {
        "profiles" -> MindCareResult.Ok(JSONArray().put(JSONObject().put("id", "doc-1").put("role", "practitioner")))
        else -> MindCareResult.Ok(JSONArray())
      }
    }

    override suspend fun rpc(name: String, args: Map<String, Any?>): MindCareResult<JSONArray> {
      return when (name) {
        "list_agenda" -> MindCareResult.Ok(
          JSONArray().put(
            JSONObject()
              .put("id", "rdv-1")
              .put("starts_at", "${AlgiersCalendar.todayIso()}T10:30:00+01:00")
              .put("ends_at", "${AlgiersCalendar.todayIso()}T11:15:00+01:00")
              .put("status", "confirmed")
              .put("kind", "suivi")
              .put("patient_id", "pat-1")
              .put("record_number", "MC-2026-004")
              .put("first_name", "Karim")
              .put("last_name", "Boudiaf")
              .put("phone", "0550123456")
              .put("practitioner_id", "doc-1")
              .put("practitioner_name", "Dr Benali"),
          ),
        )
        "list_scales" -> MindCareResult.Ok(
          JSONArray().put(
            JSONObject()
              .put("code", "PHQ-9")
              .put("name_fr", "PHQ-9 Dépression")
              .put("items", JSONArray())
              .put("scoring", JSONObject().put("consigne", "Auto-questionnaire 9 items").put("max", 27)),
          ),
        )
        "list_patient_allergies" -> MindCareResult.Ok(
          JSONArray().put(
            JSONObject()
              .put("id", "alg-1")
              .put("substance", "Pénicilline")
              .put("severity", "élevée")
              .put("reaction", "Éruption cutanée")
              .put("recorded_at", "2026-10-01T10:00:00+01:00"),
          ),
        )
        "list_patient_adverse_events" -> MindCareResult.Ok(
          JSONArray().put(
            JSONObject()
              .put("id", "ae-1")
              .put("symptom", "Somnolence matinale")
              .put("severity", "modérée")
              .put("recorded_at", "2026-11-10T09:00:00+01:00"),
          ),
        )
        "list_patient_measurements" -> MindCareResult.Ok(
          JSONArray().put(
            JSONObject()
              .put("id", "m-1")
              .put("kind", "poids")
              .put("value", "72.5")
              .put("unit", "kg")
              .put("measured_at", "2026-11-12T10:00:00+01:00"),
          ),
        )
        "list_scale_history", "list_clinical_documents", "list_patient_timeline", "list_amendments" ->
          MindCareResult.Ok(JSONArray())
        else -> {
          val obj = rpcObject(name, args)
          when (obj) {
            is MindCareResult.Ok -> MindCareResult.Ok(JSONArray().apply { if (obj.data != null) put(obj.data) })
            is MindCareResult.Err -> obj
          }
        }
      }
    }

    override suspend fun rpcObject(name: String, args: Map<String, Any?>): MindCareResult<JSONObject?> {
      return when (name) {
        "get_my_profile" -> MindCareResult.Ok(
          JSONObject().put("id", "doc-1").put("full_name", "Dr Amira Benali").put("speciality_fr", "Psychiatrie"),
        )
        "get_patient_workspace" -> MindCareResult.Ok(
          JSONObject()
            .put(
              "identite",
              JSONObject()
                .put("id", "pat-1")
                .put("record_number", "MC-2026-004")
                .put("first_name", "Karim")
                .put("last_name", "Boudiaf")
                .put("age", 34),
            )
            .put("contact", JSONObject().put("phone", "0550123456").put("address", "Alger Centre"))
            .put("identification", JSONObject().put("id_document_number", "109920118"))
            .put(
              "clinique",
              JSONObject()
                .put("diagnostics", JSONArray())
                .put("echelles", JSONArray()),
            )
            .put(
              "traitements_v2",
              JSONObject().put(
                "actifs",
                JSONArray().put(
                  JSONObject()
                    .put("id", "tr-1")
                    .put("status", "active")
                    .put("display_name", "Sertraline 50 mg")
                    .put("posology_text", "1 cp le matin")
                    .put("current_version", 1),
                ),
              ),
            )
            .put("agenda", JSONObject().put("prochains", JSONArray()).put("historique", JSONArray()))
            .put("documents", JSONObject().put("total", 0)),
        )
        "get_consultation" -> MindCareResult.Ok(
          JSONObject()
            .put("id", "cons-1")
            .put("status", "open")
            .put("started_at", "2026-11-16T10:30:00+01:00")
            .put("raw_notes", "Suivi thérapeutique stable.")
            .put("patient_id", "pat-1")
            .put("record_number", "MC-2026-004")
            .put("first_name", "Karim")
            .put("last_name", "Boudiaf")
            .put("practitioner_id", "doc-1")
            .put("practitioner_name", "Dr Benali"),
        )
        "get_finance_overview" -> MindCareResult.Ok(
          JSONObject()
            .put(
              "pulse",
              JSONObject()
                .put("revenu_periode", 28000)
                .put("charges_periode", 6000)
                .put("resultat_net_periode", 22000)
                .put("revenu_aujourdhui", 4000)
                .put("panier_moyen", 4000)
                .put("nb_seances_periode", 7)
                .put("impayes_count", 1)
                .put("impayes_total", 3500),
            )
            .put(
              "composition",
              JSONObject()
                .put(
                  "revenus_par_type",
                  JSONArray().put(
                    JSONObject().put("cle", "suivi").put("libelle", "suivi").put("montant", 28000).put("pct", 100.0),
                  ),
                )
                .put(
                  "charges_par_categorie",
                  JSONArray().put(
                    JSONObject().put("cle", "loyer").put("libelle", "Loyer").put("montant", 6000).put("pct", 100.0),
                  ),
                ),
            )
            .put(
              "attention",
              JSONObject().put(
                "echeances_a_venir",
                JSONArray().put(
                  JSONObject()
                    .put("intitule", "Loyer cabinet")
                    .put("montant", 25000)
                    .put("date_echeance", "2026-11-30")
                    .put("jours_restants", 5),
                ),
              ),
            )
            .put(
              "calendrier",
              JSONArray()
                .put(JSONObject().put("jour_iso", "2026-11-15").put("montant", 12000))
                .put(JSONObject().put("jour_iso", "2026-11-16").put("montant", 16000)),
            ),
        )
        "get_sessions_payments_list" -> MindCareResult.Ok(
          JSONObject().put(
            "lignes",
            JSONArray()
              .put(
                JSONObject()
                  .put("id", "pay-1")
                  .put("date", "2026-11-16")
                  .put("patient", "Karim Boudiaf")
                  .put("type", "suivi")
                  .put("montant", 3500)
                  .put("mode", "especes")
                  .put("receipt_number", "REC-01")
                  .put("paye", false),
              )
              .put(
                JSONObject()
                  .put("id", "pay-2")
                  .put("date", "2026-11-15")
                  .put("patient", "Sonia Merabtine")
                  .put("type", "suivi")
                  .put("montant", 4000)
                  .put("mode", "especes")
                  .put("receipt_number", "REC-02")
                  .put("paye", true),
              ),
          ),
        )
        "get_charges_list" -> MindCareResult.Ok(JSONObject().put("lignes", JSONArray()))
        "get_analysis_overview" -> MindCareResult.Ok(
          JSONObject()
            .put("seances", 7)
            .put("patientes_vues", 6)
            .put("nouveaux_patients", 2)
            .put("absences", 1)
            .put("annulations", 0)
            .put("notes_signees", 6)
            .put("notes_manquantes", 1)
            .put("echelles_administrees", 2)
            .put("traitements_actifs", 4)
            .put("patients_total", 42)
            .put("rdv_a_venir", 5),
        )
        else -> MindCareResult.Ok(null)
      }
    }
  }
}
