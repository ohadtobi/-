package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.kiosk.AllowedAppInfo
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SlateCanvasBottom
import com.example.ui.theme.SlateCanvasTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import java.util.Locale

@Composable
fun KioskLauncherScreen(
  apps: List<AllowedAppInfo>,
  isAdminPaused: Boolean,
  pauseRemainingSeconds: Long,
  onAppClick: (String) -> Unit,
  onEndPauseNow: () -> Unit,
  onOpenAdminMenuFromBanner: () -> Unit,
  onUserInteraction: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(SlateCanvasTop, SlateCanvasBottom)))
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              awaitPointerEvent()
              onUserInteraction()
            }
          }
        },
  ) {
    val isCompact = maxWidth < 600.dp

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(
            horizontal = if (isCompact) 18.dp else 36.dp,
            vertical = if (isCompact) 20.dp else 32.dp,
          ),
      verticalArrangement = Arrangement.spacedBy(if (isCompact) 16.dp else 24.dp),
    ) {
      LauncherTopHeader(isAdminPaused = isAdminPaused, isCompact = isCompact)

      if (isAdminPaused) {
        AdminPauseBanner(
          remainingSeconds = pauseRemainingSeconds,
          isCompact = isCompact,
          onEndPauseNow = onEndPauseNow,
          onOpenAdminMenu = onOpenAdminMenuFromBanner,
        )
      }

      if (apps.isEmpty()) {
        EmptyKioskAppsCard(modifier = Modifier.weight(1f))
      } else {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = if (isCompact) 150.dp else 240.dp),
          modifier = Modifier.weight(1f).fillMaxWidth().testTag("kiosk_app_grid"),
          contentPadding = PaddingValues(vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 24.dp),
          verticalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 24.dp),
        ) {
          items(apps, key = { it.packageName }) { app ->
            KioskAppTile(
              app = app,
              isCompact = isCompact,
              onClick = { onAppClick(app.packageName) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LauncherTopHeader(
  isAdminPaused: Boolean,
  isCompact: Boolean,
) {
  if (isCompact) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      LauncherStatusBadge(isAdminPaused = isAdminPaused)
      Text(
        text = stringResource(R.string.launcher_header_title),
        style = MaterialTheme.typography.headlineMedium,
        color = InkPrimary,
      )
      Text(
        text = stringResource(R.string.launcher_header_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = InkSecondary,
      )
    }
  } else {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.launcher_header_title),
          style = MaterialTheme.typography.displaySmall,
          color = InkPrimary,
        )
        Text(
          text = stringResource(R.string.launcher_header_subtitle),
          style = MaterialTheme.typography.titleLarge,
          color = InkSecondary,
        )
      }
      Spacer(modifier = Modifier.width(16.dp))
      LauncherStatusBadge(isAdminPaused = isAdminPaused)
    }
  }
}

@Composable
private fun LauncherStatusBadge(isAdminPaused: Boolean) {
  Surface(
    shape = CircleShape,
    color = if (isAdminPaused) StatusAmberBg else CobaltContainer,
    border =
      BorderStroke(
        1.dp,
        if (isAdminPaused) StatusAmber.copy(alpha = 0.5f) else CobaltPrimary.copy(alpha = 0.25f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (isAdminPaused) Icons.Rounded.LockOpen else Icons.Rounded.Shield,
        contentDescription = null,
        tint = if (isAdminPaused) StatusAmberText else CobaltPrimary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text =
          if (isAdminPaused) {
            stringResource(R.string.admin_pause_banner_title)
          } else {
            stringResource(R.string.launcher_badge_locked)
          },
        style = MaterialTheme.typography.titleMedium,
        color = if (isAdminPaused) StatusAmberText else CobaltPrimary,
      )
    }
  }
}

@Composable
private fun AdminPauseBanner(
  remainingSeconds: Long,
  isCompact: Boolean,
  onEndPauseNow: () -> Unit,
  onOpenAdminMenu: () -> Unit,
) {
  val minutes = remainingSeconds / 60L
  val seconds = remainingSeconds % 60L
  val formattedCountdown = String.format(Locale.US, "%02d:%02d", minutes, seconds)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("admin_pause_banner"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = StatusAmberBg),
    border = BorderStroke(1.5.dp, StatusAmber),
  ) {
    if (isCompact) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AdminPauseBannerInfo(formattedCountdown = formattedCountdown)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenAdminMenu,
            modifier = Modifier.weight(1f).height(52.dp).testTag("banner_admin_menu_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, StatusAmber),
          ) {
            Text(
              text = stringResource(R.string.admin_pause_open_menu),
              style = MaterialTheme.typography.titleMedium,
              color = StatusAmberText,
            )
          }
          Button(
            onClick = onEndPauseNow,
            modifier = Modifier.weight(1f).height(52.dp).testTag("resume_lock_now_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = StatusGreen,
                contentColor = SurfaceWhite,
              ),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.admin_pause_resume_now),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        AdminPauseBannerInfo(
          formattedCountdown = formattedCountdown,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedButton(
            onClick = onOpenAdminMenu,
            modifier = Modifier.height(56.dp).testTag("banner_admin_menu_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, StatusAmber),
          ) {
            Text(
              text = stringResource(R.string.admin_pause_open_menu),
              style = MaterialTheme.typography.titleMedium,
              color = StatusAmberText,
            )
          }
          Button(
            onClick = onEndPauseNow,
            modifier = Modifier.height(56.dp).testTag("resume_lock_now_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = StatusGreen,
                contentColor = SurfaceWhite,
              ),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.admin_pause_resume_now),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminPauseBannerInfo(
  formattedCountdown: String,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(52.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(StatusAmber.copy(alpha = 0.18f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Build,
        contentDescription = null,
        tint = StatusAmberText,
        modifier = Modifier.size(28.dp),
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = stringResource(R.string.admin_pause_banner_title),
        style = MaterialTheme.typography.titleLarge,
        color = StatusAmberText,
      )
      Text(
        text = stringResource(R.string.admin_pause_banner_countdown, formattedCountdown),
        style = MaterialTheme.typography.bodyLarge,
        color = InkPrimary,
      )
    }
  }
}

@Composable
private fun KioskAppTile(
  app: AllowedAppInfo,
  isCompact: Boolean,
  onClick: () -> Unit,
) {
  Card(
    modifier =
      Modifier
        .fillMaxWidth()
        .aspectRatio(1.02f)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(28.dp))
        .clickable(onClick = onClick)
        .testTag("app_tile_${app.packageName}"),
    shape = RoundedCornerShape(28.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    border = BorderStroke(1.5.dp, BorderSubtle),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(if (isCompact) 16.dp else 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      val iconSize = if (isCompact) 72.dp else 104.dp
      if (app.icon != null) {
        Image(
          bitmap = app.icon,
          contentDescription = app.label,
          modifier = Modifier.size(iconSize).clip(RoundedCornerShape(22.dp)),
        )
      } else {
        Box(
          modifier =
            Modifier
              .size(iconSize)
              .clip(RoundedCornerShape(22.dp))
              .background(CobaltContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = app.label,
            tint = CobaltPrimary,
            modifier = Modifier.size(if (isCompact) 38.dp else 54.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(if (isCompact) 12.dp else 18.dp))

      Text(
        text = app.label,
        style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
        color = InkPrimary,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Surface(
        shape = CircleShape,
        color = SurfaceMuted,
      ) {
        Text(
          text = stringResource(R.string.launcher_app_open_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = CobaltPrimary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
private fun EmptyKioskAppsCard(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
      border = BorderStroke(1.5.dp, BorderSubtle),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(72.dp)
              .clip(RoundedCornerShape(22.dp))
              .background(CobaltContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = null,
            tint = CobaltPrimary,
            modifier = Modifier.size(40.dp),
          )
        }
        Text(
          text = stringResource(R.string.launcher_empty_title),
          style = MaterialTheme.typography.headlineMedium,
          color = InkPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.launcher_empty_desc),
          style = MaterialTheme.typography.bodyLarge,
          color = InkSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
