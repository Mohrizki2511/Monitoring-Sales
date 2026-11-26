package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "monthly_targets")
data class MonthlyTargetEntity(
    @PrimaryKey
    val bulan: String, // YYYY-MM
    val targetSpd: Long,
    val targetStd: Long,
    val targetApc: Double,
    val syncedWithSheets: Boolean = true,
)

@Entity(tableName = "daily_sales")
data class DailySalesEntity(
    @PrimaryKey
    val tgl: String, // YYYY-MM-DD
    val bulan: String, // YYYY-MM
    val spd: Long,
    val std: Long,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncedWithSheets: Boolean = true,
)
