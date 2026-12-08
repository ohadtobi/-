package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.config.KioskConfig
import com.example.ui.PinDialogState
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedText
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite

@Composable
fun AdminPinDialog(
  state: PinDialogState,
  onDigitClick: (Int) -> Unit,
  onBackspaceClick: () -> Unit,
  onClearClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (!state.isVisible) return

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier
          .padding(24.dp)
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .testTag("admin_pin_dialog"),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(60.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(CobaltContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = CobaltPrimary,
            modifier = Modifier.size(32.dp),
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.pin_dialog_title),
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary,
          )
          Text(
            text = stringResource(R.string.pin_dialog_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = InkSecondary,
          )
        }

        // PIN dots kept LTR so digits fill visually left-to-right cleanly
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(KioskConfig.PIN_LENGTH) { index ->
              val filled = index < state.enteredPin.length
              Box(
                modifier =
                  Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (filled) CobaltPrimary else SurfaceMuted)
                    .border(
                      width = 1.5.dp,
                      color = if (filled) CobaltPrimary else BorderSubtle,
                      shape = CircleShape,
                    ),
              )
            }
          }
        }

        val isLockedOut = state.lockoutRemainingSeconds > 0L
        if (isLockedOut) {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("pin_lockout_banner"),
            shape = RoundedCornerShape(14.dp),
            color = StatusRedBg,
          ) {
            Text(
              text = stringResource(R.string.pin_dialog_locked_out, state.lockoutRemainingSeconds),
              style = MaterialTheme.typography.titleMedium,
              color = StatusRedText,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else if (state.attemptsRemaining != null) {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("pin_error_banner"),
            shape = RoundedCornerShape(14.dp),
            color = StatusRedBg,
          ) {
            Text(
              text = stringResource(R.string.pin_dialog_wrong, state.attemptsRemaining),
              style = MaterialTheme.typography.titleMedium,
              color = StatusRedText,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(14.dp),
            )
          }
        }

        // Numeric Keypad in standard phone layout (LTR 1-2-3 / 4-5-6 / 7-8-9 / Clear-0-Back)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
            for (rowDigits in rows) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                for (digit in rowDigits) {
                  PinDigitKey(
                    label = digit.toString(),
                    enabled = !isLockedOut,
                    testTag = "pin_digit_$digit",
                    modifier = Modifier.weight(1f),
                    onClick = { onDigitClick(digit) },
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              PinActionKey(
                label = stringResource(R.string.pin_dialog_clear),
                enabled = !isLockedOut && state.enteredPin.isNotEmpty(),
                testTag = "pin_clear_button",
                modifier = Modifier.weight(1f),
                onClick = onClearClick,
              )
              PinDigitKey(
                label = "0",
                enabled = !isLockedOut,
                testTag = "pin_digit_0",
                modifier = Modifier.weight(1f),
                onClick = { onDigitClick(0) },
              )
              PinIconKey(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.pin_dialog_backspace),
                enabled = !isLockedOut && state.enteredPin.isNotEmpty(),
                testTag = "pin_backspace_button",
                modifier = Modifier.weight(1f),
                onClick = onBackspaceClick,
              )
            }
          }
        }

        TextButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pin_cancel_button"),
        ) {
          Text(
            text = stringResource(R.string.pin_dialog_cancel),
            style = MaterialTheme.typography.titleMedium,
            color = InkSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun PinDigitKey(
  label: String,
  enabled: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(68.dp).testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = SurfaceMuted,
        contentColor = InkPrimary,
        disabledContainerColor = SurfaceMuted.copy(alpha = 0.5f),
        disabledContentColor = InkSecondary.copy(alpha = 0.4f),
      ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun PinActionKey(
  label: String,
  enabled: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(68.dp).testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium,
      color = if (enabled) InkPrimary else InkSecondary.copy(alpha = 0.4f),
    )
  }
}

@Composable
private fun PinIconKey(
  icon: ImageVector,
  contentDescription: String,
  enabled: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(68.dp).testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (enabled) InkPrimary else InkSecondary.copy(alpha = 0.4f),
      modifier = Modifier.size(28.dp),
    )
  }
}

@Composable
fun AdminMenuDialog(
  isVisible: Boolean,
  onOpenSettingsBriefly: () -> Unit,
  onCheckPermissions: () -> Unit,
  onRemoveLock: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (!isVisible) return

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier
          .padding(24.dp)
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .testTag("admin_menu_dialog"),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.admin_menu_title),
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary,
          )
          Text(
            text = stringResource(R.string.admin_menu_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = InkSecondary,
          )
        }

        AdminMenuOptionCard(
          title = stringResource(R.string.admin_option_pause_title),
          description =
            stringResource(R.string.admin_option_pause_desc, KioskConfig.ADMIN_PAUSE_MINUTES),
          icon = Icons.Rounded.LockOpen,
          accentColor = StatusAmberText,
          accentBg = StatusAmberBg,
          borderColor = StatusAmber.copy(alpha = 0.45f),
          testTag = "admin_option_pause",
          onClick = onOpenSettingsBriefly,
        )

        AdminMenuOptionCard(
          title = stringResource(R.string.admin_option_check_perms_title),
          description = stringResource(R.string.admin_option_check_perms_desc),
          icon = Icons.Rounded.Checklist,
          accentColor = CobaltPrimary,
          accentBg = CobaltContainer,
          borderColor = BorderSubtle,
          testTag = "admin_option_check_perms",
          onClick = onCheckPermissions,
        )

        AdminMenuOptionCard(
          title = stringResource(R.string.admin_option_remove_lock_title),
          description = stringResource(R.string.admin_option_remove_lock_desc),
          icon = Icons.Rounded.DeleteForever,
          accentColor = StatusRedText,
          accentBg = StatusRedBg,
          borderColor = StatusRed.copy(alpha = 0.45f),
          testTag = "admin_option_remove_lock",
          onClick = onRemoveLock,
        )

        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(60.dp).testTag("admin_menu_close_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.5.dp, BorderSubtle),
        ) {
          Text(
            text = stringResource(R.string.admin_menu_close),
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun AdminMenuOptionCard(
  title: String,
  description: String,
  icon: ImageVector,
  accentColor: androidx.compose.ui.graphics.Color,
  accentBg: androidx.compose.ui.graphics.Color,
  borderColor: androidx.compose.ui.graphics.Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Card(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    border = BorderStroke(1.5.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accentBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(30.dp),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = InkPrimary,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = InkSecondary,
        )
      }
    }
  }
}

@Composable
fun RemovalInstructionsDialog(
  isVisible: Boolean,
  onOpenDefaultHomeSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (!isVisible) return

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier
          .padding(24.dp)
          .widthIn(max = 580.dp)
          .fillMaxWidth()
          .testTag("removal_instructions_dialog"),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Text(
          text = stringResource(R.string.remove_dialog_title),
          style = MaterialTheme.typography.headlineMedium,
          color = InkPrimary,
        )

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SurfaceMuted,
        ) {
          Text(
            text = stringResource(R.string.remove_dialog_steps),
            style = MaterialTheme.typography.bodyLarge,
            color = InkPrimary,
            modifier = Modifier.padding(20.dp),
          )
        }

        Button(
          onClick = onOpenDefaultHomeSettings,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(64.dp)
              .testTag("open_home_settings_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CobaltPrimary,
              contentColor = SurfaceWhite,
            ),
        ) {
          Text(
            text = stringResource(R.string.remove_dialog_open_home_settings),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(56.dp).testTag("remove_dialog_close_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.remove_dialog_close),
            style = MaterialTheme.typography.titleMedium,
            color = InkSecondary,
          )
        }
      }
    }
  }
}
