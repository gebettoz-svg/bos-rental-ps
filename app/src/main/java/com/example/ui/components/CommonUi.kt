package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ConsoleType
import com.example.data.formatRupiahShort
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LoungeBorder
import com.example.ui.theme.LoungeSurfaceElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.WarmAmber
import java.util.Locale

@Composable
fun ConsoleBadge(type: ConsoleType, modifier: Modifier = Modifier) {
    val bg = when (type) {
        ConsoleType.PS2 -> Color(0xFF1E293B)
        ConsoleType.PS3 -> Color(0xFF172554)
        ConsoleType.PS4 -> Color(0xFF0C4A6E)
        ConsoleType.PS5 -> Color(0xFF312E81)
    }
    val fg = when (type) {
        ConsoleType.PS2 -> Color(0xFFCBD5E1)
        ConsoleType.PS3 -> NeonCyan
        ConsoleType.PS4 -> Color(0xFF7DD3FC)
        ConsoleType.PS5 -> Color(0xFFE0E7FF)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = type.shortName,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = color,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun TopHudRow(
    cash: Long,
    day: Int,
    starRating: Double,
    modifier: Modifier = Modifier,
    level: Int? = null
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HudMetricChip(
            icon = Icons.Rounded.AccountBalanceWallet,
            label = "Kas",
            value = formatRupiahShort(cash),
            tint = WarmAmber,
            container = ColorTokens.AmberContainer,
            modifier = Modifier.weight(1.2f)
        )
        HudMetricChip(
            icon = Icons.Rounded.WbSunny,
            label = if (level != null) "Hari $day" else "Hari",
            value = if (level != null) "Lv $level" else "Hari $day",
            tint = NeonCyan,
            container = LoungeSurfaceElevated,
            modifier = Modifier.weight(0.95f)
        )
        HudMetricChip(
            icon = Icons.Rounded.Star,
            label = "Rating",
            value = String.format(Locale.US, "%.1f", starRating),
            tint = NeonEmerald,
            container = ColorTokens.EmeraldContainer,
            modifier = Modifier.weight(0.85f)
        )
    }
}

@Composable
private fun HudMetricChip(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LoungeBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ConsoleAccentColor(type: ConsoleType): Color = when (type) {
    ConsoleType.PS2 -> Color(0xFF94A3B8)
    ConsoleType.PS3 -> NeonCyan
    ConsoleType.PS4 -> Color(0xFF38BDF8)
    ConsoleType.PS5 -> ElectricViolet
}
