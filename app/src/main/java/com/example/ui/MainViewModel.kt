package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameProgressRepository
import com.example.data.PlayerProgress
import com.example.data.RunSummary
import com.example.data.UpgradeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = GameProgressRepository(application.applicationContext)

  val progress: StateFlow<PlayerProgress> =
    repository.progressFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = PlayerProgress(),
    )

  private val _lastPurchaseMessage = MutableStateFlow<String?>(null)
  val lastPurchaseMessage: StateFlow<String?> = _lastPurchaseMessage.asStateFlow()

  fun saveRunResult(summary: RunSummary) {
    viewModelScope.launch {
      repository.recordRun(
        distanceMeters = summary.distanceMeters,
        coinsEarned = summary.totalCoinsEarned,
      )
    }
  }

  fun buyUpgrade(type: UpgradeType) {
    viewModelScope.launch {
      val success = repository.purchaseUpgrade(type)
      _lastPurchaseMessage.value =
        if (success) {
          "Улучшено: ${type.title}!"
        } else {
          "Не хватает монет!"
        }
    }
  }

  fun clearPurchaseMessage() {
    _lastPurchaseMessage.value = null
  }

  fun setHapticsEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.toggleHaptics(enabled) }
  }
}
