package com.duesoon.ui.components

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.ui.theme.DueSoonTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

internal const val GlassTintAlpha = 0.84f

/** Không làm mờ được thì chữ phía sau lọt qua kính, nên lớp màu cần đặc hơn. */
internal const val GlassFallbackAlpha = 0.94f

/** Đánh dấu lớp nền phía sau kính. Bỏ qua việc ghi hình nền khi thiết bị tắt làm mờ. */
fun Modifier.glassSource(state: HazeState): Modifier =
    if (state.canBlur) hazeSource(state) else this

private val HazeState.canBlur: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurEnabled

/**
 * Bề mặt nổi với viền bắt sáng. Truyền cùng [state] cho [glassSource] ở lớp phía sau.
 * Khi [state] là null hoặc thiết bị không hỗ trợ làm mờ, kính dùng lớp màu bán trong suốt.
 * Dùng [tint] sáng hoặc tối tương ứng với [contentColor] để giữ độ tương phản.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    state: HazeState? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.glassPanel(state, shape, tint),
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
    }
}

/** Vẽ kính trực tiếp trên thành phần Material đã có bề mặt và ngữ nghĩa riêng. */
@Composable
internal fun Modifier.glassPanel(state: HazeState?, shape: Shape, tint: Color): Modifier {
    val colors = MaterialTheme.colorScheme
    val backdrop = if (state != null && state.canBlur) {
        Modifier.hazeEffect(state) {
            backgroundColor = colors.surface
            blurRadius = 18.dp
            noiseFactor = 0f
            tints = emptyList()
        }
    } else {
        Modifier
    }
    // state null: nơi gọi tự lo lớp nền phía sau (nền trơn, chuyển màu hoặc màu lót), giữ nguyên độ trong.
    val tintAlpha = if (state == null || state.canBlur) GlassTintAlpha else GlassFallbackAlpha
    val rim = Brush.verticalGradient(
        listOf(colors.surfaceBright.copy(alpha = 0.9f), colors.outlineVariant.copy(alpha = 0.55f)),
    )
    return this
        .clip(shape)
        .then(backdrop)
        .background(tint.copy(alpha = tintAlpha))
        .border(1.dp, rim, shape)
}

@Preview(name = "Sáng", showBackground = true)
@Preview(name = "Tối", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GlassSurfacePreview() {
    DueSoonTheme {
        val colors = MaterialTheme.colorScheme
        val state = rememberHazeState()
        Box(Modifier.width(320.dp).height(144.dp), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxSize().glassSource(state)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.primary))
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.tertiaryContainer))
            }
            GlassSurface(state = state, shape = CircleShape) {
                Text("Bài tập hôm nay", Modifier.padding(24.dp, 16.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
