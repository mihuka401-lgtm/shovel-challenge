package com.example.game

import androidx.compose.runtime.Immutable

enum class ObstacleKind(val damage: Float, val widthWorld: Float) {
  MUD_PIT(damage = 13f, widthWorld = 0.085f),
  ROCK(damage = 18f, widthWorld = 0.055f),
  BARBED_COIL(damage = 22f, widthWorld = 0.07f),
  STUMP(damage = 16f, widthWorld = 0.06f),
}

@Immutable
data class WorldObstacle(
  val id: Int,
  val worldX: Float,
  val kind: ObstacleKind,
  val hit: Boolean = false,
)

@Immutable
data class WorldCoin(
  val id: Int,
  val worldX: Float,
  val yBobPhase: Float,
  val value: Int,
  val collected: Boolean = false,
)

@Immutable
data class WorldMedkit(
  val id: Int,
  val worldX: Float,
  val collected: Boolean = false,
)

@Immutable
data class MudParticle(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val alpha: Float,
  val radius: Float,
)

@Immutable
data class FloatingPopup(
  val id: Int,
  val screenX: Float,
  val screenY: Float,
  val text: String,
  val isPositive: Boolean,
  val alpha: Float,
)

enum class PursuerSpeaker {
  COMMENTATOR,
  CAMERAMAN,
}

@Immutable
data class PursuerSpeech(
  val speaker: PursuerSpeaker,
  val text: String,
  val remainingSec: Float,
)

enum class GamePhase {
  PLAYING,
  PAUSED,
  DYING,
  GAME_OVER,
}

enum class GameHapticEvent {
  CRAWL_STROKE,
  COIN_PICKUP,
  DODGE,
  HIT_OBSTACLE,
  COLLAPSE,
}

@Immutable
data class GameFrameState(
  val phase: GamePhase = GamePhase.PLAYING,
  val worldDistance: Float = 0f,
  val distanceMeters: Int = 0,
  val hp: Float = 100f,
  val maxHp: Float = 100f,
  val pickupCoins: Int = 0,
  val distanceCoins: Int = 0,
  val speedMetersPerSec: Float = 0f,
  val playerScreenX: Float = 0.58f,
  val pursuerGap: Float = 0.25f,
  val crawlPhase: Float = 0f,
  val walkPhase: Float = 0f,
  val dodgeTimer: Float = 0f,
  val dodgeCooldownRemaining: Float = 0f,
  val dodgeCooldownTotal: Float = 3.4f,
  val hurtFlashTimer: Float = 0f,
  val dyingTimer: Float = 0f,
  val elapsedSec: Float = 0f,
  val shovelTier: Int = 0,
  val speech: PursuerSpeech? = null,
  val obstacles: List<WorldObstacle> = emptyList(),
  val coins: List<WorldCoin> = emptyList(),
  val medkits: List<WorldMedkit> = emptyList(),
  val particles: List<MudParticle> = emptyList(),
  val popups: List<FloatingPopup> = emptyList(),
  val nextExpectedHandIsLeft: Boolean = true,
) {
  val totalCoinsPreview: Int
    get() = distanceCoins + pickupCoins
}

object PursuerDialogueBank {
  val openingLines =
    listOf(
      "Ну шо, терпила?" to PursuerSpeaker.COMMENTATOR,
      "Камера пошла, ползи давай!" to PursuerSpeaker.CAMERAMAN,
    )

  val closePressureLines =
    listOf(
      "Дальше не улезешь!",
      "Чё встал? Греби активнее!",
      "Щас вплотную снимем!",
      "Ну шо, терпила, всё?",
    )

  val obstacleHitLines =
    listOf(
      "Опа, лицом в грязь!",
      "Снимай, снимай, вошёл в кочку!",
      "Лопата не жмёт, боец?",
      "Ай, красиво пошёл!",
    )

  val fastCrawlLines =
    listOf(
      "Глянь, как гребёт!",
      "Оператор, догоняй, шустрый!",
      "Ничего себе турбо-ползок!",
    )

  val lowHpLines =
    listOf(
      "Всё, сдувается наш герой!",
      "Ещё метр и на монтаж!",
      "Дальше не улезешь, братан!",
      "Подписчики ждут финал!",
    )

  val milestoneLines =
    listOf(
      "О, рекорд позора!",
      "Это на главный канал пойдёт!",
      "Да он марафонец с лопатой!",
      "Контент просто пушка!",
    )

  val ambientLines =
    listOf(
      "Ну шо, терпила?",
      "Оператор, крупный план делай!",
      "Подписчики в шоке!",
      "Ползи-ползи, страна смотрит!",
      "Не сбавляй, свет хороший!",
    )

  val collapseLines =
    listOf(
      "Снято! Вырубай камеру!",
      "Всё, приползли — финал!",
      "Вот это кадр для обложки!",
    )
}
