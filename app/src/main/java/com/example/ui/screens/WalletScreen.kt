package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobLoadState
import com.example.ads.AdMobRewardedManager
import com.example.data.TxMethod
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.formatPkr
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.purpleFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaBorderGlow
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardElevated
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

private enum class WalletSection(val label: String) {
  DEPOSIT("DEPOSIT"),
  WITHDRAW("WITHDRAW"),
  CONVERT("CONVERT"),
}

@Composable
fun WalletScreen(
  profileState: UiState<UserProfile?>,
  transactionsState: UiState<List<WalletTransaction>>,
  busy: Boolean,
  onOpenHistory: () -> Unit,
  onAdMobRewardEarned: () -> Unit = {},
  onSubmitWithdraw: (Long, Long, TxMethod, String, String, () -> Unit) -> Unit,
  onConvertWinnings: (Long, () -> Unit) -> Unit,
) {
  val profile = (profileState as? UiState.Success)?.data
  val totalBalance = profile?.pkrBalance ?: 0L
  val winningBalance = profile?.effectiveWinningPkr ?: 0L
  val depositBalance = profile?.effectiveDepositPkr ?: 0L

  var section by remember { mutableStateOf(WalletSection.DEPOSIT) }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize().background(PureBlack),
  ) {
    // Hero Balance Card
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.linearGradient(listOf(DeepVioletContainer, ArenaCard, PureBlack)),
          )
          .border(
            1.5.dp,
            Brush.horizontalGradient(listOf(ElectricPurple, ArenaBorderGlow, MagentaAccent)),
            RoundedCornerShape(24.dp),
          )
          .padding(20.dp),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("TOTAL WALLET BALANCE", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = formatPkr(totalBalance),
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = TrophyGold,
            maxLines = 1,
          )
          Spacer(Modifier.height(16.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            WalletMiniCard(
              label = "Deposit",
              value = formatPkr(depositBalance),
              valueColor = TextPrimary,
              modifier = Modifier.weight(1f),
            )
            WalletMiniCard(
              label = "Winning",
              value = formatPkr(winningBalance),
              valueColor = TrophyGold,
              modifier = Modifier.weight(1f),
            )
            WalletMiniCard(
              label = "Rate",
              value = "1 = 1 PKR",
              valueColor = CyberBlue,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Policy Notice Banner
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArenaCard,
        border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(12.dp),
        ) {
          Icon(Icons.Rounded.Info, contentDescription = null, tint = CyberBlue, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Min withdraw Rs. 100. Winnings convert cleanly to deposit PKR for match entries.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }
    }

    // 2-row action tabs matching reference layout without clipped text
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          ActionTabPill(
            label = "DEPOSIT",
            selected = section == WalletSection.DEPOSIT,
            onClick = { section = WalletSection.DEPOSIT },
            modifier = Modifier.weight(1f).height(50.dp).testTag("wallet_tab_deposit"),
          )
          ActionTabPill(
            label = "WITHDRAW",
            selected = section == WalletSection.WITHDRAW,
            onClick = { section = WalletSection.WITHDRAW },
            modifier = Modifier.weight(1f).height(50.dp).testTag("wallet_tab_withdraw"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          ActionTabPill(
            label = "HISTORY",
            selected = false,
            onClick = onOpenHistory,
            modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_tab_history"),
          )
          ActionTabPill(
            label = "CONVERT",
            selected = section == WalletSection.CONVERT,
            onClick = { section = WalletSection.CONVERT },
            modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_tab_convert"),
          )
        }
      }
    }

    // Active Section Card
    item {
      when (section) {
        WalletSection.DEPOSIT -> WatchAdsEarnCard(
          busy = busy,
          onRewardEarned = onAdMobRewardEarned,
        )
        WalletSection.WITHDRAW -> WithdrawOptionsCard(
          totalBalance = totalBalance,
          busy = busy,
          onSubmitWithdraw = onSubmitWithdraw,
        )
        WalletSection.CONVERT -> ConvertWinningsCard(
          winningBalance = winningBalance,
          busy = busy,
          onConvert = onConvertWinnings,
        )
      }
    }

    // Recent Transactions Preview
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Recent Activity", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Surface(
          onClick = onOpenHistory,
          shape = RoundedCornerShape(50),
          color = ArenaCard,
          border = BorderStroke(1.dp, ArenaBorder),
          modifier = Modifier.testTag("wallet_see_all_history"),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("View All", style = MaterialTheme.typography.labelSmall, color = NeonVioletBright)
          }
        }
      }
    }

    val recent = (transactionsState as? UiState.Success)?.data?.take(3).orEmpty()
    if (recent.isNotEmpty()) {
      items(recent, key = { it.id }) { tx ->
        LedgerItemCard(tx = tx)
      }
    } else {
      item {
        Text(
          text = "Your ad earnings, withdrawals, and match entries will appear here in real time.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    }
  }
}

@Composable
private fun WalletMiniCard(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(ArenaCardElevated.copy(alpha = 0.85f))
      .border(1.dp, ArenaBorder, RoundedCornerShape(14.dp))
      .padding(horizontal = 8.dp, vertical = 10.dp),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ActionTabPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(
        if (selected) Brush.horizontalGradient(listOf(ElectricPurple, MagentaAccent))
        else Brush.horizontalGradient(listOf(ArenaCard, ArenaCard)),
      )
      .border(1.dp, if (selected) NeonVioletBright else ArenaBorder, RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
      color = if (selected) TextPrimary else TextSecondary,
      maxLines = 1,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun WatchAdsEarnCard(
  busy: Boolean,
  onRewardEarned: () -> Unit,
) {
  val context = LocalContext.current
  val adState by AdMobRewardedManager.state.collectAsStateWithLifecycle()
  var inlineError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(adState) {
    if (AdMobRewardedManager.isConfigured) {
      when (adState) {
        AdMobLoadState.Idle -> AdMobRewardedManager.loadRewardedAd(context)
        AdMobLoadState.NotConfigured -> AdMobRewardedManager.initializeIfConfigured(context)
        else -> Unit
      }
    }
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.75f)),
    modifier = Modifier.fillMaxWidth().testTag("wallet_watch_ads_card"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(68.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(Brush.linearGradient(listOf(ElectricPurple, MagentaAccent)))
          .border(1.5.dp, NeonVioletBright.copy(alpha = 0.8f), RoundedCornerShape(20.dp)),
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayCircleFilled,
          contentDescription = null,
          tint = TextPrimary,
          modifier = Modifier.size(38.dp),
        )
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          shape = RoundedCornerShape(50),
          color = DeepVioletContainer,
          border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.65f)),
        ) {
          Text(
            text = "GOOGLE ADMOB ONLY",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = NeonVioletBright,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = "WATCH AD & EARN 1 COIN",
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Watch a Google AdMob rewarded video ad to earn 1 Deposit Coin (Rs. 1.00).",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      // Single-method reward rate chips (1 ad = 1 Deposit Coin, Google AdMob only)
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        WalletMiniCard(
          label = "1 ADMOB VIDEO",
          value = "+1 Deposit Coin",
          valueColor = PlasmaEmerald,
          modifier = Modifier.weight(1f),
        )
        WalletMiniCard(
          label = "AD NETWORK",
          value = "Google AdMob",
          valueColor = TrophyGold,
          modifier = Modifier.weight(1f),
        )
      }

      if (AdMobRewardedManager.isConfigured) {
        val isLoading = adState is AdMobLoadState.Loading || busy
        val adReady = adState is AdMobLoadState.Ready
        val statusLabel = when (adState) {
          AdMobLoadState.Ready -> "GOOGLE ADMOB LIVE • READY TO WATCH"
          AdMobLoadState.Loading -> "LOADING GOOGLE ADMOB VIDEO…"
          is AdMobLoadState.Error -> "TAP BELOW TO RETRY GOOGLE AD"
          AdMobLoadState.Idle -> "PREPARING GOOGLE ADMOB VIDEO…"
          AdMobLoadState.NotConfigured -> "ADMOB NOT CONFIGURED"
        }
        val statusColor = when (adState) {
          AdMobLoadState.Ready -> PlasmaEmerald
          is AdMobLoadState.Error -> CyberBlue
          else -> NeonVioletBright
        }
        Text(
          text = statusLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = statusColor,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("wallet_admob_status_label"),
        )
        PurpleActionButton(
          text = when {
            isLoading -> "Loading Google Ad…"
            adReady -> "Watch Google Ad (+1 Coin)"
            else -> "Load Google AdMob Video"
          },
          loading = isLoading,
          onClick = {
            inlineError = null
            val activity = context.findActivity()
            if (!adReady) {
              AdMobRewardedManager.loadRewardedAd(context)
            } else if (activity != null) {
              AdMobRewardedManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { onRewardEarned() },
                onError = { msg -> inlineError = msg },
              )
            } else {
              inlineError = "Unable to open Google AdMob video from this context."
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("wallet_watch_admob_button"),
        )
        val err = inlineError ?: (adState as? AdMobLoadState.Error)?.message
        if (!err.isNullOrBlank()) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = CyberBlue,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        // Honest Google AdMob setup notice when Secrets are not yet populated
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = DeepVioletContainer.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth().testTag("wallet_ads_setup_notice"),
        ) {
          Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(14.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = CyberBlue,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = "Google AdMob Setup Required",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
              )
              Text(
                text = "This app uses Google AdMob rewarded ads only (no Unity Ads). Add ADMOB_APP_ID and ADMOB_REWARDED_AD_UNIT_ID in the AI Studio Secrets panel to activate live 1 ad = 1 Deposit Coin payouts.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }
        }
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@Composable
private fun WithdrawOptionsCard(
  totalBalance: Long,
  busy: Boolean,
  onSubmitWithdraw: (Long, Long, TxMethod, String, String, () -> Unit) -> Unit,
) {
  var amountText by remember { mutableStateOf("") }
  var method by remember { mutableStateOf(TxMethod.JAZZCASH) }
  var accountNumber by remember { mutableStateOf("") }
  var accountTitle by remember { mutableStateOf("") }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(18.dp)) {
      Text(
        text = "WITHDRAW WINNINGS",
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepVioletContainer,
        border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Min Withdraw: Rs. 100 • Available: ${formatPkr(totalBalance)}",
          style = MaterialTheme.typography.labelMedium,
          color = NeonVioletBright,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(10.dp),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        TxMethod.userPaymentMethods.forEach { m ->
          FilterChip(
            selected = method == m,
            onClick = { method = m },
            label = { Text(m.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = ElectricPurple,
              selectedLabelColor = TextPrimary,
            ),
            modifier = Modifier.height(48.dp),
          )
        }
      }
      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
        label = { Text("Withdraw Amount (PKR)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = purpleFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = accountNumber,
        onValueChange = { accountNumber = it.take(20) },
        label = { Text("Account Number / Phone") },
        singleLine = true,
        colors = purpleFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = accountTitle,
        onValueChange = { accountTitle = it.take(60) },
        label = { Text("Account Holder Name") },
        singleLine = true,
        colors = purpleFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(4.dp))
      PurpleActionButton(
        text = "SUBMIT WITHDRAWAL",
        onClick = {
          onSubmitWithdraw(amountText.toLongOrNull() ?: 0L, totalBalance, method, accountNumber, accountTitle) {
            amountText = ""
            accountNumber = ""
            accountTitle = ""
          }
        },
        loading = busy,
        enabled = (amountText.toLongOrNull() ?: 0L) >= 100L && accountNumber.trim().length >= 10,
        modifier = Modifier.fillMaxWidth().testTag("wallet_withdraw_submit"),
      )
    }
  }
}

@Composable
private fun ConvertWinningsCard(
  winningBalance: Long,
  busy: Boolean,
  onConvert: (Long, () -> Unit) -> Unit,
) {
  var amountText by remember { mutableStateOf("") }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.padding(18.dp),
    ) {
      Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(44.dp))
      Text("CONVERT WINNINGS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
      Text(
        text = "Move Winning PKR into Deposit Balance at 1:1 rate to join more tournaments.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArenaCardElevated,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Convertible Winning PKR: ${formatPkr(winningBalance)}",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TrophyGold,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(12.dp),
        )
      }
      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
        label = { Text("Amount to Convert (min Rs. 10)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = purpleFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("wallet_convert_input"),
      )
      PurpleActionButton(
        text = "CONVERT TO DEPOSIT",
        onClick = { onConvert(amountText.toLongOrNull() ?: 0L) { amountText = "" } },
        loading = busy,
        enabled = (amountText.toLongOrNull() ?: 0L) in 10L..winningBalance,
        modifier = Modifier.fillMaxWidth().testTag("wallet_convert_submit"),
      )
    }
  }
}
