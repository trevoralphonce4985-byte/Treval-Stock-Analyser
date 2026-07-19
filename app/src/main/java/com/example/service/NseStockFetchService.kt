package com.example.service

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object NseStockFetchService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val priceCache = mutableMapOf<String, Double>()
    private val changeCache = mutableMapOf<String, Double>()

    suspend fun fetchLatestPriceAndChange(ticker: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        val cleanTicker = ticker.trim().uppercase()
        val yahooTicker = "${cleanTicker}.KE"
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/$yahooTicker"

        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e("NseStockFetchService", "Failed to fetch price for $yahooTicker: code ${response.code}")
                    return@withContext null
                }
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                val chart = json.getJSONObject("chart")
                val resultList = chart.getJSONArray("result")
                if (resultList.length() > 0) {
                    val result = resultList.getJSONObject(0)
                    val meta = result.getJSONObject("meta")
                    val regularMarketPrice = meta.getDouble("regularMarketPrice")
                    val previousClose = meta.optDouble("previousClose", regularMarketPrice)
                    
                    val dailyChangePercent = if (previousClose > 0) {
                        ((regularMarketPrice - previousClose) / previousClose) * 100.0
                    } else {
                        0.0
                    }

                    priceCache[cleanTicker] = regularMarketPrice
                    changeCache[cleanTicker] = dailyChangePercent

                    return@withContext Pair(regularMarketPrice, dailyChangePercent)
                }
            }
        } catch (e: Exception) {
            Log.e("NseStockFetchService", "Error fetching price for $yahooTicker", e)
        }
        return@withContext null
    }

    fun getFallbackPriceAndChange(ticker: String): Pair<Double, Double> {
        val cleanTicker = ticker.trim().uppercase()
        val cachedPrice = priceCache[cleanTicker]
        val cachedChange = changeCache[cleanTicker]
        if (cachedPrice != null && cachedChange != null) {
            return Pair(cachedPrice, cachedChange)
        }

        val defaultPrices = mapOf(
            "SCOM" to 34.30, "EQTY" to 80.00, "KCB" to 78.75, "COOP" to 34.30, "DTK" to 145.00,
            "KEGN" to 9.76, "BAT" to 548.00, "KPLC" to 17.15, "I&M" to 69.50, "STAN" to 280.25,
            "ABSA" to 32.05, "SCBK" to 327.75, "EABL" to 270.00, "JUBI" to 380.00, "KAPC" to 337.25,
            "CIC" to 4.50, "WRYT" to 157.00, "LBTY" to 8.32
        )
        val defaultChanges = mapOf(
            "SCOM" to 0.30, "EQTY" to 0.90, "KCB" to 2.60, "COOP" to -0.40, "DTK" to 0.70,
            "KEGN" to -0.80, "BAT" to -0.20, "KPLC" to -0.90, "I&M" to 2.20, "STAN" to 0.00,
            "ABSA" to 0.00, "SCBK" to 2.10, "EABL" to -0.50, "JUBI" to 1.10, "KAPC" to 0.05,
            "CIC" to -0.15, "WRYT" to 0.00, "LBTY" to 0.20
        )
        val price = defaultPrices[cleanTicker] ?: 15.0
        val change = defaultChanges[cleanTicker] ?: 0.0
        return Pair(price, change)
    }
}
