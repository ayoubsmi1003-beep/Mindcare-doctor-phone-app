package com.example.ui.agenda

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalErrorState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.MindCareShimmerBlock
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard
import com.example.data.repository.AlgiersCalendar
import com.example.domain.model.AgendaEntry
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun AgendaScreen(
  viewModel: AgendaViewModel,
  onOpenConsultation: (String) -> Unit,
  onOpenPatient: (String) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val todayIso = AlgiersCalendar.todayIso()
  val activeMonthLabel = uiState.weekDays.firstOrNull { it.isoDate == uiState.selectedDateIso }?.monthLabel ?: "Agenda"

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .testTag("agenda_lazy_column"),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // ---- En-tête mois & bouton Nouveau RDV ----
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = activeMonthLabel,
              style = MaterialTheme.typography.headlineMedium,
              color = MindCarePalette.Ink900,
            )
            Text(
              text = "${uiState.entries.size} rendez-vous affichés",
              style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
              color = MindCarePalette.Ink500,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
              onClick = { viewModel.selectDate(todayIso) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("agenda_today_button"),
            ) {
              Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Aujourd'hui")
            }
            FilledTonalIconButton(
              onClick = viewModel::openCreateDialog,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("agenda_add_button"),
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MindCarePalette.Brand600,
                contentColor = Color.White,
              ),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Planifier un rendez-vous")
            }
          }
        }
      }

      // ---- Ruban calendrier 7 jours (Réf. 4 & 5) ----
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          uiState.weekDays.forEach { day ->
            val selected = day.isoDate == uiState.selectedDateIso
            val isToday = day.isoDate == todayIso
            Surface(
              modifier = Modifier
                .width(56.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(18.dp))
                .clickable { viewModel.selectDate(day.isoDate) }
                .testTag("agenda_day_${day.isoDate}"),
              shape = RoundedCornerShape(18.dp),
              color = if (selected) MindCarePalette.Brand600 else MindCarePalette.CardPure,
              border = BorderStroke(
                width = if (isToday && !selected) 1.5.dp else 1.dp,
                color = if (selected) MindCarePalette.Brand600 else if (isToday) MindCarePalette.Brand500 else MindCarePalette.Border,
              ),
              shadowElevation = if (selected) 6.dp else 1.dp,
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = day.weekdayShort,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) Color.White.copy(alpha = 0.85f) else MindCarePalette.Ink400,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = day.dayNumber,
                  style = MaterialTheme.typography.titleMedium.merge(TabularNumStyle),
                  color = if (selected) Color.White else MindCarePalette.Ink900,
                )
              }
            }
          }
        }
      }

      // ---- Filtres par statut ----
      item {
        val filters = listOf(
          null to "Tous",
          "confirmed" to "Confirmés",
          "arrived" to "Arrivés",
          "in_session" to "En séance",
          "requested" to "Demandes",
          "completed" to "Terminés",
        )
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          filters.forEach { (code, label) ->
            val selected = uiState.statusFilter == code
            FilterChip(
              selected = selected,
              onClick = { viewModel.selectStatusFilter(code) },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MindCarePalette.Brand100,
                selectedLabelColor = MindCarePalette.Brand700,
              ),
              modifier = Modifier.testTag("agenda_filter_${code ?: "all"}"),
            )
          }
        }
      }

      if (uiState.feedbackMessage != null) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("agenda_feedback_banner"),
            shape = RoundedCornerShape(14.dp),
            color = MindCarePalette.InfoBg,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = uiState.feedbackMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MindCarePalette.Ink900,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = viewModel::clearFeedback) { Text("Fermer") }
            }
          }
        }
      }

      if (uiState.isLoading) {
        item {
          Column(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MindCareShimmerBlock(height = 88.dp)
            MindCareShimmerBlock(height = 88.dp)
            MindCareShimmerBlock(height = 88.dp)
          }
        }
      } else if (uiState.errorMessage != null) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            ClinicalErrorState(
              message = uiState.errorMessage.orEmpty(),
              onRetry = { viewModel.refresh() },
            )
          }
        }
      } else if (uiState.entries.isEmpty()) {
        item {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            ClinicalEmptyState(
              icon = Icons.Rounded.EventBusy,
              title = "Aucun rendez-vous ce jour",
              description = "Utilisez le bouton + pour planifier un créneau ou sélectionnez une autre journée.",
              actionLabel = "Nouveau rendez-vous",
              onAction = viewModel::openCreateDialog,
            )
          }
        }
      } else {
        val isTodaySelected = uiState.selectedDateIso == todayIso
        val nowMinutes = currentAlgiersMinutes()
        var indicatorInserted = false

        uiState.entries.forEach { entry ->
          val entryStartMin = parseIsoMinutes(entry.startsAt) ?: Int.MAX_VALUE
          if (isTodaySelected && !indicatorInserted && entryStartMin >= nowMinutes) {
            indicatorInserted = true
            item(key = "live_time_line") {
              LiveTimeIndicatorLine(nowMinutes)
            }
          }
          item(key = entry.id) {
            AgendaTimelineRow(
              entry = entry,
              onClick = { viewModel.openEntryDetail(entry) },
            )
          }
        }
        if (isTodaySelected && !indicatorInserted) {
          item(key = "live_time_line_end") {
            LiveTimeIndicatorLine(nowMinutes)
          }
        }
      }
    }
  }

  val selected = uiState.selectedEntry
  if (selected != null) {
    AppointmentDetailSheet(
      entry = selected,
      isSubmitting = uiState.isSubmitting,
      onDismiss = viewModel::closeEntryDetail,
      onConfirm = { viewModel.confirmEntry(selected.id) },
      onMarkArrived = { viewModel.markArrived(selected.id) },
      onMarkNoShow = { viewModel.markNoShow(selected.id) },
      onCancel = { reason -> viewModel.cancelAppointment(selected.id, reason) },
      onStartConsultation = {
        selected.patientId?.let { pId ->
          viewModel.startConsultation(pId, selected.id, onOpenConsultation)
        }
      },
      onOpenPatient = {
        selected.patientId?.let { pId ->
          viewModel.closeEntryDetail()
          onOpenPatient(pId)
        }
      },
    )
  }

  if (uiState.showCreateDialog) {
    CreateAppointmentDialog(
      defaultDateIso = uiState.selectedDateIso,
      searchQuery = uiState.patientSearchQuery,
      patientResults = uiState.patientResults,
      isSubmitting = uiState.isSubmitting,
      onQueryChange = viewModel::searchPatientsForRdv,
      onDismiss = viewModel::dismissCreateDialog,
      onCreate = viewModel::createAppointment,
    )
  }
}

@Composable
private fun LiveTimeIndicatorLine(nowMinutes: Int) {
  val hh = (nowMinutes / 60).coerceIn(0, 23)
  val mm = (nowMinutes % 60).coerceIn(0, 59)
  Row(
    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = String.format(Locale.US, "%02d:%02d", hh, mm),
      style = MaterialTheme.typography.labelMedium.merge(TabularNumStyle),
      color = MindCarePalette.LiveTimelineCoral,
      modifier = Modifier.width(56.dp),
    )
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(MindCarePalette.LiveTimelineCoral),
    )
    Box(
      modifier = Modifier
        .weight(1f)
        .height(2.dp)
        .background(MindCarePalette.LiveTimelineCoral),
    )
  }
}

@Composable
private fun AgendaTimelineRow(
  entry: AgendaEntry,
  onClick: () -> Unit,
) {
  val (accent, badgeBg, badgeFg) = when (entry.status) {
    "arrived" -> Triple(MindCarePalette.Attention, MindCarePalette.AttentionBg, MindCarePalette.AttentionInk)
    "in_session", "in_progress" -> Triple(MindCarePalette.Positive, MindCarePalette.PositiveBg, MindCarePalette.Positive)
    "completed" -> Triple(MindCarePalette.Info, MindCarePalette.InfoBg, MindCarePalette.Info)
    "cancelled", "no_show" -> Triple(MindCarePalette.Critical, MindCarePalette.CriticalBg, MindCarePalette.Critical)
    "requested" -> Triple(MindCarePalette.Violet, MindCarePalette.VioletBg, MindCarePalette.Violet)
    else -> Triple(MindCarePalette.Brand600, MindCarePalette.Brand100, MindCarePalette.Brand700)
  }

  Row(
    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Column(
      modifier = Modifier.width(58.dp).padding(top = 6.dp),
    ) {
      Text(
        text = ClinicalFormatters.formatTimeHHmm(entry.startsAt),
        style = MaterialTheme.typography.titleSmall.merge(TabularNumStyle),
        color = MindCarePalette.Ink900,
      )
      Text(
        text = "${entry.durationMinutes} min",
        style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
        color = MindCarePalette.Ink400,
      )
    }
    TactileBentoCard(
      modifier = Modifier.weight(1f).testTag("agenda_card_${entry.id}"),
      onClick = onClick,
      borderColor = accent.copy(alpha = 0.28f),
      contentPadding = PaddingValues(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.patientFullName,
            style = MaterialTheme.typography.titleMedium,
            color = MindCarePalette.Ink900,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = listOfNotNull(
              ClinicalFormatters.consultationKindLabelFr(entry.kind),
              entry.recordNumber,
            ).joinToString(" • "),
            style = MaterialTheme.typography.bodySmall,
            color = MindCarePalette.Ink500,
          )
        }
        StatusBadgeChip(
          label = ClinicalFormatters.appointmentStatusLabelFr(entry.status),
          containerColor = badgeBg,
          contentColor = badgeFg,
        )
      }
      if (!entry.phone.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Phone,
            contentDescription = null,
            tint = MindCarePalette.Ink400,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = entry.phone,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
            color = MindCarePalette.Ink500,
          )
        }
      }
    }
  }
}

private fun currentAlgiersMinutes(): Int {
  val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers"))
  return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun parseIsoMinutes(iso: String): Int? {
  val t = iso.indexOf('T')
  if (t < 0 || iso.length < t + 6) return null
  val hh = iso.substring(t + 1, t + 3).toIntOrNull() ?: return null
  val mm = iso.substring(t + 4, t + 6).toIntOrNull() ?: return null
  return hh * 60 + mm
}
