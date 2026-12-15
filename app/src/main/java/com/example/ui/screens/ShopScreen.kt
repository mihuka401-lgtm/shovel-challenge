package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProgress
import com.example.data.UpgradeType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KhakiOlive
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.TacticalNight
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceVariant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
  progress: PlayerProgress,
  purchaseMessage: String?,
  onClearMessage: () -> Unit,
  onBuyUpgrade: (UpgradeType) -> Unit,
  onBack: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(purchaseMessage) {
    if (purchaseMessage != null) {
      snackbarHostState.showSnackbar(purchaseMessage)
      onClearMessage()
    }
  }

  Scaffold(
    containerColor = TacticalNight,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = TacticalSurface,
          titleContentColor = ParchmentWhite,
        ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .size(48.dp)
              .testTag("shop_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = ParchmentWhite,
            )
          }
        },
        title = {
          Text(
            text = stringResource(R.string.shop_title),
            style = MaterialTheme.typography.titleLarge,
          )
        },
        actions = {
          Surface(
            color = TacticalNight,
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
            modifier = Modifier.padding(end = 12.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = null,
                tint = AmberGold,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = progress.coins.toString(),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = AmberGold,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 620.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Text(
            text = stringResource(R.string.shop_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }

        items(UpgradeType.entries, key = { it.name }) { upgrade ->
          UpgradeCard(
            upgrade = upgrade,
            level = progress.levelOf(upgrade),
            statSummary = progress.statSummary(upgrade),
            playerCoins = progress.coins,
            onBuy = { onBuyUpgrade(upgrade) },
          )
        }
      }
    }
  }
}

@Composable
private fun UpgradeCard(
  upgrade: UpgradeType,
  level: Int,
  statSummary: String,
  playerCoins: Int,
  onBuy: () -> Unit,
) {
  val nextCost = upgrade.costForNextLevel(level)
  val canAfford = nextCost != null && playerCoins >= nextCost
  val icon: ImageVector =
    when (upgrade) {
      UpgradeType.CRAWL_SPEED -> Icons.Default.Speed
      UpgradeType.STAMINA_HP -> Icons.Default.Favorite
      UpgradeType.SHOVEL_PADDING -> Icons.Default.Shield
      UpgradeType.COIN_MULTIPLIER -> Icons.Default.AttachMoney
      UpgradeType.DODGE_AGILITY -> Icons.AutoMirrored.Filled.DirectionsRun
      UpgradeType.COIN_MAGNET -> Icons.Default.Bolt
    }

  Card(
    colors = CardDefaults.cardColors(containerColor = TacticalSurface),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (canAfford) AmberGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = TacticalSurfaceVariant,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = AmberGold,
              modifier = Modifier.size(26.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = upgrade.title,
              style = MaterialTheme.typography.titleLarge,
              color = ParchmentWhite,
            )
            Text(
              text = "Ур. $level/${upgrade.maxLevel}",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = KhakiOlive,
            )
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = upgrade.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      LinearProgressIndicator(
        progress = { (level.toFloat() / upgrade.maxLevel.toFloat()).coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = AmberGold,
        trackColor = TacticalSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = statSummary,
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = KhakiOlive,
        )

        Button(
          onClick = onBuy,
          enabled = canAfford,
          colors = ButtonDefaults.buttonColors(
            containerColor = AmberGold,
            contentColor = TacticalNight,
            disabledContainerColor = TacticalSurfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("buy_${upgrade.name.lowercase()}"),
        ) {
          if (nextCost == null) {
            Text(
              text = stringResource(R.string.shop_maxed),
              style = MaterialTheme.typography.labelLarge,
            )
          } else {
            Icon(
              imageVector = Icons.Default.MonetizationOn,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
              text = "$nextCost",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
