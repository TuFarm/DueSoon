package com.duesoon.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.duesoon.courses.CourseDialogOverlayAlpha
import com.duesoon.ui.theme.ErrorDark
import com.duesoon.ui.theme.ErrorLight
import com.duesoon.ui.theme.OnSurfaceDark
import com.duesoon.ui.theme.OnSurfaceLight
import com.duesoon.ui.theme.OnSurfaceVariantDark
import com.duesoon.ui.theme.OnSurfaceVariantLight
import com.duesoon.ui.theme.PrimaryContainerDark
import com.duesoon.ui.theme.PrimaryContainerLight
import com.duesoon.ui.theme.PrimaryDark
import com.duesoon.ui.theme.PrimaryLight
import com.duesoon.ui.theme.SurfaceContainerHighDark
import com.duesoon.ui.theme.SurfaceContainerHighLight
import com.duesoon.ui.theme.SurfaceDark
import com.duesoon.ui.theme.SurfaceLight
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kiểm tra lớp màu trên nền bất lợi nhất cho từng màu chữ của DueSoon. */
class GlassSurfaceTest {
    @Test
    fun `dark text stays legible over a black backdrop in light mode`() {
        assertContrast(OnSurfaceLight, SurfaceContainerHighLight, Color.Black)
    }

    @Test
    fun `light text stays legible over a white backdrop in dark mode`() {
        assertContrast(OnSurfaceDark, SurfaceContainerHighDark, Color.White)
    }

    @Test
    fun `list header text stays legible while cards scroll behind it`() {
        assertContrast(OnSurfaceLight, SurfaceLight, Color.Black)
        assertContrast(OnSurfaceDark, SurfaceDark, Color.White)
    }

    /** Không làm mờ được (API < 31): chữ trên thẻ lọt qua kính phải gần như không đọc được. */
    @Test
    fun `fallback hides sharp text behind the glass`() {
        assertGhostIsFaint(SurfaceLight, text = Color.Black, page = Color.White)
        assertGhostIsFaint(SurfaceDark, text = Color.White, page = Color.Black)
    }

    @Test
    fun `snackbar message and action remain legible in both themes`() {
        val light = OnSurfaceLight.copy(alpha = GlassTintAlpha).compositeOver(Color.White)
        val dark = OnSurfaceDark.copy(alpha = GlassTintAlpha).compositeOver(Color.Black)
        assertContrast(SurfaceLight, light)
        assertContrast(PrimaryContainerLight, light)
        assertContrast(SurfaceDark, dark)
        assertContrast(PrimaryContainerDark, dark)
    }

    @Test
    fun `course dialog labels actions and errors remain legible in both themes`() {
        val light = SurfaceLight.copy(alpha = CourseDialogOverlayAlpha)
            .compositeOver(SurfaceContainerHighLight.copy(alpha = GlassTintAlpha).compositeOver(Color.Black))
        val dark = SurfaceDark.copy(alpha = CourseDialogOverlayAlpha)
            .compositeOver(SurfaceContainerHighDark.copy(alpha = GlassTintAlpha).compositeOver(Color.White))
        listOf(OnSurfaceLight, OnSurfaceVariantLight, PrimaryLight, ErrorLight).forEach { assertContrast(it, light) }
        listOf(OnSurfaceDark, OnSurfaceVariantDark, PrimaryDark, ErrorDark).forEach { assertContrast(it, dark) }
    }

    private fun assertContrast(text: Color, tint: Color, backdrop: Color) {
        assertContrast(text, tint.copy(alpha = GlassTintAlpha).compositeOver(backdrop))
    }

    private fun assertContrast(text: Color, panel: Color) {
        val ratio = contrast(text, panel)
        assertTrue("WCAG AA requires 4.5:1, measured $ratio:1", ratio >= 4.5f)
    }

    private fun assertGhostIsFaint(tint: Color, text: Color, page: Color) {
        val panel = tint.copy(alpha = GlassFallbackAlpha)
        val ratio = contrast(panel.compositeOver(text), panel.compositeOver(page))
        assertTrue("Text behind the glass must stay under 1.3:1, measured $ratio:1", ratio <= 1.3f)
    }

    private fun contrast(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }
}
