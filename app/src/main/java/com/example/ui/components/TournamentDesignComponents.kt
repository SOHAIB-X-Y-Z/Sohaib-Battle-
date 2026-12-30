package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentStatus
import com.example.data.formatPkr
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.ClosedBorder
import com.example.ui.theme.ClosedSlate
import com.example.ui.theme.ClosedText
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanDeep
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.HotContainer
import com.example.ui.theme.HotCrimson
import com.example.ui.theme.HotOrange
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardElevated
import com.example.ui.theme.NavyCardInner
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyTextMuted
import com.example.ui.theme.NavyTextPrimary
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.PlasmaCrimsonContainer
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TrophyGoldContainer
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.delay

@DrawableRes
fun categoryBannerRes(category: TournamentCategory): Int =
  when (category) {
    TournamentCategory.PER_KILL -> R.drawable.img_banner_per_kill
    TournamentCategory.SURVIVAL -> R.drawable.img_banner_survival
    TournamentCategory.LONE_WOLF -> R.drawable.img_banner_lone_wolf
    TournamentCategory.CLASH_SQUAD -> R.drawable.img_banner_clash_squad
  }

/**
 * Parses common PKT schedule strings (e.g., "Tonight 9:00 PM PKT", "Tomorrow 6:00 PM PKT",
 * "10:30 PM") into a target epoch millis relative to Asia/Karachi timezone. Returns null when
 * the schedule text has no concrete clock time.
 */
private fun parseScheduleEpochMillis(raw: String, nowMillis: Long): Long? {
  val match = Regex("""(\d{1,2}):(\d{2})\s*(AM|PM)""", RegexOption.IGNORE_CASE).find(raw) ?: return null
  val hourRaw = match.groupValues[1].toIntOrNull() ?: return null
  val minute = match.groupValues[2].toIntOrNull() ?: return null
  val amPm = match.groupValues[3].uppercase(Locale.US)
  if (hourRaw !in 1..12 || minute !in 0..59) return null

  val hour24 = when {
    amPm == "AM" && hourRaw == 12 -> 0
    amPm == "PM" && hourRaw != 12 -> hourRaw + 12
    else -> hourRaw
  }

  val tz = TimeZone.getTimeZone("Asia/Karachi")
  val cal = Calendar.getInstance(tz).apply {
    timeInMillis = nowMillis
    set(Calendar.HOUR_OF_DAY, hour24)
    set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  if (raw.contains("tomorrow", ignoreCase = true)) {
    cal.add(Calendar.DAY_OF_YEAR, 1)
  } else if (cal.timeInMillis <= nowMillis) {
    cal.add(Calendar.DAY_OF_YEAR, 1)
  }
  return cal.timeInMillis
}

private fun formatCountdown(remainingMillis: Long): String {
  val totalSec = (remainingMillis / 1000L).coerceAtLeast(0L)
  val hours = totalSec / 3600L
  val mins = (totalSec % 3600L) / 60L
  val secs = totalSec % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "Starts in: %02dh %02dm %02ds", hours, mins, secs)
  } else {
    String.format(Locale.US, "Starts in: %02dm %02ds", mins, secs)
  }
}

@Composable
fun rememberLiveRegistrationStatus(
  tournament: Tournament,
  isJoined: Boolean,
): Pair<String, Color> {
  val full = tournament.filledSlots >= tournament.maxSlots
  val isOpen = tournament.effectiveRegistrationOpen
  val hasParsableTime = remember(tournament.scheduledAtText) {
    parseScheduleEpochMillis(tournament.scheduledAtText, System.currentTimeMillis()) != null
  }
  var nowMillis by remember(tournament.id) { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(tournament.id, tournament.scheduledAtText, isOpen, full, hasParsableTime) {
    if (isOpen && !full && hasParsableTime) {
      while (true) {
        nowMillis = System.currentTimeMillis()
        delay(1000L)
      }
    }
  }

  return when {
    tournament.statusEnum == TournamentStatus.LIVE -> "Match Live Now" to HotCrimson
    tournament.statusEnum == TournamentStatus.COMPLETED -> "Match Completed" to NavyTextMuted
    tournament.statusEnum == TournamentStatus.CANCELLED -> "Match Cancelled" to NavyTextMuted
    !tournament.registrationOpen -> "Registration Closed" to HotCrimson
    isJoined -> "Registered • Room Access Unlocked" to PlasmaEmerald
    full -> "Slots Full • Waitlist Closed" to HotOrange
    else -> {
      val target = parseScheduleEpochMillis(tournament.scheduledAtText, nowMillis)
      if (target != null && target > nowMillis) {
        formatCountdown(target - nowMillis) to CyanNeon
      } else {
        "Registration Open • ${tournament.scheduledAtText}" to CyanNeon
      }
    }
  }
}

@Composable
fun CyberMatchBanner(
  tournament: Tournament,
  showHotBadge: Boolean,
  onRulesClick: (() -> Unit)? = null,
  cornerRadius: Int = 18,
  modifier: Modifier = Modifier,
) {
  val inPreview = LocalInspectionMode.current
  val bannerRes = categoryBannerRes(tournament.categoryEnum)
  val fallback = if (inPreview) painterResource(id = bannerRes) else null

  Box(
    modifier = modifier
      .fillMaxWidth()
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(cornerRadius.dp))
      .background(NavyCardInner),
  ) {
    AsyncImage(
      model = bannerRes,
      contentDescription = "${tournament.categoryEnum.label} tournament banner",
      placeholder = fallback,
      error = fallback,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle dark-navy vignette so corner badges always read crisply
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colorStops = arrayOf(
              0f to NavyDeep.copy(alpha = 0.50f),
              0.32f to Color.Transparent,
              0.68f to Color.Transparent,
              1f to NavyCard.copy(alpha = 0.78f),
            ),
          ),
        ),
    )

    // Top-left status badge
    val statusBg = when (tournament.statusEnum) {
      TournamentStatus.LIVE -> HotCrimson
      TournamentStatus.UPCOMING -> NavyDeep.copy(alpha = 0.85f)
      TournamentStatus.COMPLETED -> CyanDeep.copy(alpha = 0.90f)
      TournamentStatus.CANCELLED -> ClosedSlate.copy(alpha = 0.92f)
    }
    val statusBorder = when (tournament.statusEnum) {
      TournamentStatus.LIVE -> HotCrimson
      TournamentStatus.UPCOMING -> CyanNeon.copy(alpha = 0.85f)
      TournamentStatus.COMPLETED -> CyanBright.copy(alpha = 0.55f)
      TournamentStatus.CANCELLED -> ClosedBorder
    }
    val statusFg = when (tournament.statusEnum) {
      TournamentStatus.LIVE -> NavyTextPrimary
      TournamentStatus.UPCOMING -> CyanNeon
      TournamentStatus.COMPLETED -> CyanBright
      TournamentStatus.CANCELLED -> ClosedText
    }
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = statusBg,
      border = BorderStroke(1.dp, statusBorder),
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      ) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(statusFg),
        )
        Spacer(Modifier.width(5.dp))
        Text(
          text = tournament.statusEnum.label.uppercase(Locale.US),
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
          ),
          color = statusFg,
          maxLines = 1,
        )
      }
    }

    // Top-right RULES button with safe 48.dp touch target
    if (onRulesClick != null) {
      Box(
        contentAlignment = Alignment.TopEnd,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .minimumInteractiveComponentSize()
          .clickable(onClick = onRulesClick)
          .padding(10.dp)
          .testTag("rules_button_${tournament.id}"),
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = NavyDeep.copy(alpha = 0.85f),
          border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.70f)),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Gavel,
              contentDescription = "Rules",
              tint = CyanNeon,
              modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "RULES",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
              ),
              color = NavyTextPrimary,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Optional bottom-right HOT • JOIN NOW badge
    if (showHotBadge) {
      Surface(
        shape = RoundedCornerShape(50),
        color = HotContainer.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, HotCrimson.copy(alpha = 0.9f)),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = HotOrange,
            modifier = Modifier.size(13.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = "HOT • JOIN NOW",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              letterSpacing = 0.5.sp,
            ),
            color = NavyTextPrimary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun CyberTournamentCard(
  tournament: Tournament,
  isJoined: Boolean,
  onCardClick: () -> Unit,
  onRulesClick: () -> Unit,
  onViewTiersClick: () -> Unit,
  onActionClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val full = tournament.filledSlots >= tournament.maxSlots
  val isOpen = tournament.effectiveRegistrationOpen
  val canJoin = !isJoined && !full && isOpen
  val (statusLine, statusLineColor) = rememberLiveRegistrationStatus(tournament, isJoined)

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = NavyCard),
    border = BorderStroke(
      width = if (isJoined || canJoin) 1.2.dp else 1.dp,
      color = when {
        isJoined -> CyanNeon.copy(alpha = 0.85f)
        tournament.statusEnum == TournamentStatus.LIVE -> HotCrimson.copy(alpha = 0.7f)
        canJoin -> NavyBorder.copy(alpha = 0.95f)
        else -> ClosedBorder.copy(alpha = 0.75f)
      },
    ),
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onCardClick)
      .testTag("tournament_card_${tournament.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Rounded category banner with overlaid badges
      CyberMatchBanner(
        tournament = tournament,
        showHotBadge = canJoin,
        onRulesClick = onRulesClick,
        cornerRadius = 18,
      )

      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(14.dp),
      ) {
        // Title row: Logo badge + title + lightning icon + registration status/countdown
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(NavyCardInner)
              .border(1.5.dp, CyanNeon.copy(alpha = 0.75f), RoundedCornerShape(12.dp)),
          ) {
            Image(
              painter = painterResource(id = R.drawable.sohaib_battle_logo),
              contentDescription = "Tournament emblem",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp)),
            )
          }

          Spacer(Modifier.width(10.dp))

          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = tournament.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NavyTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Spacer(Modifier.width(4.dp))
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = CyanNeon,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = statusLineColor,
                modifier = Modifier.size(13.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = statusLine,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = statusLineColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Dark 3x2 Info Grid
        MatchInfoGrid(
          tournament = tournament,
          onViewTiersClick = onViewTiersClick,
        )

        // Slots progress bar: Slots: X/Y and %
        MatchSlotsProgress(
          tournament = tournament,
          full = full,
          closed = !isOpen && !isJoined,
        )

        // Full-width bottom action button
        MatchActionButton(
          tournament = tournament,
          isJoined = isJoined,
          full = full,
          isOpen = isOpen,
          onClick = onActionClick,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
fun MatchInfoGrid(
  tournament: Tournament,
  onViewTiersClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = NavyCardInner,
    border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.85f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Row 1: PRIZE POOL | PER KILL | ENTRY FEE
      Row(modifier = Modifier.fillMaxWidth()) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .weight(1.15f)
            .let {
              if (onViewTiersClick != null) {
                it
                  .clickable(onClick = onViewTiersClick)
                  .testTag("view_tiers_${tournament.id}")
              } else {
                it
              }
            }
            .padding(horizontal = 6.dp, vertical = 10.dp),
        ) {
          Text(
            text = "PRIZE POOL",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
            color = NavyTextSecondary,
            maxLines = 1,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = formatPkr(tournament.prizePoolPkr),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TrophyGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (onViewTiersClick != null) {
            Text(
              text = "View Tiers",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                textDecoration = TextDecoration.Underline,
              ),
              color = CyanNeon,
              maxLines = 1,
            )
          }
        }

        GridVerticalDivider()

        InfoGridCell(
          label = "PER KILL",
          value = if (tournament.perKillPkr > 0L) formatPkr(tournament.perKillPkr) else "—",
          valueColor = CyanBright,
          modifier = Modifier.weight(1f),
        )

        GridVerticalDivider()

        InfoGridCell(
          label = "ENTRY FEE",
          value = if (tournament.entryFeePkr == 0L) "FREE" else formatPkr(tournament.entryFeePkr),
          valueColor = if (tournament.entryFeePkr == 0L) PlasmaEmerald else NavyTextPrimary,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = NavyBorder.copy(alpha = 0.6f), thickness = 1.dp)

      // Row 2: TIME | MODE | MAP
      Row(modifier = Modifier.fillMaxWidth()) {
        InfoGridCell(
          label = "TIME",
          value = tournament.scheduledAtText.ifBlank { "TBA" },
          valueColor = NavyTextPrimary,
          smallValue = true,
          modifier = Modifier.weight(1.15f),
        )

        GridVerticalDivider()

        InfoGridCell(
          label = "MODE",
          value = tournament.modeEnum.label.uppercase(Locale.US),
          valueColor = CyanNeon,
          smallValue = true,
          modifier = Modifier.weight(1f),
        )

        GridVerticalDivider()

        InfoGridCell(
          label = "MAP",
          value = tournament.mapName,
          valueColor = NavyTextPrimary,
          smallValue = true,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun GridVerticalDivider() {
  Box(
    modifier = Modifier
      .width(1.dp)
      .height(54.dp)
      .background(NavyBorder.copy(alpha = 0.45f)),
  )
}

@Composable
private fun InfoGridCell(
  label: String,
  value: String,
  valueColor: Color,
  smallValue: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = modifier.padding(horizontal = 6.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
      color = NavyTextSecondary,
      maxLines = 1,
    )
    Spacer(Modifier.height(3.dp))
    Text(
      text = value,
      style = if (smallValue) {
        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
      } else {
        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
      },
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
fun MatchSlotsProgress(
  tournament: Tournament,
  full: Boolean,
  closed: Boolean,
  modifier: Modifier = Modifier,
) {
  val pct = tournament.fillPercentage
  val barColor = when {
    full -> HotCrimson
    closed -> ClosedText
    else -> CyanNeon
  }
  Column(
    verticalArrangement = Arrangement.spacedBy(5.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Groups,
          contentDescription = null,
          tint = NavyTextSecondary,
          modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
          text = "Slots: ${tournament.filledSlots}/${tournament.maxSlots}",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = NavyTextPrimary,
        )
      }
      Text(
        text = "$pct%",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = barColor,
      )
    }
    LinearProgressIndicator(
      progress = { tournament.fillProgress },
      color = barColor,
      trackColor = NavyCardInner,
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(50))
        .border(0.5.dp, NavyBorder.copy(alpha = 0.7f), RoundedCornerShape(50)),
    )
  }
}

@Composable
fun MatchActionButton(
  tournament: Tournament,
  isJoined: Boolean,
  full: Boolean,
  isOpen: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  when {
    isJoined -> {
      Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = CyanContainer,
          contentColor = CyanNeon,
        ),
        border = BorderStroke(1.2.dp, CyanNeon),
        modifier = modifier
          .height(50.dp)
          .testTag("view_room_button_${tournament.id}"),
      ) {
        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = "VIEW ROOM ID",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
          ),
          maxLines = 1,
        )
      }
    }

    full -> {
      Button(
        onClick = {},
        enabled = false,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          disabledContainerColor = ClosedSlate,
          disabledContentColor = HotOrange,
        ),
        border = BorderStroke(1.dp, HotOrange.copy(alpha = 0.35f)),
        modifier = modifier
          .height(50.dp)
          .testTag("join_button_${tournament.id}"),
      ) {
        Text(
          text = "MATCH FULL",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
          ),
          maxLines = 1,
        )
      }
    }

    !isOpen -> {
      Button(
        onClick = {},
        enabled = false,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          disabledContainerColor = ClosedSlate,
          disabledContentColor = ClosedText,
        ),
        border = BorderStroke(1.dp, ClosedBorder),
        modifier = modifier
          .height(50.dp)
          .testTag("join_button_${tournament.id}"),
      ) {
        Text(
          text = "REGISTRATION CLOSED",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
          ),
          maxLines = 1,
        )
      }
    }

    else -> {
      Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = CyanNeon,
          contentColor = NavyDeep,
        ),
        modifier = modifier
          .height(50.dp)
          .shadow(
            elevation = 10.dp,
            shape = RoundedCornerShape(12.dp),
            ambientColor = CyanNeon,
            spotColor = CyanNeon,
          )
          .testTag("join_button_${tournament.id}"),
      ) {
        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = "JOIN NOW",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
          ),
          maxLines = 1,
        )
      }
    }
  }
}

data class PrizeRowData(
  val title: String,
  val subtitle: String = "",
  val amountText: String,
  val accent: Color,
  val icon: ImageVector,
)

private fun buildPrizeRows(tournament: Tournament): List<PrizeRowData> {
  val pool = tournament.prizePoolPkr.coerceAtLeast(0L)
  val perKill = tournament.perKillPkr.coerceAtLeast(0L)

  return when (tournament.categoryEnum) {
    TournamentCategory.PER_KILL -> listOf(
      PrizeRowData(
        title = "Per Kill Prize",
        subtitle = "Awarded for every confirmed elimination",
        amountText = formatPkr(perKill),
        accent = CyanNeon,
        icon = Icons.Rounded.Bolt,
      ),
      PrizeRowData(
        title = "Position Prizes",
        subtitle = "No placement payout in this room",
        amountText = "${formatPkr(0L)} (Per-Kill Only)",
        accent = NavyTextSecondary,
        icon = Icons.Rounded.EmojiEvents,
      ),
    )

    TournamentCategory.LONE_WOLF -> buildList {
      add(
        PrizeRowData(
          title = "1st Position",
          subtitle = "Headshot duel champion",
          amountText = formatPkr(pool),
          accent = TrophyGold,
          icon = Icons.Rounded.EmojiEvents,
        ),
      )
      if (perKill > 0L) {
        add(
          PrizeRowData(
            title = "Per Kill Bonus",
            subtitle = "Extra per elimination",
            amountText = formatPkr(perKill),
            accent = CyanNeon,
            icon = Icons.Rounded.Bolt,
          ),
        )
      }
    }

    TournamentCategory.CLASH_SQUAD -> buildList {
      if (tournament.maxSlots <= 2L) {
        add(
          PrizeRowData(
            title = "1st Position",
            subtitle = "Winning squad takes all",
            amountText = formatPkr(pool),
            accent = TrophyGold,
            icon = Icons.Rounded.EmojiEvents,
          ),
        )
      } else {
        val first = (pool * 70L) / 100L
        val second = pool - first
        add(PrizeRowData("1st Position", "Champion squad", formatPkr(first), TrophyGold, Icons.Rounded.EmojiEvents))
        add(PrizeRowData("2nd Position", "Runner-up squad", formatPkr(second), SilverMedal, Icons.Rounded.MilitaryTech))
      }
      if (perKill > 0L) {
        add(PrizeRowData("Per Kill Bonus", "Extra per elimination", formatPkr(perKill), CyanNeon, Icons.Rounded.Bolt))
      }
    }

    TournamentCategory.SURVIVAL -> buildList {
      val first = (pool * 50L) / 100L
      val second = (pool * 25L) / 100L
      val third = (pool * 15L) / 100L
      val fourth = (pool - first - second - third).coerceAtLeast(0L)
      add(PrizeRowData("1st Position", "Booyah! Champion", formatPkr(first), TrophyGold, Icons.Rounded.EmojiEvents))
      add(PrizeRowData("2nd Position", "Runner-up", formatPkr(second), SilverMedal, Icons.Rounded.MilitaryTech))
      add(PrizeRowData("3rd Position", "Third place", formatPkr(third), BronzeMedal, Icons.Rounded.MilitaryTech))
      if (fourth > 0L) {
        add(PrizeRowData("4th Position", "Top survivor bonus", formatPkr(fourth), CyanBright, Icons.Rounded.Star))
      }
      if (perKill > 0L) {
        add(PrizeRowData("Per Kill Bonus", "Extra per elimination", formatPkr(perKill), CyanNeon, Icons.Rounded.Bolt))
      }
    }
  }
}

fun parseCustomPrizeLines(rawNote: String): List<PrizeRowData> {
  val lines = rawNote
    .replace("\r\n", "\n")
    .replace('\r', '\n')
    .split('\n')
    .map { it.trim().trimStart('-', '•', '*', ' ') }
    .filter { it.isNotBlank() }

  return lines.map { line ->
    val colonIdx = line.indexOf(':')
    val dashIdx = line.indexOf(" - ")
    val (title, amount) = when {
      colonIdx > 0 -> line.substring(0, colonIdx).trim() to line.substring(colonIdx + 1).trim()
      dashIdx > 0 -> line.substring(0, dashIdx).trim() to line.substring(dashIdx + 3).trim()
      else -> line to ""
    }
    val lower = line.lowercase(Locale.US)
    val (icon, accent) = when {
      lower.contains("1st") || lower.contains("first") || lower.contains("winner") || lower.contains("booyah") ->
        Icons.Rounded.EmojiEvents to TrophyGold
      lower.contains("2nd") || lower.contains("second") || lower.contains("runner") ->
        Icons.Rounded.MilitaryTech to SilverMedal
      lower.contains("3rd") || lower.contains("third") ->
        Icons.Rounded.MilitaryTech to BronzeMedal
      lower.contains("kill") ->
        Icons.Rounded.Bolt to CyanNeon
      else ->
        Icons.Rounded.Star to CyanBright
    }
    PrizeRowData(
      title = title.ifBlank { line },
      subtitle = "",
      amountText = amount,
      accent = accent,
      icon = icon,
    )
  }
}

fun resolvePrizeRows(tournament: Tournament): List<PrizeRowData> {
  val custom = parseCustomPrizeLines(tournament.prizeBreakdownNote)
  return custom.ifEmpty { buildPrizeRows(tournament) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrizePoolBreakdownSheet(
  tournament: Tournament,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val rows = remember(tournament.id, tournament.prizeBreakdownNote, tournament.prizePoolPkr, tournament.perKillPkr, tournament.categoryEnum, tournament.maxSlots) {
    resolvePrizeRows(tournament)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = NavySurface,
    contentColor = NavyTextPrimary,
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 6.dp)
          .width(44.dp)
          .height(4.dp)
          .clip(RoundedCornerShape(50))
          .background(CyanNeon.copy(alpha = 0.45f)),
      )
    },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      // Glowing Star Icon at top
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(62.dp)
          .clip(CircleShape)
          .background(CyanContainer)
          .border(1.5.dp, CyanNeon.copy(alpha = 0.85f), CircleShape),
      ) {
        Icon(
          imageVector = Icons.Rounded.Star,
          contentDescription = null,
          tint = TrophyGold,
          modifier = Modifier.size(32.dp),
        )
      }

      Spacer(Modifier.height(12.dp))

      Text(
        text = "PRIZE POOL BREAKDOWN",
        style = MaterialTheme.typography.headlineMedium.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp,
        ),
        color = NavyTextPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "${tournament.title} • ${tournament.categoryEnum.label}",
        style = MaterialTheme.typography.bodySmall,
        color = CyanBright,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(Modifier.height(16.dp))

      // Total Pool Summary Strip
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = NavyCardInner,
        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Text(
            text = "TOTAL PRIZE POOL",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = NavyTextSecondary,
          )
          Text(
            text = formatPkr(tournament.prizePoolPkr),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TrophyGold,
          )
        }
      }

      Spacer(Modifier.height(12.dp))

      // Breakdown Rows (scrollable for long multi-line lists)
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 320.dp)
          .verticalScroll(rememberScrollState()),
      ) {
        rows.forEach { row ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, row.accent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(row.accent.copy(alpha = 0.14f)),
                ) {
                  Icon(
                    imageVector = row.icon,
                    contentDescription = null,
                    tint = row.accent,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NavyTextPrimary,
                  )
                  if (row.subtitle.isNotBlank()) {
                    Text(
                      text = row.subtitle,
                      style = MaterialTheme.typography.labelSmall,
                      color = NavyTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              if (row.amountText.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                  text = row.amountText,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = row.accent,
                  textAlign = TextAlign.End,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))

      Button(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = CyanNeon,
          contentColor = NavyDeep,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("prize_breakdown_got_it"),
      ) {
        Text(
          text = "GOT IT",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
          ),
        )
      }
    }
  }
}

fun parseRulesList(rawRules: String): List<String> {
  val normalized = rawRules.replace("\r\n", "\n").replace('\r', '\n').trim()
  if (normalized.isEmpty()) {
    return listOf(
      "Mobile devices only — emulators, triggers, and hacks are strictly prohibited.",
      "No teaming, ghosting, or stream sniping during the match.",
      "Join the custom room 10 minutes before the scheduled start time.",
      "Room ID and Password unlock automatically for registered players.",
    )
  }
  val splitLines = normalized
    .split('\n')
    .map { it.trim().trimStart('-', '•', '*', ' ') }
    .filter { it.isNotBlank() }
  return if (splitLines.isEmpty()) listOf(normalized) else splitLines
}

@Composable
fun MatchRulesDialog(
  tournament: Tournament,
  onDismiss: () -> Unit,
) {
  val rules = remember(tournament.rulesNote) { parseRulesList(tournament.rulesNote) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = NavyCard,
      border = BorderStroke(1.2.dp, CyanNeon.copy(alpha = 0.65f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(20.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CyanContainer)
                .border(1.dp, CyanNeon.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            ) {
              Icon(
                imageVector = Icons.Rounded.Gavel,
                contentDescription = null,
                tint = CyanNeon,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "MATCH RULES",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                ),
                color = NavyTextPrimary,
              )
              Text(
                text = tournament.title,
                style = MaterialTheme.typography.labelSmall,
                color = CyanBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close rules",
              tint = NavyTextSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        HorizontalDivider(color = NavyBorder.copy(alpha = 0.7f))

        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 340.dp)
            .verticalScroll(rememberScrollState()),
        ) {
          rules.forEachIndexed { index, rule ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = NavyCardInner,
              border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(CyanContainer),
                ) {
                  Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyanNeon,
                  )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                  text = rule,
                  style = MaterialTheme.typography.bodyMedium,
                  color = NavyTextPrimary,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(2.dp))

        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CyanNeon,
            contentColor = NavyDeep,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("rules_dialog_got_it"),
        ) {
          Text(
            text = "GOT IT",
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 1.sp,
            ),
          )
        }
      }
    }
  }
}

@Composable
fun CyberBalanceChip(
  balancePkr: Long,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = NavyCard,
    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.65f)),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .testTag("wallet_balance_chip"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(TrophyGold),
      )
      Spacer(Modifier.width(6.dp))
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
fun CyberModeFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (selected) CyanNeon else NavyCard,
    border = BorderStroke(
      width = if (selected) 0.dp else 1.dp,
      color = if (selected) Color.Transparent else NavyBorder,
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(40.dp)
      .testTag("mode_pill_${label.lowercase(Locale.US)}"),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 16.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp,
        ),
        color = if (selected) NavyDeep else NavyTextSecondary,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun CyberEmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = NavyCard,
    border = BorderStroke(1.dp, NavyBorder),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(CyanContainer)
          .border(1.dp, CyanNeon.copy(alpha = 0.45f), CircleShape),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = CyanNeon,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = NavyTextPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = NavyTextSecondary,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(14.dp))
        Button(
          onClick = onAction,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CyanNeon,
            contentColor = NavyDeep,
          ),
          modifier = Modifier.height(48.dp),
        ) {
          Text(actionLabel, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun CyberStatusBadge(
  text: String,
  isOpen: Boolean,
  modifier: Modifier = Modifier,
) {
  val bg = if (isOpen) PlasmaEmeraldContainer else PlasmaCrimsonContainer
  val fg = if (isOpen) PlasmaEmerald else PlasmaCrimson
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.55f)),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
      Icon(
        imageVector = if (isOpen) Icons.Rounded.Verified else Icons.Rounded.Close,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(12.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = fg,
        maxLines = 1,
      )
    }
  }
}
