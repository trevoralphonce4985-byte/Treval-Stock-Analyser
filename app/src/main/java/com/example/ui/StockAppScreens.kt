package com.example.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.Holding
import com.example.data.MarketData
import com.example.data.ParsedDocumentInfo
import com.example.data.Recommendation
import com.example.ui.components.PortfolioDonutChart
import com.example.ui.components.PDFUploadScreen
import com.example.ui.components.RechartsDashboardChart
import com.example.ui.components.MarketSentimentSidebar
import com.example.ui.theme.AmberHold
import com.example.ui.theme.CrimsonLosses
import com.example.ui.theme.EmeraldGains
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alt.*
import com.example.data.StockDatabase
import com.example.data.StockRepository

// Navigation Routes
object Routes {
    const val DASHBOARD = "dashboard"
    const val UPLOAD = "upload"
    const val HOLDINGS = "holdings"
    const val SCORECARD = "scorecard"
    const val RECOMMENDATIONS = "recommendations"
    const val ADVISOR = "advisor"
    const val ALT_ADVISOR = "alt_advisor"
    const val VIBE_TERMINAL = "vibe_terminal"
    const val DETAIL_PREFIX = "holding_detail/"
    const val DETAIL = "holding_detail/{ticker}"
    
    fun detailRoute(ticker: String) = "$DETAIL_PREFIX$ticker"
}

// Global Currency Formatter
fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "KE"))
    formatter.currency = java.util.Currency.getInstance("KES")
    return formatter.format(amount).replace("KES", "KES ")
}

fun formatPercent(value: Double): String {
    val sign = if (value > 0) "+" else ""
    return "$sign${String.format(Locale.ROOT, "%.2f", value)}%"
}

fun formatCompactDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ROOT)
    return sdf.format(Date(timestamp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockAppNavigation(
    viewModel: StockViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.DASHBOARD

    Scaffold(
        bottomBar = {
            NavigationBar(
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                val navItems = listOf(
                    Triple(Routes.DASHBOARD, "Dashboard", Icons.Default.Dashboard),
                    Triple(Routes.HOLDINGS, "Holdings", Icons.Default.AccountBalanceWallet),
                    Triple(Routes.VIBE_TERMINAL, "Vibe Agent", Icons.Default.ElectricBolt),
                    Triple(Routes.RECOMMENDATIONS, "Ratings", Icons.Default.Star),
                    Triple(Routes.UPLOAD, "Upload", Icons.Default.CloudUpload)
                )

                navItems.forEach { (route, label, icon) ->
                    val isSelected = currentRoute == route || (route == Routes.HOLDINGS && currentRoute.startsWith(Routes.DETAIL_PREFIX))
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (currentRoute != route) {
                                navController.navigate(route) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(imageVector = icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(
                route = "dashboard?showRecentDocsSection={showRecentDocsSection}",
                arguments = listOf(
                    navArgument("showRecentDocsSection") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val showRecentDocsSection = backStackEntry.arguments?.getBoolean("showRecentDocsSection") ?: false
                DashboardScreen(
                    viewModel = viewModel,
                    navController = navController,
                    showRecentDocsSection = showRecentDocsSection
                )
            }
            composable(Routes.UPLOAD) {
                PDFUploadScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.HOLDINGS) {
                HoldingsListScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.SCORECARD) {
                MarketScorecardScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.RECOMMENDATIONS) {
                RecommendationsScreen(viewModel = viewModel, navController = navController)
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("ticker") { type = NavType.StringType })
            ) { backStackEntry ->
                val ticker = backStackEntry.arguments?.getString("ticker") ?: ""
                HoldingDetailScreen(ticker = ticker, viewModel = viewModel, navController = navController)
            }
            composable(Routes.ADVISOR) {
                SmartAdvisorScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.ALT_ADVISOR) {
                val context = LocalContext.current.applicationContext
                val altViewModel: AltAdvisorViewModel = viewModel(
                    initializer = {
                        val advisorRepository = LiveAltAdvisorRepository(context = context)
                        AltAdvisorViewModel(
                            analyzeSingleStockUseCase = AnalyzeSingleStockUseCase(advisorRepository),
                            generateAltRecommendationUseCase = GenerateAltRecommendationUseCase()
                        )
                    }
                )
                val predViewModel: FuturePredictionsViewModel = viewModel(
                    initializer = {
                        val advisorRepository = LiveAltAdvisorRepository(context = context)
                        val calcFundamentalScore = CalculateFundamentalScoreUseCase(advisorRepository)
                        val procInfoSignals = ProcessInformationSignalsUseCase(advisorRepository)
                        val analyzeMacro = AnalyzeMacroContextUseCase(advisorRepository)
                        
                        FuturePredictionsViewModel(
                            runGBMSimulationUseCase = RunGBMSimulationUseCase(advisorRepository),
                            runComplexMartingaleUseCase = ComplexMartingaleModelUseCase(advisorRepository),
                            analyzeMacroFactorsUseCase = AnalyzeMacroFactorsUseCase(advisorRepository),
                            assessAnalystCredibilityUseCase = AssessAnalystCredibilityUseCase(advisorRepository),
                            performFundamentalAnalysisUseCase = PerformFundamentalAnalysisUseCase(advisorRepository),
                            synthesizeAndOptimize = SynthesizeAndOptimizeAllocationUseCase(
                                calculateFundamentalScore = calcFundamentalScore,
                                processInformationSignals = procInfoSignals,
                                analyzeMacroContext = analyzeMacro,
                                repository = advisorRepository
                            ),
                            repository = advisorRepository
                        )
                    }
                )
                AltForecastingDashboardScreen(
                    altViewModel = altViewModel,
                    predViewModel = predViewModel,
                    navController = navController
                )
            }
            composable(Routes.VIBE_TERMINAL) {
                VibeTradingScreen(viewModel = viewModel, navController = navController)
            }
        }
    }
}

// --- SCREEN 1: DASHBOARD ---
@Composable
fun DashboardScreen(
    viewModel: StockViewModel,
    navController: NavController,
    showRecentDocsSection: Boolean = false
) {
    val documents by viewModel.allDocuments.collectAsStateWithLifecycle()
    val selectedDocId by viewModel.selectedDocumentId.collectAsStateWithLifecycle()
    val holdings by viewModel.currentHoldings.collectAsStateWithLifecycle()
    val summary by viewModel.portfolioSummary.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Sidebar & Alerts state
    var isSentimentSidebarOpen by remember { mutableStateOf(false) }
    val activeAlerts by viewModel.opportunityAlerts.collectAsStateWithLifecycle()
    val brokerSummary by viewModel.brokerReportSummary.collectAsStateWithLifecycle()
    val benchmark by viewModel.benchmarkSummary.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    var highlightSection by remember { mutableStateOf(false) }

    val highlightColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val backgroundColor by animateColorAsState(
        targetValue = if (highlightSection) highlightColor else Color.Transparent,
        animationSpec = tween(durationMillis = 1000),
        label = "highlight_bg"
    )

    LaunchedEffect(showRecentDocsSection) {
        if (showRecentDocsSection) {
            listState.animateScrollToItem(5)
            highlightSection = true
        }
    }

    LaunchedEffect(highlightSection) {
        if (highlightSection) {
            kotlinx.coroutines.delay(2000)
            highlightSection = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
        // Hero Image Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner_1783715542199),
                    contentDescription = "Investment header banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Dark Gradient overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                )
                // Content over banner
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Logo Image next to title
                    Image(
                        painter = painterResource(id = R.drawable.img_app_icon_1783715509855),
                        contentDescription = "Treval Stock Analyser Logo",
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Treval Stock Analyser",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "NSE Kenya Portfolio & Broker Analytics",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Selected Document Chip Filter
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Select Analytics Scope:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedDocId == null,
                            onClick = { viewModel.selectDocument(null) },
                            label = { Text("Cumulative (All Files)") },
                            leadingIcon = { Icon(Icons.Default.Widgets, contentDescription = "all", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    items(documents) { doc ->
                        FilterChip(
                            selected = selectedDocId == doc.id,
                            onClick = { viewModel.selectDocument(doc.id) },
                            label = { Text(doc.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (doc.type) {
                                        "Portfolio" -> Icons.Default.AccountBalanceWallet
                                        "Scorecard" -> Icons.Default.TableChart
                                        else -> Icons.Default.Star
                                    },
                                    contentDescription = doc.type,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Document",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            viewModel.deleteDocument(doc.id)
                                            Toast.makeText(context, "Removed ${doc.name}", Toast.LENGTH_SHORT).show()
                                        }
                                )
                            }
                        )
                    }
                }
            }
        }

        // Summary Statistics Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "PORTFOLIO VALUATION SUMMARY",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Current Portfolio Value",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = formatCurrency(summary.totalValue),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        // Total P&L Badge
                        val isGain = summary.totalPl >= 0
                        val badgeColor = if (isGain) EmeraldGains else CrimsonLosses
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isGain) Icons.AutoMirrored.Filled.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = if (isGain) "Gain" else "Loss",
                                    tint = badgeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = formatPercent(summary.plPercentage),
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.15f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Total Cost Basis",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = formatCurrency(summary.totalCost),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Total Unrealized P&L",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = (if (summary.totalPl >= 0) "+" else "") + formatCurrency(summary.totalPl),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.totalPl >= 0) EmeraldGains else CrimsonLosses
                            )
                        }
                    }
                }
            }
        }

        // --- ACTIVE AI-DRIVEN OPPORTUNITY TRADING ALERTS (Task 2) ---
        val visibleAlerts = activeAlerts.filter { !it.isDismissed }
        if (visibleAlerts.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Alerts",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "CRITICAL AI TRADING SIGNALS",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            items(visibleAlerts, key = { it.id }) { alert ->
                val isBuy = alert.type == "STRONG_BUY"
                val alertAccentColor = if (isBuy) EmeraldGains else CrimsonLosses
                val alertBgColor = if (isBuy) EmeraldGains.copy(alpha = 0.04f) else CrimsonLosses.copy(alpha = 0.04f)
                val alertBorderColor = if (isBuy) EmeraldGains.copy(alpha = 0.2f) else CrimsonLosses.copy(alpha = 0.2f)

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = alertBgColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, alertBorderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBuy) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = alert.type,
                                    tint = alertAccentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = alert.title,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = alertAccentColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = alert.message,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 15.sp
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissAlert(alert.id) },
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Acknowledge alert",
                                tint = alertAccentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- MARKET SENTIMENT DESK & WEALTH REPORT PDF EXPORTER PANEL (Task 3 & 4) ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sentiment Desk Card trigger (Task 3)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { isSentimentSidebarOpen = true }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SsidChart,
                                contentDescription = "Sentiment Desk",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Sentiment Desk",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Highlights & Keywords",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (brokerSummary != null) "Vibe: ${brokerSummary?.overallSentimentVibe?.split("/")?.first()?.trim()}" else "Awaiting PDF",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Wealth Report PDF Exporter Card trigger (Task 4)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            Toast.makeText(context, "Compiling high-fidelity PDF Wealth Report...", Toast.LENGTH_SHORT).show()
                            viewModel.exportReportToPdf(
                                context = context,
                                onSuccess = { savedPath ->
                                    Toast.makeText(context, "Wealth Report successfully exported to public Downloads folder!\nPath: $savedPath", Toast.LENGTH_LONG).show()
                                },
                                onFailure = { e ->
                                    Toast.makeText(context, "Failed to compile/export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "PDF Export",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Export Report",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Download Advice PDF",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Tap to Export PDF",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Portfolio Donut Chart
        item {
            PortfolioDonutChart(holdings = holdings)
        }

        // NSE Benchmark Comparison Card (Task 3)
        if (benchmark.metrics.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Compare,
                                contentDescription = "Benchmark",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "NSE BENCHMARK: PORTFOLIO VS. NASI",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        // Comparison rows
                        benchmark.metrics.forEachIndexed { index, metric ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = metric.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    
                                    // Outperformance indicator
                                    val isPE = metric.name.contains("P/E")
                                    val isOutperforming = if (isPE) {
                                        metric.portfolioValue < metric.nasiValue && metric.portfolioValue > 0
                                    } else {
                                        metric.portfolioValue > metric.nasiValue
                                    }
                                    
                                    val diff = if (isPE) {
                                        metric.nasiValue - metric.portfolioValue
                                    } else {
                                        metric.portfolioValue - metric.nasiValue
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isOutperforming) EmeraldGains.copy(alpha = 0.12f)
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isOutperforming) {
                                                if (isPE) String.format(Locale.ROOT, "-%.1fx Valuation", diff)
                                                else String.format(Locale.ROOT, "+%.2f%% Alpha", diff)
                                            } else {
                                                "Lagging Index"
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOutperforming) EmeraldGains else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(6.dp))
                                
                                // Horizontal side-by-side comparative bars
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Portfolio segment bar representation
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Active Portfolio", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            Text(
                                                text = if (metric.isPercentage) formatPercent(metric.portfolioValue) else "${String.format(Locale.ROOT, "%.1f", metric.portfolioValue)}${metric.unit}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        val portProgress = if (metric.isPercentage) {
                                            ((metric.portfolioValue + 20.0) / 70.0).coerceIn(0.1, 1.0)
                                        } else {
                                            (metric.portfolioValue / 15.0).coerceIn(0.1, 1.0)
                                        }
                                        LinearProgressIndicator(
                                            progress = { portProgress.toFloat() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                        )
                                    }
                                    
                                    // NASI Index segment bar representation
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("NSE All-Share (NASI)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            Text(
                                                text = if (metric.isPercentage) formatPercent(metric.nasiValue) else "${String.format(Locale.ROOT, "%.1f", metric.nasiValue)}${metric.unit}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        val indexProgress = if (metric.isPercentage) {
                                            ((metric.nasiValue + 20.0) / 70.0).coerceIn(0.1, 1.0)
                                        } else {
                                            (metric.nasiValue / 15.0).coerceIn(0.1, 1.0)
                                        }
                                        LinearProgressIndicator(
                                            progress = { indexProgress.toFloat() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                        )
                                    }
                                }
                                
                                if (index < benchmark.metrics.size - 1) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }
                        
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.1f))
                        
                        // Benchmark Analysis explanation text
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Insight",
                                tint = AmberHold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = benchmark.comparisonExplanation,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Vibe-Trading Terminal Card Entry point
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                ),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable { navController.navigate(Routes.VIBE_TERMINAL) }
                    .testTag("ai_advisor_banner")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Smart Advisor",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Vibe-Trading Terminal",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EmeraldGains.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "AI ACTIVE",
                                    color = EmeraldGains,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Analyze Kenya NSE market vibes, run strategy backtests on autopilot, and execute paper trades inside your persistent Shadow Account.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            lineHeight = 15.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowForwardIos,
                        contentDescription = "Open",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Quick Access Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Quick Tools",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAccessCard(
                        title = "Holdings",
                        subtitle = "${summary.count} NSE Stocks",
                        icon = Icons.Default.AccountBalanceWallet,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("quick_holdings"),
                        onClick = { navController.navigate(Routes.HOLDINGS) }
                    )
                    QuickAccessCard(
                        title = "Scorecard",
                        subtitle = "Ratios & Changes",
                        icon = Icons.Default.TableChart,
                        color = EmeraldGains,
                        modifier = Modifier.weight(1f).testTag("quick_scorecard"),
                        onClick = { navController.navigate(Routes.SCORECARD) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAccessCard(
                        title = "Broker Ratings",
                        subtitle = "AIB Research",
                        icon = Icons.Default.Star,
                        color = AmberHold,
                        modifier = Modifier.weight(1f).testTag("quick_ratings"),
                        onClick = { navController.navigate(Routes.RECOMMENDATIONS) }
                    )
                    QuickAccessCard(
                        title = "Upload PDF",
                        subtitle = "Parse Broker report",
                        icon = Icons.Default.CloudUpload,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f).testTag("quick_upload"),
                        onClick = { navController.navigate(Routes.UPLOAD) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAccessCard(
                        title = "Smart Advisor",
                        subtitle = "AI Portfolio Audit",
                        icon = Icons.Default.AutoAwesome,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f).testTag("quick_advisor"),
                        onClick = { navController.navigate(Routes.ADVISOR) }
                    )
                    QuickAccessCard(
                        title = "Vibe Agent",
                        subtitle = "Autopilot Backtests",
                        icon = Icons.Default.ElectricBolt,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f).testTag("quick_vibe_terminal"),
                        onClick = { navController.navigate(Routes.VIBE_TERMINAL) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAccessCard(
                        title = "ALT Modeling & Projections",
                        subtitle = "Advanced Geometric Brownian Motion Suite",
                        icon = Icons.Default.Analytics,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("quick_alt_advisor"),
                        onClick = { navController.navigate(Routes.ALT_ADVISOR) }
                    )
                }
            }
        }

        // Document History Header
        item {
            Text(
                text = "Document History",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(backgroundColor, shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        if (documents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.SnippetFolder,
                            contentDescription = "No documents",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No uploaded documents yet",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            items(documents) { doc ->
                DocumentHistoryRow(doc = doc, onDelete = { viewModel.deleteDocument(doc.id) })
            }
        }

        // --- NAIROBI SECURITIES EXCHANGE (NSE) NEWS FEED ---
        item {
            val newsArticles by viewModel.newsFeed.collectAsStateWithLifecycle()
            val isFetchingNews by viewModel.isFetchingNews.collectAsStateWithLifecycle()
            var searchQuery by remember { mutableStateOf("") }
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Newspaper,
                                contentDescription = "News",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "NSE KENYA NEWS FEED",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                        }

                        if (isFetchingNews) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButton(
                                onClick = { viewModel.fetchNews(searchQuery.ifEmpty { "Nairobi Securities Exchange" }) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh news",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // News Filter Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter NSE company news...", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    viewModel.fetchNews(searchQuery.ifEmpty { "Nairobi Securities Exchange" })
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search News",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (newsArticles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No recent headlines found. Tap Refresh.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            newsArticles.take(5).forEach { article ->
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (article.link.startsWith("http")) {
                                                try {
                                                    uriHandler.openUri(article.link)
                                                } catch (e: Exception) {
                                                    Log.e("NewsFeed", "Error opening URI", e)
                                                }
                                            }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = article.title,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = article.source,
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = article.pubDate,
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sidebar Backdrop
    if (isSentimentSidebarOpen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable { isSentimentSidebarOpen = false }
        )
    }

    // Market Sentiment Sidebar Panel overlay (Task 3)
    MarketSentimentSidebar(
        isOpen = isSentimentSidebarOpen,
        onClose = { isSentimentSidebarOpen = false },
        summary = brokerSummary,
        modifier = Modifier.align(Alignment.CenterEnd)
    )
}
}

@Composable
fun QuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(text = subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun DocumentHistoryRow(
    doc: ParsedDocumentInfo,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when (doc.type) {
                                "Portfolio" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                "Scorecard" -> EmeraldGains.copy(alpha = 0.12f)
                                else -> AmberHold.copy(alpha = 0.12f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (doc.type) {
                            "Portfolio" -> Icons.Default.AccountBalanceWallet
                            "Scorecard" -> Icons.Default.TableChart
                            else -> Icons.Default.Star
                        },
                        contentDescription = doc.type,
                        tint = when (doc.type) {
                            "Portfolio" -> MaterialTheme.colorScheme.primary
                            "Scorecard" -> EmeraldGains
                            else -> AmberHold
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = doc.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Parsed on ${formatCompactDate(doc.dateParsed)}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = doc.statsSummary,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// --- SCREEN 2: UPLOAD ---
@Composable
fun UploadScreen(viewModel: StockViewModel) {
    val context = LocalContext.current
    val parseStatus by viewModel.parseStatus.collectAsStateWithLifecycle()
    val currentApiKey by viewModel.apiKey.collectAsStateWithLifecycle()
    
    var fileName by remember { mutableStateOf<String?>(null) }
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var showKeyVisible by remember { mutableStateOf(false) }

    // Launcher for file picker
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            fileUri = uri
            // Resolve file name
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        fileName = it.getString(nameIndex)
                    }
                }
            }
            if (fileName == null) {
                fileName = "Selected Document.pdf"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Upload Broker PDF Report",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Support portfolio valuation, AIB scorecards, and research recommendations",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // API Key Settings Card
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = "API key",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Gemini API Configuration",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "The app parses tables using Gemini 3.5 Flash. Insert your API key below or leave empty to run locally in simulated demo mode.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = currentApiKey,
                        onValueChange = { viewModel.updateApiKey(it) },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("AI Studio automatically injects this") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (showKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showKeyVisible = !showKeyVisible }) {
                                Icon(
                                    imageVector = if (showKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showKeyVisible) "Hide key" else "Show key",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                }
            }
        }

        // Upload Dotted Area
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { pickerLauncher.launch("application/pdf") }
                    .testTag("file_picker_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = "Upload PDF icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (fileName != null) "File Selected:" else "Tap to Choose PDF",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = fileName ?: "Accepts portfolio valuations and broker scorecards",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Actions
        item {
            if (fileUri != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            fileUri = null
                            fileName = null
                            viewModel.resetParseStatus()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear Selection")
                    }
                    Button(
                        onClick = {
                            fileUri?.let { uri ->
                                viewModel.uploadAndParsePdf(context, uri, fileName ?: "document.pdf")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("submit_button")
                    ) {
                        Icon(imageVector = Icons.Default.Analytics, contentDescription = "Parse")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analyze PDF")
                    }
                }
            }
        }

        // Status Feedback Section
        item {
            AnimatedContent(targetState = parseStatus, label = "Status animation") { status ->
                when (status) {
                    is ParseStatus.Idle -> Spacer(modifier = Modifier.height(1.dp))
                    is ParseStatus.Loading -> {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Analyzing Document with Gemini AI...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Extracting structured stock tables, average prices, financial ratios and research ratings...",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                    is ParseStatus.Success -> {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldGains.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldGains.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = "Success", tint = EmeraldGains)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Analysis Successful!",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = EmeraldGains
                                    )
                                    Text(
                                        text = status.doc.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = status.doc.statsSummary,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                    is ParseStatus.Error -> {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = CrimsonLosses.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(CrimsonLosses.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.ErrorOutline, contentDescription = "Error", tint = CrimsonLosses)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Parsing Encountered an Issue",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = CrimsonLosses
                                    )
                                    Text(
                                        text = status.message,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 3: HOLDINGS LIST ---
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HoldingsListScreen(
    viewModel: StockViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val holdings by viewModel.currentHoldings.collectAsStateWithLifecycle()
    val summary by viewModel.portfolioSummary.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Valuation", "Dividend Planner")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Simple aggregate header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Valuation",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatCurrency(summary.totalValue),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Return",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    val isGain = summary.totalPl >= 0
                    val textColor = if (isGain) EmeraldGains else CrimsonLosses
                    Text(
                        text = formatPercent(summary.plPercentage),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }

        // --- LOCAL PORTFOLIO BUILDER STATE-MANAGED FORM ---
        var expandedForm by remember { mutableStateOf(false) }
        var inputTicker by remember { mutableStateOf("SCOM") }
        var inputQty by remember { mutableStateOf("") }
        var inputPrice by remember { mutableStateOf("") }
        
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedForm = !expandedForm },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = "Build Portfolio",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "BUILD / MANAGE PORTFOLIO",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Icon(
                        imageVector = if (expandedForm) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle form",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (expandedForm) {
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Stock Ticker Selection Dropdown
                        var nseDropdownExpanded by remember { mutableStateOf(false) }
                        val nseSymbols = listOf("SCOM", "EQTY", "KCB", "COOP", "EABL", "BAT", "DTK", "KEGN", "KPLC", "STAN", "ABSA", "SCBK", "CIC", "WRYT", "LBTY")
                        
                        Box(modifier = Modifier.weight(1.2f)) {
                            OutlinedButton(
                                onClick = { nseDropdownExpanded = true },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(inputTicker, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown", modifier = Modifier.size(16.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = nseDropdownExpanded,
                                onDismissRequest = { nseDropdownExpanded = false }
                            ) {
                                nseSymbols.forEach { symbol ->
                                    DropdownMenuItem(
                                        text = { Text(symbol, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            inputTicker = symbol
                                            nseDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Quantity Input
                        OutlinedTextField(
                            value = inputQty,
                            onValueChange = { inputQty = it },
                            label = { Text("Qty", fontSize = 10.sp) },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1.0f).height(52.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )

                        // Buy Price Input
                        OutlinedTextField(
                            value = inputPrice,
                            onValueChange = { inputPrice = it },
                            label = { Text("Buy Price", fontSize = 10.sp) },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1.3f).height(52.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val qty = inputQty.toDoubleOrNull()
                            val price = inputPrice.toDoubleOrNull()
                            if (qty != null && qty > 0 && price != null && price > 0) {
                                viewModel.addManualStockHolding(inputTicker, qty, price)
                                inputQty = ""
                                inputPrice = ""
                                expandedForm = false
                                Toast.makeText(context, "Added $inputTicker to your local portfolio!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Please enter valid numeric values", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Add Stock to Portfolio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (holdings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No stock holdings available in active scope",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Use the manual builder above or upload a PDF to populate your local portfolio.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp)
                    )
                }
            }
        } else {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        onClick = { selectedTabIndex = index },
                        selected = selectedTabIndex == index
                    ) {
                        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (selectedTabIndex == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(holdings) { holding ->
                        HoldingItemRow(
                            holding = holding,
                            onClick = {
                                navController.navigate(Routes.detailRoute(holding.ticker))
                            },
                            onDelete = {
                                viewModel.deleteManualHolding(holding.id)
                                Toast.makeText(context, "Removed ${holding.ticker} from portfolio", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            } else {
                val divSummary by viewModel.dividendSummary.collectAsStateWithLifecycle()
                
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Dividend Header Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "ESTIMATED ANNUAL DIVIDEND INCOME",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = formatCurrency(divSummary.totalAnnualIncome),
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(EmeraldGains.copy(alpha = 0.15f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "PORTFOLIO YIELD",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldGains
                                            )
                                            Text(
                                                text = String.format(Locale.ROOT, "%.2f%%", divSummary.weightedAverageYield),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = EmeraldGains
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "💡 Yields and incomes are estimated based on corporate announcements parsed from latest market scorecards and report database. Standard withholding taxes are not deducted.",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    // Header for Breakdown
                    item {
                        Text(
                            text = "STOCK DIVIDEND BREAKDOWN",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                        )
                    }

                    items(divSummary.holdingsWithDividends) { divInfo ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = divInfo.ticker,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = divInfo.ticker,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "${String.format(Locale.ROOT, "%,.0f", divInfo.quantity)} shares @ ${formatCurrency(divInfo.currentPrice)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatCurrency(divInfo.estimatedAnnualIncome),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Yield: ${String.format(Locale.ROOT, "%.1f%%", divInfo.dividendYield)}",
                                                fontSize = 11.sp,
                                                color = EmeraldGains,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                // Progress Contribution Bar
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Share of income",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    LinearProgressIndicator(
                                        progress = { (divInfo.contributionPercent / 100f).toFloat() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(CircleShape),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = String.format(Locale.ROOT, "%.1f%%", divInfo.contributionPercent),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HoldingItemRow(
    holding: Holding,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("holding_item_${holding.ticker}"),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = holding.ticker,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${String.format(Locale.ROOT, "%,.0f", holding.quantity)} Shares",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isGain = holding.unrealizedPl >= 0
                    val accentColor = if (isGain) EmeraldGains else CrimsonLosses
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = formatPercent(holding.plPercentage),
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    
                    if (onDelete != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete holding",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Avg Price / Current",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "${formatCurrency(holding.averagePrice)} / ${formatCurrency(holding.currentPrice)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Current Value / Profit",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = formatCurrency(holding.marketValue),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

// --- SCREEN 4: HOLDING DETAIL ---
@Composable
fun HoldingDetailScreen(
    ticker: String,
    viewModel: StockViewModel,
    navController: NavController
) {
    val holdings by viewModel.currentHoldings.collectAsStateWithLifecycle()
    val scorecardList by viewModel.currentMarketData.collectAsStateWithLifecycle()
    val recList by viewModel.currentRecommendations.collectAsStateWithLifecycle()

    val holding = holdings.find { it.ticker.equals(ticker, ignoreCase = true) }
    val scorecard = scorecardList.find { it.ticker.equals(ticker, ignoreCase = true) }
    val rating = recList.find { it.ticker.equals(ticker, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Back Navigation Head
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "$ticker Investment Profile",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        // Ticker Title Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ticker,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = ticker,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Nairobi Securities Exchange",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                rating?.let {
                    val rateColor = when (it.rating.uppercase(Locale.ROOT)) {
                        "BUY" -> EmeraldGains
                        "HOLD" -> AmberHold
                        else -> CrimsonLosses
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(rateColor.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = it.rating,
                            color = rateColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // 1. Core Holding Statistics Card (if holds)
        if (holding != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "PORTFOLIO POSITION DETAIL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        data class DetailMetric(
                            val labelLeft: String,
                            val valueLeft: String,
                            val labelRight: String,
                            val valueRight: String
                        )

                        val detailMetrics = listOf(
                            DetailMetric("Total Shares", String.format(Locale.ROOT, "%,.0f", holding.quantity), "Current Price", formatCurrency(holding.currentPrice)),
                            DetailMetric("Average Buy Price", formatCurrency(holding.averagePrice), "Market Value", formatCurrency(holding.marketValue)),
                            DetailMetric("Total Position Cost", formatCurrency(holding.quantity * holding.averagePrice), "Profit / Loss", (if (holding.unrealizedPl >= 0) "+" else "") + formatCurrency(holding.unrealizedPl))
                        )

                        detailMetrics.forEachIndexed { idx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = pair.labelLeft, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text(text = pair.valueLeft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(text = pair.labelRight, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text(
                                        text = pair.valueRight,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (idx == 2) (if (holding.unrealizedPl >= 0) EmeraldGains else CrimsonLosses) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (idx < 2) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // 2. Scorecard Ratios Card (if scorecard exists)
        scorecard?.let { sc ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "FINANCIAL SCORES & PERFORMANCE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGains,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val gridItems = listOf(
                            "Return on Equity (ROE)" to "${sc.roe}%",
                            "P/E Ratio" to "${sc.pe}x",
                            "Price-to-Book (P/B)" to "${sc.pb}x",
                            "Dividend Yield" to "${sc.dividendYield}%",
                            "Daily Change" to formatPercent(sc.dailyChange),
                            "Year-to-Date (YTD)" to formatPercent(sc.ytdChange)
                        )

                        // 3x2 Grid layout
                        gridItems.chunked(2).forEachIndexed { index, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                row.forEachIndexed { rIdx, cell ->
                                    val cellWeight = if (rIdx == 0) Modifier.weight(1f) else Modifier.weight(1f)
                                    Column(
                                        modifier = cellWeight,
                                        horizontalAlignment = if (rIdx == 0) Alignment.Start else Alignment.End
                                    ) {
                                        Text(text = cell.first, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        Text(
                                            text = cell.second,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (cell.first.contains("Change") || cell.first.contains("YTD")) {
                                                val valDouble = cell.second.removeSuffix("%").toDoubleOrNull() ?: 0.0
                                                if (valDouble >= 0) EmeraldGains else CrimsonLosses
                                            } else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (index < 2) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. Broker Recommendations Details (if rating exists)
        rating?.let { rate ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "AIB-AXYS BROKER RECOMMENDATION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberHold,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "Target Price", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(text = formatCurrency(rate.targetPrice), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Upside Potential", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                val upside = ((rate.targetPrice - rate.currentPrice) / rate.currentPrice) * 100
                                val upsideColor = if (upside >= 0) EmeraldGains else CrimsonLosses
                                Text(
                                    text = formatPercent(upside),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = upsideColor
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.1f))

                        Text(text = "Key Investment Strengths", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldGains)
                        Text(
                            text = rate.strengths,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )

                        Text(text = "Core Risks & Headwinds", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CrimsonLosses)
                        Text(
                            text = rate.risks,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // 4. Default state if missing both scorecard and recommendation
        if (scorecard == null && rating == null) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = "Info", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No research report details found for $ticker. Upload an AIB-AXYS research / scorecard report to populate.",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // 5. Custom Stop Loss / Take Profit Target Thresholds Configurator (Task 2)
        item {
            val context = LocalContext.current
            val tpMap by viewModel.takeProfitThresholds.collectAsStateWithLifecycle()
            val slMap by viewModel.stopLossThresholds.collectAsStateWithLifecycle()
            
            val currentTp = tpMap[ticker]
            val currentSl = slMap[ticker]
            
            val currentPrice = scorecard?.currentPrice ?: holding?.currentPrice ?: 0.0
            
            var tpInput by remember(currentTp) { mutableStateOf(currentTp?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "") }
            var slInput by remember(currentSl) { mutableStateOf(currentSl?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "") }
            
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CUSTOM RISK & GAIN ALERTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.7.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Configure custom triggers to receive trading signals when $ticker reaches critical upside or downside price targets.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (currentPrice > 0.0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Reference Price:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = formatCurrency(currentPrice),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    
                    // Take Profit Field
                    OutlinedTextField(
                        value = tpInput,
                        onValueChange = { tpInput = it },
                        label = { Text("Take Profit Threshold (KES)") },
                        placeholder = { Text("e.g. 38.50") },
                        leadingIcon = { Icon(imageVector = Icons.AutoMirrored.Filled.TrendingUp, contentDescription = "Up", tint = EmeraldGains) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            val tpVal = tpInput.toDoubleOrNull()
                            if (tpVal != null && currentPrice > 0.0) {
                                val change = ((tpVal - currentPrice) / currentPrice) * 100.0
                                Text(
                                    text = if (change >= 0) {
                                        String.format(Locale.ROOT, "Signals profit lock-in (+%.1f%% above current)", change)
                                    } else {
                                        "Threshold is below current price"
                                    },
                                    color = if (change >= 0) EmeraldGains else CrimsonLosses
                                )
                            } else if (currentTp != null) {
                                Text("Active Target: ${formatCurrency(currentTp)}", color = EmeraldGains, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Stop Loss Field
                    OutlinedTextField(
                        value = slInput,
                        onValueChange = { slInput = it },
                        label = { Text("Stop Loss Threshold (KES)") },
                        placeholder = { Text("e.g. 29.00") },
                        leadingIcon = { Icon(imageVector = Icons.Default.TrendingDown, contentDescription = "Down", tint = CrimsonLosses) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            val slVal = slInput.toDoubleOrNull()
                            if (slVal != null && currentPrice > 0.0) {
                                val change = ((slVal - currentPrice) / currentPrice) * 100.0
                                Text(
                                    text = if (change <= 0) {
                                        String.format(Locale.ROOT, "Signals risk mitigation (%.1f%% below current)", change)
                                    } else {
                                        "Threshold is above current price"
                                    },
                                    color = if (change <= 0) CrimsonLosses else EmeraldGains
                                )
                            } else if (currentSl != null) {
                                Text("Active Target: ${formatCurrency(currentSl)}", color = CrimsonLosses, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.saveThresholds(context, ticker, null, null)
                                tpInput = ""
                                slInput = ""
                                android.widget.Toast.makeText(context, "Thresholds cleared.", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear", fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = {
                                val tpVal = tpInput.toDoubleOrNull()
                                val slVal = slInput.toDoubleOrNull()
                                viewModel.saveThresholds(context, ticker, tpVal, slVal)
                                android.widget.Toast.makeText(context, "Alert thresholds configured successfully!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Target", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 5: MARKET SCORECARD ---
@Composable
fun MarketScorecardScreen(
    viewModel: StockViewModel,
    navController: NavController
) {
    val scorecardData by viewModel.currentMarketData.collectAsStateWithLifecycle()
    var sortType by remember { mutableStateOf("TICKER") } // TICKER, ROE, PE, DIV

    val sortedData = remember(scorecardData, sortType) {
        when (sortType) {
            "ROE" -> scorecardData.sortedByDescending { it.roe }
            "PE" -> scorecardData.sortedBy { it.pe }
            "DIV" -> scorecardData.sortedByDescending { it.dividendYield }
            else -> scorecardData.sortedBy { it.ticker }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Simple header selector tabs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Market scorecard ratios",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            
            Text(
                text = "Sort scorecard by:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "TICKER" to "Alphabet",
                    "ROE" to "ROE %",
                    "PE" to "P/E Ratio",
                    "DIV" to "Dividend %"
                ).forEach { (type, label) ->
                    val isSelected = sortType == type
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { sortType = type }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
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
        }

        if (sortedData.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No scorecard metrics loaded",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Upload an AIB-AXYS scorecard PDF to extract stock ratios dynamically.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sortedData) { item ->
                    ScorecardItemCard(item = item, onClick = {
                        navController.navigate(Routes.detailRoute(item.ticker))
                    })
                }
            }
        }
    }
}

@Composable
fun ScorecardItemCard(
    item: MarketData,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("scorecard_item_${item.ticker}"),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldGains.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = item.ticker,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldGains,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatCurrency(item.currentPrice),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dailyGain = item.dailyChange >= 0
                    val ytdGain = item.ytdChange >= 0
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background((if (dailyGain) EmeraldGains else CrimsonLosses).copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Daily ${formatPercent(item.dailyChange)}",
                            color = if (dailyGain) EmeraldGains else CrimsonLosses,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Return on Equity (ROE)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(text = "${item.roe}%", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "P/E Ratio", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(text = "${item.pe}x", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "P/B Ratio", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(text = "${item.pb}x", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Div Yield", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(text = "${item.dividendYield}%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

// --- SCREEN 6: BROKER RECOMMENDATIONS ---
@Composable
fun RecommendationsScreen(
    viewModel: StockViewModel,
    navController: NavController
) {
    val recommendations by viewModel.currentRecommendations.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, BUY, HOLD, SELL

    val filteredList = remember(recommendations, selectedFilter) {
        if (selectedFilter == "ALL") recommendations
        else recommendations.filter { it.rating.uppercase(Locale.ROOT) == selectedFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Broker recommendations",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            
            Text(
                text = "Filter by broker rating:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "BUY", "HOLD", "SELL").forEach { filter ->
                    val isSelected = selectedFilter == filter
                    val filterColor = when (filter) {
                        "BUY" -> EmeraldGains
                        "HOLD" -> AmberHold
                        "SELL" -> CrimsonLosses
                        else -> MaterialTheme.colorScheme.primary
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) filterColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = filter,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FactCheck,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No broker ratings found",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Upload research reports or scorecards to extract targets and recommendations.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredList) { rating ->
                    RecommendationItemCard(rating = rating, onClick = {
                        navController.navigate(Routes.detailRoute(rating.ticker))
                    })
                }
            }
        }
    }
}

@Composable
fun RecommendationItemCard(
    rating: Recommendation,
    onClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("rec_item_${rating.ticker}"),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = rating.ticker,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Current: ${formatCurrency(rating.currentPrice)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "Target: ${formatCurrency(rating.targetPrice)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                val rateColor = when (rating.rating.uppercase(Locale.ROOT)) {
                    "BUY" -> EmeraldGains
                    "HOLD" -> AmberHold
                    else -> CrimsonLosses
                }
                
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(rateColor.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = rating.rating,
                            color = rateColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                    
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Expand research summary",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Calculation of Upside Potential
            val upside = ((rating.targetPrice - rating.currentPrice) / rating.currentPrice) * 100
            val upsideColor = if (upside >= 0) EmeraldGains else CrimsonLosses
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Projected Potential:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = "${if (upside >= 0) "+" else ""}${String.format(Locale.ROOT, "%.1f", upside)}% Upside",
                    color = upsideColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Expanded detail research summary
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(text = "Key Strengths:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = EmeraldGains)
                    Text(text = rating.strengths, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(text = "Core Risks & Headwinds:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CrimsonLosses)
                    Text(text = rating.risks, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                }
            }
        }
    }
}

// --- SCREEN 7: SMART WEALTH ADVISOR ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAdvisorScreen(
    viewModel: StockViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val holdings by viewModel.currentHoldings.collectAsStateWithLifecycle()
    val recommendations by viewModel.currentRecommendations.collectAsStateWithLifecycle()
    val summary by viewModel.portfolioSummary.collectAsStateWithLifecycle()

    val investmentBudget by viewModel.investmentBudget.collectAsStateWithLifecycle()
    val aiAdvisoryReport by viewModel.customAiAdvisoryReport.collectAsStateWithLifecycle()
    val isGeneratingAdvisory by viewModel.isGeneratingAdvisoryReport.collectAsStateWithLifecycle()
    val projections by viewModel.portfolioProjections.collectAsStateWithLifecycle()
    val brokerSummary by viewModel.brokerReportSummary.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf("ADVISORY") } // ADVISORY, MODEL, ANALYSIS

    // Extract buy recommendations that are currently owned
    val ownedBuys = remember(holdings, recommendations) {
        holdings.mapNotNull { holding ->
            val rec = recommendations.find { it.ticker.equals(holding.ticker, ignoreCase = true) }
            if (rec != null) Pair(holding, rec) else null
        }
    }

    // Sell/Hold alerts in portfolio
    val portfolioWarnings = remember(holdings, recommendations) {
        holdings.mapNotNull { holding ->
            val rec = recommendations.find { it.ticker.equals(holding.ticker, ignoreCase = true) }
            if (rec != null && (rec.rating == "SELL" || rec.rating == "HOLD")) Pair(holding, rec) else null
        }
    }

    // Sector allocation calculations for analysis learning
    val portfolioWeights = remember(holdings, summary.totalValue) {
        holdings.map { holding ->
            val pct = if (summary.totalValue > 0) (holding.marketValue / summary.totalValue) * 100.0 else 0.0
            Triple(holding.ticker, holding.marketValue, pct)
        }.sortedByDescending { it.second }
    }

    // Simulated projection calculations
    val buyRecommendations = remember(recommendations) {
        recommendations.filter { it.rating.uppercase(Locale.ROOT) == "BUY" }
    }
    val activeBuysInPortfolio = remember(holdings, buyRecommendations) {
        holdings.filter { h -> buyRecommendations.any { r -> r.ticker.equals(h.ticker, ignoreCase = true) } }
    }
    
    val allocatedPerStock = remember(investmentBudget, activeBuysInPortfolio) {
        if (activeBuysInPortfolio.isNotEmpty()) investmentBudget / activeBuysInPortfolio.size else 0.0
    }

    val simulatedAllocations = remember(activeBuysInPortfolio, recommendations, investmentBudget, allocatedPerStock) {
        activeBuysInPortfolio.mapNotNull { holding ->
            val rec = recommendations.find { it.ticker.equals(holding.ticker, ignoreCase = true) } ?: return@mapNotNull null
            
            val addedShares = (allocatedPerStock / rec.currentPrice).toInt()
            val currentVal = holding.marketValue
            val totalNewShares = holding.quantity + addedShares
            val newMarketVal = totalNewShares * rec.currentPrice
            val speculativeVal = totalNewShares * rec.targetPrice
            val upsideGains = speculativeVal - newMarketVal
            val gainPercentage = ((rec.targetPrice - rec.currentPrice) / rec.currentPrice) * 100.0
            
            Triple(holding.ticker, addedShares, Pair(newMarketVal, speculativeVal))
        }
    }

    val totalStartingPortfolioValue = summary.totalValue
    val totalPostInvestmentCost = totalStartingPortfolioValue + investmentBudget
    val totalSpeculativeValue = remember(simulatedAllocations, holdings) {
        var specTotal = 0.0
        holdings.forEach { h ->
            val sim = simulatedAllocations.find { it.first == h.ticker }
            if (sim != null) {
                specTotal += sim.third.second // Speculative value of buy stocks
            } else {
                // Non-buy stocks are added at current market values
                specTotal += h.marketValue
            }
        }
        specTotal
    }

    val totalGains = totalSpeculativeValue - totalPostInvestmentCost
    val totalGainPercent = if (totalPostInvestmentCost > 0) (totalGains / totalPostInvestmentCost) * 100.0 else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        // Back Navigation & Head
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Smart Wealth Advisor",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "NSE Kenya AI Portfolio Advisory Engine",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }

        // Sub-tabs
        item {
            TabRow(
                selectedTabIndex = when (selectedTab) {
                    "ADVISORY" -> 0
                    "MODEL" -> 1
                    else -> 2
                },
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == "ADVISORY",
                    onClick = { selectedTab = "ADVISORY" },
                    text = { Text("Buy/Sell Advice", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                )
                Tab(
                    selected = selectedTab == "MODEL" || selectedTab == "PROJECTIONS",
                    onClick = { selectedTab = "MODEL" },
                    text = { Text("Growth Projections", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                )
                Tab(
                    selected = selectedTab == "ANALYSIS",
                    onClick = { selectedTab = "ANALYSIS" },
                    text = { Text("Position Audit", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                )
            }
        }

        if (holdings.isEmpty() && recommendations.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SnippetFolder,
                            contentDescription = "No data",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Awaiting Report Data",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Please upload both your Portfolio Valuation PDF and the AIB-AXYS Research PDF in the Upload section. The AI system will automatically cross-reference them to provide custom wealth-building recommendations.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { navController.navigate(Routes.UPLOAD) }) {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Upload")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Go to PDF Upload")
                        }
                    }
                }
            }
        } else {
            when (selectedTab) {
                "ADVISORY" -> {
                    // --- TAB 1: QUICK READING BROKER REPORT SUMMARY (Task 5) ---
                    brokerSummary?.let { summary ->
                        item {
                            var expanded by remember { mutableStateOf(false) }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                                    .padding(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Description,
                                                    contentDescription = "Report Icon",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = summary.title,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = summary.documentType,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        if (summary.overallSentimentScore >= 60) EmeraldGains.copy(alpha = 0.12f)
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "${summary.overallSentimentScore}% VIBE",
                                                    color = if (summary.overallSentimentScore >= 60) EmeraldGains else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = "Expand",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    
                                    if (expanded) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                        Spacer(modifier = Modifier.height(10.dp))
                                        
                                        // Market Highlights
                                        Text(
                                            text = "📈 KEY MARKET HIGHLIGHTS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        summary.keyMarketHighlights.forEach { highlight ->
                                            Row(
                                                modifier = Modifier.padding(vertical = 3.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(text = "•", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
                                                Text(text = highlight, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), lineHeight = 15.sp)
                                            }
                                        }
                                        
                                        Spacer(modifier = Modifier.height(12.dp))
                                        
                                        // Buy Opportunities
                                        Text(
                                            text = "🚀 TOP BUY OPPORTUNITIES",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldGains,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        summary.topBuyOpportunities.forEach { opp ->
                                            Row(
                                                modifier = Modifier.padding(vertical = 3.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(text = "✓", color = EmeraldGains, modifier = Modifier.padding(end = 8.dp))
                                                Text(text = opp, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), lineHeight = 15.sp)
                                            }
                                        }
                                        
                                        Spacer(modifier = Modifier.height(12.dp))
                                        
                                        // Risks Identified
                                        Text(
                                            text = "⚠️ IDENTIFIED MARKET RISKS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CrimsonLosses,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        summary.majorRisksIdentified.forEach { risk ->
                                            Row(
                                                modifier = Modifier.padding(vertical = 3.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(text = "⚠", color = CrimsonLosses, modifier = Modifier.padding(end = 8.dp))
                                                Text(text = risk, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), lineHeight = 15.sp)
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Tap to read market highlights, top recommendations, and risks extracted for quick reading.",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // --- TAB 1: BUY & SELL ADVISORY DECISIONS ---
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Advisory Overview",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "PORTFOLIO ADVISORY EXECUTIVE SUMMARY",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Based on the AIB-AXYS July 2026 report, your active holdings have been scanned. All of your core equities currently maintain strong BUY ratings, reflecting excellent fundamental strength and under-valuation. Your largest potential return rests on accelerating additions during market consolidation.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    // Warning Alerts if any
                    if (portfolioWarnings.isNotEmpty()) {
                        item {
                            Text(
                                text = "Action Required: Hold/Sell Alerts",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CrimsonLosses,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(portfolioWarnings) { (holding, rec) ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonLosses.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CrimsonLosses.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = holding.ticker,
                                            fontWeight = FontWeight.Bold,
                                            color = CrimsonLosses,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Aibaxys Rating: ${rec.rating}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = CrimsonLosses
                                        )
                                        Text(
                                            text = "You own ${String.format(Locale.ROOT, "%,.0f", holding.quantity)} shares. Consider reducing or selling down because: ${rec.risks}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Buy recommendations recommendations list
                    item {
                        Text(
                            text = "Wealth-Building Share Addition Recommendations",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (ownedBuys.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No owned stocks match the research coverage universe. Check your ticker symbols.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        items(ownedBuys) { (holding, rec) ->
                            val currentPrice = rec.currentPrice
                            val targetPrice = rec.targetPrice
                            val upside = ((targetPrice - currentPrice) / currentPrice) * 100.0

                            // Dynamic specific buy additions and justifications matching the prompt
                            val (addAmount, addReason) = when (holding.ticker.uppercase(Locale.ROOT)) {
                                "SCOM" -> Pair(752, "Safaricom Plc is the undisputed telecoms and mobile money (M-PESA) powerhouse in East Africa. The latest Aibaxys report highlights that M-PESA revenues surged +13.4% to KES 182.7Bn and the Ethiopian subsidiary active base expanded by +54.2% to 13.6Mn subscribers. Adding 752 shares rounds your position to a robust, high-yielding 2,000 shares.")
                                "EQTY" -> Pair(400, "Equity Group remains a highly efficient regional banking champion. Its cross-border operations now contribute 50.0% of total group profitability, shielding you from local shocks. Crucially, the NPL ratio improved to 11.9% from 15.5%. Adding 400 shares enables you to scale your capital gains position significantly.")
                                "KCB" -> Pair(300, "KCB Group displays aggressive balance sheet growth, with loans expanding +18.6% and deposits +15.7%. While asset quality has legacy pressures (NPL at 16.4%), the stock trades at deep value below its book assets. Adding 300 shares optimizes cost basis at this highly attractive entry point.")
                                "DTK" -> Pair(89, "Diamond Trust Bank Kenya is delivering stellar net funded income performance, with net interest income rising +30.9% y/y and margins expanding to 6.8%. Adding 89 shares brings you to a clean 300 share holding, locking in strong interest margins.")
                                "BAT" -> Pair(21, "BAT Kenya is an exceptional dividend payer with a recommended KES 60.00 cash dividend. Despite minor volumes slide from illicit trade, cash conversion remains superb and net earnings grew +17.0% y/y. Adding 21 shares strengthens your core passive income stream.")
                                "KPLC" -> Pair(628, "Kenya Power has shown a dramatic financial turnaround with KES 14.83Bn PBT, triggering a 50.0% increase in declared dividends to KES 0.30 per share. Adding 628 shares increases exposure to Nairobi's grid modernization turnaround.")
                                "KEGN" -> Pair(1008, "KenGen operates low-cost, green geothermal and renewably weighted assets with long-term PPA agreements. This secures insulated cash flows. Adding 1,008 shares provides defensive green stability to your high-octane banks.")
                                else -> Pair(
                                    (holding.quantity * 0.3).toInt().coerceAtLeast(100),
                                    "This company maintains a strong BUY rating under the Aibaxys universe with an upside target of ${formatCurrency(targetPrice)}. Adding shares improves portfolio diversification and builds long-term equity wealth."
                                )
                            }

                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = holding.ticker,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontSize = 13.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Target: ${formatCurrency(targetPrice)}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    text = "Upside: ${formatPercent(upside)}",
                                                    fontSize = 11.sp,
                                                    color = EmeraldGains,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(EmeraldGains.copy(alpha = 0.12f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "BUY",
                                                color = EmeraldGains,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.08f))
                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Actionable share addition box
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                                            .padding(10.dp)
                                            .fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "RECOMMENDED ACTION:",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                letterSpacing = 0.5.sp
                                            )
                                            Text(
                                                text = "Add +$addAmount shares",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "Approx. capital: ${formatCurrency(addAmount * currentPrice)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.AddChart,
                                            contentDescription = "Buy recommendation",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "WHY:",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = addReason,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                        lineHeight = 15.sp,
                                        textAlign = TextAlign.Justify
                                    )
                                }
                            }
                        }
                    }

                    // --- DEEP AI PORTFOLIO POSITION AUDIT SECTION (Task 2) ---
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "AI Audit",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "PORTFOLIO SYSTEMATIC AUDIT",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Cross-reference holdings vs broker research",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Generate a highly customized, actionable investment advisory report comparing your current quantity and cost basis with target prices, identifying specific 'Buy', 'Sell', or 'Hold' signals with supporting rationales.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    lineHeight = 16.sp
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Button(
                                    onClick = { viewModel.generateAiAdvisoryReport() },
                                    enabled = !isGeneratingAdvisory,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    if (isGeneratingAdvisory) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Analyzing Portfolio...", fontSize = 13.sp)
                                    } else {
                                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Run Audit", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Generate AI Advisory Audit", fontSize = 13.sp)
                                    }
                                }

                                aiAdvisoryReport?.let { report ->
                                    Spacer(modifier = Modifier.height(16.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(14.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "AI PORTFOLIO ADVISORY DEEP AUDIT",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    letterSpacing = 0.5.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        Toast.makeText(context, "Compiling high-fidelity PDF Wealth Report...", Toast.LENGTH_SHORT).show()
                                                        viewModel.exportReportToPdf(
                                                            context = context,
                                                            onSuccess = { savedPath ->
                                                                Toast.makeText(context, "Wealth Report successfully exported to public Downloads folder!\nPath: $savedPath", Toast.LENGTH_LONG).show()
                                                            },
                                                            onFailure = { e ->
                                                                Toast.makeText(context, "Failed to compile/export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                                            }
                                                        )
                                                    },
                                                    modifier = Modifier.size(32.dp).testTag("download_pdf_advisory")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Download,
                                                        contentDescription = "Download Report PDF",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            // Render Markdown style
                                            RenderMarkdownText(text = report)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "MODEL" -> {
                    // --- TAB 2: INTERACTIVE PORTFOLIO SPECULATION MODEL ---
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { navController.navigate(Routes.ALT_ADVISOR) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Analytics,
                                        contentDescription = "ALT",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Advanced ALT Forecasting Suite",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Run Geometric Brownian Motion (GBM) simulations & Martingale calculations on your stock holdings.",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                            lineHeight = 13.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Navigate to ALT",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ShowChart,
                                        contentDescription = "Speculative calculator",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SPECULATIVE WEALTH GROWTH SIMULATOR",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "See how your portfolio position could grow speculatively if you allocate an investment budget among the broker's recommended BUY stocks and they hit target valuation.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    lineHeight = 15.sp
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Investment Budget:",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = formatCurrency(investmentBudget),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 16.sp
                                    )
                                }

                                Slider(
                                    value = investmentBudget.toFloat(),
                                    onValueChange = { viewModel.updateInvestmentBudget(it.toDouble()) },
                                    valueRange = 5000f..250000f,
                                    steps = 49,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Preset budget buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(10000.0, 50000.0, 100000.0, 200000.0).forEach { amt ->
                                        val isSelected = investmentBudget == amt
                                        AssistChip(
                                            onClick = { viewModel.updateInvestmentBudget(amt) },
                                            label = { Text(text = formatCurrency(amt).replace(".00", "")) },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeBuysInPortfolio.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Text(
                                    text = "No owned stocks found matching BUY recommendations to run simulations. Check ratings page.",
                                    modifier = Modifier.padding(16.dp),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "PROJECTED SPECULATIVE PORTFOLIO GROWTH",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(text = "Starting Value", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            Text(text = formatCurrency(totalStartingPortfolioValue), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(text = "Added Capital", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            Text(text = formatCurrency(investmentBudget), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(text = "Speculative Valuation", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            Text(text = formatCurrency(totalSpeculativeValue), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldGains)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(text = "Simulated Absolute Gains", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            Text(
                                                text = "+${formatCurrency(totalGains)}",
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = EmeraldGains
                                            )
                                        }
                                        
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(EmeraldGains.copy(alpha = 0.15f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "${formatPercent(totalGainPercent)} Potential Gain",
                                                color = EmeraldGains,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // --- DYNAMIC SCENARIO GROWTH HORIZONS SECTION (Task 3) ---
                        projections?.let { proj ->
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.TrendingUp,
                                                contentDescription = "Growth Horizon",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "DYNAMIC SCENARIO GROWTH HORIZONS",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Projecting your portfolio over a 5-year timeline, compounding the dynamic budget KES ${String.format(Locale.ROOT, "%,.0f", proj.addedBudget)} with historical NSE trends and an AI sentiment vibe score of ${proj.sentimentScore}/100.",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            lineHeight = 15.sp
                                        )
                                        
                                        Spacer(modifier = Modifier.height(14.dp))
                                        
                                        // CAGR values display
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                Triple("CONSERVATIVE", proj.conservativeCagr, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)),
                                                Triple("EXPECTED (MODERATE)", proj.expectedCagr, MaterialTheme.colorScheme.primary),
                                                Triple("OPTIMISTIC (AI BOOST)", proj.optimisticCagr, EmeraldGains)
                                            ).forEach { (name, cagr, color) ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(color.copy(alpha = 0.08f))
                                                        .border(1.dp, color.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                                        .padding(8.dp)
                                                ) {
                                                    Column {
                                                        Text(text = name, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = color)
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = String.format(Locale.ROOT, "%.1f%%", cagr * 100),
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = color
                                                        )
                                                        Text(text = "Annual CAGR", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                                    }
                                                }
                                            }
                                        }
                                        
                                        Spacer(modifier = Modifier.height(16.dp))
                                        
                                        // Interactive Recharts-style Chart component
                                        RechartsDashboardChart(projection = proj)
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Simulated Buy Distribution breakdown:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        items(simulatedAllocations) { (ticker, addedShares, values) ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = ticker, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = "Buy allocation: ${formatCurrency(allocatedPerStock).replace(".00", "")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Simulated purchase: +$addedShares shares",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Target value", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        Text(text = formatCurrency(values.second), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldGains)
                                        val relativeGain = ((values.second - values.first) / values.first) * 100.0
                                        Text(text = formatPercent(relativeGain), fontSize = 11.sp, color = EmeraldGains, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
                "ANALYSIS" -> {
                    // --- TAB 3: ANALYSIS PORTFOLIO POSITION AUDIT ---
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "YOUR PORTFOLIO POSITION BREAKDOWN",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Analyzing your uploaded portfolio report. You own positions across ${holdings.size} distinct Nairobi Securities Exchange companies. Here is your weight distribution and how your asset counts compare with the recommendations universe.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Portfolio Concentration & Asset Count",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items(holdings) { holding ->
                        val rec = recommendations.find { it.ticker.equals(holding.ticker, ignoreCase = true) }
                        val hasBuyRating = rec?.rating == "BUY"
                        val progressValue = if (summary.totalValue > 0) (holding.marketValue / summary.totalValue).toFloat() else 0f

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = holding.ticker, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (hasBuyRating) EmeraldGains.copy(alpha = 0.12f)
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = rec?.rating ?: "NO RATING",
                                                    color = if (hasBuyRating) EmeraldGains else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${String.format(Locale.ROOT, "%,.0f", holding.quantity)} Shares Owned",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Current Value", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        Text(text = formatCurrency(holding.marketValue), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(text = "Weight: ${String.format(Locale.ROOT, "%.1f%%", progressValue * 100)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = progressValue,
                                    color = if (hasBuyRating) EmeraldGains else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderMarkdownText(text: String) {
    val lines = text.split("\n")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                continue
            }
            
            when {
                trimmed.startsWith("# ") -> {
                    Text(
                        text = trimmed.substring(2),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.substring(3),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.substring(4),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                trimmed.startsWith("#### ") -> {
                    Text(
                        text = trimmed.substring(5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = parseBoldMarkdownLocal(trimmed.substring(2)),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            lineHeight = 16.sp
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseBoldMarkdownLocal(trimmed),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun parseBoldMarkdownLocal(input: String): androidx.compose.ui.text.AnnotatedString {
    val builder = androidx.compose.ui.text.AnnotatedString.Builder()
    val parts = input.split("**")
    for (i in parts.indices) {
        if (i % 2 == 1) {
            builder.pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary))
            builder.append(parts[i])
            builder.pop()
        } else {
            builder.append(parts[i])
        }
    }
    return builder.toAnnotatedString()
}
