package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ConnectionStatusPill
import com.example.core.designsystem.LanUiConnectionStatus
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard

@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  connectionStatus: LanUiConnectionStatus,
  onReconnect: () -> Unit,
  onBack: () -> Unit,
  onSignedOut: () -> Unit,
  onUnpaired: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  AtmosphericBackdrop {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars),
      horizontalAlignment = Alignment.CenterHorizontally,
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MindCarePalette.CardPure) {
              IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = MindCarePalette.Ink900)
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text("Paramètres & Sécurité", style = MaterialTheme.typography.headlineSmall, color = MindCarePalette.Ink900)
          }
          ConnectionStatusPill(status = connectionStatus, onClick = onReconnect)
        }
      }

      if (uiState.feedback != null) {
        item {
          Surface(shape = RoundedCornerShape(12.dp), color = MindCarePalette.InfoBg, modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
              TextButton(onClick = viewModel::clearFeedback) { Text("OK") }
            }
          }
        }
      }

      item {
        TactileBentoCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), containerColor = MindCarePalette.Brand050) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = MindCarePalette.Brand600)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Poste appairé & Épinglage TLS", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
          }
          Spacer(modifier = Modifier.height(8.dp))
          val paired = uiState.pairedClinic
          Text("Origine : ${paired?.origin ?: "—"}", style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle))
          Text("Appareil : ${paired?.deviceLabel ?: "—"} (${paired?.deviceId ?: "manuel"})", style = MaterialTheme.typography.bodySmall)
          Text("Empreinte TLS : ${paired?.certificateFingerprint ?: "—"}", style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle))
        }
      }

      item {
        TactileBentoCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          Text("Profil praticienne", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.fullNameInput,
            onValueChange = { viewModel.updateFields(fullName = it) },
            label = { Text("Nom complet") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.specialityInput,
            onValueChange = { viewModel.updateFields(speciality = it) },
            label = { Text("Spécialité") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.orderNumberInput,
            onValueChange = { viewModel.updateFields(orderNo = it) },
            label = { Text("N° Ordre des médecins") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.phoneInput,
            onValueChange = { viewModel.updateFields(phone = it) },
            label = { Text("Téléphone professionnel") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      item {
        TactileBentoCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          Text("Coordonnées du cabinet", style = MaterialTheme.typography.titleMedium, color = MindCarePalette.Ink900)
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.cabinetNameInput,
            onValueChange = { viewModel.updateFields(cabName = it) },
            label = { Text("Nom du cabinet") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.cabinetAddressInput,
            onValueChange = { viewModel.updateFields(cabAddr = it) },
            label = { Text("Adresse") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = uiState.cabinetPhoneInput,
            onValueChange = { viewModel.updateFields(cabPhone = it) },
            label = { Text("Téléphone cabinet") },
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = viewModel::saveAll,
            enabled = !uiState.isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("settings_save_btn"),
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Enregistrer les modifications")
          }
        }
      }

      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          OutlinedButton(
            onClick = { viewModel.signOut(onSignedOut) },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("settings_signout_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Déconnexion")
          }
          Button(
            onClick = { viewModel.unpairClinic(onUnpaired) },
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Critical),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("settings_unpair_btn"),
          ) {
            Icon(Icons.Rounded.LinkOff, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dissocier")
          }
        }
      }
    }
  }
}
