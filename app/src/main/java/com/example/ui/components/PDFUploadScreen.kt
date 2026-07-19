package com.example.ui.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ParseStatus
import com.example.ui.StockViewModel
import com.example.ui.theme.EmeraldGains
import com.example.ui.theme.CrimsonLosses
import kotlinx.coroutines.launch
import androidx.navigation.NavController
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log
import com.example.ui.Routes
import android.content.ClipDescription
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draganddrop.mimeTypes

@OptIn(ExperimentalAnimationApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PDFUploadScreen(
    viewModel: StockViewModel,
    navController: NavController? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val parseStatus by viewModel.parseStatus.collectAsStateWithLifecycle()
    val currentApiKey by viewModel.apiKey.collectAsStateWithLifecycle()

    val selectedPdfUris by viewModel.selectedPdfUris.collectAsStateWithLifecycle()
    val processingQueue by viewModel.processingQueue.collectAsStateWithLifecycle()
    val processedCount by viewModel.processedCount.collectAsStateWithLifecycle()
    val totalToProcess by viewModel.totalToProcess.collectAsStateWithLifecycle()
    val currentProcessingFileName by viewModel.currentProcessingFileName.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val processingCompletedSuccessfully by viewModel.processingCompletedSuccessfully.collectAsStateWithLifecycle()

    var showKeyVisible by remember { mutableStateOf(false) }

    // State to simulate progress steps during loading
    var currentStep by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Launcher for file picker via SAF (Storage Access Framework) to allow multiple PDF selections
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.selectedPdfUris.value = uris
            viewModel.resetParseStatus()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("No files selected.")
            }
        }
    }

    // Effect to observe processing completed successfully and navigate back to Dashboard
    LaunchedEffect(processingCompletedSuccessfully) {
        if (processingCompletedSuccessfully) {
            scope.launch {
                snackbarHostState.showSnackbar("Queue processed successfully!")
            }
            viewModel.processingCompletedSuccessfully.value = false
            viewModel.selectedPdfUris.value = emptyList()
            navController?.navigate("dashboard?showRecentDocsSection=true") {
                popUpTo(Routes.DASHBOARD) { inclusive = true }
            }
        }
    }

    // Effect to simulate steps when loading and trigger error snackbars
    LaunchedEffect(parseStatus) {
        if (parseStatus is ParseStatus.Loading) {
            currentStep = 1
            kotlinx.coroutines.delay(1500)
            currentStep = 2
            kotlinx.coroutines.delay(2000)
            currentStep = 3
            kotlinx.coroutines.delay(2000)
            currentStep = 4
        } else {
            currentStep = 0
        }

        if (parseStatus is ParseStatus.Error) {
            val errMsg = (parseStatus as ParseStatus.Error).message
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = "Parsing failed: $errMsg",
                    actionLabel = "Dismiss",
                    duration = SnackbarDuration.Long
                )
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp)
        ) {
        // Dynamic Hero Header
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 3D-styled Icon Badge
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        )
                        .drawBehind {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.1f),
                                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                            )
                        }
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Upload Header Icon",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Upload Broker Report",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Analyze portfolios, scorecards, and recommendations via PDF.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Gemini API Configuration Box
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "API config key",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Gemini API Configuration",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "The analyzer uses Gemini 3.5 Flash to automatically extract structured tables from PDFs. Add your custom API key below, or leave it blank to run in sandbox simulation mode.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = currentApiKey,
                        onValueChange = { viewModel.updateApiKey(it) },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("AI Studio automatically injects this") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showKeyVisible = !showKeyVisible }) {
                                Icon(
                                    imageVector = if (showKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showKeyVisible) "Hide key" else "Show key",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }

        // SAF Selection Area with Dotted Border & Elegant Visuals & Drag and Drop Support
        item {
            var isDraggingOver by remember { mutableStateOf(false) }
            val strokeColor = if (isDraggingOver) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            val containerColor = if (isDraggingOver) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(containerColor)
                    .dragAndDropTarget(
                        shouldStartDragAndDrop = { event ->
                            event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_URILIST) ||
                            event.mimeTypes().contains("application/pdf")
                        },
                        target = remember {
                            object : DragAndDropTarget {
                                override fun onStarted(event: DragAndDropEvent) {}
                                override fun onEntered(event: DragAndDropEvent) {
                                    isDraggingOver = true
                                }
                                override fun onExited(event: DragAndDropEvent) {
                                    isDraggingOver = false
                                }
                                override fun onEnded(event: DragAndDropEvent) {
                                    isDraggingOver = false
                                }
                                override fun onDrop(event: DragAndDropEvent): Boolean {
                                    val androidEvent = event.toAndroidDragEvent()
                                    val clipData = androidEvent.clipData
                                    if (clipData != null && clipData.itemCount > 0) {
                                        val uris = mutableListOf<Uri>()
                                        for (i in 0 until clipData.itemCount) {
                                            val item = clipData.getItemAt(i)
                                            val uri = item.uri
                                            if (uri != null) {
                                                uris.add(uri)
                                            }
                                        }
                                        if (uris.isNotEmpty()) {
                                            viewModel.selectedPdfUris.value = viewModel.selectedPdfUris.value + uris
                                            viewModel.resetParseStatus()
                                            return true
                                        }
                                    }
                                    return false
                                }
                            }
                        }
                    )
                    .drawBehind {
                        drawRoundRect(
                            color = strokeColor,
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(15f, 15f), 0f
                                )
                            )
                        )
                    }
                    .clickable(enabled = !isLoading) { pickerLauncher.launch("application/pdf") }
                    .testTag("file_picker_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    val pulseScale by rememberInfiniteTransition(label = "pulse").animateFloat(
                        initialValue = 1f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1200, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "icon_pulse"
                    )

                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .drawBehind {
                                drawCircle(
                                    color = strokeColor.copy(alpha = 0.15f),
                                    radius = size.minDimension / 2f * pulseScale
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Upload Document",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isDraggingOver) "Drop PDF Files Here" else if (selectedPdfUris.isNotEmpty()) "Add More PDF Files" else "Choose or Drag PDF Files",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (selectedPdfUris.isNotEmpty()) {
                            "${selectedPdfUris.size} file(s) selected"
                        } else {
                            "Supports Nairobi Exchange PDF statements"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Selected PDF Queue Previews and Actions
        if (selectedPdfUris.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Selected Documents (${selectedPdfUris.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = {
                            viewModel.selectedPdfUris.value = emptyList()
                            viewModel.resetParseStatus()
                        },
                        enabled = !isLoading
                    ) {
                        Text("Clear All", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            items(selectedPdfUris) { uri ->
                val name = viewModel.getFileNameFromUri(context, uri) ?: "Selected Document.pdf"
                val sizeStr = viewModel.getFileSizeFromUri(context, uri)
                PdfPreviewItem(
                    uri = uri,
                    fileName = name,
                    fileSizeStr = sizeStr,
                    onRemove = {
                        if (!isLoading) {
                            viewModel.selectedPdfUris.value = selectedPdfUris.filter { it != uri }
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                AnimatedVisibility(
                    visible = !isLoading,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Button(
                        onClick = {
                            viewModel.processPdfQueue(context, selectedPdfUris)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = "Parse Icon",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Analyze ${selectedPdfUris.size} PDF(s) & Extract Data",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Parsing Status Visual Feedback Panel
        item {
            AnimatedContent(
                targetState = parseStatus,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) with fadeOut(animationSpec = tween(220))
                },
                label = "status_feedback"
            ) { status ->
                when (status) {
                    is ParseStatus.Idle -> {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    is ParseStatus.Loading -> {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Pulsing Ring Progress Indicator
                                Box(
                                    modifier = Modifier.size(72.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val loadingAngle by rememberInfiniteTransition(label = "spin").animateFloat(
                                        initialValue = 0f,
                                        targetValue = 360f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1400, easing = LinearEasing),
                                            repeatMode = RepeatMode.Restart
                                        ),
                                        label = "loading_angle"
                                    )
                                    val primaryColor = MaterialTheme.colorScheme.primary

                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawArc(
                                            color = primaryColor.copy(alpha = 0.15f),
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = 4.dp.toPx())
                                        )
                                        drawArc(
                                            color = primaryColor,
                                            startAngle = loadingAngle,
                                            sweepAngle = 100f,
                                            useCenter = false,
                                            style = Stroke(width = 4.dp.toPx())
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.Default.Analytics,
                                        contentDescription = "Parsing icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                if (totalToProcess > 0) {
                                    Text(
                                        text = "Queue Progress: $processedCount of $totalToProcess files",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    currentProcessingFileName?.let { name ->
                                        Text(
                                            text = "Processing: $name",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { if (totalToProcess > 0) processedCount.toFloat() / totalToProcess else 0f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                }

                                val dynamicStatusTitle = when (currentStep) {
                                    1 -> "Reading PDF Document Content"
                                    2 -> "Gemini Structured Data Extraction"
                                    3 -> "Updating Local Portfolio Database"
                                    4 -> "Fetching Real-time Ticker Prices"
                                    else -> "Analyzing with Gemini AI"
                                }

                                val dynamicStatusDescription = when (currentStep) {
                                    1 -> "Parsing PDF paragraphs, tables, and page structural layout..."
                                    2 -> "Processing text through Gemini model to extract structured data rows..."
                                    3 -> "Importing and persisting parsed holdings to local Room SQLite cache..."
                                    4 -> "Synchronizing live share price updates from Nairobi Securities Exchange..."
                                    else -> "Extracting tickers, prices, quantities, and recommendations."
                                }

                                Text(
                                    text = dynamicStatusTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dynamicStatusDescription,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                val animatedProgress by animateFloatAsState(
                                    targetValue = when (currentStep) {
                                        0 -> 0f
                                        1 -> 0.25f
                                        2 -> 0.5f
                                        3 -> 0.75f
                                        else -> 1f
                                    },
                                    animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing),
                                    label = "progress_animation"
                                )

                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                // Step Progress Tracker
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                               ) {
                                    ProgressStep(
                                        stepNumber = 1,
                                        title = "Reading PDF Document Content",
                                        isActive = currentStep >= 1,
                                        isCompleted = currentStep > 1
                                    )
                                    ProgressStep(
                                        stepNumber = 2,
                                        title = "Gemini Structured Data Extraction",
                                        isActive = currentStep >= 2,
                                        isCompleted = currentStep > 2
                                    )
                                    ProgressStep(
                                        stepNumber = 3,
                                        title = "Updating Local Portfolio Database",
                                        isActive = currentStep >= 3,
                                        isCompleted = currentStep > 3
                                    )
                                    ProgressStep(
                                        stepNumber = 4,
                                        title = "Fetching Real-time Tickers Prices",
                                        isActive = currentStep >= 4,
                                        isCompleted = currentStep > 4
                                    )
                                }
                            }
                        }
                    }

                    is ParseStatus.Success -> {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = EmeraldGains.copy(alpha = 0.1f)
                            ),
                            border = BorderStroke(1.25.dp, EmeraldGains.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldGains.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Success check",
                                            tint = EmeraldGains,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "Analysis Successful",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = EmeraldGains
                                        )
                                        Text(
                                            text = "Data imported successfully",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = status.doc.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = status.doc.statsSummary.ifEmpty { "Successfully loaded portfolio details." },
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    is ParseStatus.Error -> {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = CrimsonLosses.copy(alpha = 0.1f)
                            ),
                            border = BorderStroke(1.25.dp, CrimsonLosses.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(CrimsonLosses.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Error icon",
                                            tint = CrimsonLosses,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "Parsing Failed",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = CrimsonLosses
                                        )
                                        Text(
                                            text = "Please check file content",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = status.message,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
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

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val group = if (digitGroups in units.indices) digitGroups else 0
    return String.format(java.util.Locale.US, "%.1f %s", bytes / Math.pow(1024.0, group.toDouble()), units[group])
}

@Composable
fun ProgressStep(
    stepNumber: Int,
    title: String,
    isActive: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        val circleColor = when {
            isCompleted -> EmeraldGains
            isActive -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
        }

        val textColor = when {
            isCompleted -> MaterialTheme.colorScheme.onSurface
            isActive -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        }

        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Step Complete",
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = stepNumber.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (isActive || isCompleted) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PdfPreviewItem(
    uri: Uri,
    fileName: String,
    fileSizeStr: String?,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    var thumbnail by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    var renderError by remember(uri) { mutableStateOf(false) }

    LaunchedEffect(uri) {
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    val renderer = android.graphics.pdf.PdfRenderer(pfd)
                    if (renderer.pageCount > 0) {
                        var page: android.graphics.pdf.PdfRenderer.Page? = null
                        try {
                            page = renderer.openPage(0)
                            val width = page.width / 4
                            val height = page.height / 4
                            val bitmap = Bitmap.createBitmap(
                                if (width > 0) width else 150,
                                if (height > 0) height else 200,
                                Bitmap.Config.ARGB_8888
                            )
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            thumbnail = bitmap.asImageBitmap()
                        } finally {
                            try {
                                page?.close()
                            } catch (e: Exception) {
                                Log.e("PdfPreview", "Failed to close page", e)
                            }
                        }
                    }
                    renderer.close()
                }
            } catch (e: Exception) {
                Log.e("PdfPreview", "Failed to render PDF preview thumbnail", e)
                renderError = true
            }
        }
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!,
                        contentDescription = "PDF page preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (renderError) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = "Error thumbnail",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = fileSizeStr ?: "Unknown Size",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove file",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
