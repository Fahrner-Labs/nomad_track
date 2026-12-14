package com.fahrnerlabs.nomadtrack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

enum class FlagMuting(val saturation: Float, val brightness: Float) {
    None(1f, 1f),
    Level1(0.75f, 0.92f),
    Level2(0.5f, 0.85f),
}

object CountryBadgeDefaults {
    val minimumFlagSize: Dp = 40.dp
    val countryHeaderSize: Dp = 56.dp
    val currentStaySize: Dp = 44.dp
    val rowSize: Dp = 40.dp
}

internal sealed interface CountryBadgeVisual {
    data class Flag(@param:DrawableRes val drawableRes: Int) : CountryBadgeVisual
    data class Neutral(val code: String) : CountryBadgeVisual
}

internal fun resolveCountryBadgeVisual(countryCode: String, size: Dp): CountryBadgeVisual {
    val code = countryCode.trim().uppercase()
    val drawableRes = countryFlagDrawables[code]
    return if (size >= CountryBadgeDefaults.minimumFlagSize && drawableRes != null) {
        CountryBadgeVisual.Flag(drawableRes)
    } else {
        CountryBadgeVisual.Neutral(code.ifEmpty { "?" })
    }
}

@Composable
fun CountryBadge(
    countryCode: String,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    muting: FlagMuting = FlagMuting.None,
) {
    when (val visual = resolveCountryBadgeVisual(countryCode, size)) {
        is CountryBadgeVisual.Flag -> Image(
            painter = painterResource(visual.drawableRes),
            contentDescription = contentDescription,
            colorFilter = muting.colorFilter(),
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    CircleShape,
                ),
        )
        is CountryBadgeVisual.Neutral -> NeutralCodeBadge(
            code = visual.code,
            size = size,
            modifier = modifier,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun NeutralCodeBadge(
    code: String,
    size: Dp,
    modifier: Modifier,
    contentDescription: String?,
) {
    val fontSize = with(LocalDensity.current) { (size.toPx() * 0.34f).toSp() }
    val semanticsModifier = if (contentDescription != null) {
        Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.nomadColors.badge)
            .border(
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                CircleShape,
            )
            .then(semanticsModifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = code,
            color = MaterialTheme.nomadColors.ink,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun FlagMuting.colorFilter(): ColorFilter? {
    if (this == FlagMuting.None) return null
    val inverse = 1f - saturation
    val red = 0.213f * inverse
    val green = 0.715f * inverse
    val blue = 0.072f * inverse
    val scale = brightness
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                (red + saturation) * scale, green * scale, blue * scale, 0f, 0f,
                red * scale, (green + saturation) * scale, blue * scale, 0f, 0f,
                red * scale, green * scale, (blue + saturation) * scale, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}
