package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProgress
import com.example.data.RunSummary
import com.example.game.CrawlGameSimulation
import com.example.game.GameFrameState
import com.example.game.GameHapticEvent
import com.example.game.GamePhase
import com.example.game.GameWorldCanvas
import com.example.ui.theme.AmberGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KhakiOlive
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.StaminaGreen
import com.example.ui.theme.StaminaRed
import com.example.ui.theme.StaminaYellow
import com.example.ui.theme.TacticalNight
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceVariant
import kotlin.math.roundToInt

@Composable
fun GameScreen(
  progress: PlayerProgress,
  onRunFinished: (RunSummary) -> Unit,
  onOpenShop: () -> Unit,
  onExitToCamp: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  var runId by remember { mutableIntStateOf(1) }
  var summary by remember { mutableStateOf<RunSummary?>(null) }

  // Capture progress snapshot at run start so upgrades apply cleanly per run
  val runProgress = remember(runId) { progress }

  val simulation =
    remember(runId) {
      CrawlGameSimulation(
        progress = runProgress,
        onHaptic = { event ->
          if (runProgress.hapticsEnabled) {
            when (event) {
              GameHapticEvent.CRAWL_STROKE ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              GameHapticEvent.COIN_PICKUP ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              GameHapticEvent.DODGE ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              GameHapticEvent.HIT_OBSTACLE,
              GameHapticEvent.COLLAPSE ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
          }
        },
        onRunFinished = { result ->
          summary = result
          onRunFinished(result)
        },
      )
    }

  var frameState by remember(runId) { mutableStateOf(GameFrameState()) }
  var leftHeld by remember { mutableStateOf(false) }
  var rightHeld by remember { mutableStateOf(false) }

  BackHandler {
    if (frameState.phase == GamePhase.PLAYING) {
      simulation.togglePause()
    } else if (frameState.phase == GamePhase.PAUSED) {
      onExitToCamp()
    } else if (frameState.phase == GamePhase.GAME_OVER) {
      onExitToCamp()
    }
  }

  LaunchedEffect(runId) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { frameNanos ->
        val dt =
          if (lastNanos == 0L) 0.016f
          else ((frameNanos - lastNanos) / 1_000_000_000f)
        lastNanos = frameNanos
        frameState = simulation.step(dt, isHoldingCrawl = leftHeld || rightHeld)
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(TacticalNight),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top + Middle: 2D Animated Game Arena + Floating HUD
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        GameWorldCanvas(frame = frameState)

        // Camcorder REC corner frame overlay + Top Tactical HUD
        GameTopHud(
          frame = frameState,
          onPauseClick = { simulation.togglePause() },
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }

      // Bottom Arcade Control Deck
      GameControlDeck(
        frame = frameState,
        leftHeld = leftHeld,
        rightHeld = rightHeld,
        onLeftHoldChange = { held ->
          leftHeld = held
          if (held) simulation.triggerCrawlStroke(isLeft = true)
        },
        onRightHoldChange = { held ->
          rightHeld = held
          if (held) simulation.triggerCrawlStroke(isLeft = false)
        },
        onDodgeClick = { simulation.triggerDodge() },
      )
    }

    // Pause Overlay
    AnimatedVisibility(
      visible = frameState.phase == GamePhase.PAUSED,
      enter = fadeIn() + scaleIn(initialScale = 0.94f),
      exit = fadeOut(),
    ) {
      PauseOverlay(
        distanceMeters = frameState.distanceMeters,
        coinsPreview = frameState.totalCoinsPreview,
        onResume = { simulation.togglePause() },
        onQuit = onExitToCamp,
      )
    }

    // Game Over Overlay
    AnimatedVisibility(
      visible = frameState.phase == GamePhase.GAME_OVER && summary != null,
      enter = fadeIn() + scaleIn(initialScale = 0.92f),
      exit = fadeOut(),
    ) {
      summary?.let { runResult ->
        GameOverOverlay(
          summary = runResult,
          onRetry = {
            summary = null
            leftHeld = false
            rightHeld = false
            runId++
          },
          onOpenShop = onOpenShop,
          onExitToCamp = onExitToCamp,
        )
      }
    }
  }
}

@Composable
private fun GameTopHud(
  frame: GameFrameState,
  onPauseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Blinking REC camcorder badge
      val recBlink = ((frame.elapsedSec * 2.2f).toInt() % 2) == 0
      val secs = frame.elapsedSec.toInt()
      val timeFormatted = "%02d:%02d".format(secs / 60, secs % 60)

      Surface(
        color = TacticalNight.copy(alpha = 0.78f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, RecCrimson.copy(alpha = 0.55f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier
              .size(9.dp)
              .clip(CircleShape)
              .background(if (recBlink) RecCrimson else RecCrimson.copy(alpha = 0.25f)),
          )
          Icon(
            imageVector = Icons.Default.Videocam,
            contentDescription = null,
            tint = ParchmentWhite,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "REC $timeFormatted",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = ParchmentWhite,
          )
        }
      }

      // Distance + Coins Pill
      Surface(
        color = TacticalNight.copy(alpha = 0.82f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "${frame.distanceMeters} м",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = ParchmentWhite,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.MonetizationOn,
              contentDescription = null,
              tint = AmberGold,
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = "+${frame.totalCoinsPreview}",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              color = AmberGold,
            )
          }
        }
      }

      // Pause Button
      Surface(
        color = TacticalNight.copy(alpha = 0.78f),
        shape = CircleShape,
      ) {
        IconButton(
          onClick = onPauseClick,
          modifier = Modifier
            .size(48.dp)
            .testTag("pause_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Pause,
            contentDescription = stringResource(R.string.cd_pause),
            tint = ParchmentWhite,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // HP / Stamina Bar
    val hpFraction = (frame.hp / frame.maxHp).coerceIn(0f, 1f)
    val hpColor =
      when {
        hpFraction > 0.5f -> StaminaGreen
        hpFraction > 0.25f -> StaminaYellow
        else -> StaminaRed
      }
    Surface(
      color = TacticalNight.copy(alpha = 0.78f),
      shape = RoundedCornerShape(12.dp),
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Favorite,
              contentDescription = null,
              tint = hpColor,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(R.string.hud_hp),
              style = MaterialTheme.typography.labelSmall,
              color = ParchmentWhite,
            )
          }
          Text(
            text = "${frame.hp.roundToInt()} / ${frame.maxHp.roundToInt()}",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = hpColor,
          )
        }
        Spacer(modifier = Modifier.height(5.dp))
        LinearProgressIndicator(
          progress = { hpFraction },
          modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(6.dp)),
          color = hpColor,
          trackColor = TacticalSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun GameControlDeck(
  frame: GameFrameState,
  leftHeld: Boolean,
  rightHeld: Boolean,
  onLeftHoldChange: (Boolean) -> Unit,
  onRightHoldChange: (Boolean) -> Unit,
  onDodgeClick: () -> Unit,
) {
  Surface(
    color = TacticalSurface,
    tonalElevation = 6.dp,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Speed & tip row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.ctrl_crawl_hold),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "${"%.1f".format(frame.speedMetersPerSec)} м/с",
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = AmberGold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left Hand Crawl Pad
        CrawlHandPad(
          label = stringResource(R.string.ctrl_crawl_left),
          isHeld = leftHeld,
          isHighlighted = frame.nextExpectedHandIsLeft && frame.phase == GamePhase.PLAYING,
          onHoldChange = onLeftHoldChange,
          modifier = Modifier
            .weight(1f)
            .height(82.dp)
            .testTag("crawl_left_pad"),
        )

        // Center Dodge / Barrel Roll Button
        val dodgeReady = frame.dodgeCooldownRemaining <= 0.05f
        val cooldownProgress =
          1f - (frame.dodgeCooldownRemaining / frame.dodgeCooldownTotal).coerceIn(0f, 1f)
        Button(
          onClick = onDodgeClick,
          enabled = dodgeReady && frame.phase == GamePhase.PLAYING,
          colors = ButtonDefaults.buttonColors(
            containerColor = KhakiOlive,
            contentColor = TacticalNight,
            disabledContainerColor = TacticalSurfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .width(106.dp)
            .height(82.dp)
            .testTag("dodge_button"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
              contentDescription = null,
              modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.ctrl_dodge),
              style = MaterialTheme.typography.labelLarge,
              fontSize = 12.sp,
            )
            Text(
              text =
                if (dodgeReady) stringResource(R.string.ctrl_dodge_ready)
                else "${"%.1f".format(frame.dodgeCooldownRemaining)}с",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
            )
            if (!dodgeReady) {
              Spacer(modifier = Modifier.height(3.dp))
              LinearProgressIndicator(
                progress = { cooldownProgress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(4.dp)
                  .clip(RoundedCornerShape(2.dp)),
                color = AmberGold,
                trackColor = TacticalNight,
              )
            }
          }
        }

        // Right Hand Crawl Pad
        CrawlHandPad(
          label = stringResource(R.string.ctrl_crawl_right),
          isHeld = rightHeld,
          isHighlighted = !frame.nextExpectedHandIsLeft && frame.phase == GamePhase.PLAYING,
          onHoldChange = onRightHoldChange,
          modifier = Modifier
            .weight(1f)
            .height(82.dp)
            .testTag("crawl_right_pad"),
        )
      }
    }
  }
}

@Composable
private fun CrawlHandPad(
  label: String,
  isHeld: Boolean,
  isHighlighted: Boolean,
  onHoldChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg =
    when {
      isHeld -> Brush.verticalGradient(listOf(AmberGold, Color(0xFFD99400)))
      isHighlighted -> Brush.verticalGradient(listOf(Color(0xFF43391B), Color(0xFF2D2716)))
      else -> Brush.verticalGradient(listOf(TacticalSurfaceVariant, Color(0xFF1D2318)))
    }
  val borderColor =
    when {
      isHeld -> ParchmentWhite
      isHighlighted -> AmberGold
      else -> MaterialTheme.colorScheme.outline
    }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(bg)
      .border(width = if (isHighlighted || isHeld) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
      .pointerInput(Unit) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          onHoldChange(true)
          waitForUpOrCancellation()
          onHoldChange(false)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        color = if (isHeld) TacticalNight else ParchmentWhite,
      )
      Text(
        text = if (isHighlighted && !isHeld) "ТАП!" else "ГРЕБИ",
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = if (isHeld) TacticalNight.copy(alpha = 0.8f) else AmberGold,
      )
    }
  }
}

@Composable
private fun PauseOverlay(
  distanceMeters: Int,
  coinsPreview: Int,
  onResume: () -> Unit,
  onQuit: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.72f))
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSurface),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.widthIn(max = 420.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = stringResource(R.string.pause_title),
          style = MaterialTheme.typography.headlineMedium,
          color = ParchmentWhite,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Пройдено $distanceMeters м • Заработано $coinsPreview монет",
          style = MaterialTheme.typography.bodyLarge,
          color = AmberGold,
          textAlign = TextAlign.Center,
        )
        Button(
          onClick = onResume,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("resume_button"),
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.pause_resume), style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onQuit,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("quit_run_button"),
        ) {
          Text(stringResource(R.string.pause_quit), style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun GameOverOverlay(
  summary: RunSummary,
  onRetry: () -> Unit,
  onOpenShop: () -> Unit,
  onExitToCamp: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.78f))
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSurface),
      shape = RoundedCornerShape(26.dp),
      border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.65f)),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 440.dp),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (summary.isNewRecord) {
          Surface(
            color = AmberGold,
            shape = RoundedCornerShape(99.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = TacticalNight,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(R.string.gameover_new_record),
                style = MaterialTheme.typography.labelSmall,
                color = TacticalNight,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
        }

        Text(
          text = stringResource(R.string.gameover_title),
          style = MaterialTheme.typography.headlineMedium,
          color = ParchmentWhite,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "«${summary.finalComment}»",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(16.dp))

        Surface(
          color = TacticalSurfaceVariant,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ResultRow(
              label = stringResource(R.string.gameover_distance),
              value = "${summary.distanceMeters} м",
              valueColor = ParchmentWhite,
            )
            ResultRow(
              label = stringResource(R.string.gameover_distance_coins),
              value = "+${summary.distanceCoins}",
              valueColor = AmberGold,
            )
            ResultRow(
              label = stringResource(R.string.gameover_pickup_coins),
              value = "+${summary.pickupCoins}",
              valueColor = AmberGold,
            )
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            )
            ResultRow(
              label = stringResource(R.string.gameover_total_earned),
              value = "+${summary.totalCoinsEarned}",
              valueColor = AmberGold,
              bold = true,
            )
          }
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = onRetry,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("retry_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.gameover_retry), style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenShop,
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("gameover_shop_button"),
          ) {
            Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.gameover_shop), maxLines = 1)
          }
          OutlinedButton(
            onClick = onExitToCamp,
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("gameover_camp_button"),
          ) {
            Text(stringResource(R.string.gameover_camp), maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun ResultRow(
  label: String,
  value: String,
  valueColor: Color,
  bold: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
      color = if (bold) ParchmentWhite else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = if (bold) 18.sp else 15.sp,
      color = valueColor,
    )
  }
}
