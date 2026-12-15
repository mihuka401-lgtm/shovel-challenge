package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "polzkom_save")

class GameProgressRepository(private val context: Context) {

  private object Keys {
    val COINS = intPreferencesKey("coins")
    val BEST_DISTANCE = intPreferencesKey("best_distance")
    val TOTAL_METERS = intPreferencesKey("total_meters")
    val TOTAL_RUNS = intPreferencesKey("total_runs")
    val HAPTICS = booleanPreferencesKey("haptics_enabled")

    fun upgradeKey(type: UpgradeType) = intPreferencesKey("upgrade_${type.name.lowercase()}")
  }

  val progressFlow: Flow<PlayerProgress> =
    context.dataStore.data.map { prefs ->
      val levels =
        UpgradeType.entries.associateWith { type ->
          (prefs[Keys.upgradeKey(type)] ?: 0).coerceIn(0, type.maxLevel)
        }
      PlayerProgress(
        coins = (prefs[Keys.COINS] ?: 0).coerceAtLeast(0),
        bestDistanceMeters = (prefs[Keys.BEST_DISTANCE] ?: 0).coerceAtLeast(0),
        totalMetersCrawled = (prefs[Keys.TOTAL_METERS] ?: 0).coerceAtLeast(0),
        totalRuns = (prefs[Keys.TOTAL_RUNS] ?: 0).coerceAtLeast(0),
        hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
        upgradeLevels = levels,
      )
    }

  suspend fun recordRun(distanceMeters: Int, coinsEarned: Int) {
    context.dataStore.edit { prefs ->
      val currentCoins = prefs[Keys.COINS] ?: 0
      val currentBest = prefs[Keys.BEST_DISTANCE] ?: 0
      val currentTotalMeters = prefs[Keys.TOTAL_METERS] ?: 0
      val currentRuns = prefs[Keys.TOTAL_RUNS] ?: 0

      prefs[Keys.COINS] = currentCoins + coinsEarned.coerceAtLeast(0)
      if (distanceMeters > currentBest) {
        prefs[Keys.BEST_DISTANCE] = distanceMeters
      }
      prefs[Keys.TOTAL_METERS] = currentTotalMeters + distanceMeters.coerceAtLeast(0)
      prefs[Keys.TOTAL_RUNS] = currentRuns + 1
    }
  }

  suspend fun purchaseUpgrade(type: UpgradeType): Boolean {
    var purchased = false
    context.dataStore.edit { prefs ->
      val currentLevel = (prefs[Keys.upgradeKey(type)] ?: 0).coerceIn(0, type.maxLevel)
      val cost = type.costForNextLevel(currentLevel) ?: return@edit
      val currentCoins = prefs[Keys.COINS] ?: 0
      if (currentCoins >= cost) {
        prefs[Keys.COINS] = currentCoins - cost
        prefs[Keys.upgradeKey(type)] = currentLevel + 1
        purchased = true
      }
    }
    return purchased
  }

  suspend fun toggleHaptics(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.HAPTICS] = enabled }
  }
}
