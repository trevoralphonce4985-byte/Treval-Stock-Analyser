package com.example.alt

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AltRetrofitService {
    @GET("api/v1/nse/tickers/{symbol}/live")
    suspend fun getLivePrice(
        @Path("symbol") symbol: String
    ): Response<NseLivePriceResponse>

    @GET("api/v1/nse/tickers/{symbol}/fundamentals")
    suspend fun getFundamentalData(
        @Path("symbol") symbol: String
    ): Response<NseFundamentalsResponse>

    @GET("api/v1/nse/tickers/{symbol}/history")
    suspend fun getHistoricalPrices(
        @Path("symbol") symbol: String,
        @Query("days") days: Int
    ): Response<NseHistoryResponse>

    @GET("api/v1/nse/sentiment/{symbol}")
    suspend fun getSocialSentiment(
        @Path("symbol") symbol: String
    ): Response<NseSentimentResponse>
}

data class NseLivePriceResponse(
    val symbol: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val volume: Long,
    val timestamp: Long
)

data class NseFundamentalsResponse(
    val symbol: String,
    val revenueTTM: Double,
    val netIncomeTTM: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val shareholdersEquity: Double,
    val sharesOutstanding: Double,
    val freeCashFlowTTM: Double,
    val dividendPerShare: Double
)

data class NseHistoryResponse(
    val symbol: String,
    val prices: List<Double>,
    val timestamps: List<Long>
)

data class NseSentimentResponse(
    val symbol: String,
    val sentimentScore: Double, // -1.0 to 1.0
    val mentionCount: Int,
    val bullishPercent: Double
)
