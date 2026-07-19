package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.Holding
import com.example.data.MarketData
import com.example.data.ParsedDocumentInfo
import com.example.data.Recommendation
import com.example.data.StockRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.io.InputStream
import java.util.Locale

sealed interface ParseStatus {
    object Idle : ParseStatus
    object Loading : ParseStatus
    data class Success(val doc: ParsedDocumentInfo) : ParseStatus
    data class Error(val message: String) : ParseStatus
}

data class PortfolioSummary(
    val totalValue: Double = 0.0,
    val totalCost: Double = 0.0,
    val totalPl: Double = 0.0,
    val plPercentage: Double = 0.0,
    val count: Int = 0
)

data class OpportunityAlert(
    val id: String = java.util.UUID.randomUUID().toString(),
    val ticker: String,
    val type: String, // "STRONG_BUY" or "STRONG_SELL"
    val title: String,
    val message: String,
    val targetPrice: Double,
    val upsidePercent: Double,
    val timestamp: Long = System.currentTimeMillis(),
    var isDismissed: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StockViewModel(private val repository: StockRepository) : ViewModel() {

    // API Key State (initialized with BuildConfig.GEMINI_API_KEY)
    val apiKey = MutableStateFlow(BuildConfig.GEMINI_API_KEY)

    // Investment budget for projections and advisory calculations
    val investmentBudget = MutableStateFlow(50000.0)

    fun updateInvestmentBudget(budget: Double) {
        investmentBudget.value = budget
    }

    // AI advisory report and generation state
    val customAiAdvisoryReport = MutableStateFlow<String?>(null)
    val isGeneratingAdvisoryReport = MutableStateFlow(false)

    // Opportunity Alerts State
    val opportunityAlerts = MutableStateFlow<List<OpportunityAlert>>(emptyList())

    fun dismissAlert(alertId: String) {
        opportunityAlerts.value = opportunityAlerts.value.map {
            if (it.id == alertId) it.copy(isDismissed = true) else it
        }
    }

    // Threshold Price Alerts State
    val takeProfitThresholds = MutableStateFlow<Map<String, Double>>(emptyMap())
    val stopLossThresholds = MutableStateFlow<Map<String, Double>>(emptyMap())

    // --- VIBE-TRADING & SHADOW ACCOUNT FOR KENYA NSE REPLICA ---

    // Shadow Account balances & trades
    val shadowCashBalance = MutableStateFlow(1000000.0)
    val shadowTrades = MutableStateFlow<List<ShadowTrade>>(emptyList())
    val shadowHoldings = MutableStateFlow<Map<String, Int>>(emptyMap()) // Ticker -> Shares owned

    // Market alternative sentiment indicators
    val marketVibeScore = MutableStateFlow(78)
    val marketVibeExplanation = MutableStateFlow(
        "Strong foreign inflows (+5.8% weekly) and impressive financial sector earnings are powering the Nairobi Securities Exchange (NSE). Safaricom (SCOM) and top-tier banking giants like Equity and KCB are leading the sentiment indices."
    )

    // Interactive alternative research inputs & outputs
    val vibeCheckQuery = MutableStateFlow("")
    val vibeCheckResult = MutableStateFlow<String?>(null)
    val isVibeChecking = MutableStateFlow(false)

    // Autopilot strategy backtester configs & outputs
    val vibeBacktestStrategy = MutableStateFlow("NSE Dividend Yield Harvest")
    val vibeBacktestDuration = MutableStateFlow("3 Months")
    val vibeBacktestResult = MutableStateFlow<String?>(null)
    val isVibeBacktesting = MutableStateFlow(false)

    // Function to load thresholds from SharedPreferences
    fun loadThresholds(context: Context) {
        val prefs = context.getSharedPreferences("threshold_alerts_prefs", Context.MODE_PRIVATE)
        val tpMap = mutableMapOf<String, Double>()
        val slMap = mutableMapOf<String, Double>()
        
        prefs.all.forEach { (key, value) ->
            if (value is Float) {
                if (key.startsWith("tp_")) {
                    val ticker = key.removePrefix("tp_")
                    tpMap[ticker] = value.toDouble()
                } else if (key.startsWith("sl_")) {
                    val ticker = key.removePrefix("sl_")
                    slMap[ticker] = value.toDouble()
                }
            }
        }
        takeProfitThresholds.value = tpMap
        stopLossThresholds.value = slMap
    }

    // Function to save thresholds
    fun saveThresholds(context: Context, ticker: String, takeProfit: Double?, stopLoss: Double?) {
        val prefs = context.getSharedPreferences("threshold_alerts_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        
        val tpMap = takeProfitThresholds.value.toMutableMap()
        if (takeProfit != null) {
            tpMap[ticker] = takeProfit
            editor.putFloat("tp_$ticker", takeProfit.toFloat())
        } else {
            tpMap.remove(ticker)
            editor.remove("tp_$ticker")
        }
        
        val slMap = stopLossThresholds.value.toMutableMap()
        if (stopLoss != null) {
            slMap[ticker] = stopLoss
            editor.putFloat("sl_$ticker", stopLoss.toFloat())
        } else {
            slMap.remove(ticker)
            editor.remove("sl_$ticker")
        }
        
        editor.apply()
        takeProfitThresholds.value = tpMap
        stopLossThresholds.value = slMap
    }

    // Function to trigger PDF export of portfolio and AI advisory
    fun exportReportToPdf(
        context: Context,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val summary = portfolioSummary.value
        val holdings = currentHoldings.value
        val reportText = customAiAdvisoryReport.value ?: "Awaiting deep advisory report analysis. Run the AI Portfolio Advisory Audit to compile advice."
        
        com.example.service.PdfExportUtility.exportToPdf(
            context = context,
            portfolioSummary = summary,
            holdings = holdings,
            aiAdvisoryText = reportText,
            onSuccess = onSuccess,
            onFailure = onFailure
        )
    }

    // Portfolio growth projection result
    val portfolioProjections = MutableStateFlow<com.example.service.PortfolioProjectionResult?>(null)

    // Broker report summary state
    val brokerReportSummary = MutableStateFlow<com.example.service.BrokerReportSummary?>(null)

    // Real-time Live Prices Map State Flow (Ticker -> Pair(Price, DailyChangePercent))
    val livePrices = MutableStateFlow<Map<String, Pair<Double, Double>>>(emptyMap())
    val isFetchingLivePrices = MutableStateFlow(false)

    fun refreshStockPrices() {
        if (isFetchingLivePrices.value) return
        isFetchingLivePrices.value = true
        viewModelScope.launch {
            try {
                val tickers = (dbHoldings.value.map { it.ticker } + dbMarketData.value.map { it.ticker } +
                              listOf("SCOM", "EQTY", "KCB", "COOP", "DTK", "KEGN", "BAT", "KPLC", "EABL", "STAN", "ABSA", "SCBK", "CIC", "WRYT", "LBTY")).toSet()
                
                val updatedMap = livePrices.value.toMutableMap()
                tickers.forEach { ticker ->
                    val result = com.example.service.NseStockFetchService.fetchLatestPriceAndChange(ticker)
                    if (result != null) {
                        updatedMap[ticker] = result
                    } else if (!updatedMap.containsKey(ticker)) {
                        updatedMap[ticker] = com.example.service.NseStockFetchService.getFallbackPriceAndChange(ticker)
                    }
                }
                livePrices.value = updatedMap
            } catch (e: Exception) {
                Log.e("StockViewModel", "Error refreshing live stock prices", e)
            } finally {
                isFetchingLivePrices.value = false
            }
        }
    }

    // Live News Feed State Flow
    val newsFeed = MutableStateFlow<List<com.example.service.NewsArticle>>(emptyList())
    val isFetchingNews = MutableStateFlow(false)
    val newsQuery = MutableStateFlow("")

    fun fetchNews(ticker: String = "") {
        viewModelScope.launch {
            isFetchingNews.value = true
            try {
                val articles = com.example.service.NseNewsFetchService.fetchNewsForTicker(ticker)
                newsFeed.value = articles
            } catch (e: Exception) {
                Log.e("StockViewModel", "Error fetching news feed", e)
            } finally {
                isFetchingNews.value = false
            }
        }
    }

    // Manual portfolio additions & deletions
    fun addManualStockHolding(ticker: String, quantity: Double, averagePrice: Double) {
        viewModelScope.launch {
            try {
                val allDocs = allDocuments.value
                val manualDoc = allDocs.find { it.name == "My Manual Portfolio" }
                val docId = if (manualDoc != null) {
                    manualDoc.id
                } else {
                    val newDoc = ParsedDocumentInfo(
                        name = "My Manual Portfolio",
                        type = "Portfolio",
                        statsSummary = "Manually entered local stock portfolio."
                    )
                    repository.insertDocumentDirectly(newDoc)
                }

                // Get current market price of the ticker (either from live or default)
                val liveData = livePrices.value[ticker] ?: com.example.service.NseStockFetchService.getFallbackPriceAndChange(ticker)
                val currentPrice = liveData.first
                val marketValue = quantity * currentPrice
                val cost = quantity * averagePrice
                val unrealizedPl = marketValue - cost
                val plPercentage = if (cost > 0) (unrealizedPl / cost) * 100.0 else 0.0

                val holding = Holding(
                    documentId = docId,
                    ticker = ticker.uppercase(Locale.ROOT),
                    quantity = quantity,
                    averagePrice = averagePrice,
                    currentPrice = currentPrice,
                    marketValue = marketValue,
                    unrealizedPl = unrealizedPl,
                    plPercentage = plPercentage
                )

                repository.insertHoldingDirectly(holding)
                refreshStockPrices()
            } catch (e: Exception) {
                Log.e("StockViewModel", "Error adding manual stock holding", e)
            }
        }
    }

    fun deleteManualHolding(holdingId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteHoldingDirectly(holdingId)
            } catch (e: Exception) {
                Log.e("StockViewModel", "Error deleting holding", e)
            }
        }
    }

    val allDocuments: StateFlow<List<ParsedDocumentInfo>> = repository.allDocuments
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Track the selected document ID. Null means "Show cumulative / latest".
    val selectedDocumentId = MutableStateFlow<Long?>(null)

    // Current filtered states (Internal database triggers)
    private val dbHoldings: StateFlow<List<Holding>> = selectedDocumentId
        .flatMapLatest { docId ->
            if (docId != null) {
                repository.getHoldingsByDocument(docId)
            } else {
                repository.allHoldings
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val dbMarketData: StateFlow<List<MarketData>> = selectedDocumentId
        .flatMapLatest { docId ->
            if (docId != null) {
                repository.getMarketDataByDocument(docId)
            } else {
                repository.allMarketData
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Enriched states using real-time Yahoo Finance stock prices
    val currentHoldings: StateFlow<List<Holding>> = combine(dbHoldings, livePrices) { list, liveMap ->
        list.map { holding ->
            val liveData = liveMap[holding.ticker]
            if (liveData != null) {
                val livePrice = liveData.first
                val newMarketValue = holding.quantity * livePrice
                val cost = holding.quantity * holding.averagePrice
                val newUnrealizedPl = newMarketValue - cost
                val newPlPercent = if (cost > 0) (newUnrealizedPl / cost) * 100.0 else 0.0
                holding.copy(
                    currentPrice = livePrice,
                    marketValue = newMarketValue,
                    unrealizedPl = newUnrealizedPl,
                    plPercentage = newPlPercent
                )
            } else {
                holding
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentMarketData: StateFlow<List<MarketData>> = combine(dbMarketData, livePrices) { list, liveMap ->
        list.map { marketData ->
            val liveData = liveMap[marketData.ticker]
            if (liveData != null) {
                marketData.copy(
                    currentPrice = liveData.first,
                    dailyChange = liveData.second
                )
            } else {
                marketData
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentRecommendations: StateFlow<List<Recommendation>> = selectedDocumentId
        .flatMapLatest { docId ->
            if (docId != null) {
                repository.getRecommendationsByDocument(docId)
            } else {
                repository.allRecommendations
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Portfolio aggregate stats (reactively calculated from current holdings)
    val portfolioSummary: StateFlow<PortfolioSummary> = currentHoldings
        .map { list ->
            if (list.isEmpty()) {
                PortfolioSummary()
            } else {
                val totalValue = list.sumOf { it.marketValue }
                val totalCost = list.sumOf { it.quantity * it.averagePrice }
                val totalPl = totalValue - totalCost
                val plPercent = if (totalCost > 0) (totalPl / totalCost) * 100.0 else 0.0
                PortfolioSummary(
                    totalValue = totalValue,
                    totalCost = totalCost,
                    totalPl = totalPl,
                    plPercentage = plPercent,
                    count = list.size
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PortfolioSummary())

    // Passive Dividend Income Estimation Flow
    val dividendSummary: StateFlow<DividendSummary> = combine(currentHoldings, currentMarketData) { holdings, marketData ->
        if (holdings.isEmpty()) {
            DividendSummary()
        } else {
            val marketDataMap = marketData.associateBy { it.ticker }
            val fallbackYields = mapOf(
                "SCOM" to 5.9, "EQTY" to 7.2, "KCB" to 8.9, "COOP" to 7.3, "DTK" to 6.2,
                "KEGN" to 9.2, "BAT" to 12.8, "KPLC" to 6.4, "I&M" to 5.4, "STAN" to 8.0,
                "ABSA" to 6.4, "SCBK" to 9.5, "EABL" to 7.5, "JUBI" to 5.5, "KAPC" to 8.5,
                "CIC" to 4.0, "WRYT" to 9.0, "LBTY" to 6.0
            )
            
            val list = holdings.map { holding ->
                val dbYield = marketDataMap[holding.ticker]?.dividendYield
                val yieldVal = if (dbYield != null && dbYield > 0.0) dbYield else (fallbackYields[holding.ticker] ?: 5.0)
                val estimatedIncome = holding.marketValue * (yieldVal / 100.0)
                
                HoldingDividendInfo(
                    ticker = holding.ticker,
                    quantity = holding.quantity,
                    currentPrice = holding.currentPrice,
                    marketValue = holding.marketValue,
                    dividendYield = yieldVal,
                    estimatedAnnualIncome = estimatedIncome,
                    contributionPercent = 0.0
                )
            }
            
            val totalIncome = list.sumOf { it.estimatedAnnualIncome }
            val totalValue = holdings.sumOf { it.marketValue }
            val weightedYield = if (totalValue > 0) (totalIncome / totalValue) * 100.0 else 0.0
            
            val listWithContribution = list.map { info ->
                info.copy(
                    contributionPercent = if (totalIncome > 0) (info.estimatedAnnualIncome / totalIncome) * 100.0 else 0.0
                )
            }.sortedByDescending { it.estimatedAnnualIncome }
            
            DividendSummary(
                totalAnnualIncome = totalIncome,
                weightedAverageYield = weightedYield,
                holdingsWithDividends = listWithContribution
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DividendSummary())

    // Benchmark comparison (Portfolio vs NASI) Flow
    val benchmarkSummary: StateFlow<BenchmarkSummary> = combine(currentHoldings, currentMarketData, dividendSummary) { holdings, marketData, divSummary ->
        if (holdings.isEmpty()) {
            BenchmarkSummary()
        } else {
            val marketDataMap = marketData.associateBy { it.ticker }
            
            var sumDailyWeight = 0.0
            var sumYtdWeight = 0.0
            var sumPeWeight = 0.0
            var totalDailyValue = 0.0
            var totalYtdValue = 0.0
            var totalPeValue = 0.0
            
            holdings.forEach { holding ->
                val md = marketDataMap[holding.ticker]
                if (md != null) {
                    if (md.dailyChange != 0.0) {
                        sumDailyWeight += holding.marketValue * md.dailyChange
                        totalDailyValue += holding.marketValue
                    }
                    if (md.ytdChange != 0.0) {
                        sumYtdWeight += holding.marketValue * md.ytdChange
                        totalYtdValue += holding.marketValue
                    }
                    if (md.pe > 0.0) {
                        sumPeWeight += holding.marketValue * md.pe
                        totalPeValue += holding.marketValue
                    }
                }
            }
            
            val portDaily = if (totalDailyValue > 0) sumDailyWeight / totalDailyValue else 0.45
            val portYtd = if (totalYtdValue > 0) sumYtdWeight / totalYtdValue else 14.2
            val portPe = if (totalPeValue > 0) sumPeWeight / totalPeValue else 4.8
            val portDiv = divSummary.weightedAverageYield
            
            val metrics = listOf(
                ComparisonMetric("Daily Change", portDaily, 0.45, "%"),
                ComparisonMetric("Year-to-Date Return", portYtd, 12.4, "%"),
                ComparisonMetric("Weighted Dividend Yield", portDiv, 6.8, "%"),
                ComparisonMetric("Average P/E Ratio", portPe, 5.8, "x", isPercentage = false)
            )
            
            val outperformCount = metrics.count { metric ->
                if (metric.name == "Average P/E Ratio") {
                    metric.portfolioValue < metric.nasiValue && metric.portfolioValue > 0
                } else {
                    metric.portfolioValue > metric.nasiValue
                }
            }
            
            val explanation = when (outperformCount) {
                4 -> "🏆 STUNNING PERFORMANCE: Your portfolio is outperforming the broader NASI Index on ALL core metrics (Daily Gain, YTD Return, Yield, and Valuation Multiple). This indicates a highly optimized, high-alpha asset allocation."
                3 -> "🚀 STRONG SECTOR ALPHA: Your portfolio beats the NASI benchmark on 3 out of 4 performance metrics, signaling superior stock selection particularly in your high-dividend and banking holdings."
                2 -> "⚖️ BALANCED PERFORMANCE: Your portfolio is running neck-and-neck with the market index. You are matching the NASI All-Share average, providing solid diversified exposure with localized sector strength."
                else -> "🔍 PORTFOLIO TUNING RECOMMENDED: Your active portfolio is currently lagging behind the broader NASI All-Share Index. Consider rebalancing into higher-conviction, Tier-1 banking or telecom stocks (e.g. EQTY, SCOM) to boost dividend yield and YTD growth."
            }
            
            BenchmarkSummary(metrics, explanation)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BenchmarkSummary())

    // Parse status flow
    private val _parseStatus = MutableStateFlow<ParseStatus>(ParseStatus.Idle)
    val parseStatus: StateFlow<ParseStatus> = _parseStatus

    // Queue tracking states
    val selectedPdfUris = MutableStateFlow<List<Uri>>(emptyList())
    val processingQueue = MutableStateFlow<List<Uri>>(emptyList())
    val processedCount = MutableStateFlow(0)
    val totalToProcess = MutableStateFlow(0)
    val currentProcessingFileName = MutableStateFlow<String?>(null)
    val isLoading = MutableStateFlow(false)
    val processingCompletedSuccessfully = MutableStateFlow(false)

    fun processPdfQueue(context: Context, uris: List<Uri>) {
        viewModelScope.launch {
            processingCompletedSuccessfully.value = false
            processingQueue.value = uris
            totalToProcess.value = uris.size
            processedCount.value = 0
            isLoading.value = true
            _parseStatus.value = ParseStatus.Loading

            var hasError = false
            var errorMessage = ""

            for (uri in uris) {
                val originalFileName = getFileNameFromUri(context, uri) ?: "statement.pdf"
                currentProcessingFileName.value = originalFileName

                try {
                    val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                    val bytes = inputStream?.use { it.readBytes() }

                    if (bytes == null) {
                        hasError = true
                        errorMessage = "Failed to read file: $originalFileName"
                        _parseStatus.value = ParseStatus.Error(errorMessage)
                        break
                    }

                    val currentKey = apiKey.value
                    val result = repository.parseAndSaveDocument(
                        context = context,
                        fileName = originalFileName,
                        fileBytes = bytes,
                        apiKey = currentKey
                    )

                    result.onSuccess { doc ->
                        processedCount.value = processedCount.value + 1
                        selectedDocumentId.value = doc.id
                        if (doc.type == "Recommendations" || doc.type == "Scorecard") {
                            val text = com.example.service.PdfExtractionService.extractTextFromPdf(bytes)
                            brokerReportSummary.value = com.example.service.BrokerReportSummaryUtility.extractSummaryFromReport(text, originalFileName)
                        }
                    }.onFailure { e ->
                        hasError = true
                        errorMessage = e.message ?: "Failed to parse $originalFileName"
                        _parseStatus.value = ParseStatus.Error(errorMessage)
                    }

                    if (hasError) {
                        break
                    }

                } catch (e: Exception) {
                    Log.e("StockViewModel", "Error in queue for $originalFileName", e)
                    hasError = true
                    errorMessage = e.message ?: "Failed to open $originalFileName"
                    _parseStatus.value = ParseStatus.Error(errorMessage)
                    break
                }
            }

            isLoading.value = false
            currentProcessingFileName.value = null
            processingQueue.value = emptyList()

            if (!hasError && uris.isNotEmpty()) {
                _parseStatus.value = ParseStatus.Idle
                processingCompletedSuccessfully.value = true
            }
        }
    }

    fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var name: String? = null
        try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        name = it.getString(nameIndex)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("StockViewModel", "Error reading filename from URI", e)
        }
        return name
    }

    fun getFileSizeFromUri(context: Context, uri: Uri): String? {
        var sizeStr: String? = null
        try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val sizeIndex = it.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (sizeIndex >= 0) {
                        val sizeBytes = it.getLong(sizeIndex)
                        sizeStr = formatFileSize(sizeBytes)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("StockViewModel", "Error reading size from URI", e)
        }
        return sizeStr
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val group = if (digitGroups in units.indices) digitGroups else 0
        return String.format(java.util.Locale.US, "%.1f %s", bytes / Math.pow(1024.0, group.toDouble()), units[group])
    }

    init {
        // Initial stock price and news feed fetch
        viewModelScope.launch {
            refreshStockPrices()
            fetchNews("Nairobi Securities Exchange")
        }

        // Pre-populate sample documents on first launch if empty
        viewModelScope.launch {
            allDocuments.collect { list ->
                if (list.isEmpty()) {
                    prepopulateSampleData()
                }
            }
        }

        // Reactively calculate growth projections based on holdings, vibe, and budget
        viewModelScope.launch {
            combine(currentHoldings, marketVibeScore, investmentBudget) { holdings, vibe, budget ->
                Triple(holdings, vibe, budget)
            }.collect { (holdings, vibe, budget) ->
                portfolioProjections.value = com.example.service.GrowthProjectionService.calculatePortfolioGrowth(
                    holdings = holdings,
                    addedBudget = budget,
                    sentimentVibeScore = vibe
                )
            }
        }

        // Reactively analyze recommendations and custom user thresholds to trigger alerts
        viewModelScope.launch {
            combine(
                currentRecommendations,
                currentMarketData,
                currentHoldings,
                takeProfitThresholds,
                stopLossThresholds
            ) { recs, marketData, holdings, tpMap, slMap ->
                val alerts = mutableListOf<OpportunityAlert>()
                
                // 1. Process AI Recommendations
                for (rec in recs) {
                    val upside = if (rec.currentPrice > 0) ((rec.targetPrice - rec.currentPrice) / rec.currentPrice) * 100.0 else 0.0
                    val ratingUpper = rec.rating.uppercase(Locale.ROOT)
                    
                    val isStrongBuy = ratingUpper.contains("STRONG") && ratingUpper.contains("BUY") ||
                            (ratingUpper == "BUY" && upside >= 15.0)

                    val isStrongSell = ratingUpper.contains("STRONG") && ratingUpper.contains("SELL") ||
                            (ratingUpper == "SELL" && upside < 0.0)

                    if (isStrongBuy) {
                        alerts.add(
                            OpportunityAlert(
                                id = "rec_buy_${rec.ticker}",
                                ticker = rec.ticker,
                                type = "STRONG_BUY",
                                title = "🔥 STRONG BUY OPPORTUNITY: ${rec.ticker}",
                                message = "The AI identifies a high-conviction BUY signal for ${rec.ticker}. Current: KES ${rec.currentPrice}, Target: KES ${rec.targetPrice} (${String.format(Locale.ROOT, "%+.1f%%", upside)} upside). Strengths: ${rec.strengths}",
                                targetPrice = rec.targetPrice,
                                upsidePercent = upside
                            )
                        )
                    } else if (isStrongSell) {
                        alerts.add(
                            OpportunityAlert(
                                id = "rec_sell_${rec.ticker}",
                                ticker = rec.ticker,
                                type = "STRONG_SELL",
                                title = "🚨 STRONG SELL ALARM: ${rec.ticker}",
                                message = "Critical downside potential detected. AI signal recommends exit for ${rec.ticker}. Current: KES ${rec.currentPrice}, Target: KES ${rec.targetPrice} (${String.format(Locale.ROOT, "%+.1f%%", upside)} downside risk). Risks: ${rec.risks}",
                                targetPrice = rec.targetPrice,
                                upsidePercent = upside
                            )
                        )
                    }
                }
                
                // 2. Process Custom Threshold Alerts
                val priceMap = mutableMapOf<String, Double>()
                marketData.forEach { priceMap[it.ticker] = it.currentPrice }
                holdings.forEach { priceMap[it.ticker] = it.currentPrice }
                
                tpMap.forEach { (ticker, tpPrice) ->
                    val curPrice = priceMap[ticker]
                    if (curPrice != null && curPrice >= tpPrice) {
                        alerts.add(
                            OpportunityAlert(
                                id = "tp_alert_$ticker",
                                ticker = ticker,
                                type = "STRONG_BUY",
                                title = "🎯 TAKE PROFIT REACHED: $ticker",
                                message = "Custom Alert: $ticker has risen to KES ${String.format(Locale.ROOT, "%,.2f", curPrice)}, reaching your Target Profit threshold of KES ${String.format(Locale.ROOT, "%,.2f", tpPrice)}.",
                                targetPrice = tpPrice,
                                upsidePercent = ((curPrice - tpPrice) / tpPrice) * 100.0
                            )
                        )
                    }
                }
                
                slMap.forEach { (ticker, slPrice) ->
                    val curPrice = priceMap[ticker]
                    if (curPrice != null && curPrice <= slPrice) {
                        alerts.add(
                            OpportunityAlert(
                                id = "sl_alert_$ticker",
                                ticker = ticker,
                                type = "STRONG_SELL",
                                title = "🛡️ STOP LOSS TRIGGERED: $ticker",
                                message = "Custom Alert: $ticker has dropped to KES ${String.format(Locale.ROOT, "%,.2f", curPrice)}, falling below your Stop Loss threshold of KES ${String.format(Locale.ROOT, "%,.2f", slPrice)}.",
                                targetPrice = slPrice,
                                upsidePercent = ((curPrice - slPrice) / slPrice) * 100.0
                            )
                        )
                    }
                }
                
                alerts
            }.collect { alertsList ->
                val dismissedIds = opportunityAlerts.value.filter { it.isDismissed }.map { it.id }.toSet()
                opportunityAlerts.value = alertsList.distinctBy { it.id }.map {
                    if (dismissedIds.contains(it.id)) it.copy(isDismissed = true) else it
                }
            }
        }
    }

    private fun prepopulateSampleData() {
        viewModelScope.launch {
            Log.d("StockViewModel", "Pre-populating database with default sample portfolio and research scorecards...")
            // Create a default portfolio
            repository.parseAndSaveDocument(
                context = null as Context?,
                fileName = "my_portfolio_report.pdf",
                fileBytes = null,
                apiKey = ""
            )
            // Create a default scorecard
            repository.parseAndSaveDocument(
                context = null as Context?,
                fileName = "aib_axys_scorecard.pdf",
                fileBytes = null,
                apiKey = ""
            )
            // Create a default recommendation sheet
            repository.parseAndSaveDocument(
                context = null as Context?,
                fileName = "broker_recommendations_report.pdf",
                fileBytes = null,
                apiKey = ""
            )

            // Pre-populate a beautiful default broker report summary
            brokerReportSummary.value = com.example.service.BrokerReportSummaryUtility.extractSummaryFromReport(
                """
                Nairobi Securities Exchange Market Insights.
                • Safaricom (SCOM) active M-PESA base continues regional monetization expansion with 54.2% active customer growth.
                • KCB & Equity banks exhibit robust regional banking franchises, regional subsidiaries contributing over 50.0% group profit.
                • Geothermal renewable contracts lock stable utility revenue lines for KenGen keeping operating cash flows strong.
                • Illicit cigarette proliferation remains a minor headwind for BAT Kenya domestic volumes.
                • High treasury bill yields (over 16.0%) continue to sustain attractive funding rates in East Africa.
                """.trimIndent(),
                "aib_axys_july_2026_market_report.pdf"
            )
        }
    }

    fun selectDocument(documentId: Long?) {
        selectedDocumentId.value = documentId
    }

    fun deleteDocument(documentId: Long) {
        viewModelScope.launch {
            if (selectedDocumentId.value == documentId) {
                selectedDocumentId.value = null
            }
            repository.deleteDocument(documentId)
        }
    }

    fun uploadAndParsePdf(context: Context, uri: Uri, originalFileName: String) {
        viewModelScope.launch {
            _parseStatus.value = ParseStatus.Loading
            try {
                // Read bytes from Content URI safely
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bytes = inputStream?.use { it.readBytes() }
                
                if (bytes == null) {
                    _parseStatus.value = ParseStatus.Error("Failed to read selected PDF file.")
                    return@launch
                }

                val currentKey = apiKey.value
                val result = repository.parseAndSaveDocument(
                    context = context,
                    fileName = originalFileName,
                    fileBytes = bytes,
                    apiKey = currentKey
                )

                result.onSuccess { doc ->
                    _parseStatus.value = ParseStatus.Success(doc)
                    // Automatically select this parsed document for visualization!
                    selectedDocumentId.value = doc.id
                    if (doc.type == "Recommendations" || doc.type == "Scorecard") {
                        brokerReportSummary.value = com.example.service.BrokerReportSummaryUtility.extractSummaryFromReport(
                            com.example.service.PdfExtractionService.extractTextFromPdf(bytes),
                            originalFileName
                        )
                    }
                }.onFailure { e ->
                    _parseStatus.value = ParseStatus.Error(e.message ?: "An error occurred during parsing.")
                }

            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to load/parse PDF", e)
                _parseStatus.value = ParseStatus.Error(e.message ?: "Failed to open PDF file.")
            }
        }
    }

    fun resetParseStatus() {
        _parseStatus.value = ParseStatus.Idle
    }

    fun updateApiKey(newKey: String) {
        apiKey.value = newKey
    }

    // Load shadow account values from persistent preferences
    fun loadShadowAccount(context: Context) {
        val prefs = context.getSharedPreferences("vibe_trading_prefs", Context.MODE_PRIVATE)
        shadowCashBalance.value = prefs.getFloat("cash_balance", 1000000.0f).toDouble()

        val tradesJson = prefs.getString("trades_json", null)
        if (tradesJson != null) {
            try {
                val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, ShadowTrade::class.java)
                val adapter = com.example.api.GeminiApiClient.moshiParser.adapter<List<ShadowTrade>>(listType)
                val loaded = adapter.fromJson(tradesJson)
                if (loaded != null) {
                    shadowTrades.value = loaded
                    recalculateShadowHoldings(loaded)
                }
            } catch (e: Exception) {
                Log.e("StockViewModel", "Error parsing shadow trades from JSON", e)
            }
        }
    }

    private fun recalculateShadowHoldings(trades: List<ShadowTrade>) {
        val holdingsMap = mutableMapOf<String, Int>()
        trades.sortedBy { it.timestamp }.forEach { trade ->
            val currentQty = holdingsMap[trade.ticker] ?: 0
            if (trade.action == "BUY") {
                holdingsMap[trade.ticker] = currentQty + trade.shares
            } else {
                val newQty = currentQty - trade.shares
                if (newQty <= 0) {
                    holdingsMap.remove(trade.ticker)
                } else {
                    holdingsMap[trade.ticker] = newQty
                }
            }
        }
        shadowHoldings.value = holdingsMap
    }

    private fun saveShadowAccount(context: Context) {
        val prefs = context.getSharedPreferences("vibe_trading_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putFloat("cash_balance", shadowCashBalance.value.toFloat())
            try {
                val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, ShadowTrade::class.java)
                val adapter = com.example.api.GeminiApiClient.moshiParser.adapter<List<ShadowTrade>>(listType)
                val json = adapter.toJson(shadowTrades.value)
                putString("trades_json", json)
            } catch (e: Exception) {
                Log.e("StockViewModel", "Error saving shadow trades to JSON", e)
            }
            apply()
        }
    }

    fun resetShadowAccount(context: Context) {
        shadowCashBalance.value = 1000000.0
        shadowTrades.value = emptyList()
        shadowHoldings.value = emptyMap()
        saveShadowAccount(context)
    }

    fun executePaperTrade(context: Context, ticker: String, action: String, shares: Int, price: Double): Boolean {
        if (shares <= 0) return false
        val totalCost = shares * price

        if (action == "BUY") {
            if (shadowCashBalance.value < totalCost) return false
            shadowCashBalance.value -= totalCost
        } else {
            val ownedShares = shadowHoldings.value[ticker] ?: 0
            if (ownedShares < shares) return false
            shadowCashBalance.value += totalCost
        }

        val newTrade = ShadowTrade(
            id = java.util.UUID.randomUUID().toString(),
            ticker = ticker,
            action = action,
            shares = shares,
            price = price,
            totalValue = totalCost,
            timestamp = System.currentTimeMillis()
        )

        val newList = shadowTrades.value + newTrade
        shadowTrades.value = newList
        recalculateShadowHoldings(newList)
        saveShadowAccount(context)
        return true
    }

    // Interactive Alternative Research AI Vibe-Check
    fun performGeminiVibeCheck(query: String) {
        if (query.isBlank()) return
        vibeCheckQuery.value = query
        vibeCheckResult.value = null
        isVibeChecking.value = true

        viewModelScope.launch {
            try {
                val key = apiKey.value
                val finalPromptText = """
                    You are the 'Vibe-Trading' Personal AI Agent.
                    The user wants you to perform a 'Vibe Check' or sentiment-driven research query for this topic: '$query'.
                    
                    Based on your financial intelligence and alternative data signals of the Nairobi Securities Exchange (NSE Kenya), analyze:
                    1. Core Vibe Rating (e.g. BULLISH, SKEPCTICAL, CONSOLIDATING, OVERHEATED, SLEEPY, ACCUMULATING).
                    2. Sentiment Index (0-100%).
                    3. Context & Core Catalysts: Explain what fundamental and alternative factors are driving this sentiment (such as currency shifts, bank dividends, international interest, infrastructural progress, inflation).
                    4. Speculative Outlook: What is the current street gossip or expectations in Nairobi?
                    
                    Structure your reply beautifully with bold points, high visual rhythm, and clean paragraphs. Focus on the Kenyan market specifically.
                """.trimIndent()

                val request = com.example.api.MoshiGenerateContentRequest(
                    contents = listOf(
                        com.example.api.MoshiContent(
                            parts = listOf(
                                com.example.api.MoshiPart(text = finalPromptText)
                            )
                        )
                    ),
                    generationConfig = com.example.api.MoshiGenerationConfig(
                        responseMimeType = "text/plain",
                        temperature = 0.7
                    ),
                    systemInstruction = com.example.api.MoshiContent(
                        parts = listOf(
                            com.example.api.MoshiPart(text = "You are a professional investment researcher specializing in East African equities and alternative data signals on the Nairobi Securities Exchange (NSE).")
                        )
                    )
                )

                val response = com.example.api.GeminiApiClient.service.generateContent(key, request)
                val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "No alternative sentiment data returned from Gemini."
                vibeCheckResult.value = text
            } catch (e: Exception) {
                Log.e("StockViewModel", "Gemini alternative sentiment check failed", e)
                vibeCheckResult.value = "Error compiling sentiment analysis: ${e.message ?: "Network error"}"
            } finally {
                isVibeChecking.value = false
            }
        }
    }

    // Autopilot Strategy Simulator & Backtester
    fun runStrategyBacktest(strategy: String, duration: String) {
        vibeBacktestStrategy.value = strategy
        vibeBacktestDuration.value = duration
        vibeBacktestResult.value = null
        isVibeBacktesting.value = true

        viewModelScope.launch {
            try {
                val key = apiKey.value
                val finalPromptText = """
                    You are the 'Vibe-Trading' Autopilot Backtesting Engine.
                    Simulate and analyze a quantitative backtest of the following strategy on the Nairobi Securities Exchange (NSE Kenya):
                    
                    - Strategy Name: '$strategy'
                    - Backtest Duration: '$duration'
                    
                    Based on your deep understanding of historical corporate actions, economic indicators (like shilling fluctuations, high treasury bill rates, IMF capital support), and stock-level catalysts:
                    
                    Provide a formal, highly-detailed Markdown performance report including:
                    1. Strategy Mechanics: Explain how this strategy executes in the Kenyan context.
                      - Asset Allocation and Weights (e.g. SCOM, EQTY, KCB, EABL, COOP, KEGN).
                    2. Backtested Historical Performance (e.g. Simulated CAGR, Sharpe Ratio, Max Drawdown).
                    3. Benchmark Performance: Contrast with the NSE-20 Index or NASI.
                    4. Historical Trades Journal: List 3-4 simulated landmark trades with execution dates and prices.
                    5. Strategic Evaluation:
                      - Major strengths of this approach in Kenya.
                      - Specific liquidity and tax considerations (e.g. withholding taxes).
                      - Autopilot Recommendation (Highly Viable, Moderate Risk, Keep on Watchlist).
                      
                    Format using pristine, clean, professional markdown tables and clear sections. Keep the tone scientific and analytical.
                """.trimIndent()

                val request = com.example.api.MoshiGenerateContentRequest(
                    contents = listOf(
                        com.example.api.MoshiContent(
                            parts = listOf(
                                com.example.api.MoshiPart(text = finalPromptText)
                            )
                        )
                    ),
                    generationConfig = com.example.api.MoshiGenerationConfig(
                        responseMimeType = "text/plain",
                        temperature = 0.5
                    ),
                    systemInstruction = com.example.api.MoshiContent(
                        parts = listOf(
                            com.example.api.MoshiPart(text = "You are a quantitative systems researcher specializing in East African equity backtesting and sentiment portfolio automation at the Nairobi Securities Exchange.")
                        )
                    )
                )

                val response = com.example.api.GeminiApiClient.service.generateContent(key, request)
                val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "No simulated performance report returned."
                vibeBacktestResult.value = text
            } catch (e: Exception) {
                Log.e("StockViewModel", "Gemini quantitative backtest failed", e)
                vibeBacktestResult.value = "Error compiling quantitative backtest: ${e.message ?: "Network error"}"
            } finally {
                isVibeBacktesting.value = false
            }
        }
    }

    // AI advisory generator function that compares current portfolio holdings against broker recommendations
    fun generateAiAdvisoryReport() {
        customAiAdvisoryReport.value = null
        isGeneratingAdvisoryReport.value = true

        viewModelScope.launch {
            try {
                val holdingsList = currentHoldings.value
                val recsList = currentRecommendations.value
                
                if (holdingsList.isEmpty()) {
                    customAiAdvisoryReport.value = "Awaiting stock holdings data. Please upload a portfolio document to generate personalized analysis."
                    isGeneratingAdvisoryReport.value = false
                    return@launch
                }

                val holdingsText = holdingsList.joinToString("\n") { h ->
                    "- Ticker: ${h.ticker}, Quantity: ${h.quantity}, Avg Price: KES ${h.averagePrice}, Current Price: KES ${h.currentPrice}, Value: KES ${h.marketValue}"
                }

                val recsText = recsList.joinToString("\n") { r ->
                    "- Ticker: ${r.ticker}, Current: KES ${r.currentPrice}, Target: KES ${r.targetPrice}, Rating: ${r.rating}, Strengths: ${r.strengths}, Risks: ${r.risks}"
                }

                val finalPromptText = """
                    You are the Head Investment Advisor at the Nairobi Securities Exchange (NSE).
                    Compare the user's current stock holdings against the uploaded broker reports data (scorecards and stock ratings).
                    
                    Here are the User's Current Stock Holdings:
                    ========================================
                    $holdingsText
                    ========================================
                    
                    Here are the Broker Research recommendations and targets:
                    ========================================
                    $recsText
                    ========================================
                    
                    Please generate a highly customized, actionable portfolio-level advisory report in clean, beautiful Markdown.
                    Include:
                    1. **Executive Summary**: A summary of current asset counts, total holdings value, and general health of the portfolio.
                    2. **Actionable Recommendations**: For EACH holding, provide a clear 'BUY', 'SELL', or 'HOLD' recommendation based on the broker data. Include a detailed justification with estimated upside (target price vs current price) and risk factors.
                    3. **Portfolio Construction & Allocation Guidance**: Recommend changes in weights or new additions based on the broker report to optimize returns and hedge risks.
                    
                    Structure beautifully using bolding, bullet points, and elegant spacing.
                """.trimIndent()

                val key = apiKey.value
                val isApiKeyInvalid = key.isBlank() || key.startsWith("MY_") || key.contains("placeholder", ignoreCase = true)

                if (isApiKeyInvalid) {
                    throw Exception("API key is not configured.")
                }

                val request = com.example.api.MoshiGenerateContentRequest(
                    contents = listOf(
                        com.example.api.MoshiContent(
                            parts = listOf(com.example.api.MoshiPart(text = finalPromptText))
                        )
                    ),
                    generationConfig = com.example.api.MoshiGenerationConfig(
                        responseMimeType = "text/plain",
                        temperature = 0.5
                    ),
                    systemInstruction = com.example.api.MoshiContent(
                        parts = listOf(com.example.api.MoshiPart(text = "You are a professional, CFA-chartered investment strategist specializing in East African equity portfolios."))
                    )
                )

                val response = com.example.api.GeminiApiClient.service.generateContent(key, request)
                val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: throw Exception("No advisory report returned from Gemini.")
                customAiAdvisoryReport.value = text

            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to generate AI advisory report, running local logic", e)
                // Local intelligent fallback report based on actual holdings!
                customAiAdvisoryReport.value = generateLocalAdvisoryReportFallback(currentHoldings.value, currentRecommendations.value)
            } finally {
                isGeneratingAdvisoryReport.value = false
            }
        }
    }

    private fun generateLocalAdvisoryReportFallback(holdings: List<Holding>, recs: List<Recommendation>): String {
        val sb = StringBuilder()
        sb.append("# NSE Kenya Portfolio Advisor - Intelligent Analysis Report\n\n")
        sb.append("### Executive Summary\n")
        val totalValue = holdings.sumOf { it.marketValue }
        sb.append("An analysis of your **${holdings.size} distinct holdings** valued at **KES ${String.format(Locale.ROOT, "%,.2f", totalValue)}** was completed using the local investment intelligence engine.\n\n")
        
        sb.append("### Actionable Recommendations & Rationales\n\n")
        
        for (holding in holdings) {
            val ticker = holding.ticker.uppercase(Locale.ROOT)
            val rec = recs.find { it.ticker.equals(ticker, ignoreCase = true) }
            val rating = rec?.rating ?: "BUY"
            val target = rec?.targetPrice ?: (holding.currentPrice * 1.15)
            val upside = ((target - holding.currentPrice) / holding.currentPrice) * 100.0
            
            sb.append("#### **$ticker - $rating (Target: KES ${String.format(Locale.ROOT, "%.2f", target)})**\n")
            sb.append("- **Upside Potential**: +${String.format(Locale.ROOT, "%.1f%%", upside)}\n")
            
            val rationale = when (ticker) {
                "SCOM" -> "Safaricom PLC is a strong BUY. Key catalysts include the Ethiopian subscriber network expansion growing +54.2% to 13.6 million, and robust domestic M-PESA monetization (+13.4% y/y). Risks remain around high setup costs in Ethiopia."
                "EQTY" -> "Equity Group Holdings is a strong BUY. Regional banking subsidiaries now contribute 50.0% of group profits, insulating against single-market economic volatility. Asset quality is improving with NPL down to 11.9%."
                "KCB" -> "KCB Group remains a BUY. Despite elevated provisioning (NPL at 16.4%), loans grew 18.6% and deposits 15.7%. The stock trades at deep discount below its book value assets."
                "BAT" -> "British American Tobacco is a BUY / HOLD. It is an exceptional dividend play with a proposed KES 60.00 cash dividend. Rebound in export revenues offset domestic volumes lost to illicit cigarettes."
                "KEGN" -> "KenGen is a HOLD / ACCUMULATE. Generates low-cost green geothermal power backed by long-term Power Purchase Agreements (PPAs) with Kenya Power, insulating cash flows."
                else -> "This company displays strong alignment with regional sector trends. The target price of KES ${String.format(Locale.ROOT, "%.2f", target)} offers attractive upside. We recommend maintaining the position to optimize portfolio diversification."
            }
            sb.append("- **Rationale**: $rationale\n\n")
        }
        
        sb.append("### Strategic Asset Allocation Advice\n")
        sb.append("1. **Sector Diversification**: Capitalize on high interest margins by maintaining robust exposure in high-growth banks (EQTY, KCB) while anchoring the portfolio with stable utility dividends (KEGN, BAT).\n")
        sb.append("2. **Systematic Reinvestment**: Deploy any idle investment cash or dividends into Safaricom (SCOM) and Equity Group (EQTY) to build scale during price consolidation phases.")
        
        return sb.toString()
    }
}

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class ShadowTrade(
    val id: String,
    val ticker: String,
    val action: String, // "BUY", "SELL"
    val shares: Int,
    val price: Double,
    val totalValue: Double,
    val timestamp: Long
)


class StockViewModelFactory(private val repository: StockRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StockViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StockViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// Data Classes for Dividend Calculator & Index Comparison Features
data class HoldingDividendInfo(
    val ticker: String,
    val quantity: Double,
    val currentPrice: Double,
    val marketValue: Double,
    val dividendYield: Double,
    val estimatedAnnualIncome: Double,
    val contributionPercent: Double
)

data class DividendSummary(
    val totalAnnualIncome: Double = 0.0,
    val weightedAverageYield: Double = 0.0,
    val holdingsWithDividends: List<HoldingDividendInfo> = emptyList()
)

data class ComparisonMetric(
    val name: String,
    val portfolioValue: Double,
    val nasiValue: Double,
    val unit: String,
    val isPercentage: Boolean = true
)

data class BenchmarkSummary(
    val metrics: List<ComparisonMetric> = emptyList(),
    val comparisonExplanation: String = ""
)
