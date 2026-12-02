package com.zghonnyk.plateau.feature.main.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.zghonnyk.domain.CareOverviewStat
import com.zghonnyk.domain.CareStatistics
import com.zghonnyk.domain.MonthlyStatItem
import com.zghonnyk.domain.SpeciesStatItem
import com.zghonnyk.plateau.feature.main.R
import java.util.Locale

private fun Double.format1(): String = String.format(Locale.US, "%.1f", this)

@Composable
fun StatsScreen(
    statistics: CareStatistics?,
    onBack: () -> Unit,
) = Scaffold(
    topBar = {
        TopAppBar(
            title = { Text("Статистика догляду") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.back),
                        contentDescription = "Повернутися",
                    )
                }
            },
        )
    },
) { padding ->
    if (statistics == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OverviewStatsCard(overview = statistics.overview)
            }
            item {
                EvaporationStatCard(medianEvaporation = statistics.medianEvaporationPerDay)
            }
            item {
                Text(
                    text = "3. Статистика вимірювань за видами",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (statistics.speciesStats.isEmpty()) {
                item {
                    Text(
                        text = "Недостатньо вимірювань за видами (потрібно щонайменше 2).",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                items(statistics.speciesStats, key = { it.speciesName }) { item ->
                    SpeciesStatCard(item = item)
                }
            }
            item {
                Text(
                    text = "4. Щомісячна динаміка зважувань",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (statistics.monthlyStats.isEmpty()) {
                item {
                    Text(
                        text = "Немає даних про зважування за місяцями.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                items(statistics.monthlyStats, key = { it.monthYear }) { item ->
                    MonthlyStatCard(item = item)
                }
            }
        }
    }
}

@Composable
private fun OverviewStatsCard(overview: CareOverviewStat) = Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
    ),
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "1. Загальна статистика поливів та маси",
            style = MaterialTheme.typography.titleMedium,
        )
        Text("Активних рослин (COUNT): ${overview.activePlants}")
        Text("Усього сесій поливу (COUNT): ${overview.totalWaterings}")
        Text("Загальний об'єм води (SUM): ${overview.totalWaterMl.format1()} мл")
        Text("Мінімальна маса горщика (MIN): ${overview.minWeightGrams?.let { "${it.format1()} г" } ?: "—"}")
        Text("Максимальна маса горщика (MAX): ${overview.maxWeightGrams?.let { "${it.format1()} г" } ?: "—"}")
    }
}

@Composable
private fun EvaporationStatCard(medianEvaporation: Double) = Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    ),
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "2. Медіанна швидкість випаровування",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Середньодобова втрата вологи (AVG / LAG): ${medianEvaporation.format1()} г/добу",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SpeciesStatCard(item: SpeciesStatItem) = Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    ),
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = item.speciesName, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Рослин (COUNT): ${item.activePlantsCount}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = "Зважувань (COUNT): ${item.totalMeasurements}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = "Середня маса (AVG): ${item.avgWeightGrams.format1()} г • Пікова (MAX): ${item.maxWeightGrams.format1()} г",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun MonthlyStatCard(item: MonthlyStatItem) = Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    ),
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = item.monthYear, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Вимірювань (COUNT): ${item.totalMeasurements}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = "Середня маса (AVG): ${item.avgWeightGrams.format1()} г • Макс. (MAX): ${item.maxWeightGrams.format1()} г",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}