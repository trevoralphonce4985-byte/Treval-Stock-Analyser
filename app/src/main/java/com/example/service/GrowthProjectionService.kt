package com.example.service

import com.example.data.Holding
import java.util.Locale
import kotlin.math.pow

data class ProjectionDataPoint(
    val year: Int,
    val conservativeValue: Double,
    val expectedValue: Double,
    val optimisticValue: Double
)

data class PortfolioProjectionResult(
    val currentValuation: Double,
    val startingCapital: Double,
    val addedBudget: Double,
    val sentimentScore: Int,
    val sentimentMultiplier: Double,
    val projectedYearsList: List<ProjectionDataPoint>,
    val projectedValueConservative5Y: Double,
    val projectedValueExpected5Y: Double,
    val projectedValueOptimistic5Y: Double,
    val conservativeCagr: Double,
    val expectedCagr: Double,
    val optimisticCagr: Double
)

object GrowthProjectionService {

    // Historical 10-year average annual growth rate (CAGR) per sector on the NSE (Kenya)
    val SECTOR_HISTORICAL_CAGR = mapOf(
        "Banking" to 0.118,           // 11.8% average regional banking growth
        "Telecommunication" to 0.092, // 9.2% SCOM/M-PESA driven expansion
        "Energy & Petroleum" to 0.045,// 4.5% Geothermal & grid utility stable flows
        "Manufacturing & Allied" to 0.068, // 6.8% BAT/EABL consumer dividend play
        "Construction & Allied" to 0.035,  // 3.5% Bamburi cement construction
        "Insurance" to 0.054,         // 5.4% Jubilee/CIC underwriting
        "Agricultural" to 0.082       // 8.2% Kakuzi export trends
    )

    private const val DEFAULT_CAGR = 0.075 // 7.5% default market average

    /**
     * Calculates future growth projections based on sector-specific historical CAGR
     * and a dynamic AI Sentiment Multiplier.
     */
    fun calculatePortfolioGrowth(
        holdings: List<Holding>,
        addedBudget: Double,
        sentimentVibeScore: Int // 0 to 100
    ): PortfolioProjectionResult {
        val totalHoldingValue = holdings.sumOf { it.marketValue }
        val startingCapital = totalHoldingValue
        val initialCapitalWithBudget = startingCapital + addedBudget

        // 1. Calculate weighted average historical CAGR based on portfolio sector allocation
        var totalWeightedCagr = 0.0
        if (startingCapital > 0) {
            for (holding in holdings) {
                val weight = holding.marketValue / startingCapital
                val sector = PortfolioParsingService.getSector(holding.ticker)
                val sectorCagr = SECTOR_HISTORICAL_CAGR[sector] ?: DEFAULT_CAGR
                totalWeightedCagr += (sectorCagr * weight)
            }
        } else {
            totalWeightedCagr = DEFAULT_CAGR
        }

        // 2. Derive AI Sentiment multiplier (-3% to +3% adjustment on base CAGR)
        // A score of 50 is neutral. 100 is max bullish (+3% CAGR), 0 is extremely bearish (-3% CAGR).
        val sentimentAdjustment = ((sentimentVibeScore - 50.0) / 50.0) * 0.03
        val sentimentMultiplier = 1.0 + (sentimentVibeScore - 50.0) / 100.0

        val conservativeCagr = (totalWeightedCagr * 0.8).coerceAtLeast(0.02)
        val expectedCagr = (totalWeightedCagr + (sentimentAdjustment * 0.3)).coerceAtLeast(0.04)
        val optimisticCagr = (totalWeightedCagr + sentimentAdjustment + 0.02).coerceAtLeast(0.06)

        // 3. Project value year-by-year over 5 years
        val projectionPoints = mutableListOf<ProjectionDataPoint>()
        
        // Year 0 is initial
        projectionPoints.add(
            ProjectionDataPoint(
                year = 0,
                conservativeValue = initialCapitalWithBudget,
                expectedValue = initialCapitalWithBudget,
                optimisticValue = initialCapitalWithBudget
            )
        )

        for (year in 1..5) {
            val consVal = initialCapitalWithBudget * (1.0 + conservativeCagr).pow(year)
            val expVal = initialCapitalWithBudget * (1.0 + expectedCagr).pow(year)
            val optVal = initialCapitalWithBudget * (1.0 + optimisticCagr).pow(year)

            projectionPoints.add(
                ProjectionDataPoint(
                    year = year,
                    conservativeValue = consVal,
                    expectedValue = expVal,
                    optimisticValue = optVal
                )
            )
        }

        val lastPoint = projectionPoints.last()

        return PortfolioProjectionResult(
            currentValuation = totalHoldingValue,
            startingCapital = startingCapital,
            addedBudget = addedBudget,
            sentimentScore = sentimentVibeScore,
            sentimentMultiplier = sentimentMultiplier,
            projectedYearsList = projectionPoints,
            projectedValueConservative5Y = lastPoint.conservativeValue,
            projectedValueExpected5Y = lastPoint.expectedValue,
            projectedValueOptimistic5Y = lastPoint.optimisticValue,
            conservativeCagr = conservativeCagr,
            expectedCagr = expectedCagr,
            optimisticCagr = optimisticCagr
        )
    }
}
