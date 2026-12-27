package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskColors

private val CardShape = RoundedCornerShape(16.dp)

/**
 * A rounded dark card with an optional small coloured label at the top,
 * an optional dim note on the right, and any content below.
 * With neither label nor note, the card is just the rounded box.
 * [background], [borderColor] and [borderWidth] let a card stand out (the next meeting does).
 */
@Composable
fun DeskCard(
    modifier: Modifier = Modifier,
    label: String? = null,
    labelColor: Color = DeskColors.TextDim,
    trailing: String? = null,
    background: Color = DeskColors.Card,
    borderColor: Color = DeskColors.Border,
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(background)
            .border(borderWidth, borderColor, CardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (label != null || trailing != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label?.uppercase().orEmpty(),
                    color = labelColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (trailing != null) {
                    Text(text = trailing, color = DeskColors.TextDim, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        content()
    }
}

@Preview(widthDp = 260, heightDp = 170)
@Composable
fun DeskCardPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeskColors.Background)
            .padding(12.dp)
    ) {
        DeskCard(
            label = "Forecast",
            labelColor = DeskColors.Purple,
            trailing = "Dhaka",
            modifier = Modifier.fillMaxSize()
        ) {
            Text("Card content goes here", color = DeskColors.Text, fontSize = 14.sp)
        }
    }
}
