package com.spgrvl.kissos.design.utils

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.spgrvl.kissos.base.resource.AndroidResourceProvider
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.time.impl.DeviceTimeProvider
import com.spgrvl.kissos.base.time.impl.StandardTimeConverter
import com.spgrvl.kissos.design.api.KissosDesign
import com.spgrvl.kissos.design.api.KissosUI
import com.spgrvl.kissos.ui.time.impl.AndroidDevicePreferences
import com.spgrvl.kissos.ui.time.impl.KissosTimeFormatter

@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun KissosPreview(
    design: KissosDesign,
    theme: Theme = Theme.LIGHT,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    design.context().switchTheme(theme = theme)
    val timeProvider = DeviceTimeProvider()
    val timeConverter = StandardTimeConverter(timeProvider)
    KissosUI(
        design = design,
        content = content,
        timeConverter = timeConverter,
        timeProvider = timeProvider,
        timeFormatter = KissosTimeFormatter(
            resourceProvider = AndroidResourceProvider(LocalContext.current),
            timeProvider = timeProvider,
            converter = timeConverter,
            devicePreferences = AndroidDevicePreferences(LocalContext.current)
        )
    )
}
