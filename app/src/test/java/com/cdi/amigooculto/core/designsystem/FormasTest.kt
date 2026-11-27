package com.cdi.amigooculto.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.cdi.amigooculto.core.designsystem.theme.AmigoRadius
import com.cdi.amigooculto.core.designsystem.theme.AmigoShapes
import org.junit.Assert.assertEquals
import org.junit.Test

/** DS §4.4 e check 4 (a parte de `Shapes`): 6/10/16/24/32 dp; `full` é a pílula. */
class FormasTest {
    private val densidade = Density(1f)

    private fun raio(forma: CornerBasedShape): List<Float> = listOf(
        forma.topStart.toPx(Size.Zero, densidade),
        forma.topEnd.toPx(Size.Zero, densidade),
        forma.bottomEnd.toPx(Size.Zero, densidade),
        forma.bottomStart.toPx(Size.Zero, densidade),
    )

    @Test
    fun shapes_sao_6_10_16_24_e_32_dp_nos_quatro_cantos() {
        val esperado = mapOf(
            AmigoShapes.extraSmall to 6f,
            AmigoShapes.small to 10f,
            AmigoShapes.medium to 16f,
            AmigoShapes.large to 24f,
            AmigoShapes.extraLarge to 32f,
        )
        esperado.forEach { (forma, dp) -> assertEquals(List(4) { dp }, raio(forma)) }
    }

    @Test
    fun os_raios_do_json_batem_com_shapes_e_full_e_a_pilula() {
        val r = AmigoRadius()
        assertEquals(AmigoShapes.extraSmall, RoundedCornerShape(r.xs))
        assertEquals(AmigoShapes.small, RoundedCornerShape(r.sm))
        assertEquals(AmigoShapes.medium, RoundedCornerShape(r.md))
        assertEquals(AmigoShapes.large, RoundedCornerShape(r.lg))
        assertEquals(AmigoShapes.extraLarge, RoundedCornerShape(r.xl))
        assertEquals(CircleShape, r.pilula)
    }
}
