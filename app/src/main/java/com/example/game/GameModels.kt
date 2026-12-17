package com.example.game

import androidx.compose.ui.graphics.Color

data class GridPos(val x: Int, val y: Int, val z: Int) {
  operator fun plus(dir: Direction3D): GridPos =
    GridPos(x + dir.dx, y + dir.dy, z + dir.dz)
}

enum class Direction3D(val dx: Int, val dy: Int, val dz: Int) {
  RIGHT(1, 0, 0),
  LEFT(-1, 0, 0),
  UP_Y(0, 1, 0),
  DOWN_Y(0, -1, 0),
  BACK(0, 0, 1),
  FORWARD(0, 0, -1);

  fun isOpposite(other: Direction3D): Boolean =
    dx + other.dx == 0 && dy + other.dy == 0 && dz + other.dz == 0
}

enum class ScreenSteerInput {
  UP,
  DOWN,
  LEFT,
  RIGHT,
  ASCEND,
  DESCEND,
}

enum class GameMode {
  ARENA_3D,
  CUBE_3D,
}

enum class SpeedPreset(val labelResName: String, val baseTickMs: Long, val scoreMultiplier: Int) {
  CHILL("Chill", 210L, 1),
  ARCADE("Arcade", 155L, 2),
  HYPER("Hyper", 110L, 3),
}

enum class CameraPreset(val yaw: Float, val pitch: Float, val distanceFactor: Float) {
  ISOMETRIC(yaw = 0.58f, pitch = 0.64f, distanceFactor = 1.0f),
  LOW_CHASE(yaw = 0.0f, pitch = 0.44f, distanceFactor = 0.94f),
  TOP_TILT(yaw = 0.25f, pitch = 0.98f, distanceFactor = 1.05f),
}

enum class GameStatus {
  READY,
  PLAYING,
  PAUSED,
  GAME_OVER,
}

enum class FoodKind {
  ENERGY_CORE,
  QUANTUM_PRISM,
}

data class FoodItem(
  val pos: GridPos,
  val kind: FoodKind,
  val remainingTicks: Int? = null,
)

data class Particle3D(
  val x: Float,
  val y: Float,
  val z: Float,
  val vx: Float,
  val vy: Float,
  val vz: Float,
  val life: Float,
  val maxLife: Float,
  val size: Float,
  val color: Color,
)

data class GameStats(
  val bestScoreArena: Int = 0,
  val bestScoreCube: Int = 0,
  val totalFoodEaten: Int = 0,
  val gamesPlayed: Int = 0,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val swipeSteerEnabled: Boolean = false,
  val obstaclesEnabled: Boolean = true,
  val speedPreset: SpeedPreset = SpeedPreset.ARCADE,
  val cameraPreset: CameraPreset = CameraPreset.ISOMETRIC,
)

data class GameUiState(
  val mode: GameMode = GameMode.ARENA_3D,
  val status: GameStatus = GameStatus.READY,
  val gridSizeX: Int = 14,
  val gridSizeY: Int = 1,
  val gridSizeZ: Int = 14,
  val snake: List<GridPos> = emptyList(),
  val prevSnake: List<GridPos> = emptyList(),
  val direction: Direction3D = Direction3D.RIGHT,
  val primaryFood: FoodItem = FoodItem(GridPos(9, 0, 7), FoodKind.ENERGY_CORE),
  val bonusFood: FoodItem? = null,
  val obstacles: Set<GridPos> = emptySet(),
  val particles: List<Particle3D> = emptyList(),
  val score: Int = 0,
  val foodCountThisRun: Int = 0,
  val isNewRecord: Boolean = false,
  val tickProgress: Float = 1f,
  val animTimeSec: Float = 0f,
  val cameraYaw: Float = CameraPreset.ISOMETRIC.yaw,
  val cameraPitch: Float = CameraPreset.ISOMETRIC.pitch,
  val cameraDistanceFactor: Float = CameraPreset.ISOMETRIC.distanceFactor,
  val screenShake: Float = 0f,
  val stats: GameStats = GameStats(),
)
