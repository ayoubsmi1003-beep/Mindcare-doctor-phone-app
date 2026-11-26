package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AtmosphericBackdrop
import com.example.core.designsystem.ClinicalHeroBannerCard
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.StatusBadgeChip
import com.example.core.designsystem.TabularNumStyle
import com.example.core.designsystem.TactileBentoCard

@Composable
fun LoginScreen(
  viewModel: LoginViewModel,
  onAuthenticated: () -> Unit,
  onChangeClinic: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    viewModel.refreshClinicBanner()
  }

  AtmosphericBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.widthIn(max = 520.dp)) {
        ClinicalHeroBannerCard(
          badgeText = "ESPACE PRATICIENNE",
          title = "MindCare OS",
          subtitle = "Poste clinique connecté au cabinet. Saisissez vos identifiants praticienne pour ouvrir votre session.",
          actionLabel = when (uiState.isServerReachable) {
            true -> "Poste cabinet joignable sur le LAN"
            false -> "Poste cabinet injoignable — appuyez pour retester"
            null -> "Vérification de la liaison TLS…"
          },
          onClick = { viewModel.refreshClinicBanner() },
          tag = "login_health_banner",
        )

        Spacer(modifier = Modifier.height(14.dp))

        val clinic = uiState.pairedClinic
        if (clinic != null) {
          TactileBentoCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MindCarePalette.Brand050,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = MindCarePalette.Brand600,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = clinic.origin,
                  style = MaterialTheme.typography.titleSmall.merge(TabularNumStyle),
                  color = MindCarePalette.Ink900,
                )
                Text(
                  text = "TLS SHA-256: ${clinic.certificateFingerprint.take(23)}…",
                  style = MaterialTheme.typography.bodySmall.merge(TabularNumStyle),
                  color = MindCarePalette.Ink500,
                )
              }
              StatusBadgeChip(
                label = if (uiState.isServerReachable == true) "Prêt" else "LAN",
                containerColor = if (uiState.isServerReachable == true) MindCarePalette.PositiveBg else MindCarePalette.InfoBg,
                contentColor = if (uiState.isServerReachable == true) MindCarePalette.Positive else MindCarePalette.Info,
              )
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
        }

        TactileBentoCard(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.MedicalServices,
              contentDescription = null,
              tint = MindCarePalette.Brand600,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Connexion médecin",
              style = MaterialTheme.typography.titleLarge,
              color = MindCarePalette.Ink900,
            )
          }
          Spacer(modifier = Modifier.height(16.dp))

          OutlinedTextField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text("Adresse e-mail praticienne") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("login_email_input"),
            shape = RoundedCornerShape(14.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text("Mot de passe") },
            singleLine = true,
            visualTransformation = if (uiState.passwordVisible) {
              VisualTransformation.None
            } else {
              PasswordVisualTransformation()
            },
            trailingIcon = {
              IconButton(
                onClick = viewModel::togglePasswordVisibility,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("login_toggle_password_visibility"),
              ) {
                Icon(
                  imageVector = if (uiState.passwordVisible) {
                    Icons.Rounded.VisibilityOff
                  } else {
                    Icons.Rounded.Visibility
                  },
                  contentDescription = if (uiState.passwordVisible) {
                    "Masquer le mot de passe"
                  } else {
                    "Afficher le mot de passe"
                  },
                )
              }
            },
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
              onDone = { viewModel.signIn(onAuthenticated) },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("login_password_input"),
            shape = RoundedCornerShape(14.dp),
          )

          AnimatedVisibility(visible = uiState.errorMessage != null) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("login_error_banner"),
              shape = RoundedCornerShape(12.dp),
              color = MindCarePalette.CriticalBg,
              border = BorderStroke(1.dp, MindCarePalette.Critical.copy(alpha = 0.25f)),
            ) {
              Text(
                text = uiState.errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MindCarePalette.Critical,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = { viewModel.signIn(onAuthenticated) },
            enabled = !uiState.isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .minimumInteractiveComponentSize()
              .testTag("login_submit_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MindCarePalette.Brand600),
          ) {
            if (uiState.isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Authentification…")
            } else {
              Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Ouvrir la session", fontWeight = FontWeight.SemiBold)
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
        ) {
          TextButton(
            onClick = { viewModel.unpair(onChangeClinic) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("login_change_clinic_button"),
          ) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Changer de poste cabinet")
          }
        }
      }
    }
  }
}
