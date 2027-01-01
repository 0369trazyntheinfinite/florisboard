package dev.patrickgold.florisboard.ime.keyboard3.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import dev.patrickgold.florisboard.R
import org.florisboard.lib.snygg.SnyggQueryAttributes
import org.florisboard.lib.snygg.ui.SnyggText
import org.k3lp.lib.text.K3Descriptor
import org.k3lp.lib.text.K3String
import org.k3lp.lib.text.K3StringOrDescriptor

@Composable
fun Display3(
    display: K3StringOrDescriptor,
    modifier: Modifier = Modifier,
    elementName: String? = null,
    attributes: SnyggQueryAttributes = emptyMap(),
) {
    val blackmoorFont = remember { FontFamily(Font(R.font.blackmoor_plain)) }

    when (display) {
        is K3String -> {
            val text = remember(display) { display.toText() }
            val isNecronSymbol = remember(text) {
                text.isNotEmpty() && !text[0].isLetterOrDigit() && !text[0].isWhitespace()
            }
            val baseStyle = LocalTextStyle.current
            val customStyle = if (isNecronSymbol) {
                baseStyle.copy(
                    fontFamily = blackmoorFont,
                    color = Color(0xFF00FF66),
                    shadow = Shadow(
                        color = Color(0xCC00FF66),
                        offset = Offset(0f, 0f),
                        blurRadius = 12f,
                    ),
                )
            } else {
                baseStyle.copy(
                    fontFamily = blackmoorFont,
                    shadow = Shadow(
                        color = Color(0x99FFB000),
                        offset = Offset(0f, 0f),
                        blurRadius = 8f,
                    ),
                )
            }
            CompositionLocalProvider(LocalTextStyle provides customStyle) {
                SnyggText(
                    text = text,
                    modifier = modifier,
                    elementName = elementName,
                    attributes = attributes,
                )
            }
        }
        is K3Descriptor -> {
            Icon3(
                value = display,
                modifier = modifier,
                elementName = elementName,
                attributes = attributes,
            )
        }
    }
}
