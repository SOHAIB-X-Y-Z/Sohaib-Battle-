package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RoomCredential
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatPkr
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaBorderGlow
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardElevated
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.PlasmaCrimsonContainer
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TrophyGoldContainer
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardInner
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyTextPrimary
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.flow.Flow

enum class BattleTab(
  val labelRes: Int,
  val icon: ImageVector,
  val tag: String,
) {
  HOME(R.string.nav_home, Icons.Rounded.Home, "nav_home"),
  WALLET(R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, "nav_wallet"),
  RANKING(R.string.nav_ranking, Icons.Rounded.BarChart, "nav_ranking"),
  CHAT(R.string.nav_chat, Icons.Rounded.Chat, "nav_chat"),
  PROFILE(R.string.nav_profile, Icons.Rounded.Person, "nav_profile"),
}

@DrawableRes
fun categoryDrawableRes(category: TournamentCategory): Int =
  when (category) {
    TournamentCategory.PER_KILL -> R.drawable.img_mode_per_kill
    TournamentCategory.SURVIVAL -> R.drawable.img_mode_survival
    TournamentCategory.CLASH_SQUAD -> R.drawable.img_mode_clash_squad
    TournamentCategory.LONE_WOLF -> R.drawable.img_mode_lone_wolf
  }

@Composable
fun SohaibLogoBadge(
  size: Dp = 44.dp,
  borderWidth: Dp = 2.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .border(
        width = borderWidth,
        brush = Brush.linearGradient(listOf(NeonVioletBright, ElectricPurple, MagentaAccent)),
        shape = CircleShape,
      ),
  ) {
    Image(
      painter = painterResource(id = R.drawable.sohaib_battle_logo),
      contentDescription = stringResource(R.string.cd_app_logo),
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(size)
        .clip(CircleShape),
    )
  }
}

@Composable
fun HeaderCircleIconButton(
  icon: ImageVector,
  contentDescription: String,
  badgeCount: Int = 0,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = ArenaCard,
      border = BorderStroke(1.dp, if (badgeCount > 0) ArenaBorderGlow else ArenaBorder),
      modifier = Modifier.size(48.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (badgeCount > 0) NeonVioletBright else TextPrimary,
          modifier = Modifier.size(21.dp),
        )
      }
    }
    if (badgeCount > 0) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = 2.dp, y = (-2).dp)
          .size(18.dp)
          .clip(CircleShape)
          .background(MagentaAccent)
          .border(1.5.dp, PureBlack, CircleShape),
      ) {
        Text(
          text = if (badgeCount > 9) "9+" else badgeCount.toString(),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun BalanceChip(
  balancePkr: Long,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = ArenaCard,
    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.55f)),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .testTag("wallet_balance_chip"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(TrophyGold),
      )
      Spacer(Modifier.width(7.dp))
      Text(
        text = formatPkr(balancePkr),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = TrophyGold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun FloatingBattleBottomBar(
  currentTab: BattleTab,
  onSelectTab: (BattleTab) -> Unit,
  chatBadgeCount: Int = 0,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.BottomCenter,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(30.dp),
      color = CosmicSurface.copy(alpha = 0.96f),
      border = BorderStroke(
        width = 1.dp,
        brush = Brush.horizontalGradient(
          listOf(ArenaBorder, ArenaBorderGlow.copy(alpha = 0.7f), ArenaBorder),
        ),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(68.dp)
        .shadow(18.dp, RoundedCornerShape(30.dp), ambientColor = ElectricPurple, spotColor = ElectricPurple),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
      ) {
        BattleTab.entries.forEach { tab ->
          if (tab == BattleTab.RANKING) {
            Spacer(Modifier.width(68.dp))
          } else {
            val selected = currentTab == tab
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .height(60.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  onClick = { onSelectTab(tab) },
                )
                .testTag(tab.tag),
            ) {
              Box {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = stringResource(tab.labelRes),
                  tint = if (selected) NeonVioletBright else TextMuted,
                  modifier = Modifier.size(22.dp),
                )
                if (tab == BattleTab.CHAT && chatBadgeCount > 0) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .offset(x = 6.dp, y = (-4).dp)
                      .size(16.dp)
                      .clip(CircleShape)
                      .background(MagentaAccent)
                      .border(1.dp, VoidObsidian, CircleShape),
                  ) {
                    Text(
                      text = if (chatBadgeCount > 9) "9+" else chatBadgeCount.toString(),
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                      color = TextPrimary,
                      maxLines = 1,
                    )
                  }
                }
              }
              Spacer(Modifier.height(2.dp))
              Text(
                text = stringResource(tab.labelRes),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 10.sp,
                ),
                color = if (selected) NeonVioletBright else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(3.dp))
              Box(
                modifier = Modifier
                  .width(if (selected) 18.dp else 0.dp)
                  .height(3.dp)
                  .clip(RoundedCornerShape(50))
                  .background(ElectricPurple),
              )
            }
          }
        }
      }
    }

    // Center glowing Ranking floating button
    val rankingSelected = currentTab == BattleTab.RANKING
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(y = (-6).dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(62.dp)
          .shadow(
            elevation = if (rankingSelected) 22.dp else 14.dp,
            shape = CircleShape,
            ambientColor = ElectricPurple,
            spotColor = MagentaAccent,
          )
          .clip(CircleShape)
          .background(
            Brush.linearGradient(
              listOf(NeonVioletBright, ElectricPurple, MagentaAccent),
            ),
          )
          .border(
            width = 3.dp,
            color = if (rankingSelected) TextPrimary else VoidObsidian,
            shape = CircleShape,
          )
          .clickable { onSelectTab(BattleTab.RANKING) }
          .testTag(BattleTab.RANKING.tag),
      ) {
        Icon(
          imageVector = BattleTab.RANKING.icon,
          contentDescription = stringResource(R.string.nav_ranking),
          tint = TextPrimary,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = stringResource(R.string.nav_ranking),
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = if (rankingSelected) NeonVioletBright else TextSecondary,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun PurpleActionButton(
  text: String,
  onClick: () -> Unit,
  enabled: Boolean = true,
  loading: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    enabled = enabled && !loading,
    shape = RoundedCornerShape(14.dp),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      contentColor = TextPrimary,
      disabledContainerColor = ArenaCardElevated,
      disabledContentColor = TextMuted,
    ),
    modifier = modifier
      .height(52.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(
        if (enabled && !loading) {
          Brush.horizontalGradient(listOf(ElectricPurple, MagentaAccent))
        } else {
          Brush.horizontalGradient(listOf(ArenaCardElevated, ArenaCardElevated))
        },
      ),
  ) {
    if (loading) {
      CircularProgressIndicator(
        color = TextPrimary,
        strokeWidth = 2.dp,
        modifier = Modifier.size(20.dp),
      )
    } else {
      Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun ModeArtCard(
  category: TournamentCategory,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val inPreview = LocalInspectionMode.current
  val fallback = if (inPreview) painterResource(id = R.drawable.ic_launcher_logo) else null
  val borderColor = if (selected) NeonVioletBright else ArenaBorder

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag("mode_card_${category.name}"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(RoundedCornerShape(18.dp))
        .background(ArenaCardElevated)
        .border(
          width = if (selected) 2.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(18.dp),
        ),
    ) {
      AsyncImage(
        model = categoryDrawableRes(category),
        contentDescription = category.label,
        placeholder = fallback,
        error = fallback,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color.Transparent,
                PureBlack.copy(alpha = if (selected) 0.15f else 0.45f),
              ),
            ),
          ),
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = category.shortLabel,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
      ),
      color = if (selected) NeonVioletBright else TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  showDot: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = containerColor,
    border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
      if (showDot) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(contentColor),
        )
        Spacer(Modifier.width(5.dp))
      }
      Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = contentColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun TournamentStatusPill(status: TournamentStatus) {
  when (status) {
    TournamentStatus.LIVE -> StatusPill("Live", PlasmaCrimsonContainer, PlasmaCrimson, showDot = true)
    TournamentStatus.UPCOMING -> StatusPill("Open", PlasmaEmeraldContainer, PlasmaEmerald)
    TournamentStatus.COMPLETED -> StatusPill("Ended", DeepVioletContainer, NeonVioletBright)
    TournamentStatus.CANCELLED -> StatusPill("Cancelled", ArenaCardElevated, TextSecondary)
  }
}

@Composable
fun TournamentCard(
  tournament: Tournament,
  isJoined: Boolean,
  onJoinClick: () -> Unit,
  onViewRoomClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val full = tournament.filledSlots >= tournament.maxSlots
  val canJoin = !isJoined && !full && tournament.statusEnum == TournamentStatus.UPCOMING

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(
      width = 1.dp,
      color = when {
        tournament.statusEnum == TournamentStatus.LIVE -> PlasmaCrimson.copy(alpha = 0.6f)
        isJoined -> ElectricPurple.copy(alpha = 0.85f)
        else -> ArenaBorder
      },
    ),
    modifier = modifier
      .fillMaxWidth()
      .testTag("tournament_card_${tournament.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          StatusPill(
            text = tournament.modeEnum.label,
            containerColor = DeepVioletContainer,
            contentColor = NeonVioletBright,
          )
          Spacer(Modifier.width(8.dp))
          Icon(
            imageVector = Icons.Rounded.Map,
            contentDescription = null,
            tint = CyberBlue,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = tournament.mapName,
            style = MaterialTheme.typography.labelMedium,
            color = CyberBlue,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(8.dp))
        TournamentStatusPill(tournament.statusEnum)
      }

      Spacer(Modifier.height(10.dp))

      Text(
        text = tournament.title,
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(Modifier.height(4.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Schedule,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
          text = tournament.scheduledAtText,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (tournament.roomReady) {
          Spacer(Modifier.width(10.dp))
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = null,
            tint = PlasmaEmerald,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(3.dp))
          Text(
            text = "Room Ready",
            style = MaterialTheme.typography.labelSmall,
            color = PlasmaEmerald,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        MiniStatBox(
          label = "PRIZE",
          value = formatPkr(tournament.prizePoolPkr),
          valueColor = TrophyGold,
          icon = Icons.Rounded.EmojiEvents,
          modifier = Modifier.weight(1.2f),
        )
        MiniStatBox(
          label = "PER KILL",
          value = if (tournament.perKillPkr > 0) formatPkr(tournament.perKillPkr) else "—",
          valueColor = CyberBlue,
          icon = Icons.Rounded.LocalFireDepartment,
          modifier = Modifier.weight(1f),
        )
        MiniStatBox(
          label = "ENTRY",
          value = if (tournament.entryFeePkr == 0L) "FREE" else formatPkr(tournament.entryFeePkr),
          valueColor = if (tournament.entryFeePkr == 0L) PlasmaEmerald else NeonVioletBright,
          icon = Icons.Rounded.SportsEsports,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(Modifier.height(14.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "${tournament.filledSlots}/${tournament.maxSlots}",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
              )
            }
            Text(
              text = if (full) "FULL" else "${tournament.slotsRemaining} left",
              style = MaterialTheme.typography.labelSmall,
              color = if (full) PlasmaCrimson else PlasmaEmerald,
            )
          }
          Spacer(Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { tournament.fillProgress },
            color = if (full) PlasmaCrimson else ElectricPurple,
            trackColor = ArenaCardElevated,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(50)),
          )
        }

        Spacer(Modifier.width(12.dp))

        if (isJoined && onViewRoomClick != null) {
          Button(
            onClick = onViewRoomClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = DeepVioletContainer,
              contentColor = NeonVioletBright,
            ),
            border = BorderStroke(1.dp, ElectricPurple),
            modifier = Modifier
              .height(48.dp)
              .testTag("view_room_button_${tournament.id}"),
          ) {
            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Room ID", style = MaterialTheme.typography.labelLarge, maxLines = 1)
          }
        } else {
          Button(
            onClick = onJoinClick,
            enabled = canJoin,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = ElectricPurple,
              contentColor = TextPrimary,
              disabledContainerColor = if (isJoined) PlasmaEmeraldContainer else ArenaCardElevated,
              disabledContentColor = if (isJoined) PlasmaEmerald else TextSecondary,
            ),
            modifier = Modifier
              .height(48.dp)
              .testTag("join_button_${tournament.id}"),
          ) {
            Text(
              text = when {
                isJoined -> stringResource(R.string.joined_badge)
                full -> stringResource(R.string.room_full)
                tournament.statusEnum == TournamentStatus.LIVE -> "Live"
                tournament.statusEnum == TournamentStatus.COMPLETED -> "Ended"
                else -> stringResource(R.string.join_now)
              },
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MiniStatBox(
  label: String,
  value: String,
  valueColor: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(ArenaCardElevated)
      .padding(horizontal = 10.dp, vertical = 8.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = valueColor,
        modifier = Modifier.size(12.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        maxLines = 1,
      )
    }
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinTournamentSheet(
  tournament: Tournament,
  profile: UserProfile?,
  busy: Boolean,
  onDismiss: () -> Unit,
  onConfirmJoin: (ffIgn: String, ffUid: String) -> Unit,
  onOpenWallet: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var ffIgn by remember(profile?.ffIgn) { mutableStateOf(profile?.ffIgn.orEmpty()) }
  var ffUid by remember(profile?.ffUid) { mutableStateOf(profile?.ffUid.orEmpty()) }
  val balance = profile?.pkrBalance ?: 0L
  val hasEnough = balance >= tournament.entryFeePkr

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = NavySurface,
    contentColor = NavyTextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = "Join ${tournament.title}",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = NavyTextPrimary,
        maxLines = 2,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "${tournament.modeEnum.label} • ${tournament.mapName} • ${tournament.scheduledAtText}",
        style = MaterialTheme.typography.bodyMedium,
        color = CyanBright,
      )
      Spacer(Modifier.height(14.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        MiniStatBox(
          label = "ENTRY FEE",
          value = if (tournament.entryFeePkr == 0L) "FREE" else formatPkr(tournament.entryFeePkr),
          valueColor = if (tournament.entryFeePkr == 0L) PlasmaEmerald else NeonVioletBright,
          icon = Icons.Rounded.SportsEsports,
          modifier = Modifier.weight(1f),
        )
        MiniStatBox(
          label = "YOUR WALLET",
          value = formatPkr(balance),
          valueColor = if (hasEnough) TrophyGold else PlasmaCrimson,
          icon = Icons.Rounded.AccountBalanceWallet,
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(Modifier.height(14.dp))
      OutlinedTextField(
        value = ffIgn,
        onValueChange = { ffIgn = it },
        label = { Text("Free Fire IGN") },
        singleLine = true,
        colors = purpleFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("join_ign_input"),
      )
      Spacer(Modifier.height(10.dp))
      OutlinedTextField(
        value = ffUid,
        onValueChange = { input -> ffUid = input.filter { it.isDigit() }.take(20) },
        label = { Text("Free Fire Numeric UID") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = purpleFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("join_uid_input"),
      )
      if (!hasEnough) {
        Spacer(Modifier.height(10.dp))
        ErrorStateBanner("Insufficient balance. Deposit ${formatPkr(tournament.entryFeePkr - balance)} more to register.")
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = {
            onDismiss()
            onOpenWallet()
          },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = NavyDeep),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("join_go_wallet_button"),
        ) {
          Text("GO TO WALLET DEPOSIT", fontWeight = FontWeight.ExtraBold)
        }
      } else {
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = { onConfirmJoin(ffIgn, ffUid) },
          enabled = !busy && ffIgn.trim().length >= 2 && ffUid.trim().length >= 5,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CyanNeon,
            contentColor = NavyDeep,
            disabledContainerColor = NavyCardInner,
            disabledContentColor = NavyTextSecondary,
          ),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_join_button"),
        ) {
          if (busy) {
            CircularProgressIndicator(color = NavyDeep, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
          } else {
            Text(
              text = if (tournament.entryFeePkr == 0L) "CONFIRM FREE SLOT" else "PAY ${formatPkr(tournament.entryFeePkr)} & JOIN",
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomCredentialsSheet(
  tournamentTitle: String,
  roomFlow: Flow<UiState<RoomCredential?>>,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val roomState by roomFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  val clipboard = LocalClipboardManager.current
  var copiedLabel by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = NavySurface,
    contentColor = NavyTextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text("Custom Room Access", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = NavyTextPrimary)
      Spacer(Modifier.height(4.dp))
      Text(tournamentTitle, style = MaterialTheme.typography.bodyMedium, color = CyanBright)
      Spacer(Modifier.height(16.dp))

      when (val state = roomState) {
        UiState.Loading -> {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(24.dp),
          ) {
            CircularProgressIndicator(color = CyanNeon)
          }
        }
        is UiState.Error -> {
          ErrorStateBanner(state.message)
        }
        is UiState.Success -> {
          val cred = state.data
          if (cred == null) {
            EmptyStateCard(
              icon = Icons.Rounded.Key,
              title = "Room Not Published Yet",
              subtitle = "The organizer will post the Room ID and Password here 10 minutes before match start.",
            )
          } else {
            CopyableFieldRow(
              label = "ROOM ID",
              value = cred.roomId,
              onCopy = {
                clipboard.setText(AnnotatedString(cred.roomId))
                copiedLabel = "Room ID copied!"
              },
            )
            Spacer(Modifier.height(10.dp))
            CopyableFieldRow(
              label = "PASSWORD",
              value = cred.roomPassword.ifBlank { "No password" },
              onCopy = {
                clipboard.setText(AnnotatedString(cred.roomPassword))
                copiedLabel = "Password copied!"
              },
            )
            Spacer(Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ArenaCardElevated,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Server Region: ${cred.serverRegion}", style = MaterialTheme.typography.labelLarge, color = CyberBlue)
                if (cred.note.isNotBlank()) {
                  Spacer(Modifier.height(4.dp))
                  Text(cred.note, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
              }
            }
            if (copiedLabel != null) {
              Spacer(Modifier.height(10.dp))
              Text(copiedLabel.orEmpty(), style = MaterialTheme.typography.labelLarge, color = PlasmaEmerald)
            }
          }
        }
      }
    }
  }
}

@Composable
fun purpleFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyanNeon,
    unfocusedBorderColor = NavyBorder,
    focusedLabelColor = CyanBright,
    unfocusedLabelColor = NavyTextSecondary,
    cursorColor = CyanNeon,
    focusedTextColor = NavyTextPrimary,
    unfocusedTextColor = NavyTextPrimary,
    focusedContainerColor = NavyCard,
    unfocusedContainerColor = NavyCard,
  )

@Composable
fun CopyableFieldRow(
  label: String,
  value: String,
  onCopy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(ArenaCardElevated)
      .border(1.dp, ArenaBorder, RoundedCornerShape(12.dp))
      .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = CyberBlue,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    IconButton(onClick = onCopy) {
      Icon(
        imageVector = Icons.Rounded.ContentCopy,
        contentDescription = stringResource(R.string.cd_copy),
        tint = NeonVioletBright,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorder),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(26.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(62.dp)
          .clip(CircleShape)
          .background(DeepVioletContainer),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = NeonVioletBright,
          modifier = Modifier.size(30.dp),
        )
      }
      Spacer(Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(16.dp))
        PurpleActionButton(
          text = actionLabel,
          onClick = onAction,
          modifier = Modifier.testTag("empty_state_action_button"),
        )
      }
    }
  }
}

@Composable
fun ErrorStateBanner(
  message: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = PlasmaCrimsonContainer,
    border = BorderStroke(1.dp, PlasmaCrimson.copy(alpha = 0.5f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(14.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = PlasmaCrimson,
        modifier = Modifier.size(20.dp),
      )
      Spacer(Modifier.width(10.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary,
      )
    }
  }
}
