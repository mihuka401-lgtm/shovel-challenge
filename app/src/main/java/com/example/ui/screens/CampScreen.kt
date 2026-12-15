package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProgress
import com.example.ui.theme.AmberGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KhakiOlive
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.TacticalNight
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceVariant

@Composable
fun CampScreen(
  progress: PlayerProgress,
  onStartCrawl: () -> Unit,
  onOpenShop: () -> Unit,
  onToggleHaptics: (Boolean) -> Unit,
) {
  Scaffold(
    containerColor = TacticalNight,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero Banner with overlapping tactical title card
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(248.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_camp_banner),
          contentDescription = stringResource(R.string.cd_camp_banner),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  TacticalNight.copy(alpha = 0.25f),
                  TacticalNight.copy(alpha = 0.65f),
                  TacticalNight,
                ),
              )
            ),
        )

        // Top Bar inside Hero: Live Badge + Coin Wallet + Haptics Toggle
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = TacticalNight.copy(alpha = 0.8f),
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, RecCrimson.copy(alpha = 0.65f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(RecCrimson),
              )
              Icon(
                imageVector = Icons.Default.Videocam,
                contentDescription = null,
                tint = ParchmentWhite,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(R.string.hud_rec_live),
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentWhite,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              color = TacticalNight.copy(alpha = 0.85f),
              shape = RoundedCornerShape(99.dp),
              border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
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

            Surface(
              color = TacticalNight.copy(alpha = 0.82f),
              shape = CircleShape,
            ) {
              IconButton(
                onClick = { onToggleHaptics(!progress.hapticsEnabled) },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("haptics_toggle"),
              ) {
                Icon(
                  imageVector = Icons.Default.Vibration,
                  contentDescription = stringResource(R.string.cd_haptics_toggle),
                  tint = if (progress.hapticsEnabled) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Title at bottom of hero
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
          Text(
            text = stringResource(R.string.camp_tagline),
            style = MaterialTheme.typography.labelSmall,
            color = AmberGold,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            color = ParchmentWhite,
          )
        }
      }

      Column(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = stringResource(R.string.camp_subtitle),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Stats Bento Grid
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StatCard(
            icon = Icons.Default.EmojiEvents,
            label = stringResource(R.string.stat_best_distance),
            value = "${progress.bestDistanceMeters} м",
            accent = AmberGold,
            modifier = Modifier.weight(1f),
          )
          StatCard(
            icon = Icons.Default.Terrain,
            label = stringResource(R.string.stat_total_meters),
            value = "${progress.totalMetersCrawled} м",
            accent = KhakiOlive,
            modifier = Modifier.weight(1f),
          )
        }

        // Current Loadout & Briefing Card
        Card(
          colors = CardDefaults.cardColors(containerColor = TacticalSurface),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = null,
                tint = AmberGold,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Боевая сводка",
                style = MaterialTheme.typography.titleLarge,
                color = ParchmentWhite,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              LoadoutChip(label = "Скорость", value = "x${"%.2f".format(progress.crawlSpeedMultiplier)}")
              LoadoutChip(label = "Здоровье", value = "${progress.maxHp.toInt()} ХП")
              LoadoutChip(label = "Монеты", value = "x${"%.2f".format(progress.coinMultiplier)}")
            }
            Surface(
              color = TacticalSurfaceVariant,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Совет: тапай по очереди ЛЕВОЙ и ПРАВОЙ для турбо-ползка, жми ПЕРЕКАТ перед колючкой и камнями. Чем дальше доползёшь, тем больше монет дадут!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }

        // Primary Action Buttons
        Button(
          onClick = onStartCrawl,
          colors = ButtonDefaults.buttonColors(
            containerColor = AmberGold,
            contentColor = TacticalNight,
          ),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .testTag("start_crawl_button"),
        ) {
          Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.btn_start_crawl),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
          )
        }

        OutlinedButton(
          onClick = onOpenShop,
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.5.dp, KhakiOlive),
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .navigationBarsPadding()
            .testTag("open_shop_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ShoppingBag,
            contentDescription = null,
            tint = KhakiOlive,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "${stringResource(R.string.btn_open_shop)} (${progress.coins} мон.)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ParchmentWhite,
          )
        }

        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun StatCard(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = TacticalSurface),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = value,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = ParchmentWhite,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun LoadoutChip(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 14.sp,
      color = AmberGold,
    )
  }
}
