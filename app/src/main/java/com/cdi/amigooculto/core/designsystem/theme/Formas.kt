package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** `Shapes` do Material = `radius.xs…xl` do `tokens.json` (6/10/16/24/32 dp); `full` é [CircleShape] (DS §4.4). */
val AmigoShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Os raios do §4.4 como valores (`radius.*`). */
@Immutable
class AmigoRadius {
    val none: Dp = 0.dp
    val xs: Dp = 6.dp
    val sm: Dp = 10.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val full: Dp = 999.dp

    /** Pílula: botões e chips. */
    val pilula: Shape = CircleShape
}
