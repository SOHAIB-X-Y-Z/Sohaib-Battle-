package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.VoidObsidian
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
  onTimeout: () -> Unit,
  durationMillis: Long = 3000L,
) {
  LaunchedEffect(durationMillis) {
    delay(durationMillis)
    onTimeout()
  }

  val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "logo_pulse",
  )

  val starPositions = remember {
    val rng = Random(7)
    List(44) { Triple(rng.nextFloat(), rng.nextFloat(), 1f + rng.nextFloat() * 2.2f) }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF0A0620), VoidObsidian, Color(0xFF0B0A1F)),
        ),
      )
      .testTag("splash_screen"),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(NeonViolet.copy(alpha = 0.34f), Color.Transparent),
          center = Offset(size.width * 0.5f, size.height * 0.44f),
          radius = size.width * 0.8f,
        ),
        radius = size.width * 0.8f,
        center = Offset(size.width * 0.5f, size.height * 0.44f),
      )
      starPositions.forEach { (fx, fy, r) ->
        drawCircle(
          color = Color.White.copy(alpha = 0.32f),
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
        .padding(32.dp),
    ) {
      // Big Sohaib Battle Logo centerpiece
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(228.dp)
          .scale(pulseScale)
          .clip(CircleShape)
          .border(
            width = 4.dp,
            brush = Brush.sweepGradient(
              listOf(NeonVioletBright, CyberBlue, TrophyGold, NeonViolet, NeonVioletBright),
            ),
            shape = CircleShape,
          ),
      ) {
        Image(
          painter = painterResource(id = R.drawable.sohaib_battle_logo),
          contentDescription = stringResource(R.string.cd_app_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(218.dp)
            .clip(CircleShape),
        )
      }

      Spacer(Modifier.height(28.dp))

      Text(
        text = "SOHAIB BATTLE",
        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = stringResource(R.string.tagline),
        style = MaterialTheme.typography.labelLarge,
        color = NeonVioletBright,
      )

      Spacer(Modifier.height(48.dp))

      // Circular loading indicator positioned below the big logo
      CircularProgressIndicator(
        color = NeonVioletBright,
        trackColor = NeonViolet.copy(alpha = 0.2f),
        strokeWidth = 4.dp,
        strokeCap = StrokeCap.Round,
        modifier = Modifier
          .size(48.dp)
          .testTag("splash_circular_loader"),
      )

      Spacer(Modifier.height(14.dp))

      Text(
        text = stringResource(R.string.loading_arena),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
