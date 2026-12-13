package ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class SemanticColors(
    val infoContainer: Color,
    val onInfoContainer: Color,
    val infoAccent: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val warningAccent: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val errorAccent: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val successAccent: Color,
)

private val LightSemanticColors = SemanticColors(
    infoContainer = Color(0xFFF0F9FF),
    onInfoContainer = Color(0xFF0C4A6E),
    infoAccent = Color(0xFF0284C7),
    warningContainer = Color(0xFFFFFBEB),
    onWarningContainer = Color(0xFF78350F),
    warningAccent = Color(0xFFD97706),
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFF7F1D1D),
    errorAccent = Color(0xFFDC2626),
    successContainer = Color(0xFFECFDF5),
    onSuccessContainer = Color(0xFF064E3B),
    successAccent = Color(0xFF16A34A),
)

private val DarkSemanticColors = SemanticColors(
    infoContainer = Color(0xFF18222B),
    onInfoContainer = Color(0xFFD0EBFF),
    infoAccent = Color(0xFF38BDF8),
    warningContainer = Color(0xFF232018),
    onWarningContainer = Color(0xFFEEDBB0),
    warningAccent = Color(0xFFF5B841),
    errorContainer = Color(0xFF2B1A1C),
    onErrorContainer = Color(0xFFFECACA),
    errorAccent = Color(0xFFF87171),
    successContainer = Color(0xFF15261D),
    onSuccessContainer = Color(0xFFC6F6D5),
    successAccent = Color(0xFF3DDC84),
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val AabToApkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val AabToApkTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AabToApkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AabToApkShapes,
            typography = AabToApkTypography,
            content = content,
        )
    }
}
