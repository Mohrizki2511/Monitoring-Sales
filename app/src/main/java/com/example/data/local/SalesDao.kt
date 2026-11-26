package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SalesDao {

    @Query("SELECT * FROM monthly_targets ORDER BY bulan DESC")
    fun observeAllTargets(): Flow<List<MonthlyTargetEntity>>

    @Query("SELECT * FROM monthly_targets ORDER BY bulan DESC")
    suspend fun getAllTargets(): List<MonthlyTargetEntity>

    @Query("SELECT * FROM monthly_targets WHERE bulan = :bulan LIMIT 1")
    suspend fun getTargetByBulan(bulan: String): MonthlyTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTarget(entity: MonthlyTargetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTargets(entities: List<MonthlyTargetEntity>)

    @Query("DELETE FROM monthly_targets WHERE bulan = :bulan")
    suspend fun deleteTargetByBulan(bulan: String)

    @Query("SELECT * FROM daily_sales WHERE bulan = :bulan ORDER BY tgl ASC")
    fun observeDailyByBulan(bulan: String): Flow<List<DailySalesEntity>>

    @Query("SELECT * FROM daily_sales WHERE bulan = :bulan ORDER BY tgl ASC")
    suspend fun getDailyByBulan(bulan: String): List<DailySalesEntity>

    @Query("SELECT * FROM daily_sales ORDER BY tgl ASC")
    suspend fun getAllDaily(): List<DailySalesEntity>

    @Query("SELECT * FROM daily_sales WHERE syncedWithSheets = 0 ORDER BY tgl ASC")
    suspend fun getUnsyncedDaily(): List<DailySalesEntity>

    @Query("SELECT * FROM monthly_targets WHERE syncedWithSheets = 0 ORDER BY bulan ASC")
    suspend fun getUnsyncedTargets(): List<MonthlyTargetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaily(entity: DailySalesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyList(entities: List<DailySalesEntity>)

    @Query("DELETE FROM daily_sales WHERE tgl = :tgl")
    suspend fun deleteDailyByTgl(tgl: String)

    @Query("DELETE FROM daily_sales WHERE bulan = :bulan")
    suspend fun deleteDailyByBulan(bulan: String)

    @Query("DELETE FROM monthly_targets")
    suspend fun deleteAllTargets()

    @Query("DELETE FROM daily_sales")
    suspend fun deleteAllDaily()

    @Transaction
    suspend fun replaceMonthFromRemote(
        bulan: String,
        target: MonthlyTargetEntity?,
        dailyList: List<DailySalesEntity>,
    ) {
        if (target != null) {
            upsertTarget(target)
        }
        deleteDailyByBulan(bulan)
        if (dailyList.isNotEmpty()) {
            upsertDailyList(dailyList)
        }
    }
}
