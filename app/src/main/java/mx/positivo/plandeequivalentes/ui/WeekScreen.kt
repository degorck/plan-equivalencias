package mx.positivo.plandeequivalentes.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.positivo.plandeequivalentes.R
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.domain.calcWeek
import mx.positivo.plandeequivalentes.domain.formatAmount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekScreen(
    slots: List<SlotWithFood>,
    includedDays: Set<Int>,
    onDayClick: (Int) -> Unit,
    onDayIncludedChange: (Int, Boolean) -> Unit,
    onEditTemplate: () -> Unit = {},
) {
    val days = remember(slots) { calcWeek(slots) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.week_title)) },
            actions = {
                Button(onClick = onEditTemplate) {
                    Text(stringResource(R.string.update_plan))
                }
            }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(days, key = { it.dayIndex }) { day ->
                val included = day.dayIndex in includedDays
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onDayClick(day.dayIndex) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp).alpha(if (included) 1f else 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(dayName(day.dayIndex), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.include_day), style = MaterialTheme.typography.labelSmall)
                                Checkbox(checked = included, onCheckedChange = { onDayIncludedChange(day.dayIndex, it) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MacroPill("Kcal", formatAmount(day.totals.kcal))
                            MacroPill("P", formatAmount(day.totals.protein) + " g")
                            MacroPill("L", formatAmount(day.totals.lipids) + " g")
                            MacroPill("C", formatAmount(day.totals.carbs) + " g")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MacroPill(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun dayName(dayIndex: Int): String = when (dayIndex) {
    1 -> stringResource(R.string.day_1)
    2 -> stringResource(R.string.day_2)
    3 -> stringResource(R.string.day_3)
    4 -> stringResource(R.string.day_4)
    5 -> stringResource(R.string.day_5)
    6 -> stringResource(R.string.day_6)
    7 -> stringResource(R.string.day_7)
    else -> "Día $dayIndex"
}
