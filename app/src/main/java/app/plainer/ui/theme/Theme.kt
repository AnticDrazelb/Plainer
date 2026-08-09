package app.plainer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One dark scheme only. A head unit sits in a dim cabin at night and behind
 * glare during the day; a light theme is worse in both cases.
 */
private val PlainerColors = darkColorScheme(
    primary = Color(0xFF3D8BFD),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF15325C),
    onPrimaryContainer = Color(0xFFD6E5FF),
    secondary = Color(0xFF2AA9A0),
    onSecondary = Color(0xFF00201E),
    tertiary = Color(0xFFE2453C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFF08080A),
    onBackground = Color(0xFFF3F3F6),
    surface = Color(0xFF141417),
    onSurface = Color(0xFFF3F3F6),
    surfaceVariant = Color(0xFF232329),
    onSurfaceVariant = Color(0xFFBFBFC8),
    outline = Color(0xFF3A3A42),
    error = Color(0xFFFF6B60),
)

/** Type is a step or two larger than phone defaults — this is read at arm's length. */
private val PlainerTypography = Typography(
    displaySmall = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
)

object PlainerDimens {
    val panelRadius = 26.dp
    val panelGap = 10.dp
    val screenPadding = 14.dp
    val dockIcon = 58.dp
    val transportButton = 64.dp
}

object PlainerShapes {
    val panel = RoundedCornerShape(PlainerDimens.panelRadius)
    val tile = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(50)
}

@Composable
fun PlainerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlainerColors,
        typography = PlainerTypography,
        content = content,
    )
}
