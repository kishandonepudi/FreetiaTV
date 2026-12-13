package com.freetia.tv.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freetia.tv.BuildConfig
import com.freetia.tv.ui.theme.LocalBrand

/** The version stamp from BRAND_KIT §7: "v1.0.3 (4)", faint, in the bottom-right corner, so testers and support can read the build. */
@Composable
fun BoxScope.VersionStamp() {
    val brand = LocalBrand.current
    // ambientGlow is off only in high contrast, where the stamp must stay readable for low-vision users.
    val alpha = if (brand.ambientGlow) 0.45f else 0.8f
    Text(
        "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        fontSize = 12.sp,
        color = brand.textMuted.copy(alpha = alpha),
        // Screen readers skip it; Settings > About announces the version.
        modifier = Modifier
            .align(Alignment.BottomEnd)
            // The host sits outside the safe-drawing padding, so the stamp must clear the gesture/nav bar itself.
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(end = 24.dp, bottom = 8.dp)
            .clearAndSetSemantics {},
    )
}
