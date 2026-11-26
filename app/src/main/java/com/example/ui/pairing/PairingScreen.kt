package com.example.ui.pairing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalHeroBannerCard
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard

@Composable
fun PairingScreen(
  viewModel: PairingViewModel,
  onPaired: () -> Unit,
  onEnterPreviewMode: (() -> Unit)? = null,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  LaunchedEffect(Unit) {
    viewModel.scanLan(context)
  }

  AtmosphericBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.widthIn(max = 580.dp)) {
        PairingGeometricMotifCard()

        Spacer(modifier = Modifier.height(12.dp))

        ClinicalHeroBannerCard(
          badgeText = "RÉSEAU LOCAL UNIQUEMENT",
          title = "Relier ce téléphone au cabinet",
          subtitle = "Chiffrement TLS épinglé et invitation AES-256-GCM sur le Wi-Fi de la clinique. Aucun cloud externe.",
          actionLabel = if (uiState.isScanning) "Recherche en cours…" else "Rechercher le poste Windows",
          onClick = { viewModel.scanLan(context) },
          tag = "pairing_scan_banner",
        )

        if (com.example.BuildConfig.DEBUG && onEnterPreviewMode != null) {
          Spacer(modifier = Modifier.height(12.dp))
          TactileBentoCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MindCarePalette.BrandTealSoft.copy(alpha = 0.45f),
            borderColor = MindCarePalette.Brand600.copy(alpha = 0.35f),
          ) {
            Text(
              text = "Hors cabinet ? Mode Aperçu Développeur",
              style = MaterialTheme.typography.titleSmall,
              color = MindCarePalette.Ink900,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Entrez immédiatement dans l'application pour voir et tester tous les écrans (Tableau de bord, Agenda, Patients, Consultation, Finances) sans PC Windows.",
              style = MaterialTheme.typography.bodySmall,
              color = MindCarePalette.Ink700,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onEnterPreviewMode,
              colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("pairing_enter_preview_button"),
            ) {
              Text("Ouvrir l'application (Mode Aperçu)", fontWeight = FontWeight.SemiBold)
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (uiState.manualMode) "Configuration LAN manuelle" else "Postes détectés sur le Wi-Fi",
            style = MaterialTheme.typography.titleMedium,
            color = MindCarePalette.Ink900,
          )
          TextButton(
            onClick = { viewModel.toggleManualMode(!uiState.manualMode) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("pairing_toggle_manual_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SettingsEthernet,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (uiState.manualMode) "Mode auto" else "Saisie IP manuelle")
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!uiState.manualMode) {
          if (uiState.isScanning) {
            TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                  color = MindCarePalette.Brand600,
                )
                Text(
                  text = "Écoute multicast/UDP (port 43119) sur le réseau du cabinet…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MindCarePalette.Ink500,
                )
              }
            }
          } else if (uiState.clinics.isEmpty()) {
            TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Radar,
                  contentDescription = null,
                  tint = MindCarePalette.Brand600,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Aucun poste Windows visible",
                    style = MaterialTheme.typography.titleSmall,
                    color = MindCarePalette.Ink900,
                  )
                  Text(
                    text = "Activez le partage mobile dans MindCare OS sur le poste principal ou basculez en saisie IP manuelle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindCarePalette.Ink500,
                  )
                }
              }
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedButton(
                onClick = { viewModel.scanLan(context) },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("pairing_retry_scan_button"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text("Relancer l'analyse LAN")
              }
            }
          } else {
            uiState.clinics.forEach { clinic ->
              val selected = uiState.selectedClinic?.id == clinic.id &&
                uiState.selectedClinic?.origin == clinic.origin
              TactileBentoCard(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .testTag("clinic_candidate_card"),
                onClick = { viewModel.selectClinic(clinic) },
                containerColor = if (selected) MindCarePalette.Brand050 else MindCarePalette.CardPure,
                borderColor = if (selected) MindCarePalette.Brand600 else MindCarePalette.Border,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.Computer,
                    contentDescription = null,
                    tint = if (selected) MindCarePalette.Brand600 else MindCarePalette.Ink400,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Poste MindCare (${clinic.address})",
                      style = MaterialTheme.typography.titleSmall,
                      color = MindCarePalette.Ink900,
                    )
                    Text(
                      text = clinic.origin,
                      style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                      color = MindCarePalette.Ink500,
                    )
                  }
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Poste sélectionné",
                      tint = MindCarePalette.Positive,
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "Recherche directe par IP ou nom du PC",
              style = MaterialTheme.typography.titleSmall,
              color = MindCarePalette.Ink900,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Utile si le routeur Wi-Fi du cabinet bloque la détection automatique.",
              style = MaterialTheme.typography.bodySmall,
              color = MindCarePalette.Ink500,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = uiState.probeHostInput,
                onValueChange = viewModel::onProbeHostChange,
                label = { Text("IP (ex: 192.168.1.42) ou nom.local") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("pairing_probe_host_input"),
                shape = RoundedCornerShape(14.dp),
              )
              OutlinedButton(
                onClick = { viewModel.probeByHost(context) },
                enabled = !uiState.isProbingHost,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("pairing_probe_host_button"),
                shape = RoundedCornerShape(14.dp),
              ) {
                if (uiState.isProbingHost) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MindCarePalette.Brand600,
                  )
                } else {
                  Text("Sonder")
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = MindCarePalette.Brand600,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Code d'invitation cabinet (24 caractères)",
                style = MaterialTheme.typography.titleSmall,
                color = MindCarePalette.Ink900,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Affiché sur l'écran Paramètres → Cabinet du poste MindCare Windows.",
              style = MaterialTheme.typography.bodySmall,
              color = MindCarePalette.Ink500,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = uiState.invitationSecret,
              onValueChange = viewModel::onSecretChange,
              label = { Text("Code à 24 caractères") },
              placeholder = { Text("ABCD EFGH JKLM NPQR STUV WXYZ") },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.merge(TabularNumStyle),
              supportingText = {
                Text("${uiState.invitationSecret.length} / 24 caractères saisis")
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_secret_input"),
              shape = RoundedCornerShape(14.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = uiState.deviceLabel,
              onValueChange = viewModel::onDeviceLabelChange,
              label = { Text("Nom de cet appareil") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_device_label_input"),
              shape = RoundedCornerShape(14.dp),
            )
          }
        } else {
          TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = uiState.manualHostIp,
              onValueChange = viewModel::onManualHostIpChange,
              label = { Text("Adresse IP privée ou nom .local du poste") },
              placeholder = { Text("192.168.1.42") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_manual_ip_input"),
              shape = RoundedCornerShape(14.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = uiState.manualPort,
              onValueChange = viewModel::onManualPortChange,
              label = { Text("Port HTTPS") },
              placeholder = { Text("43118") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_manual_port_input"),
              shape = RoundedCornerShape(14.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = uiState.manualDeviceToken,
              onValueChange = viewModel::onManualDeviceTokenChange,
              label = { Text("Jeton d'appareil (x-mindcare-device)") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_manual_token_input"),
              shape = RoundedCornerShape(14.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = uiState.manualCertPem,
              onValueChange = viewModel::onManualCertPemChange,
              label = { Text("Certificat PEM X.509 du cabinet (épinglage TLS)") },
              minLines = 3,
              maxLines = 5,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_manual_cert_input"),
              shape = RoundedCornerShape(14.dp),
            )
          }
        }

        AnimatedVisibility(visible = uiState.errorMessage != null) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 12.dp)
              .testTag("pairing_error_banner"),
            shape = RoundedCornerShape(14.dp),
            color = MindCarePalette.CriticalBg,
            border = BorderStroke(1.dp, MindCarePalette.Critical.copy(alpha = 0.25f)),
          ) {
            Text(
              text = uiState.errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MindCarePalette.Critical,
              modifier = Modifier.padding(14.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
          onClick = { viewModel.submitPairing(onPaired) },
          enabled = !uiState.isPairing,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .testTag("pairing_submit_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
          contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
          if (uiState.isPairing) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = Color.White,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Vérification et appairage TLS…", fontWeight = FontWeight.SemiBold)
          } else {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text("Appairer en sécurité", fontWeight = FontWeight.SemiBold)
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun PairingGeometricMotifCard() {
  TactileBentoCard(
    modifier = Modifier.fillMaxWidth().testTag("pairing_geometric_motif"),
    containerColor = MindCarePalette.CardPure,
    contentPadding = PaddingValues(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Canvas(modifier = Modifier.size(64.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(
          brush = Brush.linearGradient(
            listOf(MindCarePalette.Brand100, MindCarePalette.BrandTealSoft),
          ),
          radius = w * 0.46f,
          center = Offset(w * 0.5f, h * 0.5f),
        )
        drawCircle(
          color = MindCarePalette.Brand600.copy(alpha = 0.85f),
          radius = w * 0.16f,
          center = Offset(w * 0.28f, h * 0.34f),
        )
        drawCircle(
          color = MindCarePalette.BrandMintGlow.copy(alpha = 0.85f),
          radius = w * 0.14f,
          center = Offset(w * 0.72f, h * 0.66f),
        )
        val wave = Path().apply {
          moveTo(w * 0.14f, h * 0.72f)
          cubicTo(w * 0.36f, h * 0.18f, w * 0.64f, h * 0.82f, w * 0.86f, h * 0.28f)
        }
        drawPath(
          path = wave,
          color = Color.White,
          style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "MindCare OS • Compagnon Praticienne",
          style = MaterialTheme.typography.titleSmall,
          color = MindCarePalette.Ink900,
        )
        Text(
          text = "Poste clinique local • Aucune télémétrie ni stockage cloud externe",
          style = MaterialTheme.typography.bodySmall,
          color = MindCarePalette.Ink500,
        )
      }
    }
  }
}
