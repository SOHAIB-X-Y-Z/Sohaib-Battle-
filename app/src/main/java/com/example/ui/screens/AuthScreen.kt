package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.ErrorStateBanner
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoidObsidian
import kotlin.random.Random

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  // Silent auto sign-in attempt on startup (single option request)
  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  val starPositions = remember {
    val rng = Random(42)
    List(48) { Triple(rng.nextFloat(), rng.nextFloat(), 1f + rng.nextFloat() * 2.2f) }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF0A0620), VoidObsidian, Color(0xFF0B0A1F)),
        ),
      ),
  ) {
    // Cosmic starfield & radial violet aura matching user's Sohaib Battle logo
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(NeonViolet.copy(alpha = 0.28f), Color.Transparent),
          center = Offset(size.width * 0.5f, size.height * 0.27f),
          radius = size.width * 0.72f,
        ),
        radius = size.width * 0.72f,
        center = Offset(size.width * 0.5f, size.height * 0.27f),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(CyberBlue.copy(alpha = 0.16f), Color.Transparent),
          center = Offset(size.width * 0.15f, size.height * 0.72f),
          radius = size.width * 0.55f,
        ),
        radius = size.width * 0.55f,
        center = Offset(size.width * 0.15f, size.height * 0.72f),
      )
      starPositions.forEach { (fx, fy, r) ->
        drawCircle(
          color = Color.White.copy(alpha = 0.35f),
          radius = r,
          center = Offset(size.width * fx, size.height * fy),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 32.dp)
        .widthIn(max = 480.dp)
        .align(Alignment.Center),
    ) {
      // Sohaib Battle user-uploaded logo centerpiece
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(168.dp)
          .clip(CircleShape)
          .border(
            width = 3.dp,
            brush = Brush.sweepGradient(listOf(NeonVioletBright, CyberBlue, TrophyGold, NeonViolet, NeonVioletBright)),
            shape = CircleShape,
          ),
      ) {
        Image(
          painter = painterResource(id = R.drawable.sohaib_battle_logo),
          contentDescription = stringResource(R.string.cd_app_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(162.dp)
            .clip(CircleShape),
        )
      }

      Spacer(Modifier.height(22.dp))

      Surface(
        shape = RoundedCornerShape(50),
        color = DeepVioletContainer,
        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = PlasmaEmerald,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.no_local_storage_badge),
            style = MaterialTheme.typography.labelSmall,
            color = NeonVioletBright,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Text(
        text = "SOHAIB BATTLE",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "Compete in daily Free Fire custom rooms, track live scores, and win PKR prize pools.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )

      Spacer(Modifier.height(26.dp))

      // 3 compact feature cards
      Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        FeatureHighlightRow(
          icon = Icons.Rounded.EmojiEvents,
          tint = TrophyGold,
          title = "PKR Prize Pools & Per-Kill Rewards",
          subtitle = "Solo, Duo, Squad & Clash Squad rooms daily",
        )
        FeatureHighlightRow(
          icon = Icons.Rounded.Bolt,
          tint = CyberBlue,
          title = "Protected Room ID & Password",
          subtitle = "Unlocked live in Firebase for joined players",
        )
        FeatureHighlightRow(
          icon = Icons.Rounded.AccountBalanceWallet,
          tint = PlasmaEmerald,
          title = "Real-Time PKR Wallet",
          subtitle = "Watch-ad PKR earnings & withdrawal requests",
        )
      }

      Spacer(Modifier.height(28.dp))

      if (errorMessage != null) {
        ErrorStateBanner(message = errorMessage!!)
        Spacer(Modifier.height(14.dp))
      }

      Button(
        onClick = {
          errorMessage = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { isLoading = false },
          )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = NeonViolet,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(12.dp))
          Text("Connecting...", style = MaterialTheme.typography.titleMedium)
        } else {
          Icon(
            imageVector = Icons.Rounded.Login,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.sign_in_google),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Text(
        text = "Secured by Google Sign-In • Session stays active automatically across app restarts",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun FeatureHighlightRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  subtitle: String,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = ArenaCard,
    border = BorderStroke(1.dp, ArenaBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(14.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(tint.copy(alpha = 0.16f)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}
