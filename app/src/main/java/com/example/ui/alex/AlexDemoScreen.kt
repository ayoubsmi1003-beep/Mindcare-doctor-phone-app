package com.example.ui.alex

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.ClinicalFormatters
import com.example.core.designsystem.MindCarePalette
import com.example.core.designsystem.StatusBadgeChip
import com.example.domain.model.DashboardToday

private data class AlexDemoMessage(
  val id: String,
  val isDoctor: Boolean,
  val text: String,
  val actionLabel: String? = null,
  val actionTarget: String? = null,
)

@Composable
fun AlexDemoScreen(
  practitionerName: String,
  dashboard: DashboardToday?,
  onBack: () -> Unit,
  onNavigateModule: (String) -> Unit,
) {
  val doctorDisplay = if (practitionerName.startsWith("Dr", ignoreCase = true)) {
    practitionerName
  } else {
    "Dr $practitionerName"
  }

  var isListeningDemo by remember { mutableStateOf(false) }
  var promptInput by remember { mutableStateOf("") }

  val initialSummary = remember(dashboard) {
    val waiting = dashboard?.attenteNombre ?: 1
    val totalToday = dashboard?.journee?.size ?: 4
    val nextName = dashboard?.suivant?.patientFullName ?: "Meriem Khelifi"
    val nextTime = dashboard?.suivant?.startsAt?.let(ClinicalFormatters::formatTimeHHmm) ?: "10:15"
    "Bonjour $doctorDisplay — Interface Alex (Aperçu Lune) prête. " +
      "Dès que votre serveur IA local sera raccordé au réseau du cabinet, je répondrai en temps réel par voix et texte sans aucune fuite vers le cloud. " +
      "En local aujourd'hui : $totalToday consultations planifiées, $waiting en salle d'attente, prochain patient : $nextName à $nextTime."
  }

  val messages = remember {
    mutableStateListOf(
      AlexDemoMessage(
        id = "alex-welcome",
        isDoctor = false,
        text = initialSummary,
      ),
    )
  }

  fun submitPrompt(query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return
    messages.add(
      AlexDemoMessage(
        id = "doc-${messages.size}",
        isDoctor = true,
        text = trimmed,
      ),
    )
    val q = trimmed.lowercase()
    val waiting = dashboard?.attenteNombre ?: 1
    val totalToday = dashboard?.journee?.size ?: 5
    val cash = dashboard?.encaisse?.let { ClinicalFormatters.formatDzd(it.montantDzd) } ?: "19 000 DZD"
    val nextName = dashboard?.suivant?.patientFullName ?: "Meriem Khelifi"

    val reply = when {
      q.contains("brief") || q.contains("jour") || q.contains("aujourd") -> {
        AlexDemoMessage(
          id = "alex-${messages.size}",
          isDoctor = false,
          text = "Brief local du jour pour $doctorDisplay :\n• $totalToday consultations inscrites à l'agenda\n• $waiting patient(s) actuellement en salle d'attente\n• Recette encaissée du jour : $cash\n• Prochain dossier : $nextName.",
          actionLabel = "Voir l'agenda",
          actionTarget = "agenda",
        )
      }
      q.contains("attente") || q.contains("patient") -> {
        AlexDemoMessage(
          id = "alex-${messages.size}",
          isDoctor = false,
          text = "Salle d'attente locale : $waiting patient(s) en attente. Prochain appel recommandé : $nextName. Une fois le serveur IA local connecté, je pourrai aussi résumer ses 3 dernières notes SOAP à la voix.",
          actionLabel = "Ouvrir Patients",
          actionTarget = "patients",
        )
      }
      q.contains("traitement") || q.contains("medicament") || q.contains("médicament") -> {
        AlexDemoMessage(
          id = "alex-${messages.size}",
          isDoctor = false,
          text = "Module Traitements (aperçu local) : 2 dossiers signalés « À revoir » (fin d'ordonnance ou posologie à préciser). Vous pouvez consulter et renouveler directement dans Traitements.",
          actionLabel = "Ouvrir Traitements",
          actionTarget = "medications",
        )
      }
      q.contains("certificat") || q.contains("document") || q.contains("ordonnance") || q.contains("imprim") -> {
        AlexDemoMessage(
          id = "alex-${messages.size}",
          isDoctor = false,
          text = "Le générateur de documents et d'ordonnances est opérationnel avec impression Android native. Lorsque le serveur IA local sera en ligne, vous pourrez me dicter : « Prépare un certificat de suivi de 7 jours ».",
          actionLabel = "Ouvrir Documents",
          actionTarget = "documents",
        )
      }
      else -> {
        AlexDemoMessage(
          id = "alex-${messages.size}",
          isDoctor = false,
          text = "Mode démo hors-ligne actif (en attente du serveur IA local du cabinet). Votre requête « $trimmed » sera traitée localement par le modèle du cabinet sans jamais quitter le réseau LAN.",
        )
      }
    }
    messages.add(reply)
    promptInput = ""
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            MindCarePalette.AlexSpaceDeep,
            MindCarePalette.AlexSpaceMid,
            Color(0xFF0E162B),
          ),
        ),
      )
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .testTag("alex_demo_root"),
  ) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
      // ---- Header Alex Lune ----
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("alex_back_btn"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text("Alex — Assistant IA", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
            Text("Cabinet $doctorDisplay • Mode Démo Local", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA5B4FC))
          }
        }
        StatusBadgeChip(
          label = "Serveur IA en attente",
          containerColor = MindCarePalette.VioletOrchid.copy(alpha = 0.28f),
          contentColor = Color(0xFFE9D5FF),
          showDot = true,
        )
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .widthIn(max = 780.dp)
          .testTag("alex_feed_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // ---- Orbe lumineux Lune animé + Equalizer ----
        item {
          AlexBreathingOrbHero(
            isListening = isListeningDemo,
            onToggleOrb = { isListeningDemo = !isListeningDemo },
          )
        }

        // ---- État d'architecture serveur IA local ----
        item {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.fillMaxWidth().testTag("alex_readiness_card"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Dns, contentDescription = null, tint = MindCarePalette.AlexOrbHalo, modifier = Modifier.size(18.dp))
                Text(
                  text = "Serveur IA local — Prêt à raccorder",
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                )
              }
              Text(
                text = "Aucune donnée ne sort vers Internet. Une fois le serveur IA local installé au cabinet, Alex activera la voix temps réel et les requêtes sur les dossiers.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1),
              )
              Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlexCapabilityPill(Icons.Rounded.Lock, "100% LAN Privé")
                AlexCapabilityPill(Icons.Rounded.Wifi, "Endpoint Local HTTP")
                AlexCapabilityPill(Icons.Rounded.GraphicEq, "Voix + Synthèse")
                AlexCapabilityPill(Icons.Rounded.AutoAwesome, "LLM Local")
              }
            }
          }
        }

        // ---- Suggestions rapides ----
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              "Brief du jour $doctorDisplay",
              "Patients en attente",
              "Traitements à revoir",
              "Préparer un certificat",
            ).forEachIndexed { idx, prompt ->
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MindCarePalette.AlexOrbCore.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, MindCarePalette.AlexOrbHalo.copy(alpha = 0.45f)),
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { submitPrompt(prompt) }
                  .testTag("alex_prompt_$idx"),
              ) {
                Text(
                  text = prompt,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
              }
            }
          }
        }

        // ---- Fil de démonstration local ----
        items(messages, key = { it.id }) { msg ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (msg.isDoctor) Arrangement.End else Arrangement.Start,
          ) {
            Surface(
              shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (msg.isDoctor) 20.dp else 6.dp,
                bottomEnd = if (msg.isDoctor) 6.dp else 20.dp,
              ),
              color = if (msg.isDoctor) MindCarePalette.IndigoPrimary else Color.White.copy(alpha = 0.11f),
              border = if (msg.isDoctor) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
              modifier = Modifier.widthIn(max = 340.dp),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = msg.text,
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                )
                if (msg.actionLabel != null && msg.actionTarget != null) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MindCarePalette.AlexOrbHalo.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, MindCarePalette.AlexOrbHalo.copy(alpha = 0.55f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { onNavigateModule(msg.actionTarget) },
                  ) {
                    Text(
                      text = "${msg.actionLabel} →",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = Color(0xFFA5F3FC),
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // ---- Barre de saisie démo ----
      Surface(
        color = Color(0xFF0B1022).copy(alpha = 0.94f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 780.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = promptInput,
            onValueChange = { promptInput = it },
            placeholder = { Text("Tester une question pour Alex…", color = Color(0xFF94A3B8)) },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = MindCarePalette.AlexOrbHalo,
              unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
              focusedContainerColor = Color.White.copy(alpha = 0.06f),
              unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
            ),
            modifier = Modifier.weight(1f).testTag("alex_prompt_input"),
          )
          Surface(
            shape = CircleShape,
            color = if (isListeningDemo) MindCarePalette.RosePink else MindCarePalette.AlexOrbCore,
            modifier = Modifier
              .size(48.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable {
                if (promptInput.isNotBlank()) {
                  submitPrompt(promptInput)
                } else {
                  isListeningDemo = !isListeningDemo
                }
              }
              .testTag("alex_send_or_mic_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (promptInput.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                contentDescription = if (promptInput.isNotBlank()) "Envoyer" else "Simuler écoute vocale",
                tint = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AlexBreathingOrbHero(
  isListening: Boolean,
  onToggleOrb: () -> Unit,
) {
  val inf = rememberInfiniteTransition(label = "alexOrb")
  val pulse by inf.animateFloat(
    initialValue = 0.92f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(if (isListening) 900 else 2400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "orbPulse",
  )
  val phase by inf.animateFloat(
    initialValue = 0f,
    targetValue = 6.283f,
    animationSpec = infiniteRepeatable(
      animation = tween(4200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "orbPhase",
  )

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(168.dp)
        .shadow(
          elevation = 28.dp,
          shape = CircleShape,
          ambientColor = MindCarePalette.AlexOrbCore,
          spotColor = MindCarePalette.AlexOrbHalo,
        )
        .clip(CircleShape)
        .clickable(onClick = onToggleOrb)
        .testTag("alex_orb_button"),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              MindCarePalette.AlexOrbCore.copy(alpha = 0.60f),
              MindCarePalette.AlexOrbHalo.copy(alpha = 0.25f),
              Color.Transparent,
            ),
            center = c,
            radius = r * pulse,
          ),
          radius = r * pulse,
          center = c,
        )
        drawCircle(
          color = MindCarePalette.AlexOrbHalo.copy(alpha = 0.35f),
          radius = r * 0.72f * pulse,
          center = c,
          style = Stroke(width = 1.5.dp.toPx()),
        )
        drawCircle(
          brush = Brush.linearGradient(
            colors = listOf(MindCarePalette.AlexOrbCore, MindCarePalette.IndigoPrimary, MindCarePalette.AlexOrbHalo),
          ),
          radius = r * 0.48f * (0.95f + (pulse - 1f) * 0.4f),
          center = c,
        )
        // Barres égaliseur vocal au centre
        val bars = 5
        val bw = 5.dp.toPx()
        val gap = 5.dp.toPx()
        val totalW = bars * bw + (bars - 1) * gap
        val startX = c.x - totalW / 2f
        for (i in 0 until bars) {
          val wave = kotlin.math.sin((phase + i * 0.9f).toDouble()).toFloat()
          val amp = if (isListening) 0.55f + 0.45f * kotlin.math.abs(wave) else 0.25f + 0.18f * kotlin.math.abs(wave)
          val bh = (38.dp.toPx() * amp).coerceAtLeast(8.dp.toPx())
          val bx = startX + i * (bw + gap)
          drawRoundRect(
            color = Color.White,
            topLeft = Offset(bx, c.y - bh / 2f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = if (isListening) "Écoute démo activée — Touchez l'orbe" else "Touchez l'orbe pour tester l'animation vocale",
      style = MaterialTheme.typography.labelMedium,
      color = Color(0xFFA5F3FC),
    )
  }
}

@Composable
private fun AlexCapabilityPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.10f),
    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(icon, contentDescription = null, tint = MindCarePalette.AlexOrbHalo, modifier = Modifier.size(14.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
  }
}
