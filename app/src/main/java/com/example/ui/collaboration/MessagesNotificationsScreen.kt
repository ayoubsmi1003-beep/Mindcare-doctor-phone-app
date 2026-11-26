package com.example.ui.collaboration

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalEmptyState
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.TactileBentoCard

@Composable
fun MessagesNotificationsScreen(
  viewModel: CollaborationViewModel,
  onBack: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Messages, 1 = Notifications

  AtmosphericBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MindCarePalette.CardPure) {
              IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("collab_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = MindCarePalette.Ink900)
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text("Cabinet & Accueil", style = MaterialTheme.typography.headlineSmall, color = MindCarePalette.Ink900)
          }
          Button(
            onClick = viewModel::callAssistant,
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("collab_call_assistant_btn"),
          ) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Appeler")
          }
        }

        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            label = { Text("Messagerie (${uiState.messages.size})") },
          )
          FilterChip(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            label = { Text("Notifications (${uiState.notifications.size})") },
          )
        }

        if (uiState.feedback != null) {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = MindCarePalette.InfoBg,
          ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
              TextButton(onClick = viewModel::clearFeedback) { Text("OK") }
            }
          }
        }

        if (selectedTab == 0) {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
          if (uiState.messages.isEmpty()) {
            item {
              ClinicalEmptyState(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "Aucun message interne",
                description = "Échangez instantanément avec le secrétariat du cabinet sur le réseau local.",
              )
            }
          } else {
            items(uiState.messages, key = { it.id }) { m ->
              val isDoctor = m.senderRole == "practitioner" || m.senderRole == "doctor"
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isDoctor) Arrangement.End else Arrangement.Start,
              ) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = if (isDoctor) MindCarePalette.Brand600 else MindCarePalette.CardPure,
                  shadowElevation = 2.dp,
                ) {
                  Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                      text = "${m.senderName ?: m.senderRole} • ${ClinicalFormatters.formatTimeHHmm(m.createdAt)}",
                      style = MaterialTheme.typography.labelMedium,
                      color = if (isDoctor) Color.White.copy(alpha = 0.82f) else MindCarePalette.Ink500,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = m.body,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (isDoctor) Color.White else MindCarePalette.Ink900,
                    )
                  }
                }
              }
            }
          }
        }

        Surface(
          color = MindCarePalette.CardPure,
          shadowElevation = 8.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = uiState.draftBody,
              onValueChange = viewModel::onDraftChange,
              placeholder = { Text("Message pour l'accueil…") },
              modifier = Modifier.weight(1f).testTag("collab_message_input"),
              shape = RoundedCornerShape(18.dp),
            )
            FilledIconButton(
              onClick = viewModel::sendMessage,
              enabled = !uiState.isSending && uiState.draftBody.isNotBlank(),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("collab_send_btn"),
              colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MindCarePalette.Brand600,
                contentColor = Color.White,
              ),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Envoyer le message")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (uiState.notifications.isEmpty()) {
            item {
              ClinicalEmptyState(
                icon = Icons.Rounded.Notifications,
                title = "Aucune notification",
                description = "Les encaissements en attente et signaux du secrétariat apparaîtront ici.",
              )
            }
          } else {
            items(uiState.notifications, key = { it.id }) { notif ->
              TactileBentoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (notif.readAt == null) MindCarePalette.Brand050 else MindCarePalette.CardPure,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = MindCarePalette.Ink900)
                    Text(
                      text = "${notif.detail} • ${ClinicalFormatters.formatDateTimeFr(notif.createdAt)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MindCarePalette.Ink500,
                    )
                  }
                  if (notif.readAt == null) {
                    IconButton(
                      onClick = { viewModel.markNotificationRead(notif.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Rounded.Check, contentDescription = "Marquer comme lu", tint = MindCarePalette.Brand600)
                    }
                  }
                }
              }
            }
          }
        }
      }
      }
    }
  }
}
