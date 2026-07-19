package com.example.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.ui.theme.EmeraldGains
import com.example.ui.theme.CrimsonLosses
import com.example.ui.theme.AmberHold
import java.text.NumberFormat
import java.util.Locale

// Pre-defined high-quality Kenya NSE stock info for Vibe-Trading
data class NseVibeStock(
    val ticker: String,
    val name: String,
    val price: Double,
    val change: Double,
    val pe: Double,
    val roe: Double,
    val divYield: Double,
    val vibeScore: Int,
    val vibeTrend: String, // "UP", "DOWN", "STABLE"
    val summary: String
)

val nseStocksList = listOf(
    NseVibeStock("SCOM", "Safaricom PLC", 16.80, 1.2, 14.3, 41.4, 5.9, 88, "UP", "M-PESA continues to dominate, with solid merchant base gains and surging mobile data volume in Kenya and Ethiopia."),
    NseVibeStock("EQTY", "Equity Group Holdings", 45.50, -0.5, 4.2, 22.1, 8.8, 81, "UP", "Excellent regional diversification in DRC and Rwanda offsetting tight credit interest limits domestically."),
    NseVibeStock("KCB", "KCB Group PLC", 38.00, 2.1, 3.8, 18.5, 7.9, 74, "STABLE", "NPL metrics stabilizing, while trade finance assets are fueling record transaction fee revenues across Subsidiaries."),
    NseVibeStock("EABL", "East African Breweries PLC", 150.00, -1.8, 25.1, 55.4, 6.0, 68, "DOWN", "Consumer discretionary under pressure from tax hikes, but premium brand performance remains incredibly resilient."),
    NseVibeStock("COOP", "Co-operative Bank Kenya", 13.50, 0.4, 4.0, 19.8, 11.1, 79, "UP", "Robust dividend champion with deep savings deposits rooted within the dominant Kenya cooperative sector."),
    NseVibeStock("KEGN", "KenGen Co. PLC", 2.20, 4.5, 8.5, 6.2, 13.6, 85, "UP", "Geothermal steam licensing agreements and regional grid connectivity are driving powerful ESG investment flows."),
    NseVibeStock("BAMB", "Bamburi Cement PLC", 45.00, 0.0, 12.1, 9.5, 10.0, 62, "STABLE", "Infrastructural construction demand in East Africa supports local bulk deliveries, and dividend yields are secure."),
    NseVibeStock("BAT", "British American Tobacco", 420.00, -0.2, 8.9, 48.0, 12.4, 55, "DOWN", "Stable cash flow, high dividend payout ratios but facing steady regulatory and excise tax headwinds in East Africa."),
    NseVibeStock("DTK", "Diamond Trust Bank Kenya", 55.00, 1.0, 3.1, 11.2, 9.1, 71, "STABLE", "Steady banking operator expanding SME-focused credit assets. Reliable steady growth, trading at deep book-value discount.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibeTradingScreen(
    viewModel: StockViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    
    // Trigger lazy state loading on entry
    LaunchedEffect(Unit) {
        viewModel.loadShadowAccount(context)
    }

    // ViewModel Subscriptions
    val cashBalance by viewModel.shadowCashBalance.collectAsStateWithLifecycle()
    val trades by viewModel.shadowTrades.collectAsStateWithLifecycle()
    val holdings by viewModel.shadowHoldings.collectAsStateWithLifecycle()
    
    val score by viewModel.marketVibeScore.collectAsStateWithLifecycle()
    val explanation by viewModel.marketVibeExplanation.collectAsStateWithLifecycle()
    
    val queryResult by viewModel.vibeCheckResult.collectAsStateWithLifecycle()
    val isVibeChecking by viewModel.isVibeChecking.collectAsStateWithLifecycle()
    
    val backtestResult by viewModel.vibeBacktestResult.collectAsStateWithLifecycle()
    val isBacktesting by viewModel.isVibeBacktesting.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableStateOf("VIBE") } // VIBE, SHADOW, ALPHA, AUTOPILOT

    // Calculated portfolio statistics
    val paperPortfolioValue = remember(holdings) {
        holdings.entries.sumOf { entry ->
            val stock = nseStocksList.find { it.ticker == entry.key }
            val price = stock?.price ?: 10.0
            entry.value * price
        }
    }
    val totalPaperValue = cashBalance + paperPortfolioValue
    val paperTotalReturn = totalPaperValue - 1000000.0
    val paperReturnPercent = (paperTotalReturn / 1000000.0) * 100.0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Vibe-Trading Terminal",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Nairobi Securities Exchange • Agentic Broker Engine",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    // Quick Reset Button for testing
                    if (activeSubTab == "SHADOW") {
                        IconButton(
                            onClick = {
                                viewModel.resetShadowAccount(context)
                                Toast.makeText(context, "Shadow Account Reset successfully to KES 1M!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("reset_shadow_button")
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset Shadow Account", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Segmented Sub-Tabs
            ScrollableTabRow(
                selectedTabIndex = when (activeSubTab) {
                    "VIBE" -> 0
                    "SHADOW" -> 1
                    "ALPHA" -> 2
                    "AUTOPILOT" -> 3
                    else -> 0
                },
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[when (activeSubTab) {
                            "VIBE" -> 0
                            "SHADOW" -> 1
                            "ALPHA" -> 2
                            "AUTOPILOT" -> 3
                            else -> 0
                        }]),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Tab(
                    selected = activeSubTab == "VIBE",
                    onClick = { activeSubTab = "VIBE" },
                    text = { Text("📡 Vibe Analyzer", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_vibe")
                )
                Tab(
                    selected = activeSubTab == "SHADOW",
                    onClick = { activeSubTab = "SHADOW" },
                    text = { Text("👥 Shadow Account", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_shadow")
                )
                Tab(
                    selected = activeSubTab == "ALPHA",
                    onClick = { activeSubTab = "ALPHA" },
                    text = { Text("🧬 Alpha Zoo", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_alpha")
                )
                Tab(
                    selected = activeSubTab == "AUTOPILOT",
                    onClick = { activeSubTab = "AUTOPILOT" },
                    text = { Text("🔬 Research Autopilot", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_autopilot")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (activeSubTab) {
                    "VIBE" -> VibeAnalyzerTab(
                        score = score,
                        explanation = explanation,
                        queryResult = queryResult,
                        isVibeChecking = isVibeChecking,
                        onVibeCheck = { viewModel.performGeminiVibeCheck(it) }
                    )
                    "SHADOW" -> ShadowAccountTab(
                        cashBalance = cashBalance,
                        portfolioValue = paperPortfolioValue,
                        totalValue = totalPaperValue,
                        totalReturn = paperTotalReturn,
                        returnPercent = paperReturnPercent,
                        holdings = holdings,
                        trades = trades,
                        onExecuteTrade = { ticker, action, shares, price ->
                            viewModel.executePaperTrade(context, ticker, action, shares, price)
                        }
                    )
                    "ALPHA" -> AlphaZooTab()
                    "AUTOPILOT" -> ResearchAutopilotTab(
                        backtestResult = backtestResult,
                        isBacktesting = isBacktesting,
                        onRunBacktest = { strategy, duration ->
                            viewModel.runStrategyBacktest(strategy, duration)
                        }
                    )
                }
            }
        }
    }
}

// ==================== SUB-TAB 1: VIBE ANALYZER ====================
@Composable
fun VibeAnalyzerTab(
    score: Int,
    explanation: String,
    queryResult: String?,
    isVibeChecking: Boolean,
    onVibeCheck: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Market Vibe Gauge Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "General Market Sentiment",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Alternative data & social buzz index",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                        
                        // Custom Gauge Score
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            EmeraldGains.copy(alpha = 0.2f),
                                            EmeraldGains.copy(alpha = 0.05f)
                                        )
                                    )
                                )
                                .border(1.5.dp, EmeraldGains.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$score%",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = EmeraldGains
                                )
                                Text(
                                    text = "VIBE",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    color = EmeraldGains.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = explanation,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Live Alternative Buzz Title
        item {
            Text(
                text = "📡 Live Alternative Social Buzz",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Horizontal Buzz list
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(nseStocksList.shuffled().take(4)) { stock ->
                    val color = if (stock.vibeScore > 75) EmeraldGains else if (stock.vibeScore > 60) AmberHold else CrimsonLosses
                    Card(
                        modifier = Modifier
                            .width(200.dp)
                            .height(130.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = stock.ticker, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Badge(containerColor = color.copy(alpha = 0.15f), contentColor = color) {
                                    Text(text = "${stock.vibeScore}% Vibe", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                }
                            }
                            Text(
                                text = stock.summary,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Interactive Gemini Vibe Check Input
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "💬 Dynamic LLM Vibe Check",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Query the trading agent for alternative sentiment checks on any stock or event.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("e.g. SCOM M-PESA growth or Banking Dividends...", fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vibe_check_input"),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        trailingIcon = {
                            if (searchQuery.isNotBlank() && !isVibeChecking) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onVibeCheck(searchQuery) },
                        enabled = searchQuery.isNotBlank() && !isVibeChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vibe_check_submit"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isVibeChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing Sentiment...", fontSize = 13.sp)
                        } else {
                            Icon(imageVector = Icons.Default.ElectricBolt, contentDescription = "Flash", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Execute Vibe Check", fontSize = 13.sp)
                        }
                    }

                    // Vibe Check Result Box
                    if (isVibeChecking || queryResult != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            if (isVibeChecking) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Trading Agent listening to street rumors...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else if (queryResult != null) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                                        Icon(imageVector = Icons.Default.Hub, contentDescription = "AI", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("AI Agent Sentiment Analysis", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    RenderFormattedMarkdownText(text = queryResult)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== SUB-TAB 2: SHADOW ACCOUNT (PAPER TRADING) ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShadowAccountTab(
    cashBalance: Double,
    portfolioValue: Double,
    totalValue: Double,
    totalReturn: Double,
    returnPercent: Double,
    holdings: Map<String, Int>,
    trades: List<ShadowTrade>,
    onExecuteTrade: (String, String, Int, Double) -> Boolean
) {
    val context = LocalContext.current
    var selectedTicker by remember { mutableStateOf("SCOM") }
    var tradeAction by remember { mutableStateOf("BUY") } // BUY, SELL
    var sharesInput by remember { mutableStateOf("") }
    
    val selectedStock = remember(selectedTicker) { nseStocksList.find { it.ticker == selectedTicker }!! }
    val maxAvailableShares = remember(cashBalance, selectedStock, tradeAction, holdings) {
        if (tradeAction == "BUY") {
            (cashBalance / selectedStock.price).toInt()
        } else {
            holdings[selectedTicker] ?: 0
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Shadow Account Balances Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Shadow Account Balance",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = formatCurrency(totalValue),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Available Cash", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f))
                            Text(text = formatCurrency(cashBalance), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Total Returns", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (totalReturn >= 0) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = if (totalReturn >= 0) EmeraldGains else CrimsonLosses,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${formatCurrency(totalReturn)} (${String.format(Locale.ROOT, "%.2f", returnPercent)}%)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (totalReturn >= 0) EmeraldGains else CrimsonLosses
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Trade Ticket Box
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "📊 Interactive Trade Ticket",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Horizontal ticker selector row
                    Text(
                        text = "Select Stock Ticker:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(nseStocksList) { stock ->
                            val isSelected = selectedTicker == stock.ticker
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { selectedTicker = stock.ticker }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stock.ticker,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action Selector (BUY / SELL)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { tradeAction = "BUY" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tradeAction == "BUY") EmeraldGains else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                contentColor = if (tradeAction == "BUY") Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).testTag("action_buy"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("BUY", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Button(
                            onClick = { tradeAction = "SELL" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tradeAction == "SELL") CrimsonLosses else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                contentColor = if (tradeAction == "SELL") Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).testTag("action_sell"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("SELL", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Dynamic price & shares details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Market Price", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(text = formatCurrency(selectedStock.price), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val suffix = if (tradeAction == "BUY") "Can Buy" else "Owned"
                            Text(text = "$suffix ($selectedTicker)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            val owned = holdings[selectedTicker] ?: 0
                            Text(
                                text = if (tradeAction == "BUY") "$maxAvailableShares shares" else "$owned shares",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quantity Entry
                    OutlinedTextField(
                        value = sharesInput,
                        onValueChange = { sharesInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Shares Quantity") },
                        placeholder = { Text("Enter number of shares") },
                        modifier = Modifier.fillMaxWidth().testTag("shares_quantity_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick Shares Multipliers
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(100, 500, 1000, 5000).forEach { amt ->
                            SuggestionChip(
                                onClick = { sharesInput = amt.toString() },
                                label = { Text("+$amt") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Estimated cost info
                    val enteredQty = sharesInput.toIntOrNull() ?: 0
                    val estimatedTotal = enteredQty * selectedStock.price
                    if (enteredQty > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Estimated Order Cost:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            Text(text = formatCurrency(estimatedTotal), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            val sharesVal = sharesInput.toIntOrNull() ?: 0
                            if (sharesVal > 0) {
                                val success = onExecuteTrade(selectedTicker, tradeAction, sharesVal, selectedStock.price)
                                if (success) {
                                    Toast.makeText(context, "Paper $tradeAction executed: $sharesVal SCOM!", Toast.LENGTH_SHORT).show()
                                    sharesInput = ""
                                } else {
                                    Toast.makeText(context, "Trade failed. Insufficient funds or shares.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = enteredQty > 0 && enteredQty <= maxAvailableShares,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tradeAction == "BUY") EmeraldGains else CrimsonLosses
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("execute_trade_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Execute Paper $tradeAction Order", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        // Paper Positions Title
        item {
            Text(
                text = "📁 Active Paper Holdings",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Active Holdings List
        val activeHoldingsList = holdings.entries.toList()
        if (activeHoldingsList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No active positions owned", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("Simulate a BUY trade above to see your portfolio grow!", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(activeHoldingsList) { entry ->
                val stock = nseStocksList.find { it.ticker == entry.key }!!
                val mktVal = entry.value * stock.price
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = stock.ticker, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = stock.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "${entry.value} shares", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(text = "Valued: ${formatCurrency(mktVal)}", fontSize = 11.sp, color = EmeraldGains, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Trade Journal Log Title
        item {
            Text(
                text = "📒 Shadow Trading Journal Log",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Trade Logs List
        if (trades.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Trading ledger is empty", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    }
                }
            }
        } else {
            items(trades.reversed()) { trade ->
                val badgeColor = if (trade.action == "BUY") EmeraldGains else CrimsonLosses
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge(containerColor = badgeColor.copy(alpha = 0.15f), contentColor = badgeColor) {
                                Text(text = trade.action, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(text = "${trade.shares} ${trade.ticker}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = "Price: ${formatCurrency(trade.price)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = formatCurrency(trade.totalValue), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(text = formatCompactDate(trade.timestamp), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

// ==================== SUB-TAB 3: ALPHA ZOO (QUANT SCREENER) ====================
@Composable
fun AlphaZooTab() {
    var sortType by remember { mutableStateOf("VIBE") } // VIBE, PE, DIV, CHANGE
    val sortedZoo = remember(sortType) {
        when (sortType) {
            "PE" -> nseStocksList.sortedBy { it.pe }
            "DIV" -> nseStocksList.sortedByDescending { it.divYield }
            "CHANGE" -> nseStocksList.sortedByDescending { it.change }
            else -> nseStocksList.sortedByDescending { it.vibeScore }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "🧬 Alternative Alpha Screens",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Screening Nairobi Securities Exchange stocks by social vibe levels and financial factors.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Filter Rows
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "VIBE" to "Top Vibe %",
                "PE" to "Lowest P/E",
                "DIV" to "Highest Div %",
                "CHANGE" to "Daily Gainers"
            ).forEach { (type, label) ->
                val isSelected = sortType == type
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { sortType = type }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(sortedZoo) { stock ->
                val trendIcon = if (stock.vibeTrend == "UP") Icons.Default.TrendingUp else if (stock.vibeTrend == "DOWN") Icons.Default.TrendingDown else Icons.Default.TrendingFlat
                val trendColor = if (stock.vibeTrend == "UP") EmeraldGains else if (stock.vibeTrend == "DOWN") CrimsonLosses else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = stock.ticker, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(imageVector = trendIcon, contentDescription = stock.vibeTrend, tint = trendColor, modifier = Modifier.size(14.dp))
                                }
                                Text(text = stock.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = formatCurrency(stock.price), fontWeight = FontWeight.Black, fontSize = 13.sp)
                                Text(text = "${if(stock.change>=0)"+" else ""}${stock.change}%", color = if(stock.change>=0) EmeraldGains else CrimsonLosses, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "P/E Ratio", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(text = "${stock.pe}x", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Column {
                                Text(text = "ROE %", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(text = "${stock.roe}%", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Column {
                                Text(text = "Div Yield %", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(text = "${stock.divYield}%", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Vibe Score", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(text = "${stock.vibeScore}%", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EmeraldGains)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== SUB-TAB 4: RESEARCH AUTOPILOT ====================
@Composable
fun ResearchAutopilotTab(
    backtestResult: String?,
    isBacktesting: Boolean,
    onRunBacktest: (String, String) -> Unit
) {
    var selectedStrategy by remember { mutableStateOf("NSE Dividend Yield Harvest") }
    var selectedDuration by remember { mutableStateOf("3 Months") }

    val strategies = listOf(
        "NSE Dividend Yield Harvest" to "Focuses purely on top-paying financial & commercial giants (e.g., COOP, EQTY, SCOM) to lock in secure, high-yield cash distributions.",
        "Fintech Buzz Momentum" to "Capitalizes on social sentiment spikes and alternative transaction buzz of telecom & tech innovators (SCOM - M-PESA heavy).",
        "Value Banking Compounder" to "Selects deep fundamental values in the banking space trading at low P/E ratios and high ROE multipliers (e.g., KCB, EQTY).",
        "ESG Green Volts" to "Concentrates on sustainable green energy infrastructure (KenGen PLC - KEGN) exploiting alternative geothermal steam development signals."
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "🔬 Agentic Research Autopilot",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Configure your trading strategy and launch an automated agentic historical simulation check.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }

        // Strategy Selector Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Select Investment Strategy:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                strategies.forEach { (title, desc) ->
                    val isSelected = selectedStrategy == title
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStrategy = title }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = isSelected, onClick = { selectedStrategy = title })
                                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Text(text = desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.padding(start = 32.dp))
                        }
                    }
                }
            }
        }

        // Backtest Duration Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Backtest Time Window:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("1 Month", "3 Months", "6 Months").forEach { dur ->
                        val isSelected = selectedDuration == dur
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { selectedDuration = dur }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dur,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Start Backtest Button
        item {
            Button(
                onClick = { onRunBacktest(selectedStrategy, selectedDuration) },
                enabled = !isBacktesting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("run_autopilot_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isBacktesting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Autopilot Running Backtest...", fontSize = 13.sp)
                } else {
                    Icon(imageVector = Icons.Default.Science, contentDescription = "Simulate", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run Autopilot Strategy Simulation", fontSize = 13.sp)
                }
            }
        }

        // Markdown Report Result
        if (isBacktesting || backtestResult != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                            Icon(imageVector = Icons.Default.Analytics, contentDescription = "Report", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simulation Analysis Report", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        }

                        if (isBacktesting) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Analyzing historical tick databases...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Synthesizing alpha performance scores...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                        } else if (backtestResult != null) {
                            RenderFormattedMarkdownText(text = backtestResult)
                        }
                    }
                }
            }
        }
    }
}

// Helper to render basic formatted Markdown in Jetpack Compose beautifully
@Composable
fun RenderFormattedMarkdownText(text: String) {
    val paragraphs = remember(text) { text.split("\n") }
    
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        paragraphs.forEach { line ->
            val trimmedLine = line.trim()
            if (trimmedLine.startsWith("#")) {
                // Heading
                val level = trimmedLine.takeWhile { it == '#' }.length
                val content = trimmedLine.drop(level).trim()
                val fontSize = when (level) {
                    1 -> 18.sp
                    2 -> 15.sp
                    else -> 13.sp
                }
                Text(
                    text = content,
                    fontWeight = FontWeight.Black,
                    fontSize = fontSize,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            } else if (trimmedLine.startsWith("- ") || trimmedLine.startsWith("* ")) {
                // Bullet points
                val bulletText = trimmedLine.substring(2).trim()
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(text = "• ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = parseBoldMarkdown(text = bulletText),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                }
            } else if (trimmedLine.isNotEmpty()) {
                // Standard block/text
                Text(
                    text = parseBoldMarkdown(text = trimmedLine),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// Convert markdown bold tags (e.g. **text**) into AnnotatedString dynamically
@Composable
fun parseBoldMarkdown(text: String): androidx.compose.ui.text.AnnotatedString {
    val primaryColor = MaterialTheme.colorScheme.primary
    return remember(text, primaryColor) {
        buildAnnotatedString {
            var currentIndex = 0
            val pattern = java.util.regex.Pattern.compile("\\*\\*(.*?)\\*\\*")
            val matcher = pattern.matcher(text)
            
            while (matcher.find()) {
                val start = matcher.start()
                val end = matcher.end()
                
                // Append text before bold
                if (start > currentIndex) {
                    append(text.substring(currentIndex, start))
                }
                
                // Append bold styled text
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = primaryColor)) {
                    append(matcher.group(1) ?: "")
                }
                
                currentIndex = end
            }
            
            // Append remaining text
            if (currentIndex < text.length) {
                append(text.substring(currentIndex))
            }
        }
    }
}

// Custom currency formatter helper
fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val group = if (digitGroups in units.indices) digitGroups else 0
    return String.format(java.util.Locale.US, "%.1f %s", bytes / Math.pow(1024.0, group.toDouble()), units[group])
}
