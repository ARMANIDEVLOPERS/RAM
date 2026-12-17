package com.example.engine3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.Direction3D
import com.example.game.FoodKind
import com.example.game.GameMode
import com.example.game.GameUiState
import com.example.game.GridPos
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private data class RenderPoly(
  val points: List<Offset>,
  val fillColor: Color,
  val strokeColor: Color? = null,
  val strokeWidth: Float = 1.2f,
)

private data class RenderObject3D(
  val sortDepth: Float,
  val draw: DrawScope.() -> Unit,
)

private val KeyLight = Vec3(0.45f, 0.85f, 0.35f).normalized()
private val RimLight = Vec3(-0.6f, 0.2f, -0.7f).normalized()

private data class StarDot(val nx: Float, val ny: Float, val radius: Float, val phase: Float)

private val BackdropStars: List<StarDot> =
  List(52) { idx ->
    val seed1 = ((idx * 73 + 19) % 101) / 101f
    val seed2 = ((idx * 47 + 83) % 97) / 97f
    val r = 0.8f + ((idx * 17) % 5) * 0.35f
    StarDot(seed1, seed2, r, idx * 0.43f)
  }

fun DrawScope.renderScene3D(state: GameUiState) {
  val w = size.width
  val h = size.height
  if (w <= 1f || h <= 1f) return

  drawAtmosphericBackdrop(state.animTimeSec, state.mode)

  val shakeX =
    if (state.screenShake > 0.01f) sin(state.animTimeSec * 55f) * state.screenShake * 14f else 0f
  val shakeY =
    if (state.screenShake > 0.01f) cos(state.animTimeSec * 48f) * state.screenShake * 10f else 0f

  val maxGridDim = max(state.gridSizeX, max(state.gridSizeY, state.gridSizeZ)).toFloat()
  val baseDistance =
    when (state.mode) {
      GameMode.ARENA_3D -> maxGridDim * 1.48f
      GameMode.CUBE_3D -> maxGridDim * 1.92f
    } * state.cameraDistanceFactor

  val camera =
    Camera3D(
      target = Vec3(shakeX * 0.02f, 0f, shakeY * 0.02f),
      yaw = state.cameraYaw,
      pitch = state.cameraPitch,
      distance = baseDistance,
      viewportWidth = w,
      viewportHeight = h,
      fovScale = if (state.mode == GameMode.ARENA_3D) 1.15f else 1.12f,
    )

  val halfX = state.gridSizeX * 0.5f
  val halfY = state.gridSizeY * 0.5f
  val halfZ = state.gridSizeZ * 0.5f

  fun gridToWorld(gx: Float, gy: Float, gz: Float): Vec3 =
    Vec3(
      gx + 0.5f - halfX,
      if (state.mode == GameMode.ARENA_3D) gy + 0.5f else gy + 0.5f - halfY,
      gz + 0.5f - halfZ,
    )

  if (state.mode == GameMode.ARENA_3D) {
    drawArenaFloor(camera, state.gridSizeX, state.gridSizeZ)
  } else {
    drawCubeBackCage(camera, halfX, halfY, halfZ, state.gridSizeX)
  }

  val objects = ArrayList<RenderObject3D>(state.snake.size + state.obstacles.size + state.particles.size + 8)

  // Draw shadows & spatial guide projections before solid cubes
  drawFoodGuidesAndShadows(camera, state, ::gridToWorld, halfY)

  // Obstacles
  for (obs in state.obstacles) {
    val center = gridToWorld(obs.x.toFloat(), obs.y.toFloat(), obs.z.toFloat())
    val depth = camera.project(center)?.depth ?: continue
    objects.add(
      RenderObject3D(depth) {
        drawShadedBox(
          camera = camera,
          center = center,
          sx = 0.86f,
          sy = 1.05f,
          sz = 0.86f,
          baseColor = Color(0xFF334155),
          rimColor = Color(0xFF64748B),
        )
      }
    )
  }

  // Snake segments (smoothly interpolated head and tail)
  val snake = state.snake
  val prevSnake = state.prevSnake
  val t = state.tickProgress.coerceIn(0f, 1f)
  val totalSegs = snake.size

  for (i in snake.indices) {
    val curr = snake[i]
    val prev = if (i < prevSnake.size) prevSnake[i] else curr
    val ix = prev.x + (curr.x - prev.x) * t
    val iy = prev.y + (curr.y - prev.y) * t
    val iz = prev.z + (curr.z - prev.z) * t
    val center = gridToWorld(ix, iy, iz)
    val depth = camera.project(center)?.depth ?: continue

    val progressAlongBody = if (totalSegs > 1) i.toFloat() / (totalSegs - 1).toFloat() else 0f
    val isHead = i == 0
    val scale =
      when {
        isHead -> 0.88f
        i == totalSegs - 1 -> 0.58f
        else -> 0.80f - progressAlongBody * 0.16f
      }
    val segColor =
      if (isHead) {
        Color(0xFF00F5A0)
      } else {
        lerpColor(Color(0xFF00D9F5), Color(0xFF1D4ED8), progressAlongBody)
      }
    val edgeColor =
      if (isHead) Color(0xFF99FFE0) else lerpColor(Color(0xFF67E8F9), Color(0xFF60A5FA), progressAlongBody)

    objects.add(
      RenderObject3D(depth) {
        if (state.mode == GameMode.ARENA_3D) {
          drawFloorShadow(camera, Vec3(center.x, 0.01f, center.z), scale * 0.48f)
        }
        drawShadedBox(
          camera = camera,
          center = center,
          sx = scale,
          sy = scale,
          sz = scale,
          baseColor = segColor,
          rimColor = edgeColor,
        )
        if (isHead) {
          drawSnakeEyes(camera, center, scale, state.direction)
        }
      }
    )
  }

  // Primary Food Crystal
  run {
    val fp = state.primaryFood.pos
    val bob = sin(state.animTimeSec * 4.2f) * 0.14f
    val worldPos = gridToWorld(fp.x.toFloat(), fp.y.toFloat(), fp.z.toFloat()) + Vec3(0f, bob, 0f)
    camera.project(worldPos)?.let { proj ->
      objects.add(
        RenderObject3D(proj.depth) {
          drawCrystalGlow(proj.offset, proj.scale * 0.85f, Color(0xFFFF4D6D), state.animTimeSec)
          drawSpinningOctahedron(
            camera = camera,
            center = worldPos,
            radius = 0.44f,
            spinAngle = state.animTimeSec * 2.2f,
            baseColor = Color(0xFFFF4D6D),
            highlightColor = Color(0xFFFFB3C1),
          )
        }
      )
    }
  }

  // Bonus Quantum Prism
  state.bonusFood?.let { bonus ->
    val bp = bonus.pos
    val bob = cos(state.animTimeSec * 5.4f) * 0.16f
    val worldPos = gridToWorld(bp.x.toFloat(), bp.y.toFloat(), bp.z.toFloat()) + Vec3(0f, bob, 0f)
    camera.project(worldPos)?.let { proj ->
      objects.add(
        RenderObject3D(proj.depth) {
          drawCrystalGlow(proj.offset, proj.scale * 0.98f, Color(0xFFFFB703), state.animTimeSec * 1.4f)
          drawSpinningOctahedron(
            camera = camera,
            center = worldPos,
            radius = 0.50f,
            spinAngle = -state.animTimeSec * 3.1f,
            baseColor = Color(0xFFFFB703),
            highlightColor = Color(0xFFFFF3B0),
          )
        }
      )
    }
  }

  // 3D Particles
  for (p in state.particles) {
    val worldPos = Vec3(p.x, p.y, p.z)
    val proj = camera.project(worldPos) ?: continue
    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
    objects.add(
      RenderObject3D(proj.depth) {
        val r = (p.size * proj.scale * alpha).coerceAtLeast(1.5f)
        drawCircle(
          color = p.color.copy(alpha = alpha * 0.9f),
          radius = r,
          center = proj.offset,
        )
      }
    )
  }

  // Painter's algorithm sort: furthest first
  objects.sortByDescending { it.sortDepth }
  for (obj in objects) {
    obj.draw(this)
  }

  if (state.mode == GameMode.CUBE_3D) {
    drawCubeFrontHighlight(camera, halfX, halfY, halfZ)
  }
}

private fun DrawScope.drawAtmosphericBackdrop(timeSec: Float, mode: GameMode) {
  val centerGlow =
    if (mode == GameMode.ARENA_3D) Color(0xFF10203E) else Color(0xFF121C3D)
  drawRect(
    brush =
      Brush.radialGradient(
        colors = listOf(centerGlow, Color(0xFF070B16), Color(0xFF04060D)),
        center = Offset(size.width * 0.5f, size.height * 0.45f),
        radius = max(size.width, size.height) * 0.78f,
      )
  )

  for (star in BackdropStars) {
    val twinkle = 0.22f + 0.35f * (0.5f + 0.5f * sin(timeSec * 1.4f + star.phase))
    drawCircle(
      color = Color(0xFF93C5FD).copy(alpha = twinkle),
      radius = star.radius,
      center = Offset(star.nx * size.width, star.ny * size.height),
    )
  }
}

private fun DrawScope.drawArenaFloor(camera: Camera3D, gridX: Int, gridZ: Int) {
  val hx = gridX * 0.5f
  val hz = gridZ * 0.5f

  // Slab thickness under the floor for tactile 3D platform feel
  val topCorners =
    listOf(
      Vec3(-hx, 0f, -hz),
      Vec3(hx, 0f, -hz),
      Vec3(hx, 0f, hz),
      Vec3(-hx, 0f, hz),
    )
  val botCorners = topCorners.map { Vec3(it.x, -0.55f, it.z) }

  val topProj = topCorners.mapNotNull { camera.project(it)?.offset }
  val botProj = botCorners.mapNotNull { camera.project(it)?.offset }

  if (topProj.size == 4 && botProj.size == 4) {
    // Platform side skirts (only front-facing ones)
    for (i in 0 until 4) {
      val next = (i + 1) % 4
      val v0 = topCorners[i]
      val v1 = topCorners[next]
      val v2 = botCorners[next]
      val normal = (v1 - v0).cross(v2 - v0).normalized()
      val center = (v0 + v2) * 0.5f
      if ((center - camera.eye).dot(normal) < 0f) {
        val path =
          Path().apply {
            moveTo(topProj[i].x, topProj[i].y)
            lineTo(topProj[next].x, topProj[next].y)
            lineTo(botProj[next].x, botProj[next].y)
            lineTo(botProj[i].x, botProj[i].y)
            close()
          }
        val shade = 0.45f + 0.35f * max(0f, normal.dot(KeyLight))
        drawPath(path, color = shadeColor(Color(0xFF162442), shade))
      }
    }

    // Main floor deck
    val floorPath =
      Path().apply {
        moveTo(topProj[0].x, topProj[0].y)
        lineTo(topProj[1].x, topProj[1].y)
        lineTo(topProj[2].x, topProj[2].y)
        lineTo(topProj[3].x, topProj[3].y)
        close()
      }
    drawPath(floorPath, color = Color(0xFF0C1529))
  }

  // Grid lines
  val gridColor = Color(0xFF1E3A5F).copy(alpha = 0.65f)
  for (x in 0..gridX) {
    val wx = x - hx
    val p0 = camera.project(Vec3(wx, 0.005f, -hz))?.offset
    val p1 = camera.project(Vec3(wx, 0.005f, hz))?.offset
    if (p0 != null && p1 != null) {
      val isEdge = x == 0 || x == gridX
      drawLine(
        color = if (isEdge) Color(0xFF00D9F5).copy(alpha = 0.75f) else gridColor,
        start = p0,
        end = p1,
        strokeWidth = if (isEdge) 2.5f else 1f,
      )
    }
  }
  for (z in 0..gridZ) {
    val wz = z - hz
    val p0 = camera.project(Vec3(-hx, 0.005f, wz))?.offset
    val p1 = camera.project(Vec3(hx, 0.005f, wz))?.offset
    if (p0 != null && p1 != null) {
      val isEdge = z == 0 || z == gridZ
      drawLine(
        color = if (isEdge) Color(0xFF00D9F5).copy(alpha = 0.75f) else gridColor,
        start = p0,
        end = p1,
        strokeWidth = if (isEdge) 2.5f else 1f,
      )
    }
  }
}

private fun DrawScope.drawCubeBackCage(
  camera: Camera3D,
  hx: Float,
  hy: Float,
  hz: Float,
  divisions: Int,
) {
  // Subtle floor grid at Y = -hy
  val floorGridColor = Color(0xFF1E3A5F).copy(alpha = 0.45f)
  for (i in 0..divisions) {
    val offset = i - hx
    val a1 = camera.project(Vec3(offset, -hy, -hz))?.offset
    val a2 = camera.project(Vec3(offset, -hy, hz))?.offset
    if (a1 != null && a2 != null) {
      drawLine(floorGridColor, a1, a2, strokeWidth = 1f)
    }
    val b1 = camera.project(Vec3(-hx, -hy, offset))?.offset
    val b2 = camera.project(Vec3(hx, -hy, offset))?.offset
    if (b1 != null && b2 != null) {
      drawLine(floorGridColor, b1, b2, strokeWidth = 1f)
    }
  }

  // Draw wireframe edges of bounding cube
  val corners =
    listOf(
      Vec3(-hx, -hy, -hz),
      Vec3(hx, -hy, -hz),
      Vec3(hx, -hy, hz),
      Vec3(-hx, -hy, hz),
      Vec3(-hx, hy, -hz),
      Vec3(hx, hy, -hz),
      Vec3(hx, hy, hz),
      Vec3(-hx, hy, hz),
    )
  val edges =
    listOf(
      0 to 1,
      1 to 2,
      2 to 3,
      3 to 0,
      4 to 5,
      5 to 6,
      6 to 7,
      7 to 4,
      0 to 4,
      1 to 5,
      2 to 6,
      3 to 7,
    )
  for ((a, b) in edges) {
    val pA = camera.project(corners[a])
    val pB = camera.project(corners[b])
    if (pA != null && pB != null) {
      drawLine(
        color = Color(0xFF38BDF8).copy(alpha = 0.34f),
        start = pA.offset,
        end = pB.offset,
        strokeWidth = 1.8f,
        cap = StrokeCap.Round,
      )
    }
  }
}

private fun DrawScope.drawCubeFrontHighlight(camera: Camera3D, hx: Float, hy: Float, hz: Float) {
  val corners =
    listOf(
      Vec3(-hx, -hy, -hz),
      Vec3(hx, -hy, -hz),
      Vec3(hx, -hy, hz),
      Vec3(-hx, -hy, hz),
      Vec3(-hx, hy, -hz),
      Vec3(hx, hy, -hz),
      Vec3(hx, hy, hz),
      Vec3(-hx, hy, hz),
    )
  val edges =
    listOf(
      0 to 1,
      1 to 2,
      2 to 3,
      3 to 0,
      4 to 5,
      5 to 6,
      6 to 7,
      7 to 4,
      0 to 4,
      1 to 5,
      2 to 6,
      3 to 7,
    )
  val centerDepth = camera.project(Vec3(0f, 0f, 0f))?.depth ?: return
  for ((a, b) in edges) {
    val pA = camera.project(corners[a])
    val pB = camera.project(corners[b])
    if (pA != null && pB != null && (pA.depth + pB.depth) * 0.5f < centerDepth) {
      drawLine(
        color = Color(0xFF00D9F5).copy(alpha = 0.42f),
        start = pA.offset,
        end = pB.offset,
        strokeWidth = 2.1f,
        cap = StrokeCap.Round,
      )
    }
  }
}

private fun DrawScope.drawFoodGuidesAndShadows(
  camera: Camera3D,
  state: GameUiState,
  gridToWorld: (Float, Float, Float) -> Vec3,
  halfY: Float,
) {
  val fp = state.primaryFood.pos
  val fw = gridToWorld(fp.x.toFloat(), fp.y.toFloat(), fp.z.toFloat())
  if (state.mode == GameMode.ARENA_3D) {
    drawFloorShadow(camera, Vec3(fw.x, 0.01f, fw.z), 0.42f, Color(0xFFFF4D6D).copy(alpha = 0.25f))
  } else {
    // 3D depth crosshair beam to bottom floor (Y = -halfY)
    val floorPt = Vec3(fw.x, -halfY, fw.z)
    val pTop = camera.project(fw)?.offset
    val pBot = camera.project(floorPt)?.offset
    if (pTop != null && pBot != null) {
      drawLine(
        color = Color(0xFFFF4D6D).copy(alpha = 0.35f),
        start = pTop,
        end = pBot,
        strokeWidth = 1.6f,
      )
    }
    drawFloorShadow(camera, floorPt, 0.42f, Color(0xFFFF4D6D).copy(alpha = 0.35f))

    // Also project snake head down to floor so vertical alignment is effortless
    state.snake.firstOrNull()?.let { head ->
      val hw = gridToWorld(head.x.toFloat(), head.y.toFloat(), head.z.toFloat())
      val hFloor = Vec3(hw.x, -halfY, hw.z)
      val hTop = camera.project(hw)?.offset
      val hBot = camera.project(hFloor)?.offset
      if (hTop != null && hBot != null) {
        drawLine(
          color = Color(0xFF00F5A0).copy(alpha = 0.28f),
          start = hTop,
          end = hBot,
          strokeWidth = 1.4f,
        )
      }
      drawFloorShadow(camera, hFloor, 0.38f, Color(0xFF00F5A0).copy(alpha = 0.30f))
    }
  }
}

private fun DrawScope.drawFloorShadow(
  camera: Camera3D,
  center: Vec3,
  radius: Float,
  color: Color = Color(0xFF02040A).copy(alpha = 0.45f),
) {
  val proj = camera.project(center) ?: return
  val rx = radius * proj.scale
  val ry = rx * max(0.28f, sin(camera.pitch))
  drawOval(
    color = color,
    topLeft = Offset(proj.offset.x - rx, proj.offset.y - ry),
    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
  )
}

private fun DrawScope.drawShadedBox(
  camera: Camera3D,
  center: Vec3,
  sx: Float,
  sy: Float,
  sz: Float,
  baseColor: Color,
  rimColor: Color,
) {
  val hx = sx * 0.5f
  val hy = sy * 0.5f
  val hz = sz * 0.5f

  val v =
    arrayOf(
      Vec3(center.x - hx, center.y - hy, center.z - hz), // 0: L-B-N
      Vec3(center.x + hx, center.y - hy, center.z - hz), // 1: R-B-N
      Vec3(center.x + hx, center.y + hy, center.z - hz), // 2: R-T-N
      Vec3(center.x - hx, center.y + hy, center.z - hz), // 3: L-T-N
      Vec3(center.x - hx, center.y - hy, center.z + hz), // 4: L-B-F
      Vec3(center.x + hx, center.y - hy, center.z + hz), // 5: R-B-F
      Vec3(center.x + hx, center.y + hy, center.z + hz), // 6: R-T-F
      Vec3(center.x - hx, center.y + hy, center.z + hz), // 7: L-T-F
    )

  // CCW vertex indices when viewed from outside
  val faces =
    arrayOf(
      intArrayOf(4, 5, 6, 7), // +Z front
      intArrayOf(1, 0, 3, 2), // -Z back
      intArrayOf(5, 1, 2, 6), // +X right
      intArrayOf(0, 4, 7, 3), // -X left
      intArrayOf(7, 6, 2, 3), // +Y top
      intArrayOf(0, 1, 5, 4), // -Y bottom
    )

  val projected = v.map { camera.project(it) }

  for (face in faces) {
    val p0 = projected[face[0]] ?: continue
    val p1 = projected[face[1]] ?: continue
    val p2 = projected[face[2]] ?: continue
    val p3 = projected[face[3]] ?: continue

    val w0 = v[face[0]]
    val w1 = v[face[1]]
    val w2 = v[face[2]]
    val w3 = v[face[3]]

    val normal = (w1 - w0).cross(w2 - w0).normalized()
    val faceCenter = (w0 + w2) * 0.5f
    if ((faceCenter - camera.eye).dot(normal) >= 0f) continue

    val diff = max(0f, normal.dot(KeyLight))
    val rim = max(0f, normal.dot(RimLight)) * 0.16f
    val shadeFactor = 0.42f + diff * 0.58f + rim
    val polyColor = shadeColor(baseColor, shadeFactor)

    val path =
      Path().apply {
        moveTo(p0.offset.x, p0.offset.y)
        lineTo(p1.offset.x, p1.offset.y)
        lineTo(p2.offset.x, p2.offset.y)
        lineTo(p3.offset.x, p3.offset.y)
        close()
      }
    drawPath(path, color = polyColor)
    drawPath(
      path,
      color = rimColor.copy(alpha = 0.38f),
      style = Stroke(width = 1.25f),
    )
  }
}

private fun DrawScope.drawSnakeEyes(
  camera: Camera3D,
  headCenter: Vec3,
  scale: Float,
  dir: Direction3D,
) {
  val forward = Vec3(dir.dx.toFloat(), dir.dy.toFloat(), dir.dz.toFloat()).normalized()
  val side =
    if (kotlin.math.abs(forward.y) > 0.8f) Vec3(1f, 0f, 0f)
    else forward.cross(Vec3(0f, 1f, 0f)).normalized()
  val up = side.cross(forward).normalized()

  val eyeDist = scale * 0.49f
  val eyeSpread = scale * 0.24f
  val eyeUp = scale * 0.14f

  val leftEye = headCenter + forward * eyeDist + side * eyeSpread + up * eyeUp
  val rightEye = headCenter + forward * eyeDist - side * eyeSpread + up * eyeUp

  for (eyePos in listOf(leftEye, rightEye)) {
    val proj = camera.project(eyePos) ?: continue
    // Only draw if roughly on visible side of head
    if ((eyePos - camera.eye).dot(forward) < 0.2f * scale) {
      val r = (scale * 0.095f * proj.scale).coerceAtLeast(2.2f)
      drawCircle(color = Color(0xFF060A16), radius = r * 1.35f, center = proj.offset)
      drawCircle(color = Color(0xFFFFFFFF), radius = r, center = proj.offset)
    }
  }
}

private fun DrawScope.drawCrystalGlow(
  center: Offset,
  radius: Float,
  color: Color,
  timeSec: Float,
) {
  val pulse = 0.88f + 0.18f * sin(timeSec * 5f)
  val r = (radius * pulse).coerceAtLeast(8f)
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(color.copy(alpha = 0.48f), color.copy(alpha = 0.14f), Color.Transparent),
        center = center,
        radius = r,
      ),
    radius = r,
    center = center,
  )
}

private fun DrawScope.drawSpinningOctahedron(
  camera: Camera3D,
  center: Vec3,
  radius: Float,
  spinAngle: Float,
  baseColor: Color,
  highlightColor: Color,
) {
  val cosA = cos(spinAngle)
  val sinA = sin(spinAngle)

  fun rotY(v: Vec3): Vec3 =
    Vec3(center.x + v.x * cosA - v.z * sinA, center.y + v.y, center.z + v.x * sinA + v.z * cosA)

  val top = rotY(Vec3(0f, radius * 1.18f, 0f))
  val bottom = rotY(Vec3(0f, -radius * 1.18f, 0f))
  val ring =
    listOf(
      rotY(Vec3(radius, 0f, 0f)),
      rotY(Vec3(0f, 0f, -radius)),
      rotY(Vec3(-radius, 0f, 0f)),
      rotY(Vec3(0f, 0f, radius)),
    )

  val tris = ArrayList<Triple<Vec3, Vec3, Vec3>>(8)
  for (i in 0 until 4) {
    val next = (i + 1) % 4
    tris.add(Triple(top, ring[i], ring[next]))
    tris.add(Triple(bottom, ring[next], ring[i]))
  }

  for ((a, b, c) in tris) {
    val normal = (b - a).cross(c - a).normalized()
    val faceCenter = (a + b + c) * (1f / 3f)
    if ((faceCenter - camera.eye).dot(normal) >= 0f) continue

    val pa = camera.project(a) ?: continue
    val pb = camera.project(b) ?: continue
    val pc = camera.project(c) ?: continue

    val diff = max(0f, normal.dot(KeyLight))
    val spec = if (diff > 0.72f) (diff - 0.72f) * 1.1f else 0f
    val color = shadeColor(baseColor, 0.50f + diff * 0.65f, emissiveBoost = spec)

    val path =
      Path().apply {
        moveTo(pa.offset.x, pa.offset.y)
        lineTo(pb.offset.x, pb.offset.y)
        lineTo(pc.offset.x, pc.offset.y)
        close()
      }
    drawPath(path, color = color)
    drawPath(path, color = highlightColor.copy(alpha = 0.55f), style = Stroke(width = 1.2f))
  }
}
