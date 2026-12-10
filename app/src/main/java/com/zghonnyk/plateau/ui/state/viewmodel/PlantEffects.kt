package com.zghonnyk.plateau.ui.state.viewmodel

import android.net.Uri
import androidx.core.net.toUri
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.zghonnyk.domain.ActiveDryingPhase
import com.zghonnyk.domain.AnalyzedPhase
import com.zghonnyk.domain.CareOverviewStat
import com.zghonnyk.domain.CareStatistics
import com.zghonnyk.domain.DayWindow
import com.zghonnyk.domain.DryingConfig
import com.zghonnyk.domain.DryingForecast
import com.zghonnyk.domain.Either
import com.zghonnyk.domain.Epoch
import com.zghonnyk.domain.MIN_INTERVAL
import com.zghonnyk.domain.Measurement
import com.zghonnyk.domain.MeasurementId
import com.zghonnyk.domain.Noise
import com.zghonnyk.domain.PlantFacts
import com.zghonnyk.domain.PlantFilter
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.Species
import com.zghonnyk.domain.SpeciesId
import com.zghonnyk.domain.SpeciesName
import com.zghonnyk.domain.SpeciesStatItem
import com.zghonnyk.domain.Tare
import com.zghonnyk.domain.analyzeDrying
import com.zghonnyk.domain.eitherCatching
import com.zghonnyk.domain.flatMap
import com.zghonnyk.domain.fold
import com.zghonnyk.domain.generatePlantName
import com.zghonnyk.domain.inferredAnchor
import com.zghonnyk.domain.latestMoisture
import com.zghonnyk.domain.noise
import com.zghonnyk.domain.readyAt
import com.zghonnyk.domain.splitIntoPhases
import com.zghonnyk.domain.state.Cmd
import com.zghonnyk.domain.state.PlantIntent
import com.zghonnyk.domain.state.PlantIntent.Creating.AddPhotoCopied
import com.zghonnyk.domain.state.PlantIntent.Loaded.CreatingSpecies
import com.zghonnyk.domain.state.PlantIntent.Loaded.EditingSpecies
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.domain.state.SortDirection
import com.zghonnyk.domain.state.SpeciesSort
import com.zghonnyk.domain.timeline
import com.zghonnyk.domain.toEither
import com.zghonnyk.plateau.data.db.PlateauDatabase
import com.zghonnyk.plateau.data.repository.PotChoice.New
import com.zghonnyk.plateau.data.repository.deleteMeasurement
import com.zghonnyk.plateau.data.repository.exportRows
import com.zghonnyk.plateau.data.repository.fetchAllSpecies
import com.zghonnyk.plateau.data.repository.insertNewMeasurement
import com.zghonnyk.plateau.data.repository.insertNewPruning
import com.zghonnyk.plateau.data.repository.insertNewRepotting
import com.zghonnyk.plateau.data.repository.insertNewWatering
import com.zghonnyk.plateau.data.repository.insertPhoto
import com.zghonnyk.plateau.data.repository.observeActivePhaseMeasurements
import com.zghonnyk.plateau.data.repository.observePlantOverview
import com.zghonnyk.plateau.data.repository.removePlant
import com.zghonnyk.plateau.data.repository.updateMeasurement
import com.zghonnyk.plateau.data.repository.updatePlant
import com.zghonnyk.plateau.data.repository.updateWatering
import com.zghonnyk.plateau.data.toDomain
import com.zghonnyk.plateau.data.toSqlKey
import com.zghonnyk.plateau.di.PlantDeps
import com.zghonnyk.plateau.domain.importBackup
import com.zghonnyk.plateau.domain.parseBackup
import com.zghonnyk.plateau.domain.toCsv
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.components.plantSaturation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

interface PlantEffects {
    fun attach(
        scope: CoroutineScope,
        dispatch: (PlantIntent) -> Unit,
        emitEffect: (PlantEffect) -> Unit,
    )

    fun observePlants(sort: PlantSort, filter: PlantFilter): Flow<List<PlantFacts>>
    fun observeSearchPlantIds(query: String): Flow<Set<PlantId>>
    fun execute(cmd: Cmd)
    fun copyToClipboard(label: String, text: String)
    fun exportCsv(cmd: Cmd.ExportCsv)
    fun importCsv(cmd: Cmd.ImportCsv)
    fun savePdf(cmd: Cmd.GeneratePlantPdfReport)
    fun savePruning(cmd: Cmd.SavePruning)
    fun saveRepotting(cmd: Cmd.SaveRepotting)
    fun saveMeasurement(cmd: Cmd.SaveMeasurement)
    fun saveWatering(cmd: Cmd.SaveWatering)
    fun savePlant(cmd: Cmd.SavePlant)
    fun copyPhoto(cmd: Cmd.CopyPhoto)
    fun deletePhoto(cmd: Cmd.DeletePhoto)
    fun updatePlant(cmd: Cmd.UpdatePlant)
    fun loadEditingSpecies(cmd: Cmd.LoadEditingSpecies)
    fun loadCreatingSpecies(cmd: Cmd.LoadCreatingSpecies)
    fun loadFilterSpecies(cmd: Cmd.LoadFilterSpecies)
    fun loadFilteredSpecies(cmd: Cmd.LoadFilteredSpecies)
    fun loadStats(cmd: Cmd.LoadStats)
    fun updateMeasurement(cmd: Cmd.UpdateMeasurement)
    fun updateWatering(cmd: Cmd.UpdateWatering)
    fun deleteMeasurement(cmd: Cmd.DeleteMeasurement)
    fun deleteWatering(cmd: Cmd.DeleteWatering)
    fun generateName(cmd: Cmd.GenerateName)
    fun startDeleteTimer(cmd: Cmd.StartDeleteTimer)
    fun cancelDeleteTimer(cmd: Cmd.CancelDeleteTimer)
    fun deletePlant(cmd: Cmd.DeletePlant)

    fun copyPlantPhoto(cmd: Cmd.CopyPlantPhoto)
    fun savePlantPhoto(cmd: Cmd.SavePlantPhoto)

    fun insertSpecies(cmd: Cmd.InsertSpecies)
    fun updateSpecies(cmd: Cmd.UpdateSpecies)
    fun deleteSpecies(cmd: Cmd.DeleteSpecies)
}

class PlantEffectsImpl(
    private val database: PlateauDatabase,
    private val deps: PlantDeps,
    private val config: DryingConfig
) : PlantEffects {
    private lateinit var scope: CoroutineScope
    private lateinit var dispatch: (PlantIntent) -> Unit
    private lateinit var emitEffect: (PlantEffect) -> Unit
    private val timers = mutableMapOf<PlantId, Job>()

    override fun attach(
        scope: CoroutineScope,
        dispatch: (PlantIntent) -> Unit,
        emitEffect: (PlantEffect) -> Unit,
    ) {
        this.scope = scope
        this.dispatch = dispatch
        this.emitEffect = emitEffect
    }

    private fun analyze(
        measurements: List<Measurement>, noise: Noise?, window: DayWindow
    ): DryingForecast =
        if (measurements.isEmpty()) DryingForecast.InsufficientData(MIN_INTERVAL)
        else ActiveDryingPhase(measurements).analyzeDrying(config, noise, window)

    override fun observePlants(
        sort: PlantSort,
        filter: PlantFilter,
    ): Flow<List<PlantFacts>> = combine(
        observePlantOverview(
            database,
            sort.toSqlKey(),
            filter,
        ),
        observeActivePhaseMeasurements(database),
    ) { overview, activeRows ->
        val activeByPlant = activeRows.groupBy { it.plant_id }

        val facts = overview.map { row ->
            val plantId = PlantId(row.id)

            val measurements = activeByPlant[row.id].orEmpty().map {
                Measurement(
                    id = MeasurementId(it.id),
                    plantId = plantId,
                    timestamp = Instant.ofEpochMilli(it.timestamp),
                    weightGrams = it.weight_grams,
                )
            }
            val phases = splitIntoPhases(measurements, emptyList())





            val lastWeighedAt = row.last_weighed_at?.let(Instant::ofEpochMilli)
            val pot: Tare = row.tare_grams?.let { Tare.Known(it) } ?: Tare.Unknown

            val zoneId = ZoneId.systemDefault()
            val anchor = activeRows
                .map { Measurement(MeasurementId(it.id), PlantId(it.plant_id), Instant.ofEpochMilli(it.timestamp), it.weight_grams) }
                .sortedBy { it.timestamp }
                .inferredAnchor(config.anchorTolerance, zoneId)
            val window = DayWindow(anchor, config.anchorTolerance, zoneId)
            val noise = listOf(Epoch(phases)).noise(config, window)
            val analyzedPhases = phases.map { phase ->
                AnalyzedPhase(phase, analyze(phase.measurements, noise, window))
            }
            val currentAnalyzed = analyzedPhases.lastOrNull()
            val activeMeasurements = currentAnalyzed?.phase?.measurements.orEmpty()
            val forecast = currentAnalyzed?.forecast ?: DryingForecast.InsufficientData(null)
            PlantFacts(
                id = plantId,
                name = row.plant_name,
                latinName = row.species_name
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let(SpeciesName::Known)
                    ?: SpeciesName.Unknown,
                dryingForecast = forecast,
                lastWeighedAt = lastWeighedAt,
                speciesId = row.species_id,
                hasWatering = row.has_watering != 0L,
                activeMeasurements = activeMeasurements,
                readyAt = readyAt(lastWeighedAt, forecast.recommendedInterval, anchor, zoneId),
                moisture = analyzedPhases.latestMoisture(pot),
                timeline = timeline(emptyList(), emptyList()),
                plantPhoto = row.photo_path,
                saturation = plantSaturation(
                    phases = analyzedPhases,
                    config = config,
                    calibrations = emptyList() //TODO
                ),
            )
        }


        when (sort) {
            is PlantSort.ByWeightingInterval -> {
                val comparator =
                    compareBy<PlantFacts> { it.activeMeasurements.isNotEmpty() }.thenBy(nullsLast()) { it.readyAt }
                        .thenBy {
                            (it.dryingForecast as? DryingForecast.Active)?.daysUntilPlateau
                                ?: Int.MAX_VALUE
                        }
                if (sort.direction == SortDirection.Asc) {
                    facts.sortedWith(comparator)
                } else {
                    facts.sortedWith(comparator.reversed())
                }
            }

            else -> facts
        }
    }.flowOn(Dispatchers.Default)


    override fun observeSearchPlantIds(query: String): Flow<Set<PlantId>> {
        val trimmed = query.trim()
        if (trimmed.trim().isEmpty()) return flowOf(emptySet())
        return database.plateauDatabaseQueries.searchPlants(q = trimmed).asFlow()
            .mapToList(Dispatchers.IO).map { rows -> rows.mapTo(linkedSetOf()) { PlantId(it.id) } }
    }

    override fun execute(cmd: Cmd): Unit = when (cmd) {
        Cmd.None -> Unit
        is Cmd.ExportCsv -> exportCsv(cmd)
        is Cmd.ImportCsv -> importCsv(cmd)
        is Cmd.SavePruning -> savePruning(cmd)
        is Cmd.SaveRepotting -> saveRepotting(cmd)
        is Cmd.SaveMeasurement -> saveMeasurement(cmd)
        is Cmd.SaveWatering -> saveWatering(cmd)
        is Cmd.SavePlant -> savePlant(cmd)
        is Cmd.CopyPhoto -> copyPhoto(cmd)
        is Cmd.DeletePhoto -> deletePhoto(cmd)
        is Cmd.UpdatePlant -> updatePlant(cmd)
        is Cmd.UpdateMeasurement -> updateMeasurement(cmd)
        is Cmd.UpdateWatering -> updateWatering(cmd)
        is Cmd.DeleteMeasurement -> deleteMeasurement(cmd)
        is Cmd.DeleteWatering -> deleteWatering(cmd)
        is Cmd.CopyMonth -> Unit
        is Cmd.StartDeleteTimer -> startDeleteTimer(cmd)
        is Cmd.CancelDeleteTimer -> cancelDeleteTimer(cmd)
        is Cmd.DeletePlant -> deletePlant(cmd)
        is Cmd.CopyPlantPhoto -> copyPlantPhoto(cmd)
        is Cmd.SavePlantPhoto -> savePlantPhoto(cmd)
        is Cmd.LoadEditingSpecies -> loadEditingSpecies(cmd)
        is Cmd.LoadCreatingSpecies -> loadCreatingSpecies(cmd)
        is Cmd.LoadFilterSpecies -> loadFilterSpecies(cmd)
        is Cmd.LoadFilteredSpecies -> loadFilteredSpecies(cmd)
        is Cmd.DeleteSpecies -> deleteSpecies(cmd)
        is Cmd.InsertSpecies -> insertSpecies(cmd)
        is Cmd.UpdateSpecies -> updateSpecies(cmd)
        is Cmd.LoadStats -> loadStats(cmd)
        is Cmd.GeneratePlantPdfReport -> savePdf(cmd)
        is Cmd.GenerateName -> generateName(cmd)    }

    override fun exportCsv(cmd: Cmd.ExportCsv) {
        scope.launch(Dispatchers.IO) {
            val msg: UiText = eitherCatching({ it.message.orEmpty() }) {
                deps.openOut(cmd.uri.value.toUri())
            }
                .flatMap { stream -> stream.toEither { "" } }
                .flatMap { out ->
                    eitherCatching({ it.message.orEmpty() }) {
                        out.bufferedWriter(Charsets.UTF_8).use { writer ->
                            writer.write(toCsv(exportRows(database)))
                        }
                    }
                }
                .fold(
                    onLeft = { reason ->
                        if (reason.isEmpty()) {
                            UiText.Resource(R.string.error_cannot_open_file, emptyList())
                        } else {
                            UiText.Resource(R.string.export_error, listOf(reason))
                        }
                    },
                    onRight = { UiText.Resource(R.string.export_ready, emptyList()) },
                )

            emitEffect(PlantEffect.ShowMessage(msg))
        }
    }
    override fun importCsv(cmd: Cmd.ImportCsv) {
        scope.launch(Dispatchers.IO) {
            val msg: UiText = eitherCatching({ it.message.orEmpty() }) {
                deps.openIn(cmd.uri.value.toUri())
            }
                .flatMap { stream -> stream.toEither { "" } }
                .flatMap { input ->
                    eitherCatching({ it.message.orEmpty() }) {
                        val text = input.bufferedReader(Charsets.UTF_8).use { reader -> reader.readText() }
                        importBackup(database, parseBackup(text))
                    }
                }
                .fold(
                    onLeft = { reason ->
                        if (reason.isEmpty()) {
                            UiText.Resource(R.string.error_cannot_open_file, emptyList())
                        } else {
                            UiText.Resource(R.string.import_error, listOf(reason))
                        }
                    },
                    onRight = { summary ->
                        UiText.Resource(
                            R.string.import_success,
                            listOf(summary.plantsAdded, summary.measurementsAdded, summary.measurementsSkipped),
                        )
                    },
                )

            emitEffect(PlantEffect.ShowMessage(msg))
        }
    }

    override fun savePdf(cmd: Cmd.GeneratePlantPdfReport) {
        scope.launch {
            val result: Either<UiText?, Uri> = withContext(Dispatchers.IO) {
                val queries = database.plateauDatabaseQueries
                val plantId = cmd.plantId.value

                eitherCatching<UiText?, _>({ UiText.Resource(R.string.report_generation_error, emptyList()) }) {
                    queries.selectPlantReportSummary(plantId).executeAsOneOrNull()
                }
                    .flatMap { summary -> summary.toEither { null } }
                    .flatMap { summary ->
                        eitherCatching({ UiText.Resource(R.string.report_generation_error, emptyList()) }) {
                            val timeline = queries.selectPlantCareTimeline(plantId).executeAsList()
                            val photos = queries.selectPlantReportPhotos(plantId).executeAsList()
                            deps.generatePlantPdf(summary, timeline, photos)
                        }
                    }
            }

            result.fold(
                onRight = { uri -> emitEffect(PlantEffect.OpenOrSharePdf(uri)) },
                onLeft = { errorText -> errorText?.let { emitEffect(PlantEffect.ShowMessage(it)) } },
            )
        }
    }

    override fun savePruning(cmd: Cmd.SavePruning) {
        scope.launch(Dispatchers.IO) {
            insertNewPruning(database, cmd.plantId.value, cmd.timestampMs, cmd.removedGrams)
        }
    }

    override fun saveRepotting(cmd: Cmd.SaveRepotting) {
        scope.launch(Dispatchers.IO) {
            insertNewRepotting(
                db = database,
                plantId = cmd.plantId.value,
                timestamp = cmd.timestampMs,
                pot = New(cmd.potName, null),
                weightAfterGrams = cmd.weightAfterGrams,
            )
        }
    }

    override fun saveMeasurement(cmd: Cmd.SaveMeasurement) {
        scope.launch(Dispatchers.IO) {
            insertNewMeasurement(database, cmd.plantId.value, cmd.timestampMs, cmd.weightGrams)
        }
    }

    override fun saveWatering(cmd: Cmd.SaveWatering) {
        scope.launch(Dispatchers.IO) {
            insertNewWatering(
                database, cmd.plantId.value, cmd.timestampMs, cmd.volume, cmd.weightGrams
            )
        }
    }

    override fun savePlant(cmd: Cmd.SavePlant) {
        scope.launch(Dispatchers.IO) {
            deps.insertPlant(cmd.name, cmd.speciesId, cmd.createdAtMs, cmd.photoPath)
        }
    }

    override fun copyPhoto(cmd: Cmd.CopyPhoto) {
        scope.launch {
            runCatching { deps.copyPhoto(cmd.uri.value.toUri()) }.onSuccess { path ->
                dispatch(AddPhotoCopied(path))
            }.onFailure {
                emitEffect(
                    PlantEffect.ShowMessage(
                        UiText.Resource(
                            R.string.error_failed_to_add_photo,
                            emptyList()
                        )
                    )
                )
            }
        }
    }

    override fun copyPlantPhoto(cmd: Cmd.CopyPlantPhoto) {
        scope.launch {
            runCatching { deps.copyPhoto(cmd.uri.value.toUri()) }.onSuccess { path ->
                dispatch(PlantIntent.Overview.PhotoCopied(cmd.plantId, path))
            }.onFailure { e ->
                if (e is CancellationException) throw e
                emitEffect(
                    PlantEffect.ShowMessage(
                        UiText.Resource(
                            R.string.error_failed_to_add_photo,
                            emptyList()
                        )
                    )
                )
            }
        }
    }

    override fun deletePhoto(cmd: Cmd.DeletePhoto) {
        scope.launch(Dispatchers.IO) { deps.deletePhoto(cmd.path) }
    }

    override fun updatePlant(cmd: Cmd.UpdatePlant) {
        scope.launch(Dispatchers.IO) {
            updatePlant(database, cmd.plantId.value, cmd.name, cmd.speciesId)
        }
    }

    override fun loadEditingSpecies(cmd: Cmd.LoadEditingSpecies) {
        scope.launch {
            dispatch(EditingSpecies(loadSpecies()))
        }
    }

    override fun loadCreatingSpecies(cmd: Cmd.LoadCreatingSpecies) {
        scope.launch {
            dispatch(CreatingSpecies(loadSpecies()))
        }
    }

    override fun loadFilterSpecies(cmd: Cmd.LoadFilterSpecies) {
        scope.launch {
            dispatch(PlantIntent.Filter.SpeciesLoaded(loadSpecies()))
        }
    }

    override fun loadFilteredSpecies(cmd: Cmd.LoadFilteredSpecies) {
        scope.launch {
            val (sortedList, matchedIds, soils) = withContext(Dispatchers.IO) {
                val queries = database.plateauDatabaseQueries
                val soils = queries.selectAllSoilTypes().executeAsList()
                    .map { row -> com.zghonnyk.domain.SoilType(id = row.id, name = row.name) }
                val q = cmd.query.trim()

                val matched: Set<SpeciesId> = if (q.isEmpty()) {
                    emptySet()
                } else {
                    queries.searchSpeciesIds(query = q).executeAsList()
                        .mapTo(linkedSetOf()) { SpeciesId(it) }
                }

                val sortKey = when (cmd.sort) {
                    SpeciesSort.NAME_ASC -> "NAME_ASC"
                    SpeciesSort.NAME_DESC -> "NAME_DESC"
                    SpeciesSort.INTERVAL_ASC -> "INTERVAL_ASC"
                    SpeciesSort.INTERVAL_DESC -> "INTERVAL_DESC"
                }

                val filtered = queries.selectSpeciesFiltered(
                    filterByPotType = if (cmd.filter.potTypes.isEmpty()) 0L else 1L,
                    potTypes = cmd.filter.potTypes,
                    filterByWatering = if (cmd.filter.wateringMethods.isEmpty()) 0L else 1L,
                    wateringMethods = cmd.filter.wateringMethods,
                    minIntervalDays = cmd.filter.minIntervalDays?.toLong(),
                    maxIntervalDays = cmd.filter.maxIntervalDays?.toLong(),
                    sortBy = sortKey,
                ).executeAsList().map { row ->
                    Species(
                        id = SpeciesId(row.id),
                        name = row.name,
                        family = row.family,
                        commonName = row.common_name,
                        targetPotType = row.target_pot_type,
                        wateringMethod = row.watering_method,
                        maxIntervalDays = row.max_interval_days?.toInt(),
                        origin = row.origin,
                        source = row.source,
                        soilId = row.soil_id,
                        soilName = row.soil_name,
                        dryDownPct = row.dry_down_pct,
                        extraDays = row.extra_days?.toInt(),
                    )
                }

                Triple(filtered, matched, soils)
            }
            dispatch(PlantIntent.Loaded.Species(sortedList))
            dispatch(PlantIntent.Loaded.SoilTypes(soils))
            dispatch(PlantIntent.SpeciesIntent.MatchedIdsLoaded(matchedIds))
        }
    }

    override fun loadStats(cmd: Cmd.LoadStats) {
        scope.launch {
            val stats = withContext(Dispatchers.IO) {

                val queries = database.plateauDatabaseQueries
                val hourlyDistribution =
                    queries.getHourlyWeighingDistribution().executeAsList().map { it.toDomain() }

                val plantPeakHours =
                    queries.getPeakWeighingHourPerPlant().executeAsList().map { it.toDomain() }
                val overview = queries.getWateringAndWeightOverview().executeAsOne()
                val speciesStats = queries.getSpeciesMeasurementStats().executeAsList().map { row ->
                    SpeciesStatItem(
                        speciesName = row.species_name,
                        activePlantsCount = row.active_plants_count,
                        totalMeasurements = row.total_measurements,
                        avgWeightGrams = row.avg_weight_grams ?: 0.0,
                        maxWeightGrams = row.max_weight_grams,
                    )
                }
                val monthlyStats =
                    queries.getMonthlyMeasurementStats().executeAsList().map { it.toDomain() }
                val medianEvaporation =
                    queries.getGlobalMedianDailyEvaporation().executeAsOneOrNull() ?: 0.0

                CareStatistics(
                    overview = CareOverviewStat(
                        activePlants = overview.active_plants,
                        totalWaterings = overview.total_waterings,
                        totalWaterMl = overview.total_water_ml,
                        minWeightGrams = overview.min_weight_grams,
                        maxWeightGrams = overview.max_weight_grams,
                    ),
                    speciesStats = speciesStats,
                    monthlyStats = monthlyStats,
                    medianEvaporationPerDay = medianEvaporation,
                    hourlyWeighingStat = hourlyDistribution,
                    plantPeakWeighingHourStat = plantPeakHours,
                )
            }
            dispatch(PlantIntent.Stats.StatsLoaded(stats))
        }
    }

    private suspend fun loadSpecies(): List<Species> =
        withContext(Dispatchers.IO) {
            fetchAllSpecies(database).map { db -> db.toDomain() }
        }

    override fun updateMeasurement(cmd: Cmd.UpdateMeasurement) {
        persist(
            errorText = UiText.Resource(R.string.error_measurement_exists_at_time, emptyList()),
            onSuccess = { dispatch(PlantIntent.EditingMeasurement.Saved) },
            block = {
                updateMeasurement(
                    database, cmd.measurementId.value, cmd.weightGrams, cmd.timestampMs
                )
            },
        )
    }

    override fun updateWatering(cmd: Cmd.UpdateWatering) {
        persist(
            errorText = UiText.Resource(R.string.error_failed_to_save_watering, emptyList()),
            onSuccess = { dispatch(PlantIntent.EditingWatering.Saved) },
            block = {
                updateWatering(
                    db = database,
                    id = cmd.wateringId.value,
                    plantId = cmd.plantId.value,
                    oldTs = cmd.oldTimestampMs,
                    newTs = cmd.newTimestampMs,
                    volumeMl = cmd.volumeMl,
                )
            },
        )
    }

    private fun persist(
        errorText: UiText,
        onSuccess: () -> Unit,
        block: () -> Unit,
    ) {
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { block() } }.onSuccess { onSuccess() }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    emitEffect(PlantEffect.ShowMessage(errorText))
                }
        }
    }

    override fun deleteMeasurement(cmd: Cmd.DeleteMeasurement) {
        scope.launch(Dispatchers.IO) {
            deleteMeasurement(database, cmd.id.value)
        }
    }

    override fun deleteWatering(cmd: Cmd.DeleteWatering) {
        scope.launch(Dispatchers.IO) {
            database.plateauDatabaseQueries.deleteWatering(cmd.id.value)
        }
    }

    private val cyrillicLanguages = setOf("uk", "ru")

    private fun useCyrillic(): Boolean = Locale.getDefault().language in cyrillicLanguages

    override fun generateName(cmd: Cmd.GenerateName) =
        generatePlantName(Random.Default, useCyrillic(), cmd.existingNames)
            ?.let { dispatch(PlantIntent.Creating.NameChanged(it)) }
            ?: emitEffect(
                PlantEffect.ShowMessage(UiText.Resource(R.string.error_generating_name, emptyList()))
            )

    override fun copyToClipboard(label: String, text: String) {
        emitEffect(PlantEffect.CopyToClipboard(label, text))
    }

    override fun startDeleteTimer(cmd: Cmd.StartDeleteTimer) {
        timers[cmd.plantId] = scope.launch {
            delay(cmd.delayMs.milliseconds)
            dispatch(PlantIntent.Overview.Deletion.Commit(cmd.plantId))
        }
    }

    override fun cancelDeleteTimer(cmd: Cmd.CancelDeleteTimer) {
        timers.remove(cmd.plantId)?.cancel()
    }

    override fun deletePlant(cmd: Cmd.DeletePlant) {
        timers.remove(cmd.plantId)
        scope.launch(Dispatchers.IO) { removePlant(database, cmd.plantId.value) }
    }

    override fun savePlantPhoto(cmd: Cmd.SavePlantPhoto) {
        scope.launch(Dispatchers.IO) {
            insertPhoto(
                db = database,
                plantId = cmd.plantId.value,
                timestamp = System.currentTimeMillis(),
                filePath = cmd.relativePath,
            )
        }
    }

    override fun insertSpecies(cmd: Cmd.InsertSpecies) {
        scope.launch {
            withContext(Dispatchers.IO) {
                database.plateauDatabaseQueries.insertSpeciesFull(
                    name = cmd.name,
                    family = cmd.family,
                    common_name = cmd.commonName,
                    soil_id = null,
                    dry_down_pct = null,
                    extra_days = null,
                    target_pot_type = cmd.targetPotType,
                    watering_method = cmd.wateringMethod,
                    max_interval_days = cmd.maxIntervalDays,
                    origin = cmd.origin,
                    source = cmd.source,
                )
            }
            loadFilteredSpecies(
                Cmd.LoadFilteredSpecies(
                    sort = cmd.sort,
                    filter = cmd.filter,
                    query = cmd.query,
                )
            )
        }
    }

    override fun updateSpecies(cmd: Cmd.UpdateSpecies) {
        scope.launch {
            withContext(Dispatchers.IO) {
                database.plateauDatabaseQueries.updateSpecies(
                    name = cmd.name,
                    family = cmd.family,
                    common_name = cmd.commonName,
                    target_pot_type = cmd.targetPotType,
                    watering_method = cmd.wateringMethod,
                    max_interval_days = cmd.maxIntervalDays,
                    origin = cmd.origin,
                    source = cmd.source,
                    id = cmd.id.value,
                    soil_id = cmd.soilId,
                )
            }
            loadFilteredSpecies(
                Cmd.LoadFilteredSpecies(
                    sort = cmd.sort,
                    filter = cmd.filter,
                    query = cmd.query,
                )
            )
        }
    }

    override fun deleteSpecies(cmd: Cmd.DeleteSpecies) {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    database.plateauDatabaseQueries.deleteSpeciesById(cmd.id.value)
                }
            }.onSuccess {
                loadFilteredSpecies(
                    Cmd.LoadFilteredSpecies(
                        sort = cmd.sort,
                        filter = cmd.filter,
                        query = cmd.query,
                    )
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                emitEffect(
                    PlantEffect.ShowMessage(
                        UiText.Resource(
                            R.string.error_failed_to_delete_species,
                            emptyList()
                        )
                    )
                )
            }
        }
    }


}