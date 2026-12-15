package com.example.data

import kotlin.math.pow
import kotlin.math.roundToInt

enum class UpgradeType(
  val title: String,
  val subtitle: String,
  val maxLevel: Int,
  val baseCost: Int,
  val costGrowth: Double,
) {
  CRAWL_SPEED(
    title = "Скорость ползка",
    subtitle = "Мощнее гребки руками и выше базовая скорость",
    maxLevel = 10,
    baseCost = 25,
    costGrowth = 1.55,
  ),
  STAMINA_HP(
    title = "Живучесть",
    subtitle = "Больше здоровья и запас сил на дальний ползок",
    maxLevel = 10,
    baseCost = 30,
    costGrowth = 1.55,
  ),
  SHOVEL_PADDING(
    title = "Упор под лопату",
    subtitle = "Мягкая прокладка на спину — меньше урон и усталость",
    maxLevel = 10,
    baseCost = 35,
    costGrowth = 1.6,
  ),
  COIN_MULTIPLIER(
    title = "Хайп на стриме",
    subtitle = "Больше монет за каждый метр и найденные монетки",
    maxLevel = 10,
    baseCost = 40,
    costGrowth = 1.65,
  ),
  DODGE_AGILITY(
    title = "Рывок-перекат",
    subtitle = "Быстрее откат переката через ямы и колючку",
    maxLevel = 8,
    baseCost = 45,
    costGrowth = 1.65,
  ),
  COIN_MAGNET(
    title = "Магнит для монет",
    subtitle = "Притягивает лежащие в грязи монеты издалека",
    maxLevel = 8,
    baseCost = 50,
    costGrowth = 1.7,
  );

  fun costForNextLevel(currentLevel: Int): Int? {
    if (currentLevel >= maxLevel) return null
    val raw = baseCost * costGrowth.pow(currentLevel.toDouble())
    return (raw / 5.0).roundToInt().coerceAtLeast(1) * 5
  }
}

data class PlayerProgress(
  val coins: Int = 0,
  val bestDistanceMeters: Int = 0,
  val totalMetersCrawled: Int = 0,
  val totalRuns: Int = 0,
  val hapticsEnabled: Boolean = true,
  val upgradeLevels: Map<UpgradeType, Int> = UpgradeType.entries.associateWith { 0 },
) {
  fun levelOf(type: UpgradeType): Int = upgradeLevels[type] ?: 0

  val crawlSpeedMultiplier: Float
    get() = 1f + levelOf(UpgradeType.CRAWL_SPEED) * 0.16f

  val maxHp: Float
    get() = 100f + levelOf(UpgradeType.STAMINA_HP) * 28f

  val damageReduction: Float
    get() = (levelOf(UpgradeType.SHOVEL_PADDING) * 0.065f).coerceAtMost(0.65f)

  val coinMultiplier: Float
    get() = 1f + levelOf(UpgradeType.COIN_MULTIPLIER) * 0.25f

  val dodgeCooldownSec: Float
    get() = (3.4f - levelOf(UpgradeType.DODGE_AGILITY) * 0.28f).coerceAtLeast(1.1f)

  val magnetRadiusWorld: Float
    get() = 0.06f + levelOf(UpgradeType.COIN_MAGNET) * 0.045f

  val shovelTier: Int
    get() =
      when {
        levelOf(UpgradeType.SHOVEL_PADDING) >= 8 -> 3
        levelOf(UpgradeType.SHOVEL_PADDING) >= 4 -> 2
        levelOf(UpgradeType.SHOVEL_PADDING) >= 1 -> 1
        else -> 0
      }

  fun statSummary(type: UpgradeType): String {
    val lvl = levelOf(type)
    return when (type) {
      UpgradeType.CRAWL_SPEED -> "Скорость x${"%.2f".format(1f + lvl * 0.16f)}"
      UpgradeType.STAMINA_HP -> "${(100 + lvl * 28)} ХП"
      UpgradeType.SHOVEL_PADDING -> "Броня -${(lvl * 6.5f).roundToInt()}% урона"
      UpgradeType.COIN_MULTIPLIER -> "Доход x${"%.2f".format(1f + lvl * 0.25f)}"
      UpgradeType.DODGE_AGILITY -> "Откат ${"%.1f".format((3.4f - lvl * 0.28f).coerceAtLeast(1.1f))}с"
      UpgradeType.COIN_MAGNET -> "Радиус +${lvl * 45}%"
    }
  }
}

data class RunSummary(
  val distanceMeters: Int,
  val distanceCoins: Int,
  val pickupCoins: Int,
  val totalCoinsEarned: Int,
  val isNewRecord: Boolean,
  val durationSec: Int,
  val finalComment: String,
)
