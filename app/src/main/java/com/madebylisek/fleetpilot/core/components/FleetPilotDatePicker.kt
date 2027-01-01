package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FleetPilotDatePicker(
    value: LocalDate?,
    required: Boolean,
    onDismiss: () -> Unit,
    onPick: (LocalDate?) -> Unit,
    maxDate: LocalDate? = null,
    minDate: LocalDate? = null
) {
    val colors = FleetPilotTheme.colors

    val firstYear = minDate?.year
        ?: minOf(1900, value?.year ?: 1900)

    val lastYear = maxDate?.year
        ?: maxOf(2100, value?.year ?: 2100)

    val picker = rememberDatePickerState(
        initialSelectedDateMillis = value
            ?.toEpochDay()
            ?.times(MILLIS_PER_DAY),
        yearRange = firstYear..lastYear,
        selectableDates = remember(minDate, maxDate) {
            object : SelectableDates {
                override fun isSelectableDate(
                    utcTimeMillis: Long
                ): Boolean {
                    val date = LocalDate.ofEpochDay(
                        Math.floorDiv(
                            utcTimeMillis,
                            MILLIS_PER_DAY
                        )
                    )

                    return (minDate == null || !date.isBefore(minDate)) &&
                            (maxDate == null || !date.isAfter(maxDate))
                }
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(
            containerColor = colors.surfaceContainer
        ),
        confirmButton = {
            FleetPilotButton(
                text = "Zastosuj",
                onClick = {
                    picker.selectedDateMillis?.let {
                        onPick(
                            LocalDate.ofEpochDay(
                                Math.floorDiv(it, MILLIS_PER_DAY)
                            )
                        )
                    }
                },
                enabled = picker.selectedDateMillis != null,
                variant = FleetPilotButtonVariant.TEXT
            )
        },
        dismissButton = {
            if (!required && value != null) {
                FleetPilotButton(
                    text = "Wyczyść",
                    onClick = { onPick(null) },
                    variant = FleetPilotButtonVariant.TEXT
                )
            } else {
                FleetPilotButton(
                    text = "Anuluj",
                    onClick = onDismiss,
                    variant = FleetPilotButtonVariant.TEXT
                )
            }
        }
    ) {
        DatePicker(
            state = picker,
            title = {
                Text(
                    text = "Wybierz datę",
                    modifier = Modifier.padding(
                        start = 24.dp,
                        top = 14.dp
                    )
                )
            },
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                containerColor = colors.surfaceContainer,
                selectedDayContainerColor = colors.primary,
                selectedDayContentColor = colors.onPrimary,
                todayContentColor = colors.primary,
                todayDateBorderColor = colors.primary
            )
        )
    }
}