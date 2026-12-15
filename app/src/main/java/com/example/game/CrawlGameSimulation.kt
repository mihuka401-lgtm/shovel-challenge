package com.example.game

import com.example.data.PlayerProgress
import com.example.data.RunSummary
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class CrawlGameSimulation(
  private val progress: PlayerProgress,
  private val onHaptic: (GameHapticEvent) -> Unit,
  private val onRunFinished: (RunSummary) -> Unit,
) {
  companion object {
    // 1.0 world unit ≈ 12 meters on screen
    private const val METERS_PER_WORLD_UNIT = 14f
  }

  private val rng = Random(System.currentTimeMillis())

  private var phase = GamePhase.PLAYING
  private var worldX = 0f
  private var hp = progress.maxHp
  private val maxHp = progress.maxHp
  private var pickupCoins = 0
  private var elapsedSec = 0f
  private var velocity = 0.09f
  private var burstMomentum = 0f
  private var crawlPhase = 0f
  private var walkPhase = 0f

  private var dodgeTimer = 0f
  private var dodgeCooldown = 0f
  private val dodgeCooldownTotal = progress.dodgeCooldownSec
  private var hurtFlashTimer = 0f
  private var dyingTimer = 0f
  private var staggerTimer = 0f

  private var nextEntityId = 1
  private var nextObstacleSpawnX = 0.95f
  private var nextCoinSpawnX = 0.55f
  private var nextMedkitSpawnX = 2.6f
  private var lastMilestoneMeters = 0

  private var speech: PursuerSpeech? =
    PursuerSpeech(
      speaker = PursuerSpeaker.COMMENTATOR,
      text = "Ну шо, терпила?",
      remainingSec = 2.8f,
    )
  private var nextSpeechTimer = 3.6f
  private var lastLowHpWarned = false

  private val obstacles = mutableListOf<WorldObstacle>()
  private val coins = mutableListOf<WorldCoin>()
  private val medkits = mutableListOf<WorldMedkit>()
  private val particles = mutableListOf<MudParticle>()
  private val popups = mutableListOf<FloatingPopup>()

  private var nextExpectedHandIsLeft = true
  private var lastTapHandIsLeft: Boolean? = null
  private var resultReported = false

  fun togglePause() {
    phase =
      when (phase) {
        GamePhase.PLAYING -> GamePhase.PAUSED
        GamePhase.PAUSED -> GamePhase.PLAYING
        else -> phase
      }
  }

  fun triggerCrawlStroke(isLeft: Boolean) {
    if (phase != GamePhase.PLAYING) return
    val isAlternating = lastTapHandIsLeft == null || lastTapHandIsLeft != isLeft
    lastTapHandIsLeft = isLeft
    nextExpectedHandIsLeft = !isLeft

    val boost = if (isAlternating) 0.145f else 0.085f
    burstMomentum = (burstMomentum + boost * progress.crawlSpeedMultiplier).coerceAtMost(0.46f)
    crawlPhase += if (isAlternating) 0.75f else 0.45f

    spawnMudParticles(count = if (isAlternating) 5 else 2, speedBoost = 1.2f)
    onHaptic(GameHapticEvent.CRAWL_STROKE)
  }

  fun triggerDodge() {
    if (phase != GamePhase.PLAYING) return
    if (dodgeCooldown > 0f || dodgeTimer > 0f) return

    dodgeTimer = 0.65f
    dodgeCooldown = dodgeCooldownTotal
    burstMomentum = (burstMomentum + 0.19f * progress.crawlSpeedMultiplier).coerceAtMost(0.50f)
    addPopup(screenX = 0.58f, screenY = 0.62f, text = "ПЕРЕКАТ!", isPositive = true)
    spawnMudParticles(count = 7, speedBoost = 1.6f)
    onHaptic(GameHapticEvent.DODGE)
  }

  fun step(dtRaw: Float, isHoldingCrawl: Boolean): GameFrameState {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)

    if (phase == GamePhase.PAUSED) {
      return buildFrameState()
    }

    if (phase == GamePhase.DYING) {
      dyingTimer += dt
      walkPhase += dt * 2.5f
      updateParticlesAndPopups(dt)
      speech = speech?.let { if (it.remainingSec > dt) it.copy(remainingSec = it.remainingSec - dt) else null }
      if (dyingTimer >= 1.15f) {
        phase = GamePhase.GAME_OVER
        reportSummaryIfNeeded()
      }
      return buildFrameState()
    }

    if (phase == GamePhase.GAME_OVER) {
      return buildFrameState()
    }

    // PLAYING
    elapsedSec += dt
    if (dodgeTimer > 0f) dodgeTimer = (dodgeTimer - dt).coerceAtLeast(0f)
    if (dodgeCooldown > 0f) dodgeCooldown = (dodgeCooldown - dt).coerceAtLeast(0f)
    if (hurtFlashTimer > 0f) hurtFlashTimer = (hurtFlashTimer - dt).coerceAtLeast(0f)
    if (staggerTimer > 0f) staggerTimer = (staggerTimer - dt).coerceAtLeast(0f)

    // Hold crawl grants steady base pace; tapping builds burstMomentum
    if (isHoldingCrawl) {
      val holdTarget = 0.145f * progress.crawlSpeedMultiplier
      if (burstMomentum < holdTarget) {
        burstMomentum = min(holdTarget, burstMomentum + dt * 0.45f)
      }
    }

    val baseCrawl = 0.078f * progress.crawlSpeedMultiplier
    val targetVelocity =
      if (staggerTimer > 0f) {
        baseCrawl * 0.45f
      } else {
        baseCrawl + burstMomentum
      }

    velocity += (targetVelocity - velocity) * min(1f, dt * 8f)
    burstMomentum = max(0f, burstMomentum - dt * 0.34f)

    val deltaWorld = velocity * dt
    worldX += deltaWorld
    crawlPhase += deltaWorld * 22f
    walkPhase += dt * (4.4f + velocity * 7f)

    if (isHoldingCrawl && rng.nextFloat() < dt * 11f) {
      spawnMudParticles(count = 1, speedBoost = 0.8f)
    }

    val currentMeters = floor(worldX * METERS_PER_WORLD_UNIT).toInt()
    // Pursuer gap shrinks if player slows down, grows if player crawls fast
    val normalizedSpeedRatio = (velocity / (0.28f * progress.crawlSpeedMultiplier)).coerceIn(0f, 1.3f)
    val pursuerGap = (0.11f + normalizedSpeedRatio * 0.21f).coerceIn(0.10f, 0.35f)
    val playerScreenX = (0.48f + normalizedSpeedRatio * 0.14f).coerceIn(0.48f, 0.65f)

    // Spawn & cull world objects
    spawnAheadObjects()
    updateCoinsAndMedkits(dt, playerScreenX)
    updateObstacles(playerScreenX)
    updateParticlesAndPopups(dt)

    // Passive stamina/HP drain: scales gently with distance so runs intensify
    val distanceEscalation = 1f + (currentMeters / 120f).coerceAtMost(1.8f)
    val pressureDrain = if (pursuerGap < 0.145f) 4.2f else 0f
    val baseDrain = 4.9f * distanceEscalation * (1f - progress.damageReduction)
    val totalDrain = (baseDrain + pressureDrain * (1f - progress.damageReduction * 0.5f)) * dt
    hp = (hp - totalDrain).coerceAtLeast(0f)

    // Speech reactions
    updateSpeech(dt, currentMeters, pursuerGap, normalizedSpeedRatio)

    if (hp <= 0f) {
      hp = 0f
      phase = GamePhase.DYING
      dyingTimer = 0f
      val (line, speaker) = PursuerDialogueBank.collapseLines.random(rng) to PursuerSpeaker.CAMERAMAN
      speech = PursuerSpeech(speaker, line, 3.0f)
      onHaptic(GameHapticEvent.COLLAPSE)
    }

    return buildFrameState(
      playerScreenX = playerScreenX,
      pursuerGap = pursuerGap,
    )
  }

  private fun spawnAheadObjects() {
    val horizonX = worldX + 1.4f
    val currentMeters = floor(worldX * METERS_PER_WORLD_UNIT).toInt()

    while (nextObstacleSpawnX < horizonX) {
      val kind =
        when (rng.nextInt(100)) {
          in 0..29 -> ObstacleKind.MUD_PIT
          in 30..57 -> ObstacleKind.ROCK
          in 58..82 -> ObstacleKind.BARBED_COIL
          else -> ObstacleKind.STUMP
        }
      obstacles += WorldObstacle(id = nextEntityId++, worldX = nextObstacleSpawnX, kind = kind)
      val minGap = (0.58f - (currentMeters / 450f)).coerceIn(0.32f, 0.58f)
      val maxGap = (0.95f - (currentMeters / 450f)).coerceIn(0.55f, 0.95f)
      nextObstacleSpawnX += minGap + rng.nextFloat() * (maxGap - minGap)
    }

    while (nextCoinSpawnX < horizonX) {
      val clusterCount = if (rng.nextFloat() < 0.45f) 3 else 1
      val coinValue = (3 * progress.coinMultiplier).toInt().coerceAtLeast(3)
      for (i in 0 until clusterCount) {
        coins +=
          WorldCoin(
            id = nextEntityId++,
            worldX = nextCoinSpawnX + i * 0.065f,
            yBobPhase = rng.nextFloat() * 6.28f,
            value = coinValue,
          )
      }
      nextCoinSpawnX += 0.36f + rng.nextFloat() * 0.32f
    }

    while (nextMedkitSpawnX < horizonX) {
      medkits += WorldMedkit(id = nextEntityId++, worldX = nextMedkitSpawnX)
      nextMedkitSpawnX += 2.3f + rng.nextFloat() * 1.4f
    }

    val cullX = worldX - 0.8f
    obstacles.removeAll { it.worldX < cullX }
    coins.removeAll { it.worldX < cullX || it.collected }
    medkits.removeAll { it.worldX < cullX || it.collected }
  }

  private fun updateCoinsAndMedkits(dt: Float, playerScreenX: Float) {
    val magnetRange = progress.magnetRadiusWorld
    for (i in coins.indices) {
      val coin = coins[i]
      if (coin.collected) continue
      val diff = coin.worldX - worldX
      if (abs(diff) <= 0.055f) {
        coins[i] = coin.copy(collected = true)
        pickupCoins += coin.value
        addPopup(playerScreenX, 0.64f, "+${coin.value}", isPositive = true)
        onHaptic(GameHapticEvent.COIN_PICKUP)
      } else if (abs(diff) <= magnetRange) {
        val pullDir = if (diff > 0f) -1f else 1f
        coins[i] = coin.copy(worldX = coin.worldX + pullDir * dt * 0.42f)
      }
    }

    for (i in medkits.indices) {
      val kit = medkits[i]
      if (kit.collected) continue
      if (abs(kit.worldX - worldX) <= 0.06f) {
        medkits[i] = kit.copy(collected = true)
        val heal = 22f
        hp = (hp + heal).coerceAtMost(maxHp)
        addPopup(playerScreenX, 0.60f, "+${heal.toInt()} ХП", isPositive = true)
        onHaptic(GameHapticEvent.COIN_PICKUP)
      }
    }
  }

  private fun updateObstacles(playerScreenX: Float) {
    val isDodging = dodgeTimer > 0.05f
    for (i in obstacles.indices) {
      val obs = obstacles[i]
      if (obs.hit) continue
      val hitRadius = obs.kind.widthWorld * 0.52f
      if (abs(obs.worldX - worldX) <= hitRadius) {
        if (isDodging) {
          obstacles[i] = obs.copy(hit = true)
          val bonus = (2 * progress.coinMultiplier).toInt().coerceAtLeast(2)
          pickupCoins += bonus
          addPopup(playerScreenX, 0.58f, "+$bonus УВОРОТ", isPositive = true)
        } else {
          obstacles[i] = obs.copy(hit = true)
          val dmg = obs.kind.damage * (1f - progress.damageReduction)
          hp = (hp - dmg).coerceAtLeast(0f)
          hurtFlashTimer = 0.35f
          staggerTimer = 0.42f
          burstMomentum *= 0.25f
          addPopup(playerScreenX, 0.61f, "-${dmg.toInt()} ХП", isPositive = false)
          spawnMudParticles(count = 9, speedBoost = 1.8f)
          onHaptic(GameHapticEvent.HIT_OBSTACLE)

          if (hp > 0f) {
            speech =
              PursuerSpeech(
                speaker = if (rng.nextBoolean()) PursuerSpeaker.COMMENTATOR else PursuerSpeaker.CAMERAMAN,
                text = PursuerDialogueBank.obstacleHitLines.random(rng),
                remainingSec = 2.4f,
              )
            nextSpeechTimer = 3.2f
          }
        }
      }
    }
  }

  private fun updateSpeech(
    dt: Float,
    currentMeters: Int,
    pursuerGap: Float,
    speedRatio: Float,
  ) {
    speech =
      speech?.let { current ->
        if (current.remainingSec > dt) current.copy(remainingSec = current.remainingSec - dt)
        else null
      }

    // Distance milestone trigger
    if (currentMeters >= lastMilestoneMeters + 35 && currentMeters > 0) {
      lastMilestoneMeters = (currentMeters / 35) * 35
      speech =
        PursuerSpeech(
          speaker = PursuerSpeaker.CAMERAMAN,
          text = PursuerDialogueBank.milestoneLines.random(rng),
          remainingSec = 2.5f,
        )
      nextSpeechTimer = 3.4f
      return
    }

    // Low HP trigger
    if (!lastLowHpWarned && hp / maxHp < 0.28f) {
      lastLowHpWarned = true
      speech =
        PursuerSpeech(
          speaker = PursuerSpeaker.COMMENTATOR,
          text = PursuerDialogueBank.lowHpLines.random(rng),
          remainingSec = 2.7f,
        )
      nextSpeechTimer = 3.2f
      return
    }

    nextSpeechTimer -= dt
    if (nextSpeechTimer <= 0f && speech == null) {
      val (text, speaker) =
        when {
          pursuerGap < 0.145f ->
            PursuerDialogueBank.closePressureLines.random(rng) to PursuerSpeaker.COMMENTATOR
          speedRatio > 0.92f ->
            PursuerDialogueBank.fastCrawlLines.random(rng) to PursuerSpeaker.CAMERAMAN
          hp / maxHp < 0.35f ->
            PursuerDialogueBank.lowHpLines.random(rng) to PursuerSpeaker.COMMENTATOR
          else ->
            PursuerDialogueBank.ambientLines.random(rng) to
              if (rng.nextBoolean()) PursuerSpeaker.COMMENTATOR else PursuerSpeaker.CAMERAMAN
        }
      speech = PursuerSpeech(speaker = speaker, text = text, remainingSec = 2.5f)
      nextSpeechTimer = 3.2f + rng.nextFloat() * 1.6f
    }
  }

  private fun spawnMudParticles(count: Int, speedBoost: Float) {
    repeat(count) {
      particles +=
        MudParticle(
          x = 0.54f + (rng.nextFloat() - 0.5f) * 0.05f,
          y = 0.72f + (rng.nextFloat() - 0.5f) * 0.02f,
          vx = -(0.12f + rng.nextFloat() * 0.22f) * speedBoost,
          vy = -(0.15f + rng.nextFloat() * 0.25f) * speedBoost,
          alpha = 1f,
          radius = 3f + rng.nextFloat() * 4f,
        )
    }
  }

  private fun addPopup(screenX: Float, screenY: Float, text: String, isPositive: Boolean) {
    popups +=
      FloatingPopup(
        id = nextEntityId++,
        screenX = screenX + (rng.nextFloat() - 0.5f) * 0.04f,
        screenY = screenY,
        text = text,
        isPositive = isPositive,
        alpha = 1f,
      )
  }

  private fun updateParticlesAndPopups(dt: Float) {
    val updatedParticles = mutableListOf<MudParticle>()
    for (p in particles) {
      val nextAlpha = p.alpha - dt * 1.8f
      if (nextAlpha > 0.05f) {
        updatedParticles +=
          p.copy(
            x = p.x + p.vx * dt,
            y = p.y + p.vy * dt,
            vy = p.vy + 0.75f * dt,
            alpha = nextAlpha,
          )
      }
    }
    particles.clear()
    particles.addAll(updatedParticles)

    val updatedPopups = mutableListOf<FloatingPopup>()
    for (pop in popups) {
      val nextAlpha = pop.alpha - dt * 1.15f
      if (nextAlpha > 0.05f) {
        updatedPopups +=
          pop.copy(
            screenY = pop.screenY - dt * 0.11f,
            alpha = nextAlpha,
          )
      }
    }
    popups.clear()
    popups.addAll(updatedPopups)
  }

  private fun reportSummaryIfNeeded() {
    if (resultReported) return
    resultReported = true
    val distanceMeters = floor(worldX * METERS_PER_WORLD_UNIT).toInt()
    val distanceCoins = floor(distanceMeters * 1.35f * progress.coinMultiplier).toInt()
    val totalCoins = distanceCoins + pickupCoins
    onRunFinished(
      RunSummary(
        distanceMeters = distanceMeters,
        distanceCoins = distanceCoins,
        pickupCoins = pickupCoins,
        totalCoinsEarned = totalCoins,
        isNewRecord = distanceMeters > progress.bestDistanceMeters && distanceMeters > 0,
        durationSec = elapsedSec.toInt().coerceAtLeast(1),
        finalComment = speech?.text ?: "Снято! В архив!",
      )
    )
  }

  private fun buildFrameState(
    playerScreenX: Float = 0.56f,
    pursuerGap: Float = 0.22f,
  ): GameFrameState {
    val meters = floor(worldX * METERS_PER_WORLD_UNIT).toInt()
    val distanceCoins = floor(meters * 1.35f * progress.coinMultiplier).toInt()
    return GameFrameState(
      phase = phase,
      worldDistance = worldX,
      distanceMeters = meters,
      hp = hp,
      maxHp = maxHp,
      pickupCoins = pickupCoins,
      distanceCoins = distanceCoins,
      speedMetersPerSec = velocity * METERS_PER_WORLD_UNIT,
      playerScreenX = playerScreenX,
      pursuerGap = pursuerGap,
      crawlPhase = crawlPhase,
      walkPhase = walkPhase,
      dodgeTimer = dodgeTimer,
      dodgeCooldownRemaining = dodgeCooldown,
      dodgeCooldownTotal = dodgeCooldownTotal,
      hurtFlashTimer = hurtFlashTimer,
      dyingTimer = dyingTimer,
      elapsedSec = elapsedSec,
      shovelTier = progress.shovelTier,
      speech = speech,
      obstacles = obstacles.toList(),
      coins = coins.toList(),
      medkits = medkits.toList(),
      particles = particles.toList(),
      popups = popups.toList(),
      nextExpectedHandIsLeft = nextExpectedHandIsLeft,
    )
  }
}
