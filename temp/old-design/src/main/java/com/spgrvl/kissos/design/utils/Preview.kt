package com.spgrvl.kissos.design.utils

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.resource.AndroidResourceProvider
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.base.time.impl.StandardTimeConverter
import com.spgrvl.kissos.design.api.KissosDesign
import com.spgrvl.kissos.design.api.KissosUI
import com.spgrvl.kissos.ui.time.impl.AndroidDevicePreferences
import com.spgrvl.kissos.ui.time.impl.KissosTimeFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun KissosPreview(
    design: KissosDesign,
    theme: Theme = Theme.LIGHT,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    design.context().switchTheme(theme = theme)
    val timeProvider = PreviewTime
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

private val Now = LocalDateTime.of(2026, 12, 30, 10, 0)

/** The same day every time, or the pictures of the tests would change with the date. */
private object PreviewTime : TimeProvider {
    override fun getZoneId(): ZoneId = ZoneOffset.UTC
    override fun utcNow(): Instant = Now.toInstant(ZoneOffset.UTC)
    override fun localNow(): LocalDateTime = Now
    override fun localDateNow(): LocalDate = Now.toLocalDate()
    override fun localTimeNow(): LocalTime = Now.toLocalTime()
}
