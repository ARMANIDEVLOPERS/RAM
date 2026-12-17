package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine3d.renderScene3D
import com.example.game.GameMode
import com.example.game.GameStatus
import com.example.game.GameUiState
import com.example.game.ScreenSteerInput
import com.example.game.SnakeGameViewModel
import kotlin.math.abs

@Composable
fun SnakeGameScreen(
  viewModel: SnakeGameViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showSettings by remember { mutableStateOf(false) }

  // Pause automatically when app leaves foreground
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        viewModel.pauseIfPlaying()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = showSettings || state.status == GameStatus.PLAYING) {
    if (showSettings) {
      showSettings = false
    } else if (state.status == GameStatus.PLAYING) {
      viewModel.togglePause()
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          when (keyEvent.key) {
            Key.DirectionUp, Key.W -> viewModel.steer(ScreenSteerInput.UP)
            Key.DirectionDown, Key.S -> viewModel.steer(ScreenSteerInput.DOWN)
            Key.DirectionLeft, Key.A -> viewModel.steer(ScreenSteerInput.LEFT)
            Key.DirectionRight, Key.D -> viewModel.steer(ScreenSteerInput.RIGHT)
            Key.Q, Key.PageUp -> viewModel.steer(ScreenSteerInput.ASCEND)
            Key.E, Key.PageDown -> viewModel.steer(ScreenSteerInput.DESCEND)
            Key.Spacebar -> {
              if (state.status == GameStatus.READY || state.status == GameStatus.GAME_OVER) {
                viewModel.startGame()
              } else {
                viewModel.togglePause()
              }
              true
            }
            else -> false
          }
        }
  ) {
    val isWide = maxWidth > 620.dp

    // Full-bleed 3D Viewport
    Viewport3D(
      state = state,
      onOrbit = { dYaw, dPitch -> viewModel.orbitCamera(dYaw, dPitch) },
      onZoom = { zoom -> viewModel.zoomCamera(zoom) },
      onSwipeSteer = { input -> viewModel.steer(input) },
    )

    // Top Glass HUD
    TopHudBar(
      state = state,
      onPauseToggle = { viewModel.togglePause() },
      onResetCamera = { viewModel.resetCamera() },
      onOpenSettings = {
        viewModel.pauseIfPlaying()
        showSettings = true
      },
      modifier =
        Modifier.align(Alignment.TopCenter)
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 16.dp, vertical = 10.dp),
    )

    // Bottom Tactile Control Deck (visible during PLAYING or PAUSED)
    if (state.status == GameStatus.PLAYING || state.status == GameStatus.PAUSED) {
      val headY = state.snake.firstOrNull()?.y ?: 0
      GameControlDeck(
        mode = state.mode,
        currentAltitudeY = headY,
        maxAltitudeY = state.gridSizeY,
        hapticsEnabled = state.stats.hapticsEnabled,
        compactHorizontal = isWide,
        onSteer = { input -> viewModel.steer(input) },
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 14.dp),
      )
    }

    // State Overlays
    ReadyOverlay(
      state = state,
      onSelectMode = { viewModel.selectMode(it) },
      onSelectSpeed = { viewModel.setSpeedPreset(it) },
      onStart = { viewModel.startGame() },
    )

    PauseOverlay(
      state = state,
      onResume = { viewModel.togglePause() },
      onRestart = { viewModel.startGame() },
      onSwitchMode = {
        viewModel.selectMode(state.mode)
      },
    )

    GameOverOverlay(
      state = state,
      onRestart = { viewModel.startGame() },
      onSwitchMode = {
        val next =
          if (state.mode == GameMode.ARENA_3D) GameMode.CUBE_3D else GameMode.ARENA_3D
        viewModel.selectMode(next)
      },
    )

    if (showSettings) {
      SettingsBottomSheet(
        stats = state.stats,
        onDismiss = { showSettings = false },
        onSelectCameraPreset = { viewModel.selectCameraPreset(it) },
        onToggleSound = { viewModel.setSoundEnabled(it) },
        onToggleHaptics = { viewModel.setHapticsEnabled(it) },
        onToggleSwipeSteer = { viewModel.setSwipeSteerEnabled(it) },
        onToggleObstacles = { viewModel.setObstaclesEnabled(it) },
      )
    }
  }
}

@Composable
private fun Viewport3D(
  state: GameUiState,
  onOrbit: (Float, Float) -> Unit,
  onZoom: (Float) -> Unit,
  onSwipeSteer: (ScreenSteerInput) -> Unit,
) {
  var dragAccumX by remember { mutableFloatStateOf(0f) }
  var dragAccumY by remember { mutableFloatStateOf(0f) }
  var swipeTriggered by remember { mutableStateOf(false) }

  Canvas(
    modifier =
      Modifier.fillMaxSize()
        .pointerInput(state.stats.swipeSteerEnabled, state.status) {
          if (state.stats.swipeSteerEnabled && state.status == GameStatus.PLAYING) {
            detectDragGestures(
              onDragStart = {
                dragAccumX = 0f
                dragAccumY = 0f
                swipeTriggered = false
              },
              onDrag = { change, dragAmount ->
                change.consume()
                if (!swipeTriggered) {
                  dragAccumX += dragAmount.x
                  dragAccumY += dragAmount.y
                  val threshold = 42f
                  if (abs(dragAccumX) > threshold || abs(dragAccumY) > threshold) {
                    val input =
                      if (abs(dragAccumX) > abs(dragAccumY)) {
                        if (dragAccumX > 0f) ScreenSteerInput.RIGHT else ScreenSteerInput.LEFT
                      } else {
                        if (dragAccumY > 0f) ScreenSteerInput.DOWN else ScreenSteerInput.UP
                      }
                    onSwipeSteer(input)
                    swipeTriggered = true
                  }
                }
              },
            )
          } else {
            detectTransformGestures { _, pan, zoom, _ ->
              onOrbit(-pan.x * 0.0065f, pan.y * 0.0055f)
              if (abs(zoom - 1f) > 0.005f) {
                onZoom(zoom)
              }
            }
          }
        }
  ) {
    renderScene3D(state)
  }
}

@Composable
private fun TopHudBar(
  state: GameUiState,
  onPauseToggle: () -> Unit,
  onResetCamera: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bestScore =
    if (state.mode == GameMode.ARENA_3D) state.stats.bestScoreArena
    else state.stats.bestScoreCube

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Score + Best Pill
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column {
          Text(
            text = stringResource(R.string.label_score),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = state.score.toString().padStart(3, '0'),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Column {
          Text(
            text = stringResource(R.string.label_best),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = maxOf(bestScore, state.score).toString().padStart(3, '0'),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
        state.bonusFood?.remainingTicks?.let { rem ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Text(
              text = "★ ${rem}t",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    // Action Buttons Pill
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onResetCamera,
          modifier = Modifier.size(48.dp).testTag("camera_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CenterFocusStrong,
            contentDescription = stringResource(R.string.action_camera_reset),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
        if (state.status == GameStatus.PLAYING || state.status == GameStatus.PAUSED) {
          IconButton(
            onClick = onPauseToggle,
            modifier = Modifier.size(48.dp).testTag("pause_button"),
          ) {
            Icon(
              imageVector =
                if (state.status == GameStatus.PAUSED) Icons.Rounded.PlayArrow
                else Icons.Rounded.Pause,
              contentDescription = stringResource(R.string.action_pause),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.size(48.dp).testTag("settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.action_settings),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
