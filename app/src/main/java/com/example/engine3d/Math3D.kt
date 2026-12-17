package com.example.engine3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
  operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)

  operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)

  operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

  fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

  fun cross(o: Vec3): Vec3 =
    Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)

  fun length(): Float = sqrt(x * x + y * y + z * z)

  fun normalized(): Vec3 {
    val len = length()
    return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
  }
}

data class ProjectedPoint(val offset: Offset, val depth: Float, val scale: Float)

class Camera3D(
  val target: Vec3,
  val yaw: Float,
  val pitch: Float,
  val distance: Float,
  val viewportWidth: Float,
  val viewportHeight: Float,
  val fovScale: Float = 1.15f,
) {
  val eye: Vec3
  val forward: Vec3
  val right: Vec3
  val up: Vec3
  private val focalLength: Float
  private val cxScreen: Float = viewportWidth * 0.5f
  private val cyScreen: Float = viewportHeight * 0.48f

  init {
    val clampedPitch = pitch.coerceIn(0.08f, 1.46f)
    val cosP = cos(clampedPitch)
    val sinP = sin(clampedPitch)
    val sinY = sin(yaw)
    val cosY = cos(yaw)

    eye =
      Vec3(
        target.x + sinY * cosP * distance,
        target.y + sinP * distance,
        target.z + cosY * cosP * distance,
      )
    forward = (target - eye).normalized()
    val worldUp = Vec3(0f, 1f, 0f)
    right = forward.cross(worldUp).normalized()
    up = right.cross(forward).normalized()
    focalLength = min(viewportWidth, viewportHeight) * fovScale
  }

  fun project(world: Vec3): ProjectedPoint? {
    val rel = world - eye
    val cz = rel.dot(forward)
    if (cz <= 0.25f) return null
    val cx = rel.dot(right)
    val cy = rel.dot(up)
    val scale = focalLength / cz
    return ProjectedPoint(
      offset = Offset(cxScreen + cx * scale, cyScreen - cy * scale),
      depth = cz,
      scale = scale,
    )
  }

  fun forwardXZ(): Vec3 {
    val xz = Vec3(forward.x, 0f, forward.z)
    return if (xz.length() > 1e-4f) xz.normalized() else Vec3(0f, 0f, -1f)
  }

  fun rightXZ(): Vec3 {
    val xz = Vec3(right.x, 0f, right.z)
    return if (xz.length() > 1e-4f) xz.normalized() else Vec3(1f, 0f, 0f)
  }
}

fun shadeColor(base: Color, factor: Float, emissiveBoost: Float = 0f): Color {
  val f = factor.coerceIn(0.18f, 1.35f)
  return Color(
    red = min(1f, max(0f, base.red * f + emissiveBoost)),
    green = min(1f, max(0f, base.green * f + emissiveBoost)),
    blue = min(1f, max(0f, base.blue * f + emissiveBoost)),
    alpha = base.alpha,
  )
}

fun lerpColor(a: Color, b: Color, t: Float): Color {
  val k = t.coerceIn(0f, 1f)
  return Color(
    red = a.red + (b.red - a.red) * k,
    green = a.green + (b.green - a.green) * k,
    blue = a.blue + (b.blue - a.blue) * k,
    alpha = a.alpha + (b.alpha - a.alpha) * k,
  )
}
