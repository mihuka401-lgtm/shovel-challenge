package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.screens.CampScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.PolzkomTheme

private const val ROUTE_CAMP = "camp"
private const val ROUTE_GAME = "game"
private const val ROUTE_SHOP = "shop"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PolzkomTheme {
        PolzkomNavApp()
      }
    }
  }
}

@Composable
fun PolzkomNavApp(viewModel: MainViewModel = viewModel()) {
  val navController = rememberNavController()
  val progress by viewModel.progress.collectAsStateWithLifecycle()
  val purchaseMessage by viewModel.lastPurchaseMessage.collectAsStateWithLifecycle()

  NavHost(
    navController = navController,
    startDestination = ROUTE_CAMP,
  ) {
    composable(ROUTE_CAMP) {
      CampScreen(
        progress = progress,
        onStartCrawl = { navController.navigate(ROUTE_GAME) },
        onOpenShop = { navController.navigate(ROUTE_SHOP) },
        onToggleHaptics = { enabled -> viewModel.setHapticsEnabled(enabled) },
      )
    }

    composable(ROUTE_GAME) {
      GameScreen(
        progress = progress,
        onRunFinished = { summary -> viewModel.saveRunResult(summary) },
        onOpenShop = {
          navController.navigate(ROUTE_SHOP) {
            popUpTo(ROUTE_CAMP)
          }
        },
        onExitToCamp = {
          navController.popBackStack(ROUTE_CAMP, inclusive = false)
        },
      )
    }

    composable(ROUTE_SHOP) {
      ShopScreen(
        progress = progress,
        purchaseMessage = purchaseMessage,
        onClearMessage = { viewModel.clearPurchaseMessage() },
        onBuyUpgrade = { type -> viewModel.buyUpgrade(type) },
        onBack = { navController.popBackStack() },
      )
    }
  }
}
