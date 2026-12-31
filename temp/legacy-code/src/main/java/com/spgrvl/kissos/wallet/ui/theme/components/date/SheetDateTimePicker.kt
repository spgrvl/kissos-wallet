package com.spgrvl.kissos.wallet.ui.theme.components.date

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.ui.time.impl.AndroidTimePicker
import com.spgrvl.kissos.ui.time.impl.DateTimePicker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/** Asks for a day or a time from any page. */
@Stable
@Singleton
class SheetDateTimePicker @Inject constructor(
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    private val timePicker: AndroidTimePicker,
) : DateTimePicker {
    private var question by mutableStateOf<DayQuestion?>(null)

    @Composable
    override fun Content() {
        question?.let {
            DaySheet(
                question = it,
                today = timeProvider.localDateNow(),
                onDismiss = { question = null },
                onPick = { day ->
                    question = null
                    it.onPick(day)
                },
            )
        }
        timePicker.Content()
    }

    override fun pickDate(initialDate: Instant?, onDatePick: (LocalDate) -> Unit) {
        pickDay(initialDay = with(timeConverter) { initialDate?.toLocalDate() }, onDayPick = onDatePick)
    }

    override fun pickDay(
        initialDay: LocalDate?,
        min: LocalDate?,
        max: LocalDate?,
        upcoming: Boolean,
        onDayPick: (LocalDate) -> Unit
    ) {
        question = DayQuestion(initial = initialDay, min = min, max = max, upcoming = upcoming, onPick = onDayPick)
    }

    override fun pickTime(initialTime: LocalTime?, onTimePick: (LocalTime) -> Unit) {
        timePicker.pickTime(initialTime, onTimePick)
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface DateTimePickerModule {
    @Binds
    fun dateTimePicker(impl: SheetDateTimePicker): DateTimePicker
}
