package cc.yapcam.yapscroll

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Blue = Color(0xFF438CFF)
val Ground = Color(0xFF101214)
val Card = Color(0xFF1B1E22)
val Line = Color(0x26FFFFFF)
val Quiet = Color(0xFFB4B8BE)
val Red = Color(0xFFFF453A)

@Composable
fun YapTheme(content: @Composable () -> Unit) {
    MaterialTheme(darkColorScheme(primary = Blue, onPrimary = Color(0xFF00102B), secondary = Blue, background = Ground, onBackground = Color.White, surface = Ground, onSurface = Color.White,
        surfaceVariant = Card, onSurfaceVariant = Quiet, surfaceContainerLow = Color(0xFF15181B), surfaceContainer = Card, surfaceContainerHigh = Card, surfaceContainerHighest = Color(0xFF2A2E34), outline = Line, error = Red)) {
        CompositionLocalProvider(LocalContentColor provides Color.White, LocalTextStyle provides LocalTextStyle.current.copy(fontSize = 16.sp, lineHeight = 22.sp), content = content)
    }
}

@Composable
fun RoundIcon(@DrawableRes icon: Int, label: String, modifier: Modifier = Modifier, size: Dp = 48.dp, ground: Color = Color(0x99000000), tint: Color = Color.White, enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.size(size).clip(CircleShape).background(ground).clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), label, Modifier.size(size * 0.46f), tint = tint.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

@Composable
fun WideButton(text: String, modifier: Modifier = Modifier, filled: Boolean = true, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.defaultMinSize(minHeight = 54.dp).clip(shape).background(if (filled) Blue.copy(alpha = if (enabled) 1f else 0.4f) else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(BorderStroke(1.dp, Line), shape)).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (filled) Color(0xFF00102B) else Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

@Composable
fun Chip(modifier: Modifier = Modifier, ground: Color = Color(0xB3000000), onClick: (() -> Unit)? = null, padding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp), content: @Composable RowScope.() -> Unit) {
    Row(modifier.clip(RoundedCornerShape(20.dp)).background(ground).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(padding), verticalAlignment = Alignment.CenterVertically, content = content)
}
