package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parsed_documents")
data class ParsedDocumentInfo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dateParsed: Long = System.currentTimeMillis(),
    val type: String, // "Portfolio", "Scorecard", "Recommendations"
    val fileUri: String? = null,
    val statsSummary: String = ""
)

@Entity(tableName = "holdings")
data class Holding(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val ticker: String,
    val quantity: Double,
    val averagePrice: Double,
    val currentPrice: Double,
    val marketValue: Double,
    val unrealizedPl: Double,
    val plPercentage: Double
)

@Entity(tableName = "market_data")
data class MarketData(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val ticker: String,
    val currentPrice: Double,
    val dailyChange: Double, // percentage, e.g., 1.5 for 1.5%
    val ytdChange: Double,   // percentage
    val roe: Double,         // percentage
    val pe: Double,          // P/E ratio
    val pb: Double,          // P/B ratio
    val dividendYield: Double // percentage
)

@Entity(tableName = "recommendations")
data class Recommendation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val ticker: String,
    val currentPrice: Double,
    val targetPrice: Double,
    val rating: String, // "BUY", "HOLD", "SELL"
    val strengths: String,
    val risks: String
)
