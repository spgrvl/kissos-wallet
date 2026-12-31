package com.spgrvl.kissos.ui.time.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.ui.R
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Stable
@Singleton
class AndroidTimePicker @Inject constructor(
    private val timeProvider: TimeProvider,
) {
    private var timePickerViewState by mutableStateOf<TimePickerViewState?>(null)

    @Composable
    fun Content() {
        timePickerViewState?.let { TimePicker(it) }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun TimePicker(
        viewState: TimePickerViewState,
        modifier: Modifier = Modifier
    ) {
        val time = viewState.initialTime ?: timeProvider.localNow().toLocalTime()
        val pickerState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
        )
        DatePickerDialog(
            modifier = modifier,
            onDismissRequest = { timePickerViewState = null },
            confirmButton = {
                ConfirmButton(
                    onClick = {
                        timePickerViewState = null
                        viewState.onTimePicked(
                            LocalTime.of(pickerState.hour, pickerState.minute)
                        )
                    }
                )
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        ) {
            Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                TimePicker(
                    modifier = Modifier.padding(16.dp),
                    state = pickerState,
                    colors = TimePickerDefaults.colors(
                        selectorColor = MaterialTheme.colorScheme.primaryContainer,
                        clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                )
            }
        }
    }

    @Composable
    fun ConfirmButton(
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        Button(
            modifier = modifier,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            onClick = onClick
        ) {
            Text(text = stringResource(R.string.select))
        }
    }

    fun pickTime(initialTime: LocalTime?, onTimePick: (LocalTime) -> Unit) {
        timePickerViewState = TimePickerViewState(
            initialTime = initialTime,
            onTimePicked = onTimePick
        )
    }

    @Immutable
    data class TimePickerViewState(
        val initialTime: LocalTime?,
        val onTimePicked: (LocalTime) -> Unit
    )
}