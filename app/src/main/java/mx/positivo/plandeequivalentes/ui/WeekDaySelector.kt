package mx.positivo.plandeequivalentes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import mx.positivo.plandeequivalentes.domain.MAX_DAY
import mx.positivo.plandeequivalentes.domain.MIN_DAY

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekDaySelector(
    selectedDays: Set<Int>,
    onDayClick: (Int) -> Unit,
    enabledDays: Set<Int>? = null,
    chipTestTag: ((Int) -> String)? = null,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        state = rememberLazyListState(),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items((MIN_DAY..MAX_DAY).toList(), key = { it }) { d ->
            FilterChip(
                selected = d in selectedDays,
                enabled = enabledDays == null || d in enabledDays,
                onClick = { onDayClick(d) },
                label = { Text(dayShort(d)) },
                modifier = chipTestTag?.let { Modifier.testTag(it(d)) } ?: Modifier,
            )
        }
    }
}

fun dayShort(day: Int): String = when (day) {
    1 -> "L"
    2 -> "M"
    3 -> "Mi"
    4 -> "J"
    5 -> "V"
    6 -> "S"
    7 -> "D"
    else -> day.toString()
}
