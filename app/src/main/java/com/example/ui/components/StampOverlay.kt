package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StampContent
import com.example.model.StampStyle
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StampAccentSky
import com.example.ui.theme.StampAccentViolet
import com.example.ui.theme.StampAccentYellow
import com.example.ui.theme.ViewfinderScrim
import com.example.ui.theme.ViewfinderTextPrimary
import com.example.ui.theme.ViewfinderTextSecondary

@Composable
fun StampOverlay(
    stamp: StampContent,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showBrandMark: Boolean = true,
) {
    val hasDateTime = stamp.dateLine.isNotBlank() || stamp.timeLine.isNotBlank()
    val hasLocation = !stamp.locationLine.isNullOrBlank()
    val hasCoords = !stamp.coordinatesLine.isNullOrBlank()
    val hasMemo = !stamp.memoLine.isNullOrBlank()
    if (!hasDateTime && !hasLocation && !hasCoords && !hasMemo) return

    val useShadow = stamp.style == StampStyle.SHADOW
    val shadow = Shadow(
        color = if (useShadow) Color(0xDC000000) else Color(0x8A000000),
        offset = Offset(0f, if (useShadow) 3f else 1.5f),
        blurRadius = if (useShadow) 10f else 4f,
    )

    val timeSize: TextUnit = if (compact) 16.sp else 18.sp
    val dateSize: TextUnit = if (compact) 10.sp else 11.5.sp
    val locSize: TextUnit = if (compact) 12.sp else 13.sp
    val coordSize: TextUnit = if (compact) 10.sp else 10.5.sp
    val memoSize: TextUnit = if (compact) 12.sp else 13.5.sp

    val backgroundBrush = if (stamp.style == StampStyle.BANNER) {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.35f to ViewfinderScrim.copy(alpha = 0.48f),
            0.72f to ViewfinderScrim.copy(alpha = 0.78f),
            1f to ViewfinderScrim.copy(alpha = 0.90f),
        )
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundBrush)
            .padding(
                start = if (compact) 14.dp else 16.dp,
                end = if (compact) 14.dp else 16.dp,
                top = if (compact) 28.dp else 36.dp,
                bottom = if (compact) 14.dp else 16.dp,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Signature yellow → sky → violet vertical accent bar
            Box(
                modifier = Modifier
                    .width(if (compact) 3.dp else 4.dp)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                StampAccentYellow,
                                StampAccentSky,
                                StampAccentViolet,
                            ),
                        ),
                    ),
            )
            Spacer(modifier = Modifier.width(if (compact) 9.dp else 11.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (hasDateTime) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (stamp.timeLine.isNotBlank()) {
                                Text(
                                    text = stamp.timeLine,
                                    style = TextStyle(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = timeSize,
                                        color = ViewfinderTextPrimary,
                                        shadow = shadow,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            if (stamp.dateLine.isNotBlank()) {
                                Text(
                                    text = stamp.dateLine.uppercase(),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = dateSize,
                                        letterSpacing = 0.6.sp,
                                        color = StampAccentYellow,
                                        shadow = shadow,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }

                        if (showBrandMark && !compact) {
                            Text(
                                text = "TIMESTAMPCAM",
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 8.5.sp,
                                    letterSpacing = 1.2.sp,
                                    color = ViewfinderTextPrimary.copy(alpha = 0.68f),
                                    shadow = shadow,
                                ),
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                            )
                        }
                    }
                }

                if (hasLocation || hasCoords) {
                    Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))
                }

                if (hasLocation) {
                    Text(
                        text = stamp.locationLine.orEmpty(),
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = locSize,
                            lineHeight = locSize * 1.25f,
                            color = ViewfinderTextSecondary,
                            shadow = shadow,
                        ),
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hasCoords) {
                    Text(
                        text = stamp.coordinatesLine.orEmpty(),
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = coordSize,
                            color = StampAccentSky,
                            shadow = shadow,
                        ),
                        maxLines = 1,
                    )
                }

                if (hasMemo) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stamp.memoLine.orEmpty(),
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = memoSize,
                            lineHeight = memoSize * 1.28f,
                            color = ViewfinderTextPrimary,
                            shadow = shadow,
                        ),
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
