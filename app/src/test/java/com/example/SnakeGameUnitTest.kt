package com.example

import com.example.engine3d.Camera3D
import com.example.engine3d.Vec3
import com.example.game.GameMode
import com.example.game.GameStats
import com.example.game.GameStatsStore
import com.example.game.GameStatus
import com.example.game.ScreenSteerInput
import com.example.game.SnakeGameViewModel
import com.example.game.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeUnitStatsStore : GameStatsStore {
  private val flow = MutableStateFlow(GameStats())
  override val statsFlow: Flow<GameStats> = flow

  override suspend fun recordRun(mode: GameMode, score: Int, foodEaten: Int) {}

  override suspend fun updateSettings(transform: (GameStats) -> GameStats) {
    flow.value = transform(flow.value)
  }
}

private class NoOpUnitSoundPlayer : SoundPlayer {
  override fun playTurn() {}

  override fun playEat() {}

  override fun playBonus() {}

  override fun playCrash() {}

  override fun playStart() {}

  override fun release() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class SnakeGameUnitTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun camera3dProjectsOriginCenter() {
    val cam =
      Camera3D(
        target = Vec3(0f, 0f, 0f),
        yaw = 0f,
        pitch = 0.5f,
        distance = 20f,
        viewportWidth = 800f,
        viewportHeight = 1200f,
      )
    val projected = cam.project(Vec3(0f, 0f, 0f))
    assertNotNull(projected)
    assertEquals(400f, projected!!.offset.x, 1f)
  }

  @Test
  fun viewModelModeSwitchAndSteering() {
    val vm = SnakeGameViewModel(FakeUnitStatsStore(), NoOpUnitSoundPlayer())
    assertEquals(GameMode.ARENA_3D, vm.uiState.value.mode)
    vm.startGame()
    assertEquals(GameStatus.PLAYING, vm.uiState.value.status)

    // Arena mode does not allow vertical Y steering
    assertFalse(vm.steer(ScreenSteerInput.ASCEND))

    // Switch to Cube 3D mode and verify vertical Y steering works
    vm.selectMode(GameMode.CUBE_3D)
    assertEquals(GameMode.CUBE_3D, vm.uiState.value.mode)
    assertEquals(8, vm.uiState.value.gridSizeY)
    vm.startGame()
    assertTrue(vm.steer(ScreenSteerInput.ASCEND))
  }

  @Test
  fun cannotReverseDirectlyIntoBody() {
    val vm = SnakeGameViewModel(FakeUnitStatsStore(), NoOpUnitSoundPlayer())
    vm.startGame()
    // Initial direction is RIGHT; pressing LEFT (when yaw ~ 0..0.58) maps to LEFT -> rejected
    vm.orbitCamera(-vm.uiState.value.cameraYaw, 0f)
    // Directly test cameraYaw = 0 alignment by snapping or verifying opposite is rejected
    assertFalse(vm.steer(ScreenSteerInput.LEFT))
    assertTrue(vm.steer(ScreenSteerInput.UP))
  }
}
