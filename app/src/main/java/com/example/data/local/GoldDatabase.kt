package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AlertLogEntity
import com.example.data.model.PriceHistoryEntity
import com.example.data.model.TargetPriceAlertEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceHistoryDao {
    @Query("SELECT * FROM price_history ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<PriceHistoryEntity>>

    @Query("SELECT * FROM price_history ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatest(): PriceHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PriceHistoryEntity)

    @Query("DELETE FROM price_history WHERE id NOT IN (SELECT id FROM price_history ORDER BY timestampMillis DESC LIMIT 120)")
    suspend fun trimOld()
}

@Dao
interface AlertLogDao {
    @Query("SELECT * FROM alert_logs ORDER BY timestampMillis DESC LIMIT 50")
    fun observeAll(): Flow<List<AlertLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AlertLogEntity)

    @Query("DELETE FROM alert_logs")
    suspend fun clearAll()
}

@Dao
interface TargetPriceAlertDao {
    @Query("SELECT * FROM target_price_alerts ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<TargetPriceAlertEntity>>

    @Query("SELECT * FROM target_price_alerts WHERE isEnabled = 1")
    suspend fun getEnabledOnce(): List<TargetPriceAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: TargetPriceAlertEntity)

    @Query("UPDATE target_price_alerts SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM target_price_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        PriceHistoryEntity::class,
        AlertLogEntity::class,
        TargetPriceAlertEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GoldDatabase : RoomDatabase() {
    abstract fun priceHistoryDao(): PriceHistoryDao
    abstract fun alertLogDao(): AlertLogDao
    abstract fun targetPriceAlertDao(): TargetPriceAlertDao

    companion object {
        @Volatile
        private var INSTANCE: GoldDatabase? = null

        fun getInstance(context: Context): GoldDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GoldDatabase::class.java,
                    "dhahab_masr.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
