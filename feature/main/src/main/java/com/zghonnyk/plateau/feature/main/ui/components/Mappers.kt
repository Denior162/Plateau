package com.zghonnyk.plateau.feature.main.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.zghonnyk.domain.AnalyzedPhase
import com.zghonnyk.domain.DryWeightCalibration
import com.zghonnyk.domain.DryingConfig
import com.zghonnyk.domain.DryingForecast
import com.zghonnyk.domain.Measurement
import com.zghonnyk.domain.PlantFacts
import com.zghonnyk.domain.PotType
import com.zghonnyk.domain.SpeciesOrigin
import com.zghonnyk.domain.WateringMethod
import com.zghonnyk.domain.capacity
import com.zghonnyk.domain.daysUntilPlateauAt
import com.zghonnyk.domain.dryReference
import com.zghonnyk.domain.predictWeight
import com.zghonnyk.domain.withRates
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.extentions.hoursBetween
import com.zghonnyk.plateau.feature.main.ui.extentions.toMonthGroupUiModels
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import java.time.Instant
import java.time.ZoneId


@Composable
fun DryingForecast.statusText(): String = when (this) {
    is DryingForecast.InsufficientData -> stringResource(R.string.drying_insufficient_data)
    is DryingForecast.StillDrying -> stringResource(R.string.drying_still, currentRate)
    is DryingForecast.NearPlateau -> stringResource(R.string.drying_near_plateau, currentRate)
    is DryingForecast.ConstantRate -> stringResource(R.string.drying_constant_rate, rateGramsPerDay)
}

@Composable
fun DryingForecast.daysText(): String = when (this) {
    is DryingForecast.InsufficientData -> stringResource(R.string.days_awaiting)
    is DryingForecast.ConstantRate -> stringResource(R.string.days_plateau_not_visible)
    is DryingForecast.Active -> when (daysUntilPlateau) {
        0 -> stringResource(R.string.days_plateau_reached)
        else -> pluralStringResource(R.plurals.days_to_plateau, daysUntilPlateau, daysUntilPlateau)
    }
}

fun Measurement.toChartPoint() =
    ChartPoint(timestamp = timestamp.toEpochMilli(), grams = weightGrams)

fun PlantFacts.toUi(now: Instant, epsilon: Double, zoneId: ZoneId, config: DryingConfig) = PlantUi(
    id = id,
    name = name,
    species = latinName,
    records = activeMeasurements.withRates().toMonthGroupUiModels(zoneId),
    dryingForecast = dryingForecast,
    lastWeighedAt = lastWeighedAt,
    speciesId = speciesId,
    hasWatering = hasWatering,
    activeMeasurementPoints = activeMeasurements.map(Measurement::toChartPoint),
    activeMeasurements = activeMeasurements,
    hoursLeft = readyAt?.let { hoursBetween(now, it) },
    isReadyForAction = readyAt?.let { !it.isAfter(now) } ?: false,
    plateauInDays = (dryingForecast as? DryingForecast.Active)?.expFit?.daysUntilPlateauAt(
        now, epsilon
    ),
    moisture = moisture,
    prediction = predictWeight(history = activeMeasurements, at = now, config = config),
    timeline = timeline,
    plantPhoto = plantPhoto,
    saturation = saturation
)

fun plantSaturation(
    phases: List<AnalyzedPhase>,
    calibrations: List<DryWeightCalibration>,
    config: DryingConfig
): Double? =
    dryReference(phases, calibrations)?.let { dry ->
        phases.capacity(dry, config)?.let { capacity ->
            phases.lastOrNull()?.phase?.measurements?.lastOrNull()
                ?.let { saturation(it.weightGrams, dry, capacity) }
        }
    }

fun saturation(wet: Double, dry: Double, capacity: Double?): Double? =
    capacity?.takeIf { it > 0.0 }?.let { ((wet - dry) / it).coerceIn(0.0, 1.0) }

@Composable
fun PotType.displayLabel() = stringResource(
    when (this) {
        PotType.CLASSIC -> R.string.pot_type_classic
        PotType.CACHEPOT -> R.string.pot_type_cachepot
        PotType.SELF_WATERING -> R.string.pot_type_self_watering
        PotType.TECHNICAL -> R.string.pot_type_technical
    }
)


@Composable
fun WateringMethod.displayLabel() = stringResource(
    when (this) {
        WateringMethod.ROOT -> R.string.watering_method_root
        WateringMethod.DRIP -> R.string.watering_method_drip
        WateringMethod.OVERHEAD -> R.string.watering_method_overhead
        WateringMethod.SUBSURFACE -> R.string.watering_method_subsurface
        WateringMethod.AUTO -> R.string.watering_method_auto
    }
)


@Composable
fun SpeciesOrigin.displayLabel() = stringResource(
    when (this) {
        SpeciesOrigin.CURATED -> R.string.species_origin_curated
        SpeciesOrigin.USER -> R.string.species_origin_user
    }
)