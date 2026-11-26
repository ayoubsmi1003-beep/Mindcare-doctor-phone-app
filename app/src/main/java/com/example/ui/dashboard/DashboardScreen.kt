package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.CircularMetricTile
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalErrorState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.ClinicalHeroBannerCard
import com.example.core.designsystem.ConnectionAlertBanner
import com.example.core.designsystem.ConnectionStatusPill
import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.StaggeredEntrance
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.core.designsystem.VerifiedDoctorAvatar
import com.example.domain.model.TodaySlot

@Composable
fun DashboardScreen(
  viewModel: DashboardViewModel,
  connectionStatus: LanUiConnectionStatus,
  onReconnect: () -> Unit,
  onOpenAgenda: () -> Unit,
  onOpenConsultation: (String) -> Unit,
  onOpenPatient: (String) -> Unit,
  onOpenMessages: () -> Unit,
  onOpenStats: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenMedications: () -> Unit = {},
  onOpenDocuments: () -> Unit = {},
  onOpenAlex: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val dash = uiState.dashboard
  val profile = uiState.profile

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .testTag("dashboard_lazy_column"),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // ---- En-tête médecin + Notifications + Avatar (Réf. 2 & 3) ----
      item {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ConnectionStatusPill(status = connectionStatus, onClick = onReconnect)
                if (uiState.activeAssistantCall != null) {
                  StatusBadgeChip(
                    label = "Accueil appelé",
                    containerColor = MindCarePalette.AttentionBg,
                    contentColor = MindCarePalette.AttentionInk,
                    showDot = true,
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Bonjour, Dr ${profile?.fullName?.substringAfterLast(' ') ?: "Larbi"}",
                style = MaterialTheme.typography.headlineMedium,
                color = MindCarePalette.Ink900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = profile?.specialityFr ?: "Psychiatrie — Cabinet Dr Larbi",
                style = MaterialTheme.typography.bodySmall,
                color = MindCarePalette.Ink500,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box {
                Surface(
                  shape = CircleShape,
                  color = MindCarePalette.FrostedGlassStrong,
                  border = BorderStroke(1.dp, Color.White),
                  shadowElevation = 4.dp,
                ) {
                  IconButton(
                    onClick = onOpenMessages,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("dashboard_notifications_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Notifications,
                      contentDescription = "Messages et notifications",
                      tint = MindCarePalette.Ink800,
                    )
                  }
                }
                val badgeTotal = uiState.unreadNotificationsCount + uiState.unreadMessagesCount
                if (badgeTotal > 0) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(6.dp)
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(MindCarePalette.LiveTimelineCoral),
                  )
                }
              }
              VerifiedDoctorAvatar(
                initials = profile?.initials ?: "DL",
                onClick = onOpenSettings,
              )
            }
          }
        }
      }

      item {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          ConnectionAlertBanner(status = connectionStatus, onReconnect = onReconnect)
        }
      }

      if (uiState.callFeedback != null) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("dashboard_feedback_banner"),
            shape = RoundedCornerShape(14.dp),
            color = MindCarePalette.InfoBg,
            border = BorderStroke(1.dp, MindCarePalette.Info.copy(alpha = 0.25f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = uiState.callFeedback.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MindCarePalette.Ink900,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = viewModel::clearFeedback) {
                Text("OK")
              }
            }
          }
        }
      }

      if (uiState.isLoading && dash == null) {
        item {
          Column(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              MindCareShimmerBlock(modifier = Modifier.weight(1f), height = 112.dp)
              MindCareShimmerBlock(modifier = Modifier.weight(1f), height = 112.dp)
              MindCareShimmerBlock(modifier = Modifier.weight(1f), height = 112.dp)
            }
            MindCareShimmerBlock(height = 140.dp)
            MindCareShimmerBlock(height = 84.dp)
            MindCareShimmerBlock(height = 84.dp)
          }
        }
      } else if (uiState.errorMessage != null && dash == null) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            ClinicalErrorState(
              message = uiState.errorMessage.orEmpty(),
              onRetry = { viewModel.refresh() },
            )
          }
        }
      } else if (dash != null) {
        // ---- Séance ouverte en cours (prioritaire) ----
        val openSession = dash.seanceOuverte
        if (openSession != null) {
          item {
            TactileBentoCard(
              modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("open_consultation_resume_card"),
              onClick = { onOpenConsultation(openSession.id) },
              containerColor = MindCarePalette.PositiveBg,
              borderColor = MindCarePalette.Positive.copy(alpha = 0.35f),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  StatusBadgeChip(
                    label = "SÉANCE OUVERTE • ${ClinicalFormatters.formatTimeHHmm(openSession.startedAt)}",
                    containerColor = MindCarePalette.Positive,
                    contentColor = Color.White,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "${openSession.firstName} ${openSession.lastName}".trim(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MindCarePalette.Ink900,
                  )
                  Text(
                    text = "Dossier ${openSession.recordNumber}",
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                    color = MindCarePalette.Ink500,
                  )
                }
                Button(
                  onClick = { onOpenConsultation(openSession.id) },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Positive),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("resume_consultation_button"),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Reprendre")
                }
              }
            }
          }
        }

        // ---- Bento 3 tuiles KPI circulaires (Réf. 1 & 2) ----
        item {
          val totalRdv = dash.journee.size
          val waitingProgress = if (totalRdv == 0) 0f else (dash.attenteNombre.toFloat() / totalRdv.coerceAtLeast(1)).coerceIn(0.15f, 1f)
          val seenCount = dash.journee.count { it.status == "completed" || it.status == "in_session" || it.status == "in_progress" }
          val seenProgress = if (totalRdv == 0) 0f else (seenCount.toFloat() / totalRdv).coerceIn(0f, 1f)
          val cashLabel = dash.encaisse?.let { ClinicalFormatters.formatDzd(it.montantDzd) } ?: "— DZD"

          StaggeredEntrance(index = 0) {
            Row(
              modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularMetricTile(
                title = "En attente",
                value = "${dash.attenteNombre}",
                subtitle = "Salle d'attente",
                icon = Icons.Rounded.Schedule,
                accentColor = MindCarePalette.RosePink,
                secondaryAccent = MindCarePalette.AmberGold,
                progress = waitingProgress,
                modifier = Modifier.weight(1f),
                onClick = onOpenAgenda,
              )
              CircularMetricTile(
                title = "Séances du jour",
                value = "$seenCount/$totalRdv",
                subtitle = "${dash.nouveauxPatientsMois} nouv. ce mois",
                icon = Icons.Rounded.Group,
                accentColor = MindCarePalette.IndigoPrimary,
                secondaryAccent = MindCarePalette.VioletOrchid,
                progress = seenProgress,
                modifier = Modifier.weight(1f),
                onClick = onOpenStats,
              )
              CircularMetricTile(
                title = "Encaissé",
                value = cashLabel.replace(" DZD", ""),
                subtitle = dash.encaisse?.let { "${it.seances} réglées (DZD)" } ?: "DZD",
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = MindCarePalette.Brand500,
                secondaryAccent = MindCarePalette.CyanAqua,
                progress = if ((dash.encaisse?.seances ?: 0) > 0) 0.78f else 0.12f,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // ---- Carte Héros Prochain Rendez-vous (Réf. 2) ----
        item {
          val next = dash.suivant
          StaggeredEntrance(index = 1) {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)) {
              if (next != null) {
                ClinicalHeroBannerCard(
                  badgeText = "PROCHAIN PATIENT • ${ClinicalFormatters.formatTimeHHmm(next.startsAt)}",
                  title = next.patientFullName,
                  subtitle = listOfNotNull(
                    ClinicalFormatters.consultationKindLabelFr(next.kind),
                    next.recordNumber,
                    ClinicalFormatters.appointmentStatusLabelFr(next.status),
                  ).joinToString(" • "),
                  actionLabel = if (next.patientId != null) "Ouvrir la consultation" else "Voir l'agenda",
                  onClick = {
                    val pId = next.patientId
                    if (pId != null) {
                      viewModel.startConsultationForSlot(pId, next.id, onOpenConsultation)
                    } else {
                      onOpenAgenda()
                    }
                  },
                  tag = "hero_next_patient_card",
                )
              } else {
                ClinicalHeroBannerCard(
                  badgeText = "PROGRAMME DU JOUR",
                  title = if (dash.journee.isEmpty()) "Aucun rendez-vous aujourd'hui" else "Tous les créneaux terminés",
                  subtitle = "Consultez l'agenda de la semaine ou planifiez un nouveau créneau patient.",
                  actionLabel = "Ouvrir l'agenda",
                  onClick = onOpenAgenda,
                  tag = "hero_agenda_card",
                )
              }
            }
          }
        }

        // ---- Outils du cabinet (Grille 2x2 inspirée des maquettes Réf. 1) ----
        item {
          StaggeredEntrance(index = 2) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Outils du cabinet",
                style = MaterialTheme.typography.titleMedium,
                color = MindCarePalette.Ink900,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                CircularMetricTile(
                  title = "Analyses",
                  value = "Clinique",
                  subtitle = "Courbes & bilans",
                  icon = Icons.Rounded.Analytics,
                  accentColor = MindCarePalette.IndigoPrimary,
                  secondaryAccent = MindCarePalette.VioletOrchid,
                  progress = 0.84f,
                  onClick = onOpenStats,
                  modifier = Modifier.weight(1f).testTag("dashboard_tile_stats"),
                )
                CircularMetricTile(
                  title = "Traitements",
                  value = "DCI & Suivi",
                  subtitle = "Ordonnances actives",
                  icon = Icons.Rounded.Medication,
                  accentColor = MindCarePalette.Brand500,
                  secondaryAccent = MindCarePalette.CyanAqua,
                  progress = 0.76f,
                  onClick = onOpenMedications,
                  modifier = Modifier.weight(1f).testTag("dashboard_tile_meds"),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                CircularMetricTile(
                  title = "Documents",
                  value = "Édition & PDF",
                  subtitle = "Certificats & impression",
                  icon = Icons.Rounded.Description,
                  accentColor = MindCarePalette.CyanAqua,
                  secondaryAccent = MindCarePalette.IndigoPrimary,
                  progress = 0.92f,
                  onClick = onOpenDocuments,
                  modifier = Modifier.weight(1f).testTag("dashboard_tile_docs"),
                )
                CircularMetricTile(
                  title = "Alex IA",
                  value = "Aperçu Lune",
                  subtitle = "En attente serveur local",
                  icon = Icons.Rounded.AutoAwesome,
                  accentColor = MindCarePalette.VioletOrchid,
                  secondaryAccent = MindCarePalette.RosePink,
                  progress = 0.65f,
                  onClick = onOpenAlex,
                  modifier = Modifier.weight(1f).testTag("dashboard_tile_alex"),
                )
              }
            }
          }
        }

        // ---- Actions rapides praticien ----
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 780.dp)
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionPill(
              icon = Icons.Rounded.Campaign,
              label = "Appeler l'accueil",
              accent = MindCarePalette.Brand600,
              onClick = viewModel::callAssistant,
              tag = "quick_call_assistant",
            )
            QuickActionPill(
              icon = Icons.Rounded.ChatBubbleOutline,
              label = if (uiState.unreadMessagesCount > 0) "Messages (${uiState.unreadMessagesCount})" else "Messagerie",
              accent = MindCarePalette.CyanAqua,
              onClick = onOpenMessages,
              tag = "quick_messages",
            )
            QuickActionPill(
              icon = Icons.Rounded.BarChart,
              label = "Statistiques",
              accent = MindCarePalette.IndigoPrimary,
              onClick = onOpenStats,
              tag = "quick_stats",
            )
            QuickActionPill(
              icon = Icons.Rounded.EventAvailable,
              label = "Agenda semaine",
              accent = MindCarePalette.Positive,
              onClick = onOpenAgenda,
              tag = "quick_agenda",
            )
          }
        }

        // ---- Programme clinique du jour ----
        item {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Consultations du jour",
              style = MaterialTheme.typography.titleMedium,
              color = MindCarePalette.Ink900,
            )
            TextButton(
              onClick = onOpenAgenda,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_see_all_agenda"),
            ) {
              Text("Voir tout")
            }
          }
        }

        if (dash.journee.isEmpty()) {
          item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
              ClinicalEmptyState(
                icon = Icons.Rounded.EventAvailable,
                title = "Journée libre",
                description = "Aucun rendez-vous programmé pour aujourd'hui sur votre agenda cabinet.",
                actionLabel = "Consulter l'agenda",
                onAction = onOpenAgenda,
              )
            }
          }
        } else {
          items(dash.journee, key = { it.id }) { slot ->
            DashboardSlotCard(
              slot = slot,
              modifier = Modifier.widthIn(max = 760.dp),
              onOpenPatient = { slot.patientId?.let(onOpenPatient) },
              onStartConsultation = {
                slot.patientId?.let { pId ->
                  viewModel.startConsultationForSlot(pId, slot.id, onOpenConsultation)
                }
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionPill(
  icon: ImageVector,
  label: String,
  accent: Color,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
    shape = RoundedCornerShape(18.dp),
    color = MindCarePalette.FrostedGlassStrong,
    border = BorderStroke(1.1.dp, Color.White),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MindCarePalette.Ink900,
      )
    }
  }
}

@Composable
private fun DashboardSlotCard(
  slot: TodaySlot,
  modifier: Modifier = Modifier,
  onOpenPatient: () -> Unit,
  onStartConsultation: () -> Unit,
) {
  val (badgeBg, badgeFg) = slotBadgeColors(slot.status)
  TactileBentoCard(
    modifier = modifier.fillMaxWidth().testTag("dashboard_slot_${slot.id}"),
    onClick = onOpenPatient,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.width(64.dp),
        horizontalAlignment = Alignment.Start,
      ) {
        Text(
          text = ClinicalFormatters.formatTimeHHmm(slot.startsAt),
          style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle),
          color = MindCarePalette.Brand600,
        )
        Text(
          text = ClinicalFormatters.formatTimeHHmm(slot.endsAt),
          style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
          color = MindCarePalette.Ink400,
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = slot.patientFullName,
          style = MaterialTheme.typography.titleSmall,
          color = MindCarePalette.Ink900,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatusBadgeChip(
            label = ClinicalFormatters.appointmentStatusLabelFr(slot.status),
            containerColor = badgeBg,
            contentColor = badgeFg,
          )
          if (slot.recordNumber != null) {
            Text(
              text = slot.recordNumber,
              style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
              color = MindCarePalette.Ink400,
            )
          }
        }
      }
      if (slot.patientId != null && slot.status in listOf("confirmed", "arrived", "in_session", "in_progress")) {
        Surface(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onStartConsultation)
            .testTag("start_consult_${slot.id}"),
          shape = CircleShape,
          color = MindCarePalette.Brand100,
        ) {
          Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = "Démarrer la séance",
              tint = MindCarePalette.Brand600,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

private fun slotBadgeColors(status: String): Pair<Color, Color> = when (status) {
  "arrived" -> MindCarePalette.AttentionBg to MindCarePalette.AttentionInk
  "in_session", "in_progress" -> MindCarePalette.PositiveBg to MindCarePalette.Positive
  "completed" -> MindCarePalette.InfoBg to MindCarePalette.Info
  "cancelled", "no_show" -> MindCarePalette.CriticalBg to MindCarePalette.Critical
  else -> MindCarePalette.Brand100 to MindCarePalette.Brand700
}
