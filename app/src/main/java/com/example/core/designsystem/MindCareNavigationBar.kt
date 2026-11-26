package com.example.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class MindCareTab(
  val route: String,
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
  val testTag: String,
) {
  Accueil("dashboard", "Accueil", Icons.Rounded.Home, Icons.Outlined.Home, "nav_dashboard"),
  Agenda("agenda", "Agenda", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_agenda"),
  Patients("patients", "Patients", Icons.Rounded.People, Icons.Outlined.People, "nav_patients"),
  Finances("finances", "Caisse", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finances"),
}

@Composable
fun MindCareFloatingBottomBar(
  currentRoute: String?,
  onSelectTab: (MindCareTab) -> Unit,
  onQuickCreate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .shadow(
          elevation = 20.dp,
          shape = RoundedCornerShape(32.dp),
          ambientColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.18f),
          spotColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.24f),
        ),
      shape = RoundedCornerShape(32.dp),
      color = MindCarePalette.FrostedGlassStrong,
      border = BorderStroke(1.2.dp, Color.White),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BottomTabItem(
          tab = MindCareTab.Accueil,
          selected = currentRoute == MindCareTab.Accueil.route,
          onClick = { onSelectTab(MindCareTab.Accueil) },
          modifier = Modifier.weight(1f),
        )
        BottomTabItem(
          tab = MindCareTab.Agenda,
          selected = currentRoute == MindCareTab.Agenda.route,
          onClick = { onSelectTab(MindCareTab.Agenda) },
          modifier = Modifier.weight(1f),
        )

        // Bouton central "+" lumineux (Indigo -> Cyan)
        Box(
          modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(56.dp)
            .minimumInteractiveComponentSize()
            .shadow(
              elevation = 14.dp,
              shape = CircleShape,
              ambientColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.45f),
              spotColor = MindCarePalette.CyanAqua.copy(alpha = 0.45f),
            )
            .clip(CircleShape)
            .background(
              brush = Brush.linearGradient(
                colors = listOf(MindCarePalette.HeroStart, MindCarePalette.HeroVioletEnd),
              ),
            )
            .clickable(onClick = onQuickCreate)
            .testTag("nav_quick_create_fab"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Actions rapides & modules",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }

        BottomTabItem(
          tab = MindCareTab.Patients,
          selected = currentRoute == MindCareTab.Patients.route,
          onClick = { onSelectTab(MindCareTab.Patients) },
          modifier = Modifier.weight(1f),
        )
        BottomTabItem(
          tab = MindCareTab.Finances,
          selected = currentRoute == MindCareTab.Finances.route,
          onClick = { onSelectTab(MindCareTab.Finances) },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
fun MindCareNavigationRail(
  currentRoute: String?,
  onSelectTab: (MindCareTab) -> Unit,
  onQuickCreate: () -> Unit,
  onOpenStats: () -> Unit = {},
  onOpenMedications: () -> Unit = {},
  onOpenDocuments: () -> Unit = {},
  onOpenAlex: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxHeight()
      .width(92.dp)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(start = 10.dp, top = 12.dp, bottom = 12.dp),
    shape = RoundedCornerShape(30.dp),
    color = MindCarePalette.FrostedGlassStrong,
    border = BorderStroke(1.2.dp, Color.White),
    shadowElevation = 12.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .padding(vertical = 14.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(50.dp)
          .minimumInteractiveComponentSize()
          .shadow(
            elevation = 10.dp,
            shape = CircleShape,
            ambientColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.4f),
            spotColor = MindCarePalette.IndigoPrimary.copy(alpha = 0.45f),
          )
          .clip(CircleShape)
          .background(
            brush = Brush.linearGradient(
              colors = listOf(MindCarePalette.HeroStart, MindCarePalette.HeroVioletEnd),
            ),
          )
          .clickable(onClick = onQuickCreate)
          .testTag("nav_quick_create_fab"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Action rapide",
          tint = Color.White,
          modifier = Modifier.size(26.dp),
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      MindCareTab.entries.forEach { tab ->
        BottomTabItem(
          tab = tab,
          selected = currentRoute == tab.route,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      HorizontalDivider(color = MindCarePalette.Divider, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))

      RailExtraItem(Icons.Rounded.Analytics, "Stats", MindCarePalette.VioletOrchid, onOpenStats, "rail_stats")
      RailExtraItem(Icons.Rounded.Medication, "Traitem.", MindCarePalette.CyanAqua, onOpenMedications, "rail_meds")
      RailExtraItem(Icons.Rounded.Description, "Docs", MindCarePalette.Brand600, onOpenDocuments, "rail_docs")
      RailExtraItem(Icons.Rounded.AutoAwesome, "Alex", MindCarePalette.RosePink, onOpenAlex, "rail_alex")
    }
  }
}

@Composable
private fun RailExtraItem(
  icon: ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
  tag: String,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .testTag(tag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = MindCarePalette.Ink700, maxLines = 1)
  }
}

@Composable
private fun BottomTabItem(
  tab: MindCareTab,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val iconTint by animateColorAsState(
    targetValue = if (selected) MindCarePalette.IndigoPrimary else MindCarePalette.Ink400,
    label = "tabIconTint",
  )
  val pillColor by animateColorAsState(
    targetValue = if (selected) MindCarePalette.IndigoSoft else Color.Transparent,
    label = "tabPillBg",
  )
  val scale by animateFloatAsState(
    targetValue = if (selected) 1.07f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "tabScale",
  )

  Column(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(18.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(bounded = true, color = MindCarePalette.IndigoPrimary),
        onClick = onClick,
      )
      .padding(vertical = 4.dp)
      .testTag(tab.testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(RoundedCornerShape(14.dp))
        .background(pillColor)
        .padding(horizontal = 12.dp, vertical = 5.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
        contentDescription = tab.label,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = tab.label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      ),
      color = iconTint,
      maxLines = 1,
    )
  }
}
