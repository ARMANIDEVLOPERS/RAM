package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.CameraPreset
import com.example.game.GameMode
import com.example.game.GameStats
import com.example.game.GameStatus
import com.example.game.GameUiState
import com.example.game.SpeedPreset

@Composable
fun ReadyOverlay(
  state: GameUiState,
  onSelectMode: (GameMode) -> Unit,
  onSelectSpeed: (SpeedPreset) -> Unit,
  onStart: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = state.status == GameStatus.READY,
    enter = fadeIn() + scaleIn(initialScale = 0.94f),
    exit = fadeOut() + scaleOut(targetScale = 0.94f),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Surface(
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ViewInAr,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Text(
            text =
              if (state.mode == GameMode.ARENA_3D) {
                "Glide across the 3D neon deck. Drag viewport anytime to orbit the camera."
              } else {
                "Navigate all 3 axes inside the volumetric cube using D-pad + Y thrusters."
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          // Mode Selector
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ModeCardButton(
              selected = state.mode == GameMode.ARENA_3D,
              title = stringResource(R.string.mode_arena),
              subtitle = "14×14 Deck",
              icon = Icons.Rounded.GridOn,
              testTag = "mode_arena_chip",
              onClick = { onSelectMode(GameMode.ARENA_3D) },
              modifier = Modifier.weight(1f),
            )
            ModeCardButton(
              selected = state.mode == GameMode.CUBE_3D,
              title = stringResource(R.string.mode_cube),
              subtitle = "8×8×8 Space",
              icon = Icons.Rounded.SportsEsports,
              testTag = "mode_cube_chip",
              onClick = { onSelectMode(GameMode.CUBE_3D) },
              modifier = Modifier.weight(1f),
            )
          }

          // Speed Tiers
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SpeedPreset.entries.forEach { preset ->
              val selected = state.stats.speedPreset == preset
              FilterChip(
                selected = selected,
                onClick = { onSelectSpeed(preset) },
                label = {
                  Text(
                    text = preset.labelResName,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                modifier = Modifier.weight(1f).testTag("speed_${preset.name.lowercase()}"),
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
              )
            }
          }

          Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("play_button"),
            shape = RoundedCornerShape(18.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_play),
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ModeCardButton(
  selected: Boolean,
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun PauseOverlay(
  state: GameUiState,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onSwitchMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = state.status == GameStatus.PAUSED,
    enter = fadeIn() + scaleIn(initialScale = 0.94f),
    exit = fadeOut() + scaleOut(targetScale = 0.94f),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Surface(
        modifier = Modifier.padding(horizontal = 28.dp).widthIn(max = 360.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = stringResource(R.string.title_paused),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Score ${state.score}  •  Length ${state.snake.size}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Button(
            onClick = onResume,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("resume_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.titleMedium)
          }
          OutlinedButton(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_restart_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_restart))
          }
          OutlinedButton(
            onClick = onSwitchMode,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_menu_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Text("Change Mode")
          }
        }
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  state: GameUiState,
  onRestart: () -> Unit,
  onSwitchMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = state.status == GameStatus.GAME_OVER,
    enter = fadeIn() + scaleIn(initialScale = 0.92f),
    exit = fadeOut() + scaleOut(targetScale = 0.92f),
    modifier = modifier,
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Surface(
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 390.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border =
          BorderStroke(
            1.5.dp,
            if (state.isNewRecord) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
          ),
        tonalElevation = 10.dp,
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (state.isNewRecord) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primaryContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.label_new_record),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          Text(
            text = stringResource(R.string.title_game_over),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatBox(
              label = stringResource(R.string.label_score),
              value = state.score.toString(),
              modifier = Modifier.weight(1f),
            )
            StatBox(
              label = stringResource(R.string.label_length),
              value = state.snake.size.toString(),
              modifier = Modifier.weight(1f),
            )
            val best =
              if (state.mode == GameMode.ARENA_3D) state.stats.bestScoreArena
              else state.stats.bestScoreCube
            StatBox(
              label = stringResource(R.string.label_best),
              value = maxOf(best, state.score).toString(),
              modifier = Modifier.weight(1f),
            )
          }

          Button(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("restart_button"),
            shape = RoundedCornerShape(18.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_restart),
              style = MaterialTheme.typography.titleMedium,
            )
          }

          OutlinedButton(
            onClick = onSwitchMode,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gameover_mode_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Text("Switch Mode")
          }
        }
      }
    }
  }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
  stats: GameStats,
  onDismiss: () -> Unit,
  onSelectCameraPreset: (CameraPreset) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onToggleHaptics: (Boolean) -> Unit,
  onToggleSwipeSteer: (Boolean) -> Unit,
  onToggleObstacles: (Boolean) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = stringResource(R.string.title_settings),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = "CAMERA ANGLE",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CameraPreset.entries.forEach { preset ->
          val label =
            when (preset) {
              CameraPreset.ISOMETRIC -> "Isometric"
              CameraPreset.LOW_CHASE -> "Low Angle"
              CameraPreset.TOP_TILT -> "High Tilt"
            }
          FilterChip(
            selected = stats.cameraPreset == preset,
            onClick = { onSelectCameraPreset(preset) },
            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

      SettingSwitchRow(
        title = "Sound Effects",
        subtitle = "Synthesized retro-futuristic audio cues",
        checked = stats.soundEnabled,
        onCheckedChange = onToggleSound,
      )
      SettingSwitchRow(
        title = "Haptic Feedback",
        subtitle = "Tactile pulse on turns and pickups",
        checked = stats.hapticsEnabled,
        onCheckedChange = onToggleHaptics,
      )
      SettingSwitchRow(
        title = "Swipe Viewport to Steer",
        subtitle = "Swipe anywhere on 3D arena to turn (drag orbits when off)",
        checked = stats.swipeSteerEnabled,
        onCheckedChange = onToggleSwipeSteer,
      )
      SettingSwitchRow(
        title = "Arena Pillars (3D Arena)",
        subtitle = "Add 4 obsidian obstacle pillars in 3D Arena mode",
        checked = stats.obstaclesEnabled,
        onCheckedChange = onToggleObstacles,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatBox(
          label = "ARENA BEST",
          value = stats.bestScoreArena.toString(),
          modifier = Modifier.weight(1f),
        )
        StatBox(
          label = "CUBE BEST",
          value = stats.bestScoreCube.toString(),
          modifier = Modifier.weight(1f),
        )
        StatBox(
          label = "ORBS EATEN",
          value = stats.totalFoodEaten.toString(),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
