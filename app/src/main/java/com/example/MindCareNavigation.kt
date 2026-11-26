package com.example

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.MindCareAppContainer
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.designsystem.MindCareFloatingBottomBar
import com.example.core.designsystem.MindCareNavigationRail
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareTab
import com.example.data.network.MindCareResult
import com.example.ui.agenda.AgendaScreen
import com.example.ui.agenda.AgendaViewModel
import com.example.ui.alex.AlexDemoScreen
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.LoginViewModel
import com.example.ui.collaboration.CollaborationViewModel
import com.example.ui.collaboration.MessagesNotificationsScreen
import com.example.ui.consultation.ConsultationScreen
import com.example.ui.consultation.ConsultationViewModel
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.documents.DocumentsScreen
import com.example.ui.documents.DocumentsViewModel
import com.example.ui.finance.FinanceScreen
import com.example.ui.finance.FinanceViewModel
import com.example.ui.finance.StatistiquesScreen
import com.example.ui.medications.MedicationsScreen
import com.example.ui.medications.MedicationsViewModel
import com.example.ui.pairing.PairingScreen
import com.example.ui.pairing.PairingViewModel
import com.example.ui.patients.PatientDetailScreen
import com.example.ui.patients.PatientDetailViewModel
import com.example.ui.patients.PatientsScreen
import com.example.ui.patients.PatientsViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import java.util.UUID
import kotlinx.coroutines.launch

private object MindCareRoutes {
  const val PAIRING = "pairing"
  const val LOGIN = "login"
  const val PATIENT_DETAIL = "patient/{patientId}"
  const val CONSULTATION = "consultation/{consultationId}"
  const val MESSAGES = "messages"
  const val STATS = "stats"
  const val MEDICATIONS = "medications"
  const val DOCUMENTS = "documents"
  const val ALEX = "alex"
  const val SETTINGS = "settings"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MindCareAppRoot(container: MindCareAppContainer) {
  var startRoute by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    val paired = runCatching { container.authRepository.getPairedState() }.getOrNull()
    startRoute = when {
      paired == null -> MindCareRoutes.PAIRING
      paired.sessionCookie.isNullOrBlank() -> MindCareRoutes.LOGIN
      else -> {
        val verified = runCatching { container.authRepository.verifySession() }.getOrNull()
        if (verified is MindCareResult.Ok && verified.data != null) {
          container.realtimeClient.start()
          MindCareTab.Accueil.route
        } else {
          MindCareRoutes.LOGIN
        }
      }
    }
  }

  val initial = startRoute
  if (initial == null) {
    AtmosphericBackdrop {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MindCarePalette.Brand600)
      }
    }
    return
  }

  val navController = rememberNavController()
  val navBackStack by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStack?.destination?.route
  val connectionStatus by container.connectionStatus.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()

  // Redirection automatique si poste révoqué ou session expirée depuis une route authentifiée
  LaunchedEffect(connectionStatus, currentRoute) {
    val inAuthZone = currentRoute != null &&
      currentRoute != MindCareRoutes.PAIRING &&
      currentRoute != MindCareRoutes.LOGIN
    if (inAuthZone) {
      if (connectionStatus is LanUiConnectionStatus.DeviceRevoked) {
        container.realtimeClient.stop()
        container.clinicStore.clearAll()
        navController.navigate(MindCareRoutes.PAIRING) {
          popUpTo(0) { inclusive = true }
        }
      } else if (connectionStatus is LanUiConnectionStatus.SessionExpired) {
        container.realtimeClient.stop()
        navController.navigate(MindCareRoutes.LOGIN) {
          popUpTo(0) { inclusive = true }
        }
      }
    }
  }

  val topTabRoutes = setOf(
    MindCareTab.Accueil.route,
    MindCareTab.Agenda.route,
    MindCareTab.Patients.route,
    MindCareTab.Finances.route,
  )
  val showTopChrome = currentRoute in topTabRoutes
  var showQuickSheet by remember { mutableStateOf(false) }

  val dashboardVm = remember {
    DashboardViewModel(
      container.dashboardRepository,
      container.authRepository,
      container.agendaRepository,
      container.realtimeClient,
    )
  }
  val agendaVm = remember {
    AgendaViewModel(
      container.agendaRepository,
      container.authRepository,
      container.patientsRepository,
      container.realtimeClient,
    )
  }
  val patientsVm = remember {
    PatientsViewModel(
      container.patientsRepository,
      container.realtimeClient,
    )
  }
  val financeVm = remember {
    FinanceViewModel(
      container.financeDocsRepository,
      container.realtimeClient,
    )
  }

  val onSelectTab: (MindCareTab) -> Unit = { tab ->
    navController.navigate(tab.route) {
      popUpTo(MindCareTab.Accueil.route) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val isPreviewMode by container.isPreviewMode.collectAsStateWithLifecycle()
  val showPreviewBanner = BuildConfig.DEBUG && isPreviewMode && currentRoute != MindCareRoutes.PAIRING

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp && showTopChrome

    Scaffold(
      containerColor = MindCarePalette.Canvas,
      bottomBar = {
        if (showTopChrome && !useNavigationRail) {
          MindCareFloatingBottomBar(
            currentRoute = currentRoute,
            onSelectTab = onSelectTab,
            onQuickCreate = { showQuickSheet = true },
          )
        }
      },
    ) { _ ->
      Column(modifier = Modifier.fillMaxSize()) {
        if (showPreviewBanner) {
          Surface(
            color = MindCarePalette.AttentionBg,
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(WindowInsets.statusBars)
              .testTag("dev_preview_mode_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "MODE APERÇU LOCAL (SANS PC CABINET)",
                style = MaterialTheme.typography.labelMedium,
                color = MindCarePalette.AttentionInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = {
                  container.exitLocalPreviewMode()
                  navController.navigate(MindCareRoutes.PAIRING) {
                    popUpTo(0) { inclusive = true }
                  }
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("exit_preview_mode_button"),
              ) {
                Text("Quitter", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }

        Row(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .then(if (showPreviewBanner) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier),
        ) {
          if (useNavigationRail) {
            MindCareNavigationRail(
              currentRoute = currentRoute,
              onSelectTab = onSelectTab,
              onQuickCreate = { showQuickSheet = true },
              onOpenStats = { navController.navigate(MindCareRoutes.STATS) },
              onOpenMedications = { navController.navigate(MindCareRoutes.MEDICATIONS) },
              onOpenDocuments = { navController.navigate(MindCareRoutes.DOCUMENTS) },
              onOpenAlex = { navController.navigate(MindCareRoutes.ALEX) },
            )
          }

        NavHost(
          navController = navController,
          startDestination = initial,
          modifier = Modifier.weight(1f).fillMaxSize(),
          enterTransition = {
            if (targetState.destination.route in topTabRoutes) {
              fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
            } else {
              slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(240, easing = FastOutSlowInEasing),
                initialOffset = { fullWidth -> fullWidth / 5 },
              ) + fadeIn(animationSpec = tween(220))
            }
          },
          exitTransition = {
            fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
          },
          popEnterTransition = {
            fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
          },
          popExitTransition = {
            if (initialState.destination.route in topTabRoutes) {
              fadeOut(animationSpec = tween(160))
            } else {
              slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffset = { fullWidth -> fullWidth / 5 },
              ) + fadeOut(animationSpec = tween(180))
            }
          },
        ) {
          composable(MindCareRoutes.PAIRING) {
            val vm = remember { PairingViewModel(container.authRepository) }
            PairingScreen(
              viewModel = vm,
              onPaired = {
                container.exitLocalPreviewMode()
                navController.navigate(MindCareRoutes.LOGIN) {
                  popUpTo(MindCareRoutes.PAIRING) { inclusive = true }
                }
              },
              onEnterPreviewMode = if (BuildConfig.DEBUG) {
                {
                  if (container.enterLocalPreviewMode()) {
                    dashboardVm.refresh(silent = false)
                    agendaVm.refresh(silent = false)
                    patientsVm.refresh()
                    financeVm.refreshAll()
                    navController.navigate(MindCareTab.Accueil.route) {
                      popUpTo(MindCareRoutes.PAIRING) { inclusive = true }
                    }
                  }
                }
              } else {
                null
              },
            )
          }

          composable(MindCareRoutes.LOGIN) {
            val vm = remember { LoginViewModel(container.authRepository) }
            LoginScreen(
              viewModel = vm,
              onAuthenticated = {
                container.realtimeClient.start()
                navController.navigate(MindCareTab.Accueil.route) {
                  popUpTo(MindCareRoutes.LOGIN) { inclusive = true }
                }
              },
              onChangeClinic = {
                navController.navigate(MindCareRoutes.PAIRING) {
                  popUpTo(MindCareRoutes.LOGIN) { inclusive = true }
                }
              },
            )
          }

          composable(MindCareTab.Accueil.route) {
            DashboardScreen(
              viewModel = dashboardVm,
              connectionStatus = connectionStatus,
              onReconnect = {
                container.realtimeClient.reconnectNow()
                dashboardVm.refresh()
              },
              onOpenAgenda = { onSelectTab(MindCareTab.Agenda) },
              onOpenConsultation = { id -> navController.navigate("consultation/$id") },
              onOpenPatient = { id -> navController.navigate("patient/$id") },
              onOpenMessages = { navController.navigate(MindCareRoutes.MESSAGES) },
              onOpenStats = { navController.navigate(MindCareRoutes.STATS) },
              onOpenSettings = { navController.navigate(MindCareRoutes.SETTINGS) },
              onOpenMedications = { navController.navigate(MindCareRoutes.MEDICATIONS) },
              onOpenDocuments = { navController.navigate(MindCareRoutes.DOCUMENTS) },
              onOpenAlex = { navController.navigate(MindCareRoutes.ALEX) },
            )
          }

          composable(MindCareTab.Agenda.route) {
            AgendaScreen(
              viewModel = agendaVm,
              onOpenConsultation = { id -> navController.navigate("consultation/$id") },
              onOpenPatient = { id -> navController.navigate("patient/$id") },
            )
          }

          composable(MindCareTab.Patients.route) {
            PatientsScreen(
              viewModel = patientsVm,
              onOpenPatient = { id -> navController.navigate("patient/$id") },
            )
          }

          composable(MindCareTab.Finances.route) {
            FinanceScreen(
              viewModel = financeVm,
              onOpenStats = { navController.navigate(MindCareRoutes.STATS) },
            )
          }

          composable(
            route = MindCareRoutes.PATIENT_DETAIL,
            arguments = listOf(navArgument("patientId") { type = NavType.StringType }),
          ) { entry ->
            val patientId = entry.arguments?.getString("patientId").orEmpty()
            val vm = remember(patientId) {
              PatientDetailViewModel(
                patientId = patientId,
                patientsRepo = container.patientsRepository,
                financeDocsRepo = container.financeDocsRepository,
                agendaRepo = container.agendaRepository,
                realtimeClient = container.realtimeClient,
              )
            }
            PatientDetailScreen(
              viewModel = vm,
              onBack = { navController.popBackStack() },
              onOpenConsultation = { cId -> navController.navigate("consultation/$cId") },
            )
          }

          composable(
            route = MindCareRoutes.CONSULTATION,
            arguments = listOf(navArgument("consultationId") { type = NavType.StringType }),
          ) { entry ->
            val consultationId = entry.arguments?.getString("consultationId").orEmpty()
            val vm = remember(consultationId) {
              ConsultationViewModel(
                consultationId = consultationId,
                agendaRepo = container.agendaRepository,
                financeRepo = container.financeDocsRepository,
                patientsRepo = container.patientsRepository,
              )
            }
            ConsultationScreen(
              viewModel = vm,
              onBack = { navController.popBackStack() },
              onOpenPatient = { pId -> navController.navigate("patient/$pId") },
              onOpenDocuments = { navController.navigate(MindCareRoutes.DOCUMENTS) },
            )
          }

          composable(MindCareRoutes.MESSAGES) {
            val vm = remember {
              CollaborationViewModel(container.dashboardRepository, container.realtimeClient)
            }
            MessagesNotificationsScreen(
              viewModel = vm,
              onBack = { navController.popBackStack() },
            )
          }

          composable(MindCareRoutes.STATS) {
            StatistiquesScreen(
              viewModel = financeVm,
              onBack = { navController.popBackStack() },
              onOpenPatient = { pId -> navController.navigate("patient/$pId") },
              onOpenConsultation = { cId -> navController.navigate("consultation/$cId") },
            )
          }

          composable(MindCareRoutes.MEDICATIONS) {
            val vm = remember {
              MedicationsViewModel(container.patientsRepository, container.realtimeClient)
            }
            MedicationsScreen(
              viewModel = vm,
              onBack = { navController.popBackStack() },
              onOpenPatient = { pId -> navController.navigate("patient/$pId") },
            )
          }

          composable(MindCareRoutes.DOCUMENTS) {
            val vm = remember {
              DocumentsViewModel(
                financeDocsRepo = container.financeDocsRepository,
                patientsRepo = container.patientsRepository,
                realtimeClient = container.realtimeClient,
              )
            }
            DocumentsScreen(
              viewModel = vm,
              onBack = { navController.popBackStack() },
              onOpenPatient = { pId -> navController.navigate("patient/$pId") },
            )
          }

          composable(MindCareRoutes.ALEX) {
            val dashState by dashboardVm.uiState.collectAsStateWithLifecycle()
            AlexDemoScreen(
              practitionerName = dashState.profile?.fullName ?: "Dr Larbi",
              dashboard = dashState.dashboard,
              onBack = { navController.popBackStack() },
              onNavigateModule = { target ->
                when (target) {
                  "agenda" -> onSelectTab(MindCareTab.Agenda)
                  "patients" -> onSelectTab(MindCareTab.Patients)
                  "medications" -> navController.navigate(MindCareRoutes.MEDICATIONS)
                  "documents" -> navController.navigate(MindCareRoutes.DOCUMENTS)
                  "stats" -> navController.navigate(MindCareRoutes.STATS)
                }
              },
            )
          }

          composable(MindCareRoutes.SETTINGS) {
            val vm = remember { SettingsViewModel(container.authRepository) }
            SettingsScreen(
              viewModel = vm,
              connectionStatus = connectionStatus,
              onReconnect = { container.realtimeClient.reconnectNow() },
              onBack = { navController.popBackStack() },
              onSignedOut = {
                container.realtimeClient.stop()
                if (isPreviewMode) {
                  container.exitLocalPreviewMode()
                  navController.navigate(MindCareRoutes.PAIRING) {
                    popUpTo(0) { inclusive = true }
                  }
                } else {
                  navController.navigate(MindCareRoutes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                  }
                }
              },
              onUnpaired = {
                container.realtimeClient.stop()
                container.exitLocalPreviewMode()
                navController.navigate(MindCareRoutes.PAIRING) {
                  popUpTo(0) { inclusive = true }
                }
              },
            )
          }
        }
      }
      }
    }
  }

  if (showQuickSheet) {
    ModalBottomSheet(
      onDismissRequest = { showQuickSheet = false },
      containerColor = MindCarePalette.CardPure,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Actions rapides cabinet", style = MaterialTheme.typography.titleLarge, color = MindCarePalette.Ink900)
        Button(
          onClick = {
            showQuickSheet = false
            navController.navigate(MindCareTab.Agenda.route) {
              popUpTo(MindCareTab.Accueil.route) { saveState = true }
              launchSingleTop = true
            }
            agendaVm.openCreateDialog()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.IndigoPrimary),
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("quick_action_new_rdv"),
        ) {
          Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Nouveau rendez-vous")
        }
        OutlinedButton(
          onClick = {
            showQuickSheet = false
            navController.navigate(MindCareTab.Patients.route) {
              popUpTo(MindCareTab.Accueil.route) { saveState = true }
              launchSingleTop = true
            }
            patientsVm.openCreateDialog()
          },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("quick_action_new_patient"),
        ) {
          Icon(Icons.Rounded.People, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Créer un dossier patient")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = {
              showQuickSheet = false
              navController.navigate(MindCareRoutes.DOCUMENTS)
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_action_documents"),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Documents")
          }
          OutlinedButton(
            onClick = {
              showQuickSheet = false
              navController.navigate(MindCareRoutes.MEDICATIONS)
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_action_medications"),
          ) {
            Icon(Icons.Rounded.Medication, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Traitements")
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = {
              showQuickSheet = false
              navController.navigate(MindCareRoutes.STATS)
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_action_stats"),
          ) {
            Icon(Icons.Rounded.Analytics, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Analyses")
          }
          OutlinedButton(
            onClick = {
              showQuickSheet = false
              navController.navigate(MindCareRoutes.ALEX)
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_action_alex"),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Alex IA")
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = {
              showQuickSheet = false
              scope.launch {
                container.dashboardRepository.callAssistant(UUID.randomUUID().toString())
                dashboardVm.refresh(silent = true)
              }
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_action_call_assistant"),
          ) {
            Icon(Icons.Rounded.Campaign, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Appeler accueil")
          }
          OutlinedButton(
            onClick = {
              showQuickSheet = false
              navController.navigate(MindCareRoutes.MESSAGES)
            },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_action_messages"),
          ) {
            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Messagerie")
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}
