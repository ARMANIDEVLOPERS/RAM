package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

interface SoundPlayer {
  fun playTurn()

  fun playEat()

  fun playBonus()

  fun playCrash()

  fun playStart()

  fun release()
}

class ProceduralSoundPlayer : SoundPlayer {
  private val audioExecutor = Executors.newSingleThreadExecutor()
  private val scope = CoroutineScope(SupervisorJob() + audioExecutor.asCoroutineDispatcher())
  private val sampleRate = 22050

  override fun playTurn() {
    playTone(freqStart = 360f, freqEnd = 430f, durationMs = 32, volume = 0.12f)
  }

  override fun playEat() {
    scope.launch(Dispatchers.IO) {
      playPcm(buildChime(floatArrayOf(523.25f, 659.25f), noteMs = 55, volume = 0.28f))
    }
  }

  override fun playBonus() {
    scope.launch(Dispatchers.IO) {
      playPcm(buildChime(floatArrayOf(587.33f, 783.99f, 1046.50f), noteMs = 60, volume = 0.32f))
    }
  }

  override fun playCrash() {
    playTone(freqStart = 180f, freqEnd = 58f, durationMs = 240, volume = 0.35f)
  }

  override fun playStart() {
    scope.launch(Dispatchers.IO) {
      playPcm(buildChime(floatArrayOf(440f, 554.37f, 659.25f), noteMs = 50, volume = 0.22f))
    }
  }

  override fun release() {
    scope.cancel()
    audioExecutor.shutdown()
  }

  private fun playTone(freqStart: Float, freqEnd: Float, durationMs: Int, volume: Float) {
    scope.launch {
      val count = (sampleRate * durationMs) / 1000
      val samples = ShortArray(count)
      var phase = 0.0
      for (i in 0 until count) {
        val t = i.toFloat() / count
        val freq = freqStart + (freqEnd - freqStart) * t
        val env = exp(-t * 3.8f)
        phase += 2.0 * PI * freq / sampleRate
        val value = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
        samples[i] = value.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
      playPcm(samples)
    }
  }

  private fun buildChime(freqs: FloatArray, noteMs: Int, volume: Float): ShortArray {
    val perNote = (sampleRate * noteMs) / 1000
    val total = perNote * freqs.size
    val out = ShortArray(total)
    var phase = 0.0
    for (n in freqs.indices) {
      val freq = freqs[n]
      for (i in 0 until perNote) {
        val t = i.toFloat() / perNote
        val env = exp(-t * 4.2f)
        phase += 2.0 * PI * freq / sampleRate
        val idx = n * perNote + i
        out[idx] =
          (sin(phase) * env * volume * Short.MAX_VALUE)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
      }
    }
    return out
  }

  private fun playPcm(samples: ShortArray) {
    runCatching {
      val minBuf =
        AudioTrack.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val bufBytes = maxOf(minBuf, samples.size * 2)
      val track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(bufBytes)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

      track.write(samples, 0, samples.size)
      track.play()
      val durationMs = (samples.size * 1000L) / sampleRate + 60L
      Thread.sleep(durationMs)
      track.stop()
      track.release()
    }
  }
}
