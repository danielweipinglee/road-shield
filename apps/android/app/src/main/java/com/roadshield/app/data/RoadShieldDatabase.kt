package com.roadshield.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.roadshield.app.engine.CameraRecord
import com.roadshield.app.engine.MySpot
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "my_spots")
data class MySpotEntity(
    @PrimaryKey val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val category: String,
    val alertRadiusMeters: Int,
    val enforcedBearingDeg: Double?,
    val enabled: Boolean,
    val customVoicePrompt: String?,
    val createdAtMs: Long,
)

fun MySpotEntity.toDomain() = MySpot(
    id = id,
    name = name,
    latitude = latitude,
    longitude = longitude,
    category = category,
    alertRadiusMeters = alertRadiusMeters,
    enforcedBearingDeg = enforcedBearingDeg,
    enabled = enabled,
    customVoicePrompt = customVoicePrompt,
)

@Dao
interface MySpotDao {
    @Query("SELECT * FROM my_spots ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<MySpotEntity>>

    @Query("SELECT * FROM my_spots")
    suspend fun getAll(): List<MySpotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(spot: MySpotEntity)

    @Query("UPDATE my_spots SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM my_spots WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [MySpotEntity::class], version = 1, exportSchema = false)
abstract class RoadShieldDatabase : RoomDatabase() {
    abstract fun mySpotDao(): MySpotDao

    companion object {
        @Volatile private var instance: RoadShieldDatabase? = null

        fun getInstance(context: Context): RoadShieldDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoadShieldDatabase::class.java,
                    "road_shield_local.db",
                ).build().also { instance = it }
            }
    }
}

/**
 * Clearly marked synthetic Bay Area test dataset for Phase 2 vertical-slice validation.
 * NEVER shipped as verified production camera data.
 */
object SyntheticVerticalSliceFixtures {
    val cameras = listOf(
        CameraRecord(
            id = "syn-sf-speed-001",
            latitude = 37.78100,
            longitude = -122.46000,
            category = "fixed_speed",
            operationalStatus = "verified_active",
            municipality = "San Francisco (Synthetic)",
            roadName = "Synthetic Geary Corridor",
            enforcedBearingDeg = 90.0,
            bidirectional = false,
            postedSpeedLimitMph = 30,
            sourceId = "synthetic-fixture",
            lastSourceCheckAt = "2026-12-03T00:00:00Z",
            isSynthetic = true,
        ),
        CameraRecord(
            id = "syn-sf-redlight-002",
            latitude = 37.78100,
            longitude = -122.44800,
            category = "red_light",
            operationalStatus = "verified_active",
            municipality = "San Francisco (Synthetic)",
            roadName = "Synthetic Intersection",
            enforcedBearingDeg = 90.0,
            bidirectional = false,
            postedSpeedLimitMph = null,
            sourceId = "synthetic-fixture",
            lastSourceCheckAt = "2026-12-03T00:00:00Z",
            isSynthetic = true,
        ),
    )

    val defaultSpots = listOf(
        MySpotEntity(
            id = "syn-spot-001",
            name = "Morning School Crossing",
            latitude = 37.78100,
            longitude = -122.44000,
            category = "school_crossing",
            alertRadiusMeters = 400,
            enforcedBearingDeg = null,
            enabled = true,
            customVoicePrompt = null,
            createdAtMs = 1733200000000L,
        ),
    )
}
