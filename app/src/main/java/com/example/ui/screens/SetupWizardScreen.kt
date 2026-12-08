package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.kiosk.KioskPermissionsStatus
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SlateCanvasBottom
import com.example.ui.theme.SlateCanvasTop
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.SurfaceWhite

@Composable
fun SetupWizardScreen(
  permissionsStatus: KioskPermissionsStatus,
  isFromAdminCheck: Boolean,
  onOpenHomeSettings: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onOpenDeviceAdminSettings: () -> Unit,
  onOpenBatteryOptimizationSettings: () -> Unit,
  onActivateLockClick: () -> Unit,
  onReturnToLauncherClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(SlateCanvasTop, SlateCanvasBottom))),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isCompact = maxWidth < 600.dp
    val horizontalPadding = if (isCompact) 16.dp else 28.dp
    val verticalPadding = if (isCompact) 16.dp else 28.dp

    Column(
      modifier =
        Modifier
          .widthIn(max = 940.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = horizontalPadding, vertical = verticalPadding),
      verticalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 18.dp),
    ) {
      WizardHeaderCard(
        permissionsStatus = permissionsStatus,
        isCompact = isCompact,
      )

      ChecklistPermissionCard(
        title = stringResource(R.string.perm_home_title),
        description = stringResource(R.string.perm_home_desc),
        icon = Icons.Rounded.Home,
        isGranted = permissionsStatus.isDefaultHome,
        isCompact = isCompact,
        testTag = "wizard_action_home",
        onClick = onOpenHomeSettings,
      )

      ChecklistPermissionCard(
        title = stringResource(R.string.perm_accessibility_title),
        description = stringResource(R.string.perm_accessibility_desc),
        icon = Icons.Rounded.AccessibilityNew,
        isGranted = permissionsStatus.isAccessibilityEnabled,
        isCompact = isCompact,
        testTag = "wizard_action_accessibility",
        onClick = onOpenAccessibilitySettings,
      )

      ChecklistPermissionCard(
        title = stringResource(R.string.perm_overlay_title),
        description = stringResource(R.string.perm_overlay_desc),
        icon = Icons.Rounded.Layers,
        isGranted = permissionsStatus.canDrawOverlays,
        isCompact = isCompact,
        testTag = "wizard_action_overlay",
        onClick = onOpenOverlaySettings,
      )

      ChecklistPermissionCard(
        title = stringResource(R.string.perm_admin_title),
        description = stringResource(R.string.perm_admin_desc),
        icon = Icons.Rounded.AdminPanelSettings,
        isGranted = permissionsStatus.isDeviceAdminActive,
        isCompact = isCompact,
        testTag = "wizard_action_device_admin",
        onClick = onOpenDeviceAdminSettings,
      )

      ChecklistPermissionCard(
        title = stringResource(R.string.perm_battery_title),
        description = stringResource(R.string.perm_battery_desc),
        icon = Icons.Rounded.BatterySaver,
        isGranted = permissionsStatus.isIgnoringBatteryOptimizations,
        isCompact = isCompact,
        testTag = "wizard_action_battery",
        onClick = onOpenBatteryOptimizationSettings,
      )

      Spacer(modifier = Modifier.height(4.dp))

      if (permissionsStatus.allGranted) {
        Button(
          onClick = onActivateLockClick,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(if (isCompact) 64.dp else 76.dp)
              .testTag("activate_lock_button"),
          shape = RoundedCornerShape(20.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = StatusGreen,
              contentColor = SurfaceWhite,
            ),
          contentPadding = PaddingValues(horizontal = 24.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = stringResource(R.string.wizard_activate_lock_button),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      } else {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = CobaltContainer,
          border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.25f)),
        ) {
          Text(
            text = stringResource(R.string.wizard_activate_lock_hint),
            style = MaterialTheme.typography.titleMedium,
            color = CobaltPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
          )
        }
      }

      if (isFromAdminCheck) {
        OutlinedButton(
          onClick = onReturnToLauncherClick,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(60.dp)
              .testTag("wizard_back_to_launcher_button"),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.5.dp, BorderSubtle),
        ) {
          Text(
            text = stringResource(R.string.admin_menu_close),
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun WizardHeaderCard(
  permissionsStatus: KioskPermissionsStatus,
  isCompact: Boolean,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(if (isCompact) 18.dp else 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(if (isCompact) 48.dp else 56.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(CobaltContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = CobaltPrimary,
            modifier = Modifier.size(if (isCompact) 26.dp else 32.dp),
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.wizard_title),
            style =
              if (isCompact) {
                MaterialTheme.typography.titleLarge
              } else {
                MaterialTheme.typography.headlineMedium
              },
            color = InkPrimary,
          )
          Text(
            text =
              stringResource(
                R.string.wizard_progress_format,
                permissionsStatus.grantedCount,
                permissionsStatus.totalCount,
              ),
            style = MaterialTheme.typography.titleMedium,
            color = if (permissionsStatus.allGranted) StatusGreenText else CobaltPrimary,
          )
        }
      }

      Text(
        text = stringResource(R.string.wizard_subtitle),
        style = if (isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
        color = InkSecondary,
      )

      LinearProgressIndicator(
        progress = {
          permissionsStatus.grantedCount.toFloat() / permissionsStatus.totalCount.toFloat()
        },
        modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
        color = if (permissionsStatus.allGranted) StatusGreen else CobaltPrimary,
        trackColor = CobaltContainer,
      )
    }
  }
}

@Composable
private fun ChecklistPermissionCard(
  title: String,
  description: String,
  icon: ImageVector,
  isGranted: Boolean,
  isCompact: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val cardContainer by
    animateColorAsState(
      targetValue = if (isGranted) StatusGreenBg else SurfaceWhite,
      label = "wizard_card_bg",
    )
  val borderColor by
    animateColorAsState(
      targetValue = if (isGranted) StatusGreen.copy(alpha = 0.55f) else BorderSubtle,
      label = "wizard_card_border",
    )

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = cardContainer),
    border = BorderStroke(1.5.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isGranted) 0.dp else 2.dp),
  ) {
    if (isCompact) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PermissionIconBadge(icon = icon, isGranted = isGranted, sizeDp = 46)
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            PermissionTitleRow(title = title, isGranted = isGranted, compact = true)
          }
        }
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = InkSecondary,
        )
        PermissionActionButton(
          isGranted = isGranted,
          testTag = testTag,
          modifier = Modifier.fillMaxWidth().height(54.dp),
          onClick = onClick,
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        PermissionIconBadge(icon = icon, isGranted = isGranted, sizeDp = 58)

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PermissionTitleRow(title = title, isGranted = isGranted, compact = false)
          Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = InkSecondary,
          )
        }

        PermissionActionButton(
          isGranted = isGranted,
          testTag = testTag,
          modifier = Modifier.height(64.dp).widthIn(min = 168.dp),
          onClick = onClick,
        )
      }
    }
  }
}

@Composable
private fun PermissionIconBadge(
  icon: ImageVector,
  isGranted: Boolean,
  sizeDp: Int,
) {
  Box(
    modifier =
      Modifier
        .size(sizeDp.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(if (isGranted) StatusGreen.copy(alpha = 0.16f) else CobaltContainer),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (isGranted) StatusGreenText else CobaltPrimary,
      modifier = Modifier.size((sizeDp * 0.52f).dp),
    )
  }
}

@Composable
private fun PermissionTitleRow(
  title: String,
  isGranted: Boolean,
  compact: Boolean,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector =
        if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
      contentDescription =
        if (isGranted) {
          stringResource(R.string.wizard_status_granted)
        } else {
          stringResource(R.string.wizard_status_pending)
        },
      tint = if (isGranted) StatusGreenText else InkSecondary,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = title,
      style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
      color = InkPrimary,
    )
  }
}

@Composable
private fun PermissionActionButton(
  isGranted: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Button(
    onClick = onClick,
    modifier = modifier.testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = if (isGranted) StatusGreen else CobaltPrimary,
        contentColor = SurfaceWhite,
      ),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
  ) {
    Text(
      text =
        if (isGranted) {
          stringResource(R.string.wizard_action_done)
        } else {
          stringResource(R.string.wizard_action_open)
        },
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
  }
}
