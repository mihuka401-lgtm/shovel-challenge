package com.example

import com.example.data.PlayerProgress
import com.example.data.RunSummary
import com.example.data.UpgradeType
import com.example.game.CrawlGameSimulation
import com.example.game.GamePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrawlSimulationTest {

  @Test
  fun crawlingAdvancesDistanceAndEventuallyEndsWithCoins() {
    var finishedSummary: RunSummary? = null
    val sim =
      CrawlGameSimulation(
        progress = PlayerProgress(),
        onHaptic = {},
        onRunFinished = { finishedSummary = it },
      )

    var lastFrame = sim.step(0.016f, isHoldingCrawl = false)
    var stepCount = 0
    while (lastFrame.phase != GamePhase.GAME_OVER && stepCount < 2500) {
      if (stepCount % 6 == 0) {
        sim.triggerCrawlStroke(isLeft = (stepCount / 6) % 2 == 0)
      }
      lastFrame = sim.step(0.05f, isHoldingCrawl = true)
      stepCount++
    }

    assertEquals(GamePhase.GAME_OVER, lastFrame.phase)
    assertNotNull(finishedSummary)
    assertTrue("Expected positive distance", finishedSummary!!.distanceMeters > 10)
    assertTrue("Expected positive coins earned", finishedSummary!!.totalCoinsEarned > 10)
  }

  @Test
  fun upgradesIncreaseSpeedHpAndCoinMultiplier() {
    val base = PlayerProgress()
    val upgraded =
      PlayerProgress(
        upgradeLevels =
          mapOf(
            UpgradeType.CRAWL_SPEED to 5,
            UpgradeType.STAMINA_HP to 5,
            UpgradeType.COIN_MULTIPLIER to 4,
          )
      )

    assertTrue(upgraded.crawlSpeedMultiplier > base.crawlSpeedMultiplier)
    assertTrue(upgraded.maxHp > base.maxHp)
    assertTrue(upgraded.coinMultiplier > base.coinMultiplier)
  }
}
