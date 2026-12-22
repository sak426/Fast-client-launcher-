package com.ansh.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AnshLaunchScreen(
    profile: McProfile,
    account: McAccount,
    progress: LaunchProgress,
    logs: List<String>,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    var showLogs by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val animatedProgress by animateFloatAsState(
        targetValue = progress.percent.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "launch_progress"
    )

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    BackHandler {
        if (progress.isError || progress.isComplete) {
            onCancel()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A1412), Color(0xFF090B10)),
                    radius = 900f
                )
            )
            .padding(20.dp)
    ) {
        // Top Bar: Profile Badge + Toggle Logs + Cancel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(AnshColors.CardBg.copy(alpha = 0.85f))
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (progress.isError) AnshColors.OfflineDot else AnshColors.OrangeAccent)
                )
                Text(
                    text = "${profile.name} • ${profile.mcVersion} (${profile.loader})",
                    color = AnshColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (showLogs) "Hide Logs" else "Show Logs",
                    color = AnshColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { showLogs = !showLogs }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )

                Text(
                    text = if (progress.isError) "Close" else "Cancel",
                    color = AnshColors.OfflineDot,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.OfflineDot.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable { onCancel() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Center FastClient-style Logo + Progress Bar
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(AnshColors.CardBg)
                    .border(
                        width = 2.dp,
                        color = if (progress.isError) AnshColors.OfflineDot else AnshColors.OrangeAccent,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Ansh Client Logo",
                    modifier = Modifier.size(54.dp)
                )
            }

            Text(
                text = "ANSH CLIENT",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )

            Text(
                text = "Account: ${account.username} (${account.accountType})",
                color = AnshColors.TextMuted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Stage Title & Percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = progress.stageTitle,
                    color = if (progress.isError) AnshColors.OfflineDot else AnshColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    color = if (progress.isError) AnshColors.OfflineDot else AnshColors.OrangeAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(AnshColors.CardBgElevated)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(99.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (progress.isError) {
                                Brush.horizontalGradient(listOf(AnshColors.OfflineDot, Color(0xFFEF4444)))
                            } else {
                                Brush.horizontalGradient(listOf(AnshColors.OrangeAccent, Color(0xFFFFB057)))
                            }
                        )
                )
            }

            if (progress.isError) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = AnshColors.OrangeAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Retry Launch", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Live Console Logs Box
            if (showLogs) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF06070A))
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(logs) { line ->
                            val lineColor = when {
                                line.contains("[Error]", ignoreCase = true) -> AnshColors.OfflineDot
                                line.contains("[Fabric]", ignoreCase = true) -> Color(0xFF60A5FA)
                                line.contains("[Download]", ignoreCase = true) -> AnshColors.OrangeAccent
                                else -> AnshColors.TextSecondary
                            }
                            Text(
                                text = line,
                                color = lineColor,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
