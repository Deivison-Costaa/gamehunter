package com.dealhunter.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.OnSuccess
import com.dealhunter.app.core.ui.theme.OnSurface
import com.dealhunter.app.core.ui.theme.PillShape
import com.dealhunter.app.core.ui.theme.PriceSmallTextStyle
import com.dealhunter.app.core.ui.theme.PriceTextStyle
import com.dealhunter.app.core.ui.theme.Primary
import com.dealhunter.app.core.ui.theme.Success

enum class PriceTagType { CURRENT, ORIGINAL, DISCOUNT, FREE }

@Composable
fun PriceTag(
    price: String,
    type: PriceTagType = PriceTagType.CURRENT,
    modifier: Modifier = Modifier,
    style: TextStyle = PriceTextStyle,
) {
    val (color, bgColor) =
        when (type) {
            PriceTagType.CURRENT -> Primary to Color(0x1A00E5C8)
            PriceTagType.ORIGINAL -> OnSurface to Color.Transparent
            PriceTagType.DISCOUNT -> Success to Color.Black
            PriceTagType.FREE -> Success to Color(0x2600C896)
        }
    val textDecoration = if (type == PriceTagType.ORIGINAL) TextDecoration.LineThrough else TextDecoration.None
    Text(
        text = price,
        style = style.copy(color = color, textDecoration = textDecoration),
        modifier =
            modifier
                .clip(PillShape)
                .background(bgColor)
                .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun PriceRow(
    currentPrice: String,
    originalPrice: String?,
    discountPercent: Int?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (discountPercent != null && discountPercent > 0) {
            PriceTag(price = "-$discountPercent%", type = PriceTagType.DISCOUNT, style = PriceSmallTextStyle)
        }
        PriceTag(price = currentPrice)
        if (originalPrice != null) {
            PriceTag(price = originalPrice, type = PriceTagType.ORIGINAL, style = PriceSmallTextStyle)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun PriceTagPreview() {
    DealHunterTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PriceRow(currentPrice = "R$ 29,90", originalPrice = "R$ 99,90", discountPercent = 70)
            PriceTag(price = "GRÁTIS", type = PriceTagType.FREE)
        }
    }
}
