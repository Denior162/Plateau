package com.zghonnyk.domain.state

import com.zghonnyk.domain.MeasurementId
import com.zghonnyk.domain.PhotoSource
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.SpeciesFilter
import com.zghonnyk.domain.SpeciesId
import com.zghonnyk.domain.WateringEventId
import java.time.YearMonth

sealed interface Cmd {
    data object None : Cmd
    data class ExportCsv(val uri: PhotoSource) : Cmd
    data class ImportCsv(val uri: PhotoSource) : Cmd

    data class SavePruning(
        val plantId: PlantId,
        val timestampMs: Long,
        val removedGrams: Double?,
    ) : Cmd

    data class SaveRepotting(
        val plantId: PlantId,
        val timestampMs: Long,
        val potName: String,
        val weightAfterGrams: Double?,
    ) : Cmd

    data class SaveMeasurement(
        val plantId: PlantId,
        val timestampMs: Long,
        val weightGrams: Double,
    ) : Cmd

    data class SaveWatering(
        val plantId: PlantId,
        val timestampMs: Long,
        val volume: Double?,
        val weightGrams: Double?,
    ) : Cmd

    data class SavePlant(
        val name: String,
        val speciesId: Long?,
        val createdAtMs: Long,
        val photoPath: String?,
    ) : Cmd
    data class CopyPhoto(val uri: PhotoSource) : Cmd
    data class DeletePhoto(val path: String) : Cmd
    data class UpdatePlant(
        val plantId: PlantId,
        val name: String,
        val speciesId: Long?,
    ) : Cmd
    data class GenerateName(val existingNames: Set<String>) : Cmd
    data object LoadEditingSpecies : Cmd
    data object LoadCreatingSpecies : Cmd
    data class LoadFilteredSpecies(
        val sort: SpeciesSort,
        val filter: SpeciesFilter,
        val query: String,
    ) : Cmd
    data class UpdateMeasurement(
        val measurementId: MeasurementId,
        val weightGrams: Double,
        val timestampMs: Long,
    ) : Cmd

    data class UpdateWatering(
        val wateringId: WateringEventId,
        val plantId: PlantId,
        val oldTimestampMs: Long,
        val newTimestampMs: Long,
        val volumeMl: Double?,
    ) : Cmd

    data object LoadFilterSpecies : Cmd
    data class DeleteMeasurement(val id: MeasurementId) : Cmd
    data class DeleteWatering(val id: WateringEventId) : Cmd
    data class CopyMonth(val plantId: PlantId, val month: YearMonth) : Cmd
    data class StartDeleteTimer(val plantId: PlantId, val delayMs: Long) : Cmd
    data class CancelDeleteTimer(val plantId: PlantId) : Cmd
    data class DeletePlant(val plantId: PlantId) : Cmd
    data class CopyPlantPhoto(val plantId: PlantId, val uri: PhotoSource): Cmd
    data class SavePlantPhoto(val plantId: PlantId, val relativePath: String): Cmd

    data class InsertSpecies(
        val name: String,
        val family: String?,
        val commonName: String?,
        val targetPotType: String?,
        val soilId: Long?,
        val wateringMethod: String?,
        val maxIntervalDays: Long?,
        val origin: String,
        val source: String?,
        val sort: SpeciesSort,
        val filter: SpeciesFilter,
        val query: String,
    ) : Cmd

    data class UpdateSpecies(
        val id: SpeciesId,
        val name: String,
        val family: String?,
        val commonName: String?,
        val targetPotType: String?,
        val soilId: Long?,
        val wateringMethod: String?,
        val maxIntervalDays: Long?,
        val origin: String,
        val source: String?,
        val sort: SpeciesSort,
        val filter: SpeciesFilter,
        val query: String,
    ) : Cmd

    data class DeleteSpecies(
        val id: SpeciesId,
        val sort: SpeciesSort,
        val filter: SpeciesFilter,
        val query: String,
    ) : Cmd

    data class GeneratePlantPdfReport(val plantId: PlantId) : Cmd
    data object LoadStats : Cmd
}

data class Next(val state: PlantState.Active, val cmd: Cmd)
