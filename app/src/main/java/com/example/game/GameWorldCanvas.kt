package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CamoHelmet
import com.example.ui.theme.CamoShadow
import com.example.ui.theme.CamoUniform
import com.example.ui.theme.DistantHill
import com.example.ui.theme.GrassTuft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidHill
import com.example.ui.theme.MudDeep
import com.example.ui.theme.MudSurface
import com.example.ui.theme.MudTrack
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.RubikFontFamily
import com.example.ui.theme.SkinShadow
import com.example.ui.theme.SkinTone
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyTop
import com.example.ui.theme.StaminaGreen
import com.example.ui.theme.SteelBlade
import com.example.ui.theme.SteelDark
import com.example.ui.theme.TacticalNight
import com.example.ui.theme.WoodHandle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun GameWorldCanvas(
  frame: GameFrameState,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  val speechStyle = remember {
    TextStyle(
      fontFamily = RubikFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = TacticalNight,
    )
  }
  val markerStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 11.sp,
      color = ParchmentWhite,
    )
  }
  val popupStyle = remember {
    TextStyle(
      fontFamily = RubikFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 14.sp,
      color = AmberGold,
    )
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val groundY = h * 0.72f

    // 1. Twilight sky & sweeping searchlights
    drawSkyAndSearchlights(w, groundY, frame.elapsedSec)

    // 2. Parallax distant watchtowers & hills
    drawParallaxBackground(w, groundY, frame.worldDistance)

    // 3. Muddy ground, distance markers, grass & scrolling dirt ruts
    drawMuddyGround(w, h, groundY, frame.worldDistance, textMeasurer, markerStyle)

    // 4. World obstacles, coins & medkits
    drawWorldEntities(w, groundY, frame)

    // 5. Mud particles
    for (p in frame.particles) {
      drawCircle(
        color = MudDeep.copy(alpha = p.alpha),
        radius = p.radius * (w / 400f).coerceIn(0.8f, 1.5f),
        center = Offset(p.x * w, p.y * h),
      )
    }

    // 6. Two pursuing soldiers behind (Commentator + Cameraman)
    val pursuerBaseX = (frame.playerScreenX - frame.pursuerGap) * w
    val cameramanX = (pursuerBaseX - w * 0.11f).coerceAtLeast(w * 0.08f)
    val commentatorX = (pursuerBaseX).coerceAtLeast(w * 0.19f)

    drawCameramanSoldier(
      cx = cameramanX,
      groundY = groundY,
      walkPhase = frame.walkPhase,
      elapsedSec = frame.elapsedSec,
      targetX = frame.playerScreenX * w,
      targetY = groundY - h * 0.04f,
    )

    drawCommentatorSoldier(
      cx = commentatorX,
      groundY = groundY,
      walkPhase = frame.walkPhase + 1.3f,
    )

    // 7. Crawling Soldier (Player) with shovel in/on back
    drawCrawlingPlayer(
      px = frame.playerScreenX * w,
      groundY = groundY,
      frame = frame,
    )

    // 8. Speech bubble above speaking pursuer
    frame.speech?.let { speech ->
      val anchorX =
        if (speech.speaker == PursuerSpeaker.CAMERAMAN) cameramanX else commentatorX
      val anchorY = groundY - h * 0.23f
      drawSpeechBubble(
        text = speech.text,
        anchorX = anchorX,
        anchorY = anchorY,
        canvasWidth = w,
        textMeasurer = textMeasurer,
        style = speechStyle,
      )
    }

    // 9. Floating popups (+coins, -HP, DODGE!)
    for (pop in frame.popups) {
      val color = if (pop.isPositive) AmberGold else RecCrimson
      val measured = textMeasurer.measure(pop.text, popupStyle.copy(color = color.copy(alpha = pop.alpha)))
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(
          (pop.screenX * w - measured.size.width / 2f).coerceIn(8f, w - measured.size.width - 8f),
          pop.screenY * h,
        ),
      )
    }

    // 10. Damage vignette flash
    if (frame.hurtFlashTimer > 0f) {
      val alpha = (frame.hurtFlashTimer / 0.35f) * 0.34f
      drawRect(
        color = RecCrimson.copy(alpha = alpha),
        size = size,
      )
    }
  }
}

private fun DrawScope.drawSkyAndSearchlights(w: Float, groundY: Float, elapsedSec: Float) {
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(SkyTop, SkyHorizon),
      startY = 0f,
      endY = groundY,
    ),
    size = Size(w, groundY),
  )

  // Sweeping spotlight beams
  val beam1X = w * (0.22f + 0.14f * sin(elapsedSec * 0.65f))
  val beamPath1 = Path().apply {
    moveTo(w * 0.15f, groundY * 0.35f)
    lineTo(beam1X - w * 0.08f, groundY)
    lineTo(beam1X + w * 0.09f, groundY)
    close()
  }
  drawPath(
    path = beamPath1,
    brush = Brush.verticalGradient(
      colors = listOf(AmberGold.copy(alpha = 0.16f), AmberGold.copy(alpha = 0.02f)),
      startY = groundY * 0.35f,
      endY = groundY,
    ),
  )

  val beam2X = w * (0.78f - 0.15f * cos(elapsedSec * 0.52f))
  val beamPath2 = Path().apply {
    moveTo(w * 0.85f, groundY * 0.28f)
    lineTo(beam2X - w * 0.09f, groundY)
    lineTo(beam2X + w * 0.09f, groundY)
    close()
  }
  drawPath(
    path = beamPath2,
    brush = Brush.verticalGradient(
      colors = listOf(AmberGold.copy(alpha = 0.14f), AmberGold.copy(alpha = 0.02f)),
      startY = groundY * 0.28f,
      endY = groundY,
    ),
  )
}

private fun DrawScope.drawParallaxBackground(w: Float, groundY: Float, worldDist: Float) {
  // Distant hills + watchtowers
  val farOffset = (worldDist * w * 0.18f) % (w * 0.7f)
  val hillPath = Path().apply {
    moveTo(0f, groundY)
    var x = -w * 0.7f
    while (x < w * 1.4f) {
      val drawX = x - farOffset
      lineTo(drawX, groundY - groundY * 0.16f)
      lineTo(drawX + w * 0.35f, groundY - groundY * 0.24f)
      lineTo(drawX + w * 0.7f, groundY - groundY * 0.15f)
      x += w * 0.7f
    }
    lineTo(w, groundY)
    close()
  }
  drawPath(hillPath, color = DistantHill)

  // Mid hills + fence posts
  val midOffset = (worldDist * w * 0.38f) % (w * 0.45f)
  val midPath = Path().apply {
    moveTo(0f, groundY)
    var x = -w * 0.45f
    while (x < w * 1.4f) {
      val drawX = x - midOffset
      lineTo(drawX, groundY - groundY * 0.08f)
      lineTo(drawX + w * 0.22f, groundY - groundY * 0.13f)
      lineTo(drawX + w * 0.45f, groundY - groundY * 0.07f)
      x += w * 0.45f
    }
    lineTo(w, groundY)
    close()
  }
  drawPath(midPath, color = MidHill)

  // Watchtower silhouettes
  val towerSpacing = w * 0.95f
  val towerShift = (worldDist * w * 0.26f) % towerSpacing
  var tx = -towerShift + w * 0.35f
  while (tx < w + towerSpacing) {
    val baseW = w * 0.055f
    val towerH = groundY * 0.34f
    // Legs
    drawLine(
      color = TacticalNight,
      start = Offset(tx - baseW * 0.5f, groundY),
      end = Offset(tx - baseW * 0.25f, groundY - towerH),
      strokeWidth = 3f,
    )
    drawLine(
      color = TacticalNight,
      start = Offset(tx + baseW * 0.5f, groundY),
      end = Offset(tx + baseW * 0.25f, groundY - towerH),
      strokeWidth = 3f,
    )
    // Cabin & roof
    drawRect(
      color = TacticalNight,
      topLeft = Offset(tx - baseW * 0.45f, groundY - towerH - baseW * 0.45f),
      size = Size(baseW * 0.9f, baseW * 0.5f),
    )
    drawRect(
      color = AmberGold.copy(alpha = 0.65f),
      topLeft = Offset(tx - baseW * 0.22f, groundY - towerH - baseW * 0.3f),
      size = Size(baseW * 0.44f, baseW * 0.18f),
    )
    tx += towerSpacing
  }
}

private fun DrawScope.drawMuddyGround(
  w: Float,
  h: Float,
  groundY: Float,
  worldDist: Float,
  textMeasurer: TextMeasurer,
  markerStyle: TextStyle,
) {
  // Base mud fill
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(MudSurface, MudDeep),
      startY = groundY,
      endY = h,
    ),
    topLeft = Offset(0f, groundY),
    size = Size(w, h - groundY),
  )

  // Lighter crawl track band
  drawRect(
    color = MudTrack.copy(alpha = 0.55f),
    topLeft = Offset(0f, groundY + (h - groundY) * 0.05f),
    size = Size(w, (h - groundY) * 0.24f),
  )

  // Horizon grass border
  drawLine(
    color = GrassTuft,
    start = Offset(0f, groundY),
    end = Offset(w, groundY),
    strokeWidth = 5f,
  )

  // Scrolling ground pebbles & grass tufts
  val tileW = w * 0.14f
  val scrollPx = (worldDist * w) % tileW
  var gx = -scrollPx
  var idx = floor((worldDist * w) / tileW).toInt()
  while (gx < w + tileW) {
    // Grass tuft
    drawLine(
      color = GrassTuft,
      start = Offset(gx + 10f, groundY),
      end = Offset(gx + 4f, groundY - 11f),
      strokeWidth = 2.5f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = GrassTuft,
      start = Offset(gx + 12f, groundY),
      end = Offset(gx + 16f, groundY - 13f),
      strokeWidth = 2.5f,
      cap = StrokeCap.Round,
    )
    // Mud pebble
    val pebbleY = groundY + ((idx * 37) % 5 + 1) * (h - groundY) * 0.11f
    drawOval(
      color = MudDeep.copy(alpha = 0.7f),
      topLeft = Offset(gx + tileW * 0.45f, pebbleY),
      size = Size(14f, 6f),
    )
    gx += tileW
    idx++
  }

  // Distance signposts every 10 meters (10m = 10/14 world units)
  val stepWorld = 10f / 14f
  val firstMarkerIndex = floor((worldDist - 0.6f) / stepWorld).toInt().coerceAtLeast(1)
  val lastMarkerIndex = floor((worldDist + 1.1f) / stepWorld).toInt()
  for (mIdx in firstMarkerIndex..lastMarkerIndex) {
    val markerWorldX = mIdx * stepWorld
    val sx = (0.56f + (markerWorldX - worldDist)) * w
    if (sx in -40f..(w + 40f)) {
      val meters = mIdx * 10
      drawLine(
        color = WoodHandle,
        start = Offset(sx, groundY),
        end = Offset(sx, groundY - 36f),
        strokeWidth = 4f,
      )
      drawRoundRect(
        color = TacticalNight,
        topLeft = Offset(sx - 20f, groundY - 56f),
        size = Size(40f, 22f),
        cornerRadius = CornerRadius(5f, 5f),
      )
      drawRoundRect(
        color = AmberGold.copy(alpha = 0.75f),
        topLeft = Offset(sx - 20f, groundY - 56f),
        size = Size(40f, 22f),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = 1.5f),
      )
      val label = textMeasurer.measure("${meters}м", markerStyle)
      drawText(
        textLayoutResult = label,
        topLeft = Offset(sx - label.size.width / 2f, groundY - 53f),
      )
    }
  }
}

private fun DrawScope.drawWorldEntities(w: Float, groundY: Float, frame: GameFrameState) {
  val playerX = frame.playerScreenX
  val scale = (w / 420f).coerceIn(0.85f, 1.6f)

  // Obstacles
  for (obs in frame.obstacles) {
    val sx = (playerX + (obs.worldX - frame.worldDistance)) * w
    if (sx < -w * 0.2f || sx > w * 1.2f) continue
    val alpha = if (obs.hit) 0.45f else 1f
    when (obs.kind) {
      ObstacleKind.MUD_PIT -> {
        drawOval(
          color = Color(0xFF23180E).copy(alpha = alpha),
          topLeft = Offset(sx - 34f * scale, groundY - 4f * scale),
          size = Size(68f * scale, 18f * scale),
        )
        drawOval(
          color = Color(0xFF4A3722).copy(alpha = alpha * 0.6f),
          topLeft = Offset(sx - 20f * scale, groundY + 1f * scale),
          size = Size(24f * scale, 5f * scale),
        )
      }
      ObstacleKind.ROCK -> {
        val rockPath = Path().apply {
          moveTo(sx - 20f * scale, groundY + 4f * scale)
          lineTo(sx - 14f * scale, groundY - 18f * scale)
          lineTo(sx + 4f * scale, groundY - 24f * scale)
          lineTo(sx + 22f * scale, groundY + 4f * scale)
          close()
        }
        drawPath(rockPath, color = SteelDark.copy(alpha = alpha))
        drawPath(rockPath, color = TacticalNight.copy(alpha = alpha), style = Stroke(width = 2.5f))
      }
      ObstacleKind.BARBED_COIL -> {
        val r = 13f * scale
        for (k in -1..1) {
          drawCircle(
            color = SteelBlade.copy(alpha = alpha),
            radius = r,
            center = Offset(sx + k * 11f * scale, groundY - r + 2f),
            style = Stroke(width = 2.6f * scale),
          )
        }
      }
      ObstacleKind.STUMP -> {
        drawRoundRect(
          color = WoodHandle.copy(alpha = alpha),
          topLeft = Offset(sx - 16f * scale, groundY - 22f * scale),
          size = Size(32f * scale, 26f * scale),
          cornerRadius = CornerRadius(4f, 4f),
        )
        drawOval(
          color = Color(0xFFC99D6B).copy(alpha = alpha),
          topLeft = Offset(sx - 15f * scale, groundY - 26f * scale),
          size = Size(30f * scale, 9f * scale),
        )
      }
    }
  }

  // Medkits
  for (kit in frame.medkits) {
    if (kit.collected) continue
    val sx = (playerX + (kit.worldX - frame.worldDistance)) * w
    if (sx < -50f || sx > w + 50f) continue
    val bob = sin(frame.elapsedSec * 4.5f) * 4f * scale
    val ky = groundY - 24f * scale + bob
    drawRoundRect(
      color = StaminaGreen,
      topLeft = Offset(sx - 13f * scale, ky - 11f * scale),
      size = Size(26f * scale, 22f * scale),
      cornerRadius = CornerRadius(5f, 5f),
    )
    drawLine(
      color = ParchmentWhite,
      start = Offset(sx - 6f * scale, ky),
      end = Offset(sx + 6f * scale, ky),
      strokeWidth = 3.5f * scale,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = ParchmentWhite,
      start = Offset(sx, ky - 6f * scale),
      end = Offset(sx, ky + 6f * scale),
      strokeWidth = 3.5f * scale,
      cap = StrokeCap.Round,
    )
  }

  // Spinning Gold Coins
  for (coin in frame.coins) {
    if (coin.collected) continue
    val sx = (playerX + (coin.worldX - frame.worldDistance)) * w
    if (sx < -40f || sx > w + 40f) continue
    val spin = abs(cos(frame.elapsedSec * 5f + coin.yBobPhase)).coerceIn(0.25f, 1f)
    val bob = sin(frame.elapsedSec * 4f + coin.yBobPhase) * 4f * scale
    val cy = groundY - 20f * scale + bob
    val cw = 20f * scale * spin
    val ch = 20f * scale
    drawOval(
      color = AmberGold,
      topLeft = Offset(sx - cw / 2f, cy - ch / 2f),
      size = Size(cw, ch),
    )
    drawOval(
      color = Color(0xFFFFE082),
      topLeft = Offset(sx - cw * 0.28f, cy - ch * 0.28f),
      size = Size(cw * 0.56f, ch * 0.56f),
      style = Stroke(width = 1.8f * scale),
    )
  }
}

private fun DrawScope.drawCrawlingPlayer(
  px: Float,
  groundY: Float,
  frame: GameFrameState,
) {
  val scale = (size.width / 420f).coerceIn(0.85f, 1.55f)
  val isDead = frame.phase == GamePhase.DYING || frame.phase == GamePhase.GAME_OVER

  // Dodge hop height
  val dodgeProgress =
    if (frame.dodgeTimer > 0f) 1f - (frame.dodgeTimer / 0.65f) else 0f
  val hopY =
    if (frame.dodgeTimer > 0f) -sin(dodgeProgress * PI.toFloat()) * 42f * scale else 0f

  val py = groundY + hopY - 6f * scale
  val crawlOsc = if (isDead) 0f else sin(frame.crawlPhase)
  val crawlCos = if (isDead) 0f else cos(frame.crawlPhase)

  rotate(
    degrees = if (frame.dodgeTimer > 0f) dodgeProgress * 360f else 0f,
    pivot = Offset(px, py - 14f * scale),
  ) {
    // Shadow
    if (hopY > -5f * scale) {
      drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(px - 44f * scale, groundY - 3f * scale),
        size = Size(88f * scale, 11f * scale),
      )
    }

    // Back leg / boot kicking
    val legKick = if (isDead) 0f else crawlOsc * 8f * scale
    drawLine(
      color = CamoShadow,
      start = Offset(px - 22f * scale, py - 7f * scale),
      end = Offset(px - 46f * scale + legKick, py - 4f * scale),
      strokeWidth = 10f * scale,
      cap = StrokeCap.Round,
    )
    // Boot
    drawRoundRect(
      color = Color(0xFF231F1A),
      topLeft = Offset(px - 53f * scale + legKick, py - 12f * scale),
      size = Size(11f * scale, 11f * scale),
      cornerRadius = CornerRadius(3f, 3f),
    )

    // Torso (prone)
    drawRoundRect(
      color = CamoUniform,
      topLeft = Offset(px - 26f * scale, py - 18f * scale),
      size = Size(44f * scale, 16f * scale),
      cornerRadius = CornerRadius(8f, 8f),
    )

    // Tactical Backpack
    drawRoundRect(
      color = CamoShadow,
      topLeft = Offset(px - 20f * scale, py - 26f * scale),
      size = Size(22f * scale, 13f * scale),
      cornerRadius = CornerRadius(4f, 4f),
    )

    // SHOVEL IN/ON BACK (signature element!)
    val shovelWobble = if (isDead) 18f else crawlCos * 5f
    val shovelAngle = -28f + shovelWobble
    val shovelPivot = Offset(px - 8f * scale, py - 21f * scale)
    val bladeColor =
      when (frame.shovelTier) {
        3 -> AmberGold
        2 -> Color(0xFFE2E8F0)
        1 -> Color(0xFF8DA290)
        else -> SteelBlade
      }
    rotate(degrees = shovelAngle, pivot = shovelPivot) {
      // Wooden handle extending out of back
      drawLine(
        color = WoodHandle,
        start = Offset(shovelPivot.x, shovelPivot.y + 8f * scale),
        end = Offset(shovelPivot.x, shovelPivot.y - 26f * scale),
        strokeWidth = 4.5f * scale,
        cap = StrokeCap.Round,
      )
      // Shovel spade blade
      val spade = Path().apply {
        moveTo(shovelPivot.x - 10f * scale, shovelPivot.y - 24f * scale)
        lineTo(shovelPivot.x + 10f * scale, shovelPivot.y - 24f * scale)
        lineTo(shovelPivot.x + 8f * scale, shovelPivot.y - 40f * scale)
        lineTo(shovelPivot.x, shovelPivot.y - 46f * scale)
        lineTo(shovelPivot.x - 8f * scale, shovelPivot.y - 40f * scale)
        close()
      }
      drawPath(spade, color = bladeColor)
      drawPath(spade, color = TacticalNight, style = Stroke(width = 1.8f * scale))
    }

    // Far Arm reaching forward
    val armReach1 = if (isDead) 6f * scale else crawlOsc * 11f * scale
    drawLine(
      color = CamoShadow,
      start = Offset(px + 10f * scale, py - 12f * scale),
      end = Offset(px + 30f * scale + armReach1, py - 4f * scale),
      strokeWidth = 8f * scale,
      cap = StrokeCap.Round,
    )

    // Head + Helmet
    val headDrop = if (isDead) 5f * scale else 0f
    val headX = px + 24f * scale
    val headY = py - 15f * scale + headDrop
    drawCircle(
      color = SkinTone,
      radius = 10f * scale,
      center = Offset(headX, headY),
    )
    // Determined eye & brow
    if (!isDead) {
      drawCircle(
        color = TacticalNight,
        radius = 1.8f * scale,
        center = Offset(headX + 5f * scale, headY - 1f * scale),
      )
      drawLine(
        color = TacticalNight,
        start = Offset(headX + 2f * scale, headY - 4f * scale),
        end = Offset(headX + 7f * scale, headY - 3f * scale),
        strokeWidth = 2f * scale,
      )
    } else {
      // X eyes when collapsed
      drawLine(
        color = RecCrimson,
        start = Offset(headX + 2f * scale, headY - 3f * scale),
        end = Offset(headX + 6f * scale, headY + 1f * scale),
        strokeWidth = 2f * scale,
      )
      drawLine(
        color = RecCrimson,
        start = Offset(headX + 6f * scale, headY - 3f * scale),
        end = Offset(headX + 2f * scale, headY + 1f * scale),
        strokeWidth = 2f * scale,
      )
    }
    // Helmet dome
    drawArc(
      color = CamoHelmet,
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = true,
      topLeft = Offset(headX - 12f * scale, headY - 13f * scale),
      size = Size(24f * scale, 18f * scale),
    )
    drawLine(
      color = CamoShadow,
      start = Offset(headX - 12f * scale, headY - 4f * scale),
      end = Offset(headX + 12f * scale, headY - 4f * scale),
      strokeWidth = 2.4f * scale,
    )

    // Near Arm pulling in mud
    val armReach2 = if (isDead) -4f * scale else -crawlOsc * 11f * scale
    drawLine(
      color = CamoUniform,
      start = Offset(px + 6f * scale, py - 10f * scale),
      end = Offset(px + 25f * scale + armReach2, py - 1f * scale),
      strokeWidth = 8.5f * scale,
      cap = StrokeCap.Round,
    )
    drawCircle(
      color = SkinShadow,
      radius = 4f * scale,
      center = Offset(px + 27f * scale + armReach2, py - 1f * scale),
    )

    // Dizzy stars on collapse
    if (isDead) {
      for (s in 0..2) {
        val angle = frame.elapsedSec * 5f + s * 2.1f
        val sx = headX + cos(angle) * 14f * scale
        val sy = headY - 18f * scale + sin(angle) * 5f * scale
        drawCircle(color = AmberGold, radius = 3.2f * scale, center = Offset(sx, sy))
      }
    }
  }
}

private fun DrawScope.drawCommentatorSoldier(
  cx: Float,
  groundY: Float,
  walkPhase: Float,
) {
  val scale = (size.width / 420f).coerceIn(0.85f, 1.5f)
  val stride = sin(walkPhase) * 10f * scale
  val bob = abs(cos(walkPhase)) * 3f * scale

  // Shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.25f),
    topLeft = Offset(cx - 18f * scale, groundY - 3f * scale),
    size = Size(36f * scale, 9f * scale),
  )

  // Legs
  drawLine(
    color = CamoShadow,
    start = Offset(cx - 2f * scale, groundY - 30f * scale - bob),
    end = Offset(cx - 6f * scale - stride, groundY - 2f * scale),
    strokeWidth = 8f * scale,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = CamoUniform,
    start = Offset(cx + 2f * scale, groundY - 30f * scale - bob),
    end = Offset(cx + 6f * scale + stride, groundY - 2f * scale),
    strokeWidth = 8f * scale,
    cap = StrokeCap.Round,
  )

  // Torso
  drawRoundRect(
    color = CamoUniform,
    topLeft = Offset(cx - 12f * scale, groundY - 62f * scale - bob),
    size = Size(24f * scale, 34f * scale),
    cornerRadius = CornerRadius(7f, 7f),
  )

  // Pointing arm toward player
  drawLine(
    color = CamoUniform,
    start = Offset(cx + 8f * scale, groundY - 54f * scale - bob),
    end = Offset(cx + 28f * scale, groundY - 46f * scale - bob),
    strokeWidth = 6.5f * scale,
    cap = StrokeCap.Round,
  )
  drawCircle(
    color = SkinTone,
    radius = 3.5f * scale,
    center = Offset(cx + 30f * scale, groundY - 46f * scale - bob),
  )

  // Head + Beret/Cap
  val headY = groundY - 72f * scale - bob
  drawCircle(color = SkinTone, radius = 9.5f * scale, center = Offset(cx, headY))
  // Smirk & eye
  drawCircle(color = TacticalNight, radius = 1.6f * scale, center = Offset(cx + 4f * scale, headY - 1.5f * scale))
  drawArc(
    color = CamoShadow,
    startAngle = 175f,
    sweepAngle = 190f,
    useCenter = true,
    topLeft = Offset(cx - 11f * scale, headY - 12f * scale),
    size = Size(22f * scale, 15f * scale),
  )
}

private fun DrawScope.drawCameramanSoldier(
  cx: Float,
  groundY: Float,
  walkPhase: Float,
  elapsedSec: Float,
  targetX: Float,
  targetY: Float,
) {
  val scale = (size.width / 420f).coerceIn(0.85f, 1.5f)
  val stride = sin(walkPhase) * 10f * scale
  val bob = abs(cos(walkPhase)) * 3f * scale

  // Shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.25f),
    topLeft = Offset(cx - 18f * scale, groundY - 3f * scale),
    size = Size(36f * scale, 9f * scale),
  )

  // Legs
  drawLine(
    color = CamoShadow,
    start = Offset(cx - 2f * scale, groundY - 30f * scale - bob),
    end = Offset(cx - 6f * scale - stride, groundY - 2f * scale),
    strokeWidth = 8f * scale,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = CamoUniform,
    start = Offset(cx + 2f * scale, groundY - 30f * scale - bob),
    end = Offset(cx + 6f * scale + stride, groundY - 2f * scale),
    strokeWidth = 8f * scale,
    cap = StrokeCap.Round,
  )

  // Torso
  drawRoundRect(
    color = CamoShadow,
    topLeft = Offset(cx - 12f * scale, groundY - 62f * scale - bob),
    size = Size(24f * scale, 34f * scale),
    cornerRadius = CornerRadius(7f, 7f),
  )

  // Head + Helmet
  val headY = groundY - 72f * scale - bob
  drawCircle(color = SkinTone, radius = 9.5f * scale, center = Offset(cx, headY))
  drawCircle(color = TacticalNight, radius = 1.6f * scale, center = Offset(cx + 4f * scale, headY - 1.5f * scale))
  drawArc(
    color = CamoHelmet,
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = true,
    topLeft = Offset(cx - 11f * scale, headY - 12f * scale),
    size = Size(22f * scale, 16f * scale),
  )

  // Arms holding camera/phone rig
  val camX = cx + 22f * scale
  val camY = groundY - 58f * scale - bob
  drawLine(
    color = CamoUniform,
    start = Offset(cx + 6f * scale, groundY - 53f * scale - bob),
    end = Offset(camX - 3f * scale, camY + 3f * scale),
    strokeWidth = 6f * scale,
    cap = StrokeCap.Round,
  )

  // Camera recording light cone aimed at crawling soldier
  val cone = Path().apply {
    moveTo(camX + 8f * scale, camY)
    lineTo(targetX + 18f * scale, targetY - 28f * scale)
    lineTo(targetX - 18f * scale, targetY + 6f * scale)
    close()
  }
  drawPath(
    path = cone,
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0x38FFF1A8), Color(0x05FFF1A8)),
      startX = camX,
      endX = targetX,
    ),
  )

  // Phone / Camcorder body
  drawRoundRect(
    color = Color(0xFF1E242B),
    topLeft = Offset(camX - 5f * scale, camY - 9f * scale),
    size = Size(14f * scale, 18f * scale),
    cornerRadius = CornerRadius(3f, 3f),
  )
  // Glowing camera screen
  drawRect(
    color = Color(0xFF60A5FA).copy(alpha = 0.7f),
    topLeft = Offset(camX - 3f * scale, camY - 6f * scale),
    size = Size(6f * scale, 12f * scale),
  )
  // Blinking red REC LED
  if (((elapsedSec * 2.5f).toInt() % 2) == 0) {
    drawCircle(
      color = RecCrimson,
      radius = 2.6f * scale,
      center = Offset(camX + 7f * scale, camY - 6f * scale),
    )
  }
}

private fun DrawScope.drawSpeechBubble(
  text: String,
  anchorX: Float,
  anchorY: Float,
  canvasWidth: Float,
  textMeasurer: TextMeasurer,
  style: TextStyle,
) {
  val maxTextWidth = (canvasWidth * 0.48f).toInt().coerceAtLeast(120)
  val layout = textMeasurer.measure(
    text = text,
    style = style,
    constraints = Constraints(maxWidth = maxTextWidth),
  )
  val padH = 14f
  val padV = 9f
  val bw = layout.size.width + padH * 2
  val bh = layout.size.height + padV * 2

  val bx = (anchorX - bw * 0.35f).coerceIn(10f, canvasWidth - bw - 10f)
  val by = (anchorY - bh).coerceAtLeast(56f)

  // Bubble shadow
  drawRoundRect(
    color = Color.Black.copy(alpha = 0.32f),
    topLeft = Offset(bx + 2f, by + 3f),
    size = Size(bw, bh),
    cornerRadius = CornerRadius(14f, 14f),
  )
  // Bubble body
  drawRoundRect(
    color = ParchmentWhite,
    topLeft = Offset(bx, by),
    size = Size(bw, bh),
    cornerRadius = CornerRadius(14f, 14f),
  )
  drawRoundRect(
    color = TacticalNight,
    topLeft = Offset(bx, by),
    size = Size(bw, bh),
    cornerRadius = CornerRadius(14f, 14f),
    style = Stroke(width = 2.2f),
  )

  // Pointer tail toward soldier
  val tailTipX = anchorX.coerceIn(bx + 14f, bx + bw - 14f)
  val tail = Path().apply {
    moveTo(tailTipX - 7f, by + bh - 1f)
    lineTo(tailTipX, by + bh + 10f)
    lineTo(tailTipX + 7f, by + bh - 1f)
    close()
  }
  drawPath(tail, color = ParchmentWhite)

  drawText(
    textLayoutResult = layout,
    topLeft = Offset(bx + padH, by + padV),
  )
}
