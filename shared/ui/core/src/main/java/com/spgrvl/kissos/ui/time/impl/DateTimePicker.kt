package com.spgrvl.kissos.ui.time.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Stable
interface DateTimePicker {
    @Composable
    fun Content()

    fun pickDate(
        initialDate: Instant?,
        onDatePick: (LocalDate) -> Unit
    )

    /** @param upcoming offers tomorrow, not yesterday */
    fun pickDay(
        initialDay: LocalDate?,
        min: LocalDate? = null,
        max: LocalDate? = null,
        upcoming: Boolean = false,
        onDayPick: (LocalDate) -> Unit
    )

    fun pickTime(
        initialTime: LocalTime?,
        onTimePick: (LocalTime) -> Unit
    )
}