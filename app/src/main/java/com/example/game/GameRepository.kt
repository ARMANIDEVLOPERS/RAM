package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.serpentDataStore: DataStore<Preferences> by preferencesDataStore(name = "serpent3d_prefs")

interface GameStatsStore {
  val statsFlow: Flow<GameStats>

  suspend fun recordRun(mode: GameMode, score: Int, foodEaten: Int)

  suspend fun updateSettings(transform: (GameStats) -> GameStats)
}

class DataStoreGameStatsStore(private val context: Context) : GameStatsStore {
  private object Keys {
    val BEST_ARENA = intPreferencesKey("best_score_arena")
    val BEST_CUBE = intPreferencesKey("best_score_cube")
    val TOTAL_FOOD = intPreferencesKey("total_food_eaten")
    val GAMES_PLAYED = intPreferencesKey("games_played")
    val SOUND = booleanPreferencesKey("sound_enabled")
    val HAPTICS = booleanPreferencesKey("haptics_enabled")
    val SWIPE_STEER = booleanPreferencesKey("swipe_steer_enabled")
    val OBSTACLES = booleanPreferencesKey("obstacles_enabled")
    val SPEED = stringPreferencesKey("speed_preset")
    val CAMERA = stringPreferencesKey("camera_preset")
  }

  override val statsFlow: Flow<GameStats> =
    context.serpentDataStore.data.map { prefs ->
      GameStats(
        bestScoreArena = prefs[Keys.BEST_ARENA] ?: 0,
        bestScoreCube = prefs[Keys.BEST_CUBE] ?: 0,
        totalFoodEaten = prefs[Keys.TOTAL_FOOD] ?: 0,
        gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
        soundEnabled = prefs[Keys.SOUND] ?: true,
        hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
        swipeSteerEnabled = prefs[Keys.SWIPE_STEER] ?: false,
        obstaclesEnabled = prefs[Keys.OBSTACLES] ?: true,
        speedPreset =
          prefs[Keys.SPEED]?.let { name -> SpeedPreset.entries.find { it.name == name } }
            ?: SpeedPreset.ARCADE,
        cameraPreset =
          prefs[Keys.CAMERA]?.let { name -> CameraPreset.entries.find { it.name == name } }
            ?: CameraPreset.ISOMETRIC,
      )
    }

  override suspend fun recordRun(mode: GameMode, score: Int, foodEaten: Int) {
    context.serpentDataStore.edit { prefs ->
      prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
      prefs[Keys.TOTAL_FOOD] = (prefs[Keys.TOTAL_FOOD] ?: 0) + foodEaten
      when (mode) {
        GameMode.ARENA_3D -> {
          val prev = prefs[Keys.BEST_ARENA] ?: 0
          if (score > prev) prefs[Keys.BEST_ARENA] = score
        }
        GameMode.CUBE_3D -> {
          val prev = prefs[Keys.BEST_CUBE] ?: 0
          if (score > prev) prefs[Keys.BEST_CUBE] = score
        }
      }
    }
  }

  override suspend fun updateSettings(transform: (GameStats) -> GameStats) {
    context.serpentDataStore.edit { prefs ->
      val current =
        GameStats(
          bestScoreArena = prefs[Keys.BEST_ARENA] ?: 0,
          bestScoreCube = prefs[Keys.BEST_CUBE] ?: 0,
          totalFoodEaten = prefs[Keys.TOTAL_FOOD] ?: 0,
          gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
          soundEnabled = prefs[Keys.SOUND] ?: true,
          hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
          swipeSteerEnabled = prefs[Keys.SWIPE_STEER] ?: false,
          obstaclesEnabled = prefs[Keys.OBSTACLES] ?: true,
          speedPreset =
            prefs[Keys.SPEED]?.let { name -> SpeedPreset.entries.find { it.name == name } }
              ?: SpeedPreset.ARCADE,
          cameraPreset =
            prefs[Keys.CAMERA]?.let { name -> CameraPreset.entries.find { it.name == name } }
              ?: CameraPreset.ISOMETRIC,
        )
      val updated = transform(current)
      prefs[Keys.SOUND] = updated.soundEnabled
      prefs[Keys.HAPTICS] = updated.hapticsEnabled
      prefs[Keys.SWIPE_STEER] = updated.swipeSteerEnabled
      prefs[Keys.OBSTACLES] = updated.obstaclesEnabled
      prefs[Keys.SPEED] = updated.speedPreset.name
      prefs[Keys.CAMERA] = updated.cameraPreset.name
    }
  }
}
