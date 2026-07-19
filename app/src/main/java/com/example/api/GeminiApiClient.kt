package com.example.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Request DTOs ---

@JsonClass(generateAdapter = true)
data class MoshiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class MoshiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: MoshiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class MoshiContent(
    @Json(name = "parts") val parts: List<MoshiPart>
)

@JsonClass(generateAdapter = true)
data class MoshiGenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "temperature") val temperature: Double? = null
)

@JsonClass(generateAdapter = true)
data class MoshiGenerateContentRequest(
    @Json(name = "contents") val contents: List<MoshiContent>,
    @Json(name = "generationConfig") val generationConfig: MoshiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: MoshiContent? = null
)

// --- Response DTOs ---

@JsonClass(generateAdapter = true)
data class MoshiCandidate(
    @Json(name = "content") val content: MoshiContent
)

@JsonClass(generateAdapter = true)
data class MoshiGenerateContentResponse(
    @Json(name = "candidates") val candidates: List<MoshiCandidate>?
)

// --- API Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: MoshiGenerateContentRequest
    ): MoshiGenerateContentResponse
}

object GeminiApiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    val moshiParser: Moshi get() = moshi
}

// --- Parsed Output Model for holding JSON parsing ---

@JsonClass(generateAdapter = true)
data class ParsedDocumentResult(
    @Json(name = "documentType") val documentType: String, // "Portfolio", "Scorecard", "Recommendations"
    @Json(name = "name") val name: String,
    @Json(name = "statsSummary") val statsSummary: String,
    @Json(name = "holdings") val holdings: List<HoldingItem>?,
    @Json(name = "marketData") val marketData: List<MarketDataItem>?,
    @Json(name = "recommendations") val recommendations: List<RecommendationItem>?
)

@JsonClass(generateAdapter = true)
data class HoldingItem(
    @Json(name = "ticker") val ticker: String,
    @Json(name = "quantity") val quantity: Double,
    @Json(name = "averagePrice") val averagePrice: Double,
    @Json(name = "currentPrice") val currentPrice: Double,
    @Json(name = "marketValue") val marketValue: Double,
    @Json(name = "unrealizedPl") val unrealizedPl: Double,
    @Json(name = "plPercentage") val plPercentage: Double
)

@JsonClass(generateAdapter = true)
data class MarketDataItem(
    @Json(name = "ticker") val ticker: String,
    @Json(name = "currentPrice") val currentPrice: Double,
    @Json(name = "dailyChange") val dailyChange: Double,
    @Json(name = "ytdChange") val ytdChange: Double,
    @Json(name = "roe") val roe: Double,
    @Json(name = "pe") val pe: Double,
    @Json(name = "pb") val pb: Double,
    @Json(name = "dividendYield") val dividendYield: Double
)

@JsonClass(generateAdapter = true)
data class RecommendationItem(
    @Json(name = "ticker") val ticker: String,
    @Json(name = "currentPrice") val currentPrice: Double,
    @Json(name = "targetPrice") val targetPrice: Double,
    @Json(name = "rating") val rating: String, // BUY, HOLD, SELL
    @Json(name = "strengths") val strengths: String,
    @Json(name = "risks") val risks: String
)
