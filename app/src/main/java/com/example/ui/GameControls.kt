package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameMode
import com.example.game.ScreenSteerInput

@Composable
fun GameControlDeck(
  mode: GameMode,
  currentAltitudeY: Int,
  maxAltitudeY: Int,
  hapticsEnabled: Boolean,
  compactHorizontal: Boolean,
  onSteer: (ScreenSteerInput) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current

  fun triggerSteer(input: ScreenSteerInput) {
    if (hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    onSteer(input)
  }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement =
      if (compactHorizontal) Arrangement.SpaceBetween else Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (mode == GameMode.CUBE_3D) {
      AltitudeThrusterCluster(
        currentY = currentAltitudeY,
        maxY = maxAltitudeY,
        onAscend = { triggerSteer(ScreenSteerInput.ASCEND) },
        onDescend = { triggerSteer(ScreenSteerInput.DESCEND) },
      )
    } else if (compactHorizontal) {
      Spacer(modifier = Modifier.width(8.dp))
    }

    DirectionalPad(
      onUp = { triggerSteer(ScreenSteerInput.UP) },
      onDown = { triggerSteer(ScreenSteerInput.DOWN) },
      onLeft = { triggerSteer(ScreenSteerInput.LEFT) },
      onRight = { triggerSteer(ScreenSteerInput.RIGHT) },
    )
  }
}

@Composable
private fun DirectionalPad(
  onUp: () -> Unit,
  onDown: () -> Unit,
  onLeft: () -> Unit,
  onRight: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    PadButton(
      icon = Icons.Rounded.KeyboardArrowUp,
      contentDescription = stringResource(R.string.cd_move_up),
      testTag = "dpad_up",
      onClick = onUp,
    )
    Row(
      horizontalArrangement = Arrangement.spacedBy(20.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PadButton(
        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        contentDescription = stringResource(R.string.cd_move_left),
        testTag = "dpad_left",
        onClick = onLeft,
      )
      Box(
        modifier = Modifier.size(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          modifier = Modifier.size(8.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
        ) {}
      }
      PadButton(
        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = stringResource(R.string.cd_move_right),
        testTag = "dpad_right",
        onClick = onRight,
      )
    }
    PadButton(
      icon = Icons.Rounded.KeyboardArrowDown,
      contentDescription = stringResource(R.string.cd_move_down),
      testTag = "dpad_down",
      onClick = onDown,
    )
  }
}

@Composable
private fun PadButton(
  icon: ImageVector,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.size(56.dp).testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    tonalElevation = 4.dp,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(30.dp),
      )
    }
  }
}

@Composable
private fun AltitudeThrusterCluster(
  currentY: Int,
  maxY: Int,
  onAscend: () -> Unit,
  onDescend: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    tonalElevation = 4.dp,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilledTonalIconButton(
        onClick = onAscend,
        modifier = Modifier.size(52.dp).testTag("ascend_button"),
        shape = RoundedCornerShape(16.dp),
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.ArrowUpward,
          contentDescription = stringResource(R.string.cd_ascend),
        )
      }

      Text(
        text = "Y ${currentY + 1}/$maxY",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
      )

      FilledTonalIconButton(
        onClick = onDescend,
        modifier = Modifier.size(52.dp).testTag("descend_button"),
        shape = RoundedCornerShape(16.dp),
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.secondary,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.ArrowDownward,
          contentDescription = stringResource(R.string.cd_descend),
        )
      }
    }
  }
}
