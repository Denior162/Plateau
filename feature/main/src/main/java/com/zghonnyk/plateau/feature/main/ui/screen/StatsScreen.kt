package com.zghonnyk.plateau.feature.main.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.zghonnyk.domain.CareOverviewStat
import com.zghonnyk.domain.CareStatistics
import com.zghonnyk.domain.HourlyWeighingStat
import com.zghonnyk.domain.MonthlyStatItem
import com.zghonnyk.domain.PlantPeakWeighingHourStat
import com.zghonnyk.domain.SpeciesStatItem
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L0
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L2
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L3
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestContainer
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestScope
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestScreen
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.S
import com.zghonnyk.ui.theme.spacing
import java.util.Locale

private fun Double.format1(): String = String.format(Locale.US, "%.1f", this)

@Composable
fun StatsScreen(
    statistics: CareStatistics?,
    onBack: () -> Unit,
) = Scaffold(
    modifier = Modifier.fillMaxSize(),
    topBar = { StatsTopBar(onBack = onBack) },
) { innerPadding ->
    StatsContent(
        statistics = statistics,
        maxHourlyCount = statistics?.hourlyWeighingStat
            ?.maxOfOrNull { it.measurementsCount }
            ?.coerceAtLeast(1L)
            ?: 1L,
        padding = innerPadding,
    )
}

@Composable
private fun StatsTopBar(onBack: () -> Unit) {
    LargeTopAppBar(
        title = { Text("Статистика догляду") },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.back),
                    contentDescription = "Повернутися",
                )
            }
        },
        expandedHeight = spacing.gigantic,
    )
}

@Composable
private fun StatsContent(
    statistics: CareStatistics?,
    maxHourlyCount: Long,
    padding: PaddingValues,
) = if (statistics == null) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
} else {
    NestScreen(
        level = S(S(S(L0))), // L3
        modifier = Modifier.padding(padding),
    ) { scope ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(scope.padding),
        ) {
            item {
                with(scope) { OverviewStatsSection(overview = statistics.overview) }
            }
            item {
                with(scope) { EvaporationStatSection(medianEvaporation = statistics.medianEvaporationPerDay) }
            }
            item {
                with(scope) { SpeciesStatsSection(items = statistics.speciesStats) }
            }
            item {
                with(scope) { MonthlyStatsSection(items = statistics.monthlyStats) }
            }
            item {
                with(scope) {
                    HourlyWeighingSection(
                        items = statistics.hourlyWeighingStat,
                        maxHourlyCount = maxHourlyCount,
                    )
                }
            }
            item {
                with(scope) { PlantPeakHourSection(items = statistics.plantPeakWeighingHourStat) }
            }
        }
    }
}

@Composable
private fun NestScope<L3>.OverviewStatsSection(
    overview: CareOverviewStat,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = "1. Загальна статистика поливів та маси",
        style = MaterialTheme.typography.titleMedium,
    )
    NestContainer(modifier = Modifier.fillMaxWidth()) {
        StatMetricRow("Активних рослин", "${overview.activePlants}")
        StatMetricRow("Усього сесій поливу", "${overview.totalWaterings}")
        StatMetricRow("Загальний об'єм води", "${overview.totalWaterMl.format1()} мл")
        StatMetricRow(
            "Мінімальна маса горщика",
            overview.minWeightGrams?.let { "${it.format1()} г" } ?: "—",
        )
        StatMetricRow(
            "Максимальна маса горщика",
            overview.maxWeightGrams?.let { "${it.format1()} г" } ?: "—",
        )
    }
}

@Composable
private fun NestScope<L3>.EvaporationStatSection(
    medianEvaporation: Double,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = "2. Медіанна швидкість випаровування",
        style = MaterialTheme.typography.titleMedium,
    )
    NestContainer(modifier = Modifier.fillMaxWidth()) {
        StatMetricRow(
            label = "Середньодобова втрата вологи",
            value = "${medianEvaporation.format1()} г/добу",
        )
    }
}

@Composable
private fun NestScope<L3>.SpeciesStatsSection(
    items: List<SpeciesStatItem>,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = "3. Статистика вимірювань за видами",
        style = MaterialTheme.typography.titleMedium,
    )
    if (items.isEmpty()) {
        Text(
            text = "Недостатньо вимірювань за видами (потрібно щонайменше 2).",
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        items.forEach { item ->
            SpeciesStatItemCard(item = item)
        }
    }
}

@Composable
private fun NestScope<L2>.SpeciesStatItemCard(
    item: SpeciesStatItem,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = item.speciesName, style = MaterialTheme.typography.titleSmall)
        Text(
            text = "Рослин: ${item.activePlantsCount}",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    Text(
        text = "Зважувань: ${item.totalMeasurements}",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        text = "Середня маса: ${item.avgWeightGrams.format1()} г • Пікова: ${item.maxWeightGrams.format1()} г",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun NestScope<L3>.MonthlyStatsSection(
    items: List<MonthlyStatItem>,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = "4. Щомісячна динаміка зважувань",
        style = MaterialTheme.typography.titleMedium,
    )
    if (items.isEmpty()) {
        Text(
            text = "Немає даних про зважування за місяцями.",
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        items.forEach { item ->
            MonthlyStatItemCard(item = item)
        }
    }
}

@Composable
private fun NestScope<L2>.MonthlyStatItemCard(
    item: MonthlyStatItem,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = item.monthYear, style = MaterialTheme.typography.titleSmall)
        Text(
            text = "Вимірювань: ${item.totalMeasurements}",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    Text(
        text = "Середня маса: ${item.avgWeightGrams.format1()} г • Макс.: ${item.maxWeightGrams.format1()} г",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun NestScope<L3>.HourlyWeighingSection(
    items: List<HourlyWeighingStat>,
    maxHourlyCount: Long,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = "5. Розподіл зважувань за годиною доби",
        style = MaterialTheme.typography.titleMedium,
    )
    if (items.isEmpty()) {
        Text(
            text = "Немає даних про зважування за годинами доби.",
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        items.forEach { item ->
            HourlyWeighingItemCard(item = item, maxHourlyCount = maxHourlyCount)
        }
    }
}

@Composable
private fun NestScope<L2>.HourlyWeighingItemCard(
    item: HourlyWeighingStat,
    maxHourlyCount: Long,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "%02d:00–%02d:00".format(item.hourOfDay, (item.hourOfDay + 1) % 24),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "${item.measurementsCount} зваж. • сер. ${item.avgWeightGrams.format1()} г",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    LinearProgressIndicator(
        progress = { item.measurementsCount.toFloat() / maxHourlyCount.toFloat() },
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    )
}

@Composable
private fun NestScope<L3>.PlantPeakHourSection(
    items: List<PlantPeakWeighingHourStat>,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = "6. Пікова година зважування за рослинами",
        style = MaterialTheme.typography.titleMedium,
    )
    if (items.isEmpty()) {
        Text(
            text = "Немає даних про пікові години за рослинами.",
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        items.forEach { item ->
            PlantPeakHourItemCard(item = item)
        }
    }
}

@Composable
private fun NestScope<L2>.PlantPeakHourItemCard(
    item: PlantPeakWeighingHourStat,
) = NestContainer(modifier = Modifier.fillMaxWidth()) {
    StatMetricRow(
        label = item.plantName,
        value = "о %02d:00 (%d з %d)".format(
            item.peakHour,
            item.peakHourCount,
            item.totalMeasurements,
        ),
    )
}

@Composable
private fun StatMetricRow(
    label: String,
    value: String,
) = Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
    Text(text = value, style = MaterialTheme.typography.titleSmall)
}