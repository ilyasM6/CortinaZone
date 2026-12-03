package com.cortinazone.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cortinazone.app.ui.theme.AccentOrange

/**
 * Contour coloré affiché quand l'élément reçoit le focus D-pad (Android TV).
 * À placer AVANT `.clickable(...)` dans la chaîne de modificateurs.
 */
fun Modifier.tvFocusBorder(
    color: Color = AccentOrange,
    width: Dp = 2.dp,
    shape: Shape = RoundedCornerShape(8.dp),
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    onFocusChanged { focused = it.isFocused }
        .border(if (focused) width else 0.dp, color, shape)
}
