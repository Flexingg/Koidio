package com.koidio.app.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.HydrationUnit
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    NOT_SUPPORTED
}

class HealthConnectManager(private val context: Context) {

    companion object {
        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(HeartRateRecord::class)
        )
    }

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())
    }

    suspend fun hasAnyPermissions(): Boolean {
        val granted = getGrantedPermissions()
        return granted.any { it in REQUIRED_PERMISSIONS }
    }

    /**
     * Reads aggregated Health Connect metrics for a single calendar date.
     */
    suspend fun readDailyMetrics(
        date: LocalDate,
        hydrationUnit: HydrationUnit = HydrationUnit.LITERS
    ): DailyMetricsRecord {
        val client = getClientOrNull() ?: return DailyMetricsRecord(date, emptyMap())
        val zone = ZoneId.systemDefault()
        val startInstant = date.atStartOfDay(zone).toInstant()
        val endInstant = date.plusDays(1).atStartOfDay(zone).toInstant()
        val timeRange = TimeRangeFilter.between(startInstant, endInstant)

        val values = mutableMapOf<HealthMetricType, Double>()

        // Steps
        values[HealthMetricType.STEPS] = runCatching {
            val response = client.aggregate(
                AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), timeRange)
            )
            (response[StepsRecord.COUNT_TOTAL] ?: 0L).toDouble()
        }.getOrDefault(0.0)

        // Hydration
        values[HealthMetricType.HYDRATION] = runCatching {
            val response = client.aggregate(
                AggregateRequest(setOf(HydrationRecord.VOLUME_TOTAL), timeRange)
            )
            val volume = response[HydrationRecord.VOLUME_TOTAL]
            if (volume != null) {
                when (hydrationUnit) {
                    HydrationUnit.LITERS -> volume.inLiters
                    HydrationUnit.FL_OZ -> volume.inFluidOuncesUs
                    HydrationUnit.ML -> volume.inMilliliters
                }
            } else {
                0.0
            }
        }.getOrDefault(0.0)

        // Nutrition Calories & Protein
        runCatching {
            val response = client.aggregate(
                AggregateRequest(
                    setOf(NutritionRecord.ENERGY_TOTAL, NutritionRecord.PROTEIN_TOTAL),
                    timeRange
                )
            )
            values[HealthMetricType.CALORIES] = response[NutritionRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0
            values[HealthMetricType.PROTEIN] = response[NutritionRecord.PROTEIN_TOTAL]?.inGrams ?: 0.0
        }.onFailure {
            values[HealthMetricType.CALORIES] = 0.0
            values[HealthMetricType.PROTEIN] = 0.0
        }

        // Active Calories Burned
        values[HealthMetricType.ACTIVE_CALORIES] = runCatching {
            val response = client.aggregate(
                AggregateRequest(setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), timeRange)
            )
            response[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
        }.getOrDefault(0.0)

        // Sleep Duration (hours): combines overnight sleep (starting previous evening) + all daytime naps
        values[HealthMetricType.SLEEP] = runCatching {
            val sleepLookbackStart = date.minusDays(1).atTime(15, 0).atZone(zone).toInstant()
            val sleepResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(sleepLookbackStart, endInstant)
                )
            )
            val intervals = sleepResponse.records.map { SleepInterval(it.startTime, it.endTime) }
            SleepSessionAggregator.totalSleepHoursForDate(intervals, date, zone)
        }.getOrDefault(0.0)

        // Exercise Duration (minutes)
        values[HealthMetricType.EXERCISE] = runCatching {
            val response = client.aggregate(
                AggregateRequest(setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL), timeRange)
            )
            val duration = response[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]
            duration?.toMinutes()?.toDouble() ?: 0.0
        }.getOrDefault(0.0)

        // Average Heart Rate (bpm)
        values[HealthMetricType.HEART_RATE] = runCatching {
            val response = client.aggregate(
                AggregateRequest(setOf(HeartRateRecord.BPM_AVG), timeRange)
            )
            (response[HeartRateRecord.BPM_AVG] ?: 0L).toDouble()
        }.getOrDefault(0.0)

        return DailyMetricsRecord(date = date, values = values)
    }

    /**
     * Reads daily metrics strictly from [startDate] (pond/fish birth date) through [endDate].
     */
    suspend fun readDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
        hydrationUnit: HydrationUnit = HydrationUnit.LITERS
    ): List<DailyMetricsRecord> {
        val safeStart = if (startDate.isAfter(endDate)) endDate else startDate
        val records = mutableListOf<DailyMetricsRecord>()
        var cursor = safeStart
        while (!cursor.isAfter(endDate)) {
            records.add(readDailyMetrics(cursor, hydrationUnit))
            cursor = cursor.plusDays(1)
        }
        return records
    }
}
