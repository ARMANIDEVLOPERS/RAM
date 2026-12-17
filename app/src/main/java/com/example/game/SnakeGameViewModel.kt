package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SnakeGameViewModel(
  private val statsStore: GameStatsStore,
  private val soundPlayer: SoundPlayer,
  private val random: Random = Random.Default,
) : ViewModel() {

  private val _uiState = MutableStateFlow(buildInitialState(GameMode.ARENA_3D, GameStats()))
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private val turnQueue = ArrayDeque<Direction3D>()
  private var lastTickTimeMs: Long = System.currentTimeMillis()
  private var targetYaw: Float = CameraPreset.ISOMETRIC.yaw
  private var targetPitch: Float = CameraPreset.ISOMETRIC.pitch
  private var targetDistFactor: Float = CameraPreset.ISOMETRIC.distanceFactor

  init {
    viewModelScope.launch {
      statsStore.statsFlow.collect { loadedStats ->
        _uiState.update { current ->
          val wasReady = current.status == GameStatus.READY && current.score == 0
          val nextObstacles =
            if (wasReady) buildObstacles(current.mode, loadedStats.obstaclesEnabled)
            else current.obstacles
          current.copy(stats = loadedStats, obstacles = nextObstacles)
        }
      }
    }
    startLoop()
  }

  private fun startLoop() {
    viewModelScope.launch {
      var prevFrameMs = System.currentTimeMillis()
      while (isActive) {
        delay(16L)
        val now = System.currentTimeMillis()
        val dt = ((now - prevFrameMs).coerceIn(1L, 60L)) / 1000f
        prevFrameMs = now

        val snapshot = _uiState.value

        // Smooth camera interpolation + gentle idle orbit in READY
        if (snapshot.status == GameStatus.READY) {
          targetYaw += dt * 0.24f
        }
        val lerpAlpha = (dt * 9f).coerceIn(0f, 1f)
        val newYaw = snapshot.cameraYaw + (targetYaw - snapshot.cameraYaw) * lerpAlpha
        val newPitch = snapshot.cameraPitch + (targetPitch - snapshot.cameraPitch) * lerpAlpha
        val newDist =
          snapshot.cameraDistanceFactor + (targetDistFactor - snapshot.cameraDistanceFactor) * lerpAlpha

        val updatedParticles =
          snapshot.particles.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else {
              p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                z = p.z + p.vz * dt,
                vy = p.vy - 3.5f * dt,
                life = nextLife,
              )
            }
          }

        val nextShake = max(0f, snapshot.screenShake - dt * 3.4f)

        if (snapshot.status == GameStatus.PLAYING) {
          val tickIntervalMs = computeTickIntervalMs(snapshot)
          val elapsedSinceTick = now - lastTickTimeMs
          if (elapsedSinceTick >= tickIntervalMs) {
            lastTickTimeMs = now
            stepSimulation(
              newYaw = newYaw,
              newPitch = newPitch,
              newDist = newDist,
              dt = dt,
              particles = updatedParticles,
              shake = nextShake,
            )
          } else {
            val progress = (elapsedSinceTick.toFloat() / tickIntervalMs.toFloat()).coerceIn(0f, 1f)
            _uiState.update {
              it.copy(
                tickProgress = progress,
                animTimeSec = it.animTimeSec + dt,
                cameraYaw = newYaw,
                cameraPitch = newPitch,
                cameraDistanceFactor = newDist,
                particles = updatedParticles,
                screenShake = nextShake,
              )
            }
          }
        } else {
          _uiState.update {
            it.copy(
              animTimeSec = it.animTimeSec + dt,
              cameraYaw = newYaw,
              cameraPitch = newPitch,
              cameraDistanceFactor = newDist,
              particles = updatedParticles,
              screenShake = nextShake,
            )
          }
        }
      }
    }
  }

  private fun computeTickIntervalMs(state: GameUiState): Long {
    val base = state.stats.speedPreset.baseTickMs
    val speedUp = (state.foodCountThisRun * 2L).coerceAtMost(45L)
    val cubeBonus = if (state.mode == GameMode.CUBE_3D) 45L else 0L
    return (base + cubeBonus - speedUp).coerceAtLeast(80L)
  }

  private fun stepSimulation(
    newYaw: Float,
    newPitch: Float,
    newDist: Float,
    dt: Float,
    particles: List<Particle3D>,
    shake: Float,
  ) {
    val current = _uiState.value
    val nextDir = if (turnQueue.isNotEmpty()) turnQueue.removeFirst() else current.direction
    val head = current.snake.first()
    val nextHead = head + nextDir

    val outOfBounds =
      nextHead.x !in 0 until current.gridSizeX ||
        nextHead.y !in 0 until current.gridSizeY ||
        nextHead.z !in 0 until current.gridSizeZ

    val atePrimary = nextHead == current.primaryFood.pos
    val ateBonus = current.bonusFood?.pos == nextHead
    val grew = atePrimary || ateBonus

    val bodyToCheck = if (grew) current.snake else current.snake.dropLast(1)
    val hitSelf = nextHead in bodyToCheck
    val hitObstacle = nextHead in current.obstacles

    if (outOfBounds || hitSelf || hitObstacle) {
      if (current.stats.soundEnabled) soundPlayer.playCrash()
      val crashParticles =
        particles + spawnBurst(current, head, Color(0xFFFF4D6D), count = 26, speed = 5.5f)
      val bestForMode =
        if (current.mode == GameMode.ARENA_3D) current.stats.bestScoreArena
        else current.stats.bestScoreCube
      val isRecord = current.score > bestForMode && current.score > 0
      _uiState.update {
        it.copy(
          status = GameStatus.GAME_OVER,
          direction = nextDir,
          tickProgress = 1f,
          animTimeSec = it.animTimeSec + dt,
          cameraYaw = newYaw,
          cameraPitch = newPitch,
          cameraDistanceFactor = newDist,
          particles = crashParticles,
          screenShake = 1f,
          isNewRecord = isRecord,
        )
      }
      viewModelScope.launch {
        statsStore.recordRun(current.mode, current.score, current.foodCountThisRun)
      }
      return
    }

    val newSnake = buildList {
      add(nextHead)
      if (grew) {
        addAll(current.snake)
      } else {
        addAll(current.snake.dropLast(1))
      }
    }

    val mult = current.stats.speedPreset.scoreMultiplier
    var newScore = current.score
    var newFoodCount = current.foodCountThisRun
    var nextPrimaryFood = current.primaryFood
    var nextBonusFood =
      current.bonusFood?.let { bonus ->
        val rem = (bonus.remainingTicks ?: 0) - 1
        if (rem <= 0) null else bonus.copy(remainingTicks = rem)
      }
    var extraParticles = emptyList<Particle3D>()

    if (atePrimary) {
      if (current.stats.soundEnabled) soundPlayer.playEat()
      newScore += 10 * mult
      newFoodCount += 1
      nextPrimaryFood =
        FoodItem(
          pos =
            findEmptyCell(
              current.gridSizeX,
              current.gridSizeY,
              current.gridSizeZ,
              newSnake,
              current.obstacles,
              nextBonusFood?.pos,
            ),
          kind = FoodKind.ENERGY_CORE,
        )
      extraParticles = spawnBurst(current, nextHead, Color(0xFFFF4D6D), count = 16, speed = 4.2f)
      if (newFoodCount % 5 == 0 && nextBonusFood == null) {
        nextBonusFood =
          FoodItem(
            pos =
              findEmptyCell(
                current.gridSizeX,
                current.gridSizeY,
                current.gridSizeZ,
                newSnake,
                current.obstacles,
                nextPrimaryFood.pos,
              ),
            kind = FoodKind.QUANTUM_PRISM,
            remainingTicks = 42,
          )
      }
    } else if (ateBonus) {
      if (current.stats.soundEnabled) soundPlayer.playBonus()
      newScore += 35 * mult
      newFoodCount += 1
      nextBonusFood = null
      extraParticles = spawnBurst(current, nextHead, Color(0xFFFFB703), count = 24, speed = 5.0f)
    }

    _uiState.update {
      it.copy(
        prevSnake = current.snake,
        snake = newSnake,
        direction = nextDir,
        primaryFood = nextPrimaryFood,
        bonusFood = nextBonusFood,
        score = newScore,
        foodCountThisRun = newFoodCount,
        tickProgress = 0f,
        animTimeSec = it.animTimeSec + dt,
        cameraYaw = newYaw,
        cameraPitch = newPitch,
        cameraDistanceFactor = newDist,
        particles = particles + extraParticles,
        screenShake = shake,
      )
    }
  }

  fun startGame() {
    val current = _uiState.value
    val fresh = buildInitialState(current.mode, current.stats)
    turnQueue.clear()
    lastTickTimeMs = System.currentTimeMillis()
    targetYaw = current.stats.cameraPreset.yaw
    targetPitch = current.stats.cameraPreset.pitch
    targetDistFactor = current.stats.cameraPreset.distanceFactor
    if (current.stats.soundEnabled) soundPlayer.playStart()
    _uiState.value =
      fresh.copy(
        status = GameStatus.PLAYING,
        cameraYaw = current.cameraYaw,
        cameraPitch = current.cameraPitch,
        cameraDistanceFactor = current.cameraDistanceFactor,
      )
  }

  fun togglePause() {
    _uiState.update { state ->
      when (state.status) {
        GameStatus.PLAYING -> state.copy(status = GameStatus.PAUSED)
        GameStatus.PAUSED -> {
          lastTickTimeMs = System.currentTimeMillis()
          state.copy(status = GameStatus.PLAYING)
        }
        else -> state
      }
    }
  }

  fun pauseIfPlaying() {
    _uiState.update { state ->
      if (state.status == GameStatus.PLAYING) state.copy(status = GameStatus.PAUSED) else state
    }
  }

  fun selectMode(mode: GameMode) {
    if (_uiState.value.mode == mode && _uiState.value.status == GameStatus.READY) return
    turnQueue.clear()
    val stats = _uiState.value.stats
    val fresh = buildInitialState(mode, stats)
    targetYaw = stats.cameraPreset.yaw
    targetPitch = stats.cameraPreset.pitch
    targetDistFactor = stats.cameraPreset.distanceFactor
    _uiState.value = fresh.copy(status = GameStatus.READY)
  }

  fun steer(input: ScreenSteerInput): Boolean {
    val state = _uiState.value
    if (state.status != GameStatus.PLAYING) return false

    val mappedDir = mapScreenInputToDirection(input, state.cameraYaw, state.mode) ?: return false
    val effectiveCurrentDir = if (turnQueue.isNotEmpty()) turnQueue.last() else state.direction

    if (mappedDir == effectiveCurrentDir || mappedDir.isOpposite(effectiveCurrentDir)) {
      return false
    }
    if (turnQueue.size < 2) {
      turnQueue.addLast(mappedDir)
      if (state.stats.soundEnabled) soundPlayer.playTurn()
      return true
    }
    return false
  }

  fun orbitCamera(deltaYawRad: Float, deltaPitchRad: Float) {
    targetYaw += deltaYawRad
    targetPitch = (targetPitch + deltaPitchRad).coerceIn(0.14f, 1.42f)
  }

  fun zoomCamera(scaleFactor: Float) {
    targetDistFactor = (targetDistFactor / scaleFactor).coerceIn(0.68f, 1.45f)
  }

  fun selectCameraPreset(preset: CameraPreset) {
    targetYaw = preset.yaw
    targetPitch = preset.pitch
    targetDistFactor = preset.distanceFactor
    viewModelScope.launch { statsStore.updateSettings { it.copy(cameraPreset = preset) } }
  }

  fun resetCamera() {
    val preset = _uiState.value.stats.cameraPreset
    targetYaw = preset.yaw
    targetPitch = preset.pitch
    targetDistFactor = preset.distanceFactor
  }

  fun setSpeedPreset(preset: SpeedPreset) {
    viewModelScope.launch { statsStore.updateSettings { it.copy(speedPreset = preset) } }
  }

  fun setSoundEnabled(enabled: Boolean) {
    viewModelScope.launch { statsStore.updateSettings { it.copy(soundEnabled = enabled) } }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    viewModelScope.launch { statsStore.updateSettings { it.copy(hapticsEnabled = enabled) } }
  }

  fun setSwipeSteerEnabled(enabled: Boolean) {
    viewModelScope.launch { statsStore.updateSettings { it.copy(swipeSteerEnabled = enabled) } }
  }

  fun setObstaclesEnabled(enabled: Boolean) {
    viewModelScope.launch { statsStore.updateSettings { it.copy(obstaclesEnabled = enabled) } }
  }

  private fun mapScreenInputToDirection(
    input: ScreenSteerInput,
    yaw: Float,
    mode: GameMode,
  ): Direction3D? {
    if (input == ScreenSteerInput.ASCEND) {
      return if (mode == GameMode.CUBE_3D) Direction3D.UP_Y else null
    }
    if (input == ScreenSteerInput.DESCEND) {
      return if (mode == GameMode.CUBE_3D) Direction3D.DOWN_Y else null
    }

    // Camera forward projected onto XZ plane: (-sin(yaw), 0, -cos(yaw))
    val fwdX = -sin(yaw)
    val fwdZ = -cos(yaw)
    // Camera right projected onto XZ plane: (cos(yaw), 0, -sin(yaw))
    val rightX = cos(yaw)
    val rightZ = -sin(yaw)

    val (targetX, targetZ) =
      when (input) {
        ScreenSteerInput.UP -> fwdX to fwdZ
        ScreenSteerInput.DOWN -> -fwdX to -fwdZ
        ScreenSteerInput.RIGHT -> rightX to rightZ
        ScreenSteerInput.LEFT -> -rightX to -rightZ
        else -> return null
      }

    val candidates = listOf(Direction3D.RIGHT, Direction3D.LEFT, Direction3D.BACK, Direction3D.FORWARD)
    return candidates.maxByOrNull { dir -> dir.dx * targetX + dir.dz * targetZ }
  }

  private fun buildInitialState(mode: GameMode, stats: GameStats): GameUiState {
    val gx = if (mode == GameMode.ARENA_3D) 14 else 8
    val gy = if (mode == GameMode.ARENA_3D) 1 else 8
    val gz = if (mode == GameMode.ARENA_3D) 14 else 8

    val startY = if (mode == GameMode.ARENA_3D) 0 else 4
    val startZ = gz / 2
    val startX = gx / 2 - 2
    val initialSnake =
      listOf(
        GridPos(startX + 2, startY, startZ),
        GridPos(startX + 1, startY, startZ),
        GridPos(startX, startY, startZ),
      )
    val obstacles = buildObstacles(mode, stats.obstaclesEnabled)
    val firstFood = findEmptyCell(gx, gy, gz, initialSnake, obstacles, null)

    return GameUiState(
      mode = mode,
      status = GameStatus.READY,
      gridSizeX = gx,
      gridSizeY = gy,
      gridSizeZ = gz,
      snake = initialSnake,
      prevSnake = initialSnake,
      direction = Direction3D.RIGHT,
      primaryFood = FoodItem(firstFood, FoodKind.ENERGY_CORE),
      bonusFood = null,
      obstacles = obstacles,
      cameraYaw = stats.cameraPreset.yaw,
      cameraPitch = stats.cameraPreset.pitch,
      cameraDistanceFactor = stats.cameraPreset.distanceFactor,
      stats = stats,
    )
  }

  private fun buildObstacles(mode: GameMode, enabled: Boolean): Set<GridPos> {
    if (!enabled || mode != GameMode.ARENA_3D) return emptySet()
    return setOf(
      GridPos(3, 0, 3),
      GridPos(10, 0, 3),
      GridPos(3, 0, 10),
      GridPos(10, 0, 10),
    )
  }

  private fun findEmptyCell(
    gx: Int,
    gy: Int,
    gz: Int,
    snake: List<GridPos>,
    obstacles: Set<GridPos>,
    avoid: GridPos?,
  ): GridPos {
    val occupied = HashSet<GridPos>(snake.size + obstacles.size + 1)
    occupied.addAll(snake)
    occupied.addAll(obstacles)
    if (avoid != null) occupied.add(avoid)

    val total = gx * gy * gz
    if (occupied.size >= total) return GridPos(0, 0, 0)

    repeat(64) {
      val cand = GridPos(random.nextInt(gx), random.nextInt(gy), random.nextInt(gz))
      if (cand !in occupied) return cand
    }
    for (x in 0 until gx) {
      for (y in 0 until gy) {
        for (z in 0 until gz) {
          val cand = GridPos(x, y, z)
          if (cand !in occupied) return cand
        }
      }
    }
    return GridPos(0, 0, 0)
  }

  private fun spawnBurst(
    state: GameUiState,
    pos: GridPos,
    color: Color,
    count: Int,
    speed: Float,
  ): List<Particle3D> {
    val hx = state.gridSizeX * 0.5f
    val hy = state.gridSizeY * 0.5f
    val hz = state.gridSizeZ * 0.5f
    val wx = pos.x + 0.5f - hx
    val wy = if (state.mode == GameMode.ARENA_3D) pos.y + 0.5f else pos.y + 0.5f - hy
    val wz = pos.z + 0.5f - hz

    return List(count) {
      val theta = random.nextFloat() * 6.283f
      val up = 0.3f + random.nextFloat() * 0.9f
      val spd = speed * (0.4f + random.nextFloat() * 0.8f)
      val maxLife = 0.42f + random.nextFloat() * 0.35f
      Particle3D(
        x = wx,
        y = wy,
        z = wz,
        vx = cos(theta) * spd,
        vy = up * spd,
        vz = sin(theta) * spd,
        life = maxLife,
        maxLife = maxLife,
        size = 0.14f + random.nextFloat() * 0.12f,
        color = color,
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    soundPlayer.release()
  }

  class Factory(
    private val statsStore: GameStatsStore,
    private val soundPlayer: SoundPlayer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return SnakeGameViewModel(statsStore, soundPlayer) as T
    }
  }
}
