package mx.positivo.plandeequivalentes.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.positivo.plandeequivalentes.R
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.domain.aggregateShopping
import mx.positivo.plandeequivalentes.domain.formatAmount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    slots: List<SlotWithFood>,
    allocations: List<AllocationWithFood>,
    disabledTemplateGroups: Set<String>,
    personas: Int,
    includedDays: Set<Int>,
    checks: Map<String, Boolean>,
    onPersonasChange: (Int) -> Unit,
    onToggle: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var selectedDays by rememberSaveable { mutableStateOf(includedDays.toList()) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    val dayCarouselState = rememberLazyListState()
    LaunchedEffect(includedDays) {
        if (!initialized) {
            selectedDays = includedDays.toList()
            initialized = true
        }
    }
    val selectedSet = selectedDays.toSet()
    val disabledGroups = remember(disabledTemplateGroups) {
        disabledTemplateGroups.mapNotNull { key ->
            val parts = key.split("|")
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toSet()
    }
    val items = remember(slots, allocations, disabledGroups, selectedSet, personas) {
        aggregateShopping(slots, allocations, disabledGroups, selectedSet, personas)
    }

    fun shareText(): String = buildString {
        appendLine(context.getString(R.string.shopping_title))
        appendLine("${context.getString(R.string.personas)}: $personas")
        items.forEach { appendLine("- ${formatAmount(it.quantity)} ${it.unit} ${it.name}") }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.shopping_title)) }, actions = {
            IconButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText())
                }
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
            }) { Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share)) }
        })
    }) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            item {
                Text(stringResource(R.string.select_days), style = MaterialTheme.typography.labelLarge)
                LazyRow(
                    state = dayCarouselState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    items((1..7).toList(), key = { it }) { d ->
                        val selected = d in selectedSet
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDays = if (selected) selectedDays - d else (selectedDays + d).sorted() },
                            label = { Text(dayShort(d)) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${stringResource(R.string.personas)}: ", fontWeight = FontWeight.SemiBold)
                    FilterChip(selected = personas <= 1, onClick = { onPersonasChange((personas - 1).coerceAtLeast(1)) }, label = { Text("-") })
                    Text("$personas")
                    FilterChip(selected = false, onClick = { onPersonasChange((personas + 1).coerceAtMost(20)) }, label = { Text("+") })
                }
                Spacer(Modifier.height(12.dp))
            }
            items(items, key = { it.key }) { item ->
                val checked = checks[item.key] == true
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { onToggle(item.key, it) })
                    Text("${formatAmount(item.quantity)} ${item.unit}", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 8.dp))
                    Text(item.name)
                }
            }
        }
    }
}

@Composable
private fun dayShort(day: Int): String = when (day) {
    1 -> "L"
    2 -> "M"
    3 -> "Mi"
    4 -> "J"
    5 -> "V"
    6 -> "S"
    7 -> "D"
    else -> day.toString()
}
