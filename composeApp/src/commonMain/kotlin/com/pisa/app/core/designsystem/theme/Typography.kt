package com.pisa.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.pisa.app.resources.Res
import com.pisa.app.resources.caprasimo_regular
import com.pisa.app.resources.nunito
import org.jetbrains.compose.resources.Font

/** Material 3 defaults; sizes, line heights and letter spacing are kept, only the font families change. */
private val BaseTypography = Typography()

/**
 * Text of a question: as large as [Typography.titleLarge], but set in Nunito like other running text
 * (`titleLarge` itself is a Caprasimo heading). Medium weight from [Typography.titleMedium].
 */
val Typography.question: TextStyle
    get() = titleMedium.copy(
        fontSize = titleLarge.fontSize,
        lineHeight = titleLarge.lineHeight,
        letterSpacing = titleLarge.letterSpacing,
    )

/**
 * App typography: Caprasimo for headings (display, headline and `titleLarge`, which the top app bar uses),
 * Nunito for everything else, including buttons (`labelLarge`).
 *
 * Caprasimo ships a single Regular weight, so heading styles stay at [FontWeight.Normal] to avoid a
 * synthetic bold. Nunito is a variable font; each weight below selects its instance via font variation.
 * Licenses: `composeResources/files/licenses/` (SIL Open Font License 1.1).
 */
@Composable
internal fun pisaTypography(): Typography {
    val caprasimo = FontFamily(Font(Res.font.caprasimo_regular, FontWeight.Normal))
    val nunito = FontFamily(
        Font(Res.font.nunito, FontWeight.Normal),
        Font(Res.font.nunito, FontWeight.Medium),
        Font(Res.font.nunito, FontWeight.SemiBold),
        Font(Res.font.nunito, FontWeight.Bold),
    )
    return remember(caprasimo, nunito) {
        fun TextStyle.heading() = copy(fontFamily = caprasimo, fontWeight = FontWeight.Normal)
        fun TextStyle.text() = copy(fontFamily = nunito)
        with(BaseTypography) {
            Typography(
                displayLarge = displayLarge.heading(),
                displayMedium = displayMedium.heading(),
                displaySmall = displaySmall.heading(),
                headlineLarge = headlineLarge.heading(),
                headlineMedium = headlineMedium.heading(),
                headlineSmall = headlineSmall.heading(),
                titleLarge = titleLarge.heading(),
                titleMedium = titleMedium.text(),
                titleSmall = titleSmall.text(),
                bodyLarge = bodyLarge.text(),
                bodyMedium = bodyMedium.text(),
                bodySmall = bodySmall.text(),
                labelLarge = labelLarge.text(),
                labelMedium = labelMedium.text(),
                labelSmall = labelSmall.text(),
            )
        }
    }
}
