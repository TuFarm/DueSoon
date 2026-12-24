package com.duesoon.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.duesoon.ui.theme.OnSurfaceDark
import com.duesoon.ui.theme.OnSurfaceLight
import com.duesoon.ui.theme.SurfaceContainerHighDark
import com.duesoon.ui.theme.SurfaceContainerHighLight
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

    private fun assertContrast(text: Color, tint: Color, backdrop: Color) {
        val background = tint.copy(alpha = GlassTintAlpha).compositeOver(backdrop).luminance()
        val foreground = text.luminance()
        val ratio = (maxOf(background, foreground) + 0.05f) / (minOf(background, foreground) + 0.05f)
        assertTrue("WCAG AA requires 4.5:1, measured $ratio:1", ratio >= 4.5f)
    }
}
