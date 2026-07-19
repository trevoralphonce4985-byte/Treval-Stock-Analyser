package com.example.service

import android.util.Log
import com.example.api.HoldingItem
import com.example.api.ParsedDocumentResult
import java.util.Locale
import java.util.regex.Pattern

object PortfolioParsingService {
    private const val TAG = "PortfolioParsingService"

    // Supported standard NSE tickers and their categorized sectors
    val TICKER_Sectors = mapOf(
        "SCOM" to "Telecommunication",
        "EQTY" to "Banking",
        "KCB" to "Banking",
        "COOP" to "Banking",
        "DTK" to "Banking",
        "KEGN" to "Energy & Petroleum",
        "KPLC" to "Energy & Petroleum",
        "BAT" to "Manufacturing & Allied",
        "EABL" to "Manufacturing & Allied",
        "BAMB" to "Construction & Allied",
        "SCBK" to "Banking",
        "STAN" to "Banking",
        "ABSA" to "Banking",
        "I&M" to "Banking",
        "JUBI" to "Insurance",
        "KAPC" to "Agricultural",
        "CIC" to "Insurance",
        "WRYT" to "Agricultural",
        "LBTY" to "Insurance"
    )

    // Maps company name keywords to current standard NSE tickers
    private val NAME_TO_TICKER_MAP = listOf(
        pairOf(listOf("safaricom", "scom", "safaricom plc", "saf"), "SCOM"),
        pairOf(listOf("equity", "eqty", "equity group", "equity bank"), "EQTY"),
        pairOf(listOf("kcb", "kenya commercial bank", "kcb group"), "KCB"),
        pairOf(listOf("cooperative bank", "co-operative bank", "coop", "cooperative"), "COOP"),
        pairOf(listOf("diamond trust", "dtb", "dtk", "diamond trust bank"), "DTK"),
        pairOf(listOf("kengen", "kegn", "kenya electricity generating"), "KEGN"),
        pairOf(listOf("kenya power", "kplc", "lighting"), "KPLC"),
        pairOf(listOf("british american tobacco", "bat", "bat kenya"), "BAT"),
        pairOf(listOf("east african breweries", "eabl", "breweries"), "EABL"),
        pairOf(listOf("bamburi", "bamburi cement", "bamb"), "BAMB"),
        pairOf(listOf("standard chartered", "scbk", "stanchart"), "SCBK"),
        pairOf(listOf("stanbic", "stan", "stanbic holdings"), "STAN"),
        pairOf(listOf("absa", "absa bank", "barclays"), "ABSA"),
        pairOf(listOf("i&m", "i & m", "i_m", "im group"), "I&M"),
        pairOf(listOf("jubilee", "jubi", "jubilee holdings"), "JUBI"),
        pairOf(listOf("kakuzi", "kapc"), "KAPC"),
        pairOf(listOf("cic", "cic insurance", "cic group"), "CIC"),
        pairOf(listOf("williamson", "williamson tea", "wryt"), "WRYT"),
        pairOf(listOf("liberty", "liberty kenya", "lbty"), "LBTY")
    )

    private fun pairOf(keywords: List<String>, ticker: String) = keywords to ticker

    /**
     * Maps any raw company name / ticker variant in the PDF to the standard official NSE ticker symbol.
     */
    fun resolveTicker(rawName: String): String {
        val cleanName = rawName.lowercase(Locale.ROOT).trim()
        
        // 1. Direct match with standard symbols
        for (ticker in TICKER_Sectors.keys) {
            if (cleanName == ticker.lowercase(Locale.ROOT)) {
                return ticker
            }
        }
        
        // 2. Keyword check
        for ((keywords, ticker) in NAME_TO_TICKER_MAP) {
            for (keyword in keywords) {
                if (cleanName.contains(keyword)) {
                    return ticker
                }
            }
        }
        
        // 3. Fallback: Clean string and uppercase
        return rawName.uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z]"), "")
            .take(4)
            .ifEmpty { "SCOM" }
    }

    /**
     * Determines sector based on official NSE ticker
     */
    fun getSector(ticker: String): String {
        return TICKER_Sectors[ticker.uppercase(Locale.ROOT)] ?: "Investment & Miscellaneous"
    }

    /**
     * Parses the raw text extracted from a PDF to locate stock holding patterns.
     * Uses robust line-by-line regex parsing as a client-side parsing utility.
     */
    fun parsePortfolioFromText(text: String): List<HoldingItem> {
        val holdings = mutableListOf<HoldingItem>()
        val lines = text.split("\n")
        
        Log.d(TAG, "Parsing text with ${lines.size} lines.")

        // Regex patterns for portfolio lines (e.g., Safaricom PLC  1,200  31.50  34.00 ...)
        // Group 1: Company Name / Ticker
        // Group 2: Quantity (integer or decimal with commas)
        // Group 3: Avg Price
        // Group 4: Current Price
        val pattern = Pattern.compile(
            "([A-Za-z &'-]+(?:\\s+PLC|\\s+Group|\\s+Bank|\\s+Holdings)?)\\s+([0-9,.]+)\\s+([0-9,.]+)\\s+([0-9,.]+)",
            Pattern.CASE_INSENSITIVE
        )

        for (line in lines) {
            val matcher = pattern.matcher(line.trim())
            if (matcher.find()) {
                try {
                    val rawName = matcher.group(1)?.trim() ?: continue
                    if (rawName.lowercase(Locale.ROOT).contains("total") || 
                        rawName.lowercase(Locale.ROOT).contains("summary") ||
                        rawName.lowercase(Locale.ROOT).contains("valuation") ||
                        rawName.lowercase(Locale.ROOT).contains("page")) {
                        continue
                    }
                    
                    val qtyStr = matcher.group(2)?.replace(",", "") ?: "0"
                    val avgPriceStr = matcher.group(3)?.replace(",", "") ?: "0"
                    val currPriceStr = matcher.group(4)?.replace(",", "") ?: "0"

                    val quantity = qtyStr.toDoubleOrNull() ?: 0.0
                    val averagePrice = avgPriceStr.toDoubleOrNull() ?: 0.0
                    val currentPrice = currPriceStr.toDoubleOrNull() ?: 0.0

                    if (quantity > 0 && averagePrice > 0) {
                        val ticker = resolveTicker(rawName)
                        val marketValue = quantity * currentPrice
                        val unrealizedPl = marketValue - (quantity * averagePrice)
                        val plPercentage = if (averagePrice > 0) (unrealizedPl / (quantity * averagePrice)) * 100.0 else 0.0

                        holdings.add(
                            HoldingItem(
                                ticker = ticker,
                                quantity = quantity,
                                averagePrice = averagePrice,
                                currentPrice = currentPrice,
                                marketValue = marketValue,
                                unrealizedPl = unrealizedPl,
                                plPercentage = plPercentage
                            )
                        )
                        Log.d(TAG, "Successfully extracted local holding: $ticker, Qty: $quantity, Price: $currentPrice")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse matched line: $line", e)
                }
            }
        }
        
        return holdings
    }
}
