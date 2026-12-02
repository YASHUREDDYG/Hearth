package app.hearth.ui.theme

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun getHearthRippleConfiguration(primaryColor: Color): RippleConfiguration {
    // A subtle, fluid ripple effect that uses the Accent/Primary color.
    // In newer Compose versions, you can use LocalRippleConfiguration.
    return RippleConfiguration(
        color = primaryColor
    )
}
