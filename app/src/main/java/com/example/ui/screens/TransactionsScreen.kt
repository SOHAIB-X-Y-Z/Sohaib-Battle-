package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UiState
import com.example.data.WalletTransaction
import com.example.data.formatPkr
import com.example.data.formatTimestamp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.purpleFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.PlasmaCrimsonContainer
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

private enum class TxFilterChip(val label: String) {
  ALL("All"),
  MATCHES("Matches"),
  DEPOSIT("Deposit"),
  WITHDRAWAL("Withdrawal"),
}

@Composable
fun TransactionsScreen(
  transactionsState: UiState<List<WalletTransaction>>,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var query by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(TxFilterChip.ALL) }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize().background(PureBlack),
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        HeaderCircleIconButton(
          icon = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back",
          onClick = onBack,
          modifier = Modifier.testTag("transactions_back_button"),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = "Transactions",
          style = MaterialTheme.typography.headlineLarge,
          color = TextPrimary,
        )
      }
    }

    item {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search by match, type, or amount...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = purpleFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("transactions_search_input"),
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TxFilterChip.entries) { chip ->
          val selected = selectedFilter == chip
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .height(44.dp)
              .clip(RoundedCornerShape(50))
              .background(if (selected) ElectricPurple else ArenaCard)
              .border(1.dp, if (selected) NeonVioletBright else ArenaBorder, RoundedCornerShape(50))
              .clickable { selectedFilter = chip }
              .padding(horizontal = 18.dp)
              .testTag("tx_filter_${chip.name}"),
          ) {
            Text(
              text = chip.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) TextPrimary else TextSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }

    when (transactionsState) {
      UiState.Loading -> {
        item {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
            CircularProgressIndicator(color = ElectricPurple)
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateBanner(transactionsState.message) }
      }
      is UiState.Success -> {
        val needle = query.trim().lowercase()
        val filtered = transactionsState.data.filter { tx ->
          val matchesChip = when (selectedFilter) {
            TxFilterChip.ALL -> true
            TxFilterChip.MATCHES -> tx.typeEnum == TxType.ENTRY_FEE || tx.typeEnum == TxType.WINNING || tx.typeEnum == TxType.REFUND
            TxFilterChip.DEPOSIT -> tx.typeEnum == TxType.DEPOSIT || tx.typeEnum == TxType.REDEEM
            TxFilterChip.WITHDRAWAL -> tx.typeEnum == TxType.WITHDRAW
          }
          val matchesQuery = needle.isEmpty() ||
            tx.typeEnum.label.lowercase().contains(needle) ||
            tx.note.lowercase().contains(needle) ||
            tx.amountPkr.toString().contains(needle) ||
            tx.referenceId.lowercase().contains(needle)
          matchesChip && matchesQuery
        }

        if (filtered.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.History,
              title = "No Transactions Found",
              subtitle = "Try clearing your search or selecting a different filter.",
            )
          }
        } else {
          items(filtered, key = { it.id }) { tx ->
            LedgerItemCard(tx = tx)
          }
        }
      }
    }
  }
}

@Composable
fun LedgerItemCard(tx: WalletTransaction) {
  val icon = when (tx.typeEnum) {
    TxType.DEPOSIT -> Icons.Rounded.ArrowDownward
    TxType.REDEEM -> Icons.Rounded.CardGiftcard
    TxType.WITHDRAW -> Icons.Rounded.ArrowUpward
    TxType.ENTRY_FEE -> Icons.Rounded.SportsEsports
    TxType.WINNING, TxType.REFUND -> Icons.Rounded.ArrowDownward
    TxType.CONVERT -> Icons.Rounded.SwapHoriz
  }
  val isCredit = tx.creditTransaction
  val iconContainer = when {
    tx.typeEnum == TxType.CONVERT -> DeepVioletContainer
    isCredit -> PlasmaEmeraldContainer
    else -> PlasmaCrimsonContainer
  }
  val accentColor = when {
    tx.typeEnum == TxType.CONVERT -> NeonVioletBright
    isCredit -> PlasmaEmerald
    else -> PlasmaCrimson
  }
  val statusColor = when (tx.statusEnum) {
    TxStatus.COMPLETED -> PlasmaEmerald
    TxStatus.PENDING -> TrophyGold
    TxStatus.REJECTED -> PlasmaCrimson
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorder),
    modifier = Modifier.fillMaxWidth().testTag("tx_card_${tx.id}"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().padding(14.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(iconContainer),
      ) {
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tx.typeEnum.label,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 1,
        )
        Text(
          text = tx.note.ifBlank { tx.methodEnum.label },
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatTimestamp(tx.createdAt),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }
      Spacer(Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End) {
        val prefix = when {
          tx.typeEnum == TxType.CONVERT -> ""
          isCredit -> "+"
          else -> "-"
        }
        Text(
          text = "$prefix${formatPkr(tx.amountPkr)}",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = accentColor,
          maxLines = 1,
        )
        Text(
          text = tx.statusEnum.label,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = statusColor,
          maxLines = 1,
        )
      }
    }
  }
}
