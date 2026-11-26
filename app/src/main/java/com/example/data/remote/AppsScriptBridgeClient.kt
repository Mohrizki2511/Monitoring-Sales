package com.example.data.remote

import com.example.model.DailySalesRow
import com.example.model.DailyStatus
import com.example.model.DashboardSummary
import com.example.model.MomComparison
import com.example.model.MonthDashboard
import com.example.model.MonthItem
import com.example.model.MonthlyTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : ApiResult<T>()
    data object BridgeNotInstalled : ApiResult<Nothing>()
    data class Error(val message: String) : ApiResult<Nothing>()
}

data class DailyMutationResult(
    val row: DailySalesRow?,
    val summary: DashboardSummary?,
)

class AppsScriptBridgeClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchMonthList(baseUrl: String): ApiResult<List<MonthItem>> = withContext(Dispatchers.IO) {
        val url = baseUrl.toHttpUrlOrNull()?.newBuilder()
            ?.addQueryParameter("action", "getMonthList")
            ?.build()
            ?: return@withContext ApiResult.Error("URL Google Apps Script tidak valid.")

        when (val res = executeGet(url.toString())) {
            is ApiResult.Success -> {
                val arr = res.data.optJSONArray("data") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val bulan = obj.optString("bulan")
                        if (bulan.isNotBlank()) {
                            add(
                                MonthItem(
                                    bulan = bulan,
                                    bulanLabel = obj.optString("bulanLabel", bulan),
                                )
                            )
                        }
                    }
                }
                ApiResult.Success(list, res.message)
            }
            is ApiResult.BridgeNotInstalled -> ApiResult.BridgeNotInstalled
            is ApiResult.Error -> ApiResult.Error(res.message)
        }
    }

    suspend fun fetchDashboardData(baseUrl: String, bulan: String): ApiResult<MonthDashboard> =
        withContext(Dispatchers.IO) {
            val url = baseUrl.toHttpUrlOrNull()?.newBuilder()
                ?.addQueryParameter("action", "getDashboardData")
                ?.addQueryParameter("bulan", bulan)
                ?.build()
                ?: return@withContext ApiResult.Error("URL Google Apps Script tidak valid.")

            when (val res = executeGet(url.toString())) {
                is ApiResult.Success -> {
                    val dataObj = res.data.optJSONObject("data")
                        ?: return@withContext ApiResult.Error("Format data dashboard tidak valid.")
                    ApiResult.Success(parseDashboard(dataObj), res.message)
                }
                is ApiResult.BridgeNotInstalled -> ApiResult.BridgeNotInstalled
                is ApiResult.Error -> ApiResult.Error(res.message)
            }
        }

    suspend fun saveDailyInput(
        baseUrl: String,
        tgl: String,
        spd: Long,
        std: Long,
    ): ApiResult<DailyMutationResult> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("action", "saveDailyInput")
            put(
                "payload",
                JSONObject().apply {
                    put("tgl", tgl)
                    put("spd", spd)
                    put("std", std)
                }
            )
        }
        when (val res = executePost(baseUrl, body)) {
            is ApiResult.Success -> {
                val dataObj = res.data.optJSONObject("data")
                val row = dataObj?.optJSONObject("row")?.let { parseDailyRow(it, 1) }
                val summary = dataObj?.optJSONObject("summary")?.let { parseSummary(it) }
                ApiResult.Success(DailyMutationResult(row = row, summary = summary), res.message)
            }
            is ApiResult.BridgeNotInstalled -> ApiResult.BridgeNotInstalled
            is ApiResult.Error -> ApiResult.Error(res.message)
        }
    }

    suspend fun deleteDailyInput(
        baseUrl: String,
        tgl: String,
    ): ApiResult<DailyMutationResult> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("action", "deleteDailyInput")
            put("payload", JSONObject().apply { put("tgl", tgl) })
        }
        when (val res = executePost(baseUrl, body)) {
            is ApiResult.Success -> {
                val dataObj = res.data.optJSONObject("data")
                val summary = dataObj?.optJSONObject("summary")?.let { parseSummary(it) }
                ApiResult.Success(DailyMutationResult(row = null, summary = summary), res.message)
            }
            is ApiResult.BridgeNotInstalled -> ApiResult.BridgeNotInstalled
            is ApiResult.Error -> ApiResult.Error(res.message)
        }
    }

    suspend fun saveMonthlyTarget(
        baseUrl: String,
        bulan: String,
        targetSpd: Long,
        targetStd: Long,
        targetApc: Double,
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("action", "saveMonthlyTarget")
            put(
                "payload",
                JSONObject().apply {
                    put("bulan", bulan)
                    put("targetSpd", targetSpd)
                    put("targetStd", targetStd)
                    put("targetApc", targetApc)
                }
            )
        }
        when (val res = executePost(baseUrl, body)) {
            is ApiResult.Success -> ApiResult.Success(Unit, res.message)
            is ApiResult.BridgeNotInstalled -> ApiResult.BridgeNotInstalled
            is ApiResult.Error -> ApiResult.Error(res.message)
        }
    }

    suspend fun deleteMonthlyTarget(
        baseUrl: String,
        bulan: String,
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("action", "deleteMonthlyTarget")
            put("payload", JSONObject().apply { put("bulan", bulan) })
        }
        when (val res = executePost(baseUrl, body)) {
            is ApiResult.Success -> ApiResult.Success(Unit, res.message)
            is ApiResult.BridgeNotInstalled -> ApiResult.BridgeNotInstalled
            is ApiResult.Error -> ApiResult.Error(res.message)
        }
    }

    private fun executeGet(url: String): ApiResult<JSONObject> {
        return try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty().trim()
                parseGasResponse(response.isSuccessful, response.code, raw)
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal terhubung ke Google Sheets: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    private fun executePost(baseUrl: String, jsonBody: JSONObject): ApiResult<JSONObject> {
        if (baseUrl.toHttpUrlOrNull() == null) {
            return ApiResult.Error("URL Google Apps Script tidak valid.")
        }
        return try {
            val request = Request.Builder()
                .url(baseUrl)
                .post(jsonBody.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty().trim()
                parseGasResponse(response.isSuccessful, response.code, raw)
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal mengirim ke Google Sheets: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    private fun parseGasResponse(
        isSuccessful: Boolean,
        httpCode: Int,
        raw: String,
    ): ApiResult<JSONObject> {
        if (raw.startsWith("<")) {
            return ApiResult.BridgeNotInstalled
        }
        if (!isSuccessful && raw.isBlank()) {
            return ApiResult.Error("HTTP $httpCode dari Google Apps Script.")
        }
        return try {
            val json = JSONObject(raw)
            val success = json.optBoolean("success", false)
            val message = json.optString("message", "")
            if (success) {
                ApiResult.Success(json, message)
            } else {
                ApiResult.Error(message.ifBlank { "Permintaan ditolak oleh Apps Script." })
            }
        } catch (e: Exception) {
            ApiResult.Error("Respons bukan JSON yang valid (HTTP $httpCode).")
        }
    }

    private fun parseDashboard(obj: JSONObject): MonthDashboard {
        val bulan = obj.optString("bulan")
        val bulanLabel = obj.optString("bulanLabel", bulan)
        val today = obj.optString("today")
        val hasTarget = obj.optBoolean("hasTarget", false)

        val targetObj = obj.optJSONObject("target")
        val target = if (targetObj != null && hasTarget) {
            MonthlyTarget(
                bulan = targetObj.optString("bulan", bulan),
                bulanLabel = targetObj.optString("bulanLabel", bulanLabel),
                hari = targetObj.optInt("hari", 30),
                spd = targetObj.optLong("spd", 0L),
                std = targetObj.optLong("std", 0L),
                apc = targetObj.optDouble("apc", 0.0),
            )
        } else {
            null
        }

        val sumObj = obj.optJSONObject("summary")
        val summary = if (sumObj != null && hasTarget) parseSummary(sumObj) else null

        val dailyArr = obj.optJSONArray("daily") ?: JSONArray()
        val dailyList = buildList {
            for (i in 0 until dailyArr.length()) {
                val r = dailyArr.optJSONObject(i) ?: continue
                add(parseDailyRow(r, i + 1))
            }
        }

        return MonthDashboard(
            bulan = bulan,
            bulanLabel = bulanLabel,
            today = today,
            hasTarget = hasTarget,
            target = target,
            summary = summary,
            daily = dailyList,
        )
    }

    private fun parseSummary(sumObj: JSONObject): DashboardSummary {
        val momObj = sumObj.optJSONObject("mom")
        val mom = if (momObj != null) {
            MomComparison(
                hasPrev = momObj.optBoolean("hasPrev", false),
                prevBulan = momObj.optString("prevBulan").takeIf { it.isNotBlank() },
                prevBulanLabel = momObj.optString("prevBulanLabel").takeIf { it.isNotBlank() },
                cutoffDay = momObj.optInt("cutoffDay", 0),
                prevSpd = momObj.optLong("prevSpd", 0L),
                prevStd = momObj.optLong("prevStd", 0L),
                prevApc = momObj.optDouble("prevApc", 0.0),
                diffPctSpd = if (momObj.isNull("diffPctSpd")) null else momObj.optDouble("diffPctSpd"),
                diffPctStd = if (momObj.isNull("diffPctStd")) null else momObj.optDouble("diffPctStd"),
                diffPctApc = if (momObj.isNull("diffPctApc")) null else momObj.optDouble("diffPctApc"),
            )
        } else {
            null
        }
        return DashboardSummary(
            mtdSpd = sumObj.optLong("mtdSpd", 0L),
            mtdStd = sumObj.optLong("mtdStd", 0L),
            mtdApc = sumObj.optDouble("mtdApc", 0.0),
            avgSpdPerHari = sumObj.optLong("avgSpdPerHari", 0L),
            avgStdPerHari = sumObj.optDouble("avgStdPerHari", 0.0),
            pctSpd = sumObj.optDouble("pctSpd", 0.0),
            pctStd = sumObj.optDouble("pctStd", 0.0),
            pctApc = sumObj.optDouble("pctApc", 0.0),
            hariTerisi = sumObj.optInt("hariTerisi", 0),
            hariTersisa = sumObj.optInt("hariTersisa", 0),
            targetSpdToDate = sumObj.optLong("targetSpdToDate", 0L),
            targetStdToDate = sumObj.optLong("targetStdToDate", 0L),
            pctSpdToDate = sumObj.optDouble("pctSpdToDate", 0.0),
            gapSpd = sumObj.optLong("gapSpd", 0L),
            gapStd = sumObj.optLong("gapStd", 0L),
            needSpdPerHari = sumObj.optLong("needSpdPerHari", 0L),
            needStdPerHari = sumObj.optLong("needStdPerHari", 0L),
            proyeksiSpd = sumObj.optLong("proyeksiSpd", 0L),
            proyeksiStd = sumObj.optLong("proyeksiStd", 0L),
            proyeksiApc = sumObj.optDouble("proyeksiApc", 0.0),
            mom = mom,
        )
    }

    private fun parseDailyRow(r: JSONObject, fallbackTanggal: Int): DailySalesRow {
        val filled = r.optBoolean("filled", false)
        return DailySalesRow(
            tgl = r.optString("tgl"),
            tglLabel = r.optString("tglLabel"),
            hari = r.optString("hari"),
            tanggal = r.optInt("tanggal", fallbackTanggal),
            targetSpd = r.optLong("targetSpd", 0L),
            targetStd = r.optLong("targetStd", 0L),
            targetApc = r.optDouble("targetApc", 0.0),
            spd = if (!filled || r.isNull("spd")) null else r.optLong("spd"),
            std = if (!filled || r.isNull("std")) null else r.optLong("std"),
            apc = if (!filled || r.isNull("apc")) null else r.optDouble("apc"),
            filled = filled,
            pctSpd = if (!filled || r.isNull("pctSpd")) null else r.optDouble("pctSpd"),
            pctStd = if (!filled || r.isNull("pctStd")) null else r.optDouble("pctStd"),
            pctApc = if (!filled || r.isNull("pctApc")) null else r.optDouble("pctApc"),
            status = DailyStatus.fromString(r.optString("status")),
        )
    }
}
