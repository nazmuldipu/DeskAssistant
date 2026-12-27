package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors

private val ButtonShape = RoundedCornerShape(12.dp)

/**
 * Start a 25 or 50 minute focus session, or open the Office page.
 * Sits on the background without a card, like the timer controls on the Office page.
 */
@Composable
fun FocusButtons(
    onStart: (minutes: Int) -> Unit,
    onOpenOffice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FocusButton("▶  25 min", DeskColors.Pink, Modifier.weight(1f)) { onStart(25) }
        FocusButton("▶  50 min", DeskColors.Pink, Modifier.weight(1f)) { onStart(50) }
        FocusButton("Office  →", DeskColors.TextDim, Modifier.weight(1f), onOpenOffice)
    }
}

@Composable
private fun FocusButton(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(ButtonShape)
            .background(DeskColors.CardRaised)
            .border(1.dp, accent.copy(alpha = 0.5f), ButtonShape)
            .clickable(onClick = onClick)
    ) {
        Text(text, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Preview(widthDp = 500, heightDp = 70)
@Composable
private fun FocusButtonsPreview() = DeskAssistantTheme {
    Box(Modifier.background(DeskColors.Background).padding(10.dp)) {
        FocusButtons(onStart = {}, onOpenOffice = {})
    }
}
