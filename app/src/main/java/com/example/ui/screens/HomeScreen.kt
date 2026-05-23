package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProductScan
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedGoal: String,
    historyScans: List<ProductScan>,
    isAnalyzing: Boolean,
    analysisError: String?,
    onGoalSelected: (String) -> Unit,
    onNavigateToScan: () -> Unit,
    onSubmitTextQuery: (String) -> Unit,
    onViewScanDetail: (ProductScan) -> Unit,
    onDeleteScan: (Int) -> Unit,
    onClearAllHistory: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val goals = listOf(
        GoalOption("weight loss", "Weight Loss", Icons.Default.DirectionsRun, "Limits lipids / sugars"),
        GoalOption("muscle gain", "Muscle Gain", Icons.Default.FitnessCenter, "Prioritizes high proteins"),
        GoalOption("diabetes control", "Diabetes", Icons.Default.Bloodtype, "Flags simple high sugars"),
        GoalOption("general health", "Well-being", Icons.Default.Favorite, "Balances general nutrition")
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            tint = FoodHealthy,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "NutriScan AI",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = OrganicPrimary
                        )
                    }
                },
                actions = {
                    if (historyScans.isNotEmpty()) {
                        IconButton(onClick = onClearAllHistory) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear History",
                                tint = OrganicTextMuted
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = OrganicBackground
                )
            )
        },
        containerColor = OrganicBackground
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("home_screen_scroll"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Personalization Target Goal Selection
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "My Nutrition Goal",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = OrganicPrimary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        goals.take(2).forEach { goal ->
                            GoalCard(
                                option = goal,
                                isSelected = selectedGoal == goal.key,
                                onClick = { onGoalSelected(goal.key) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        goals.takeLast(2).forEach { goal ->
                            GoalCard(
                                option = goal,
                                isSelected = selectedGoal == goal.key,
                                onClick = { onGoalSelected(goal.key) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section 2: Big Scan Button Card
            item {
                Card(
                    onClick = onNavigateToScan,
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .testTag("big_scan_now_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(PremiumGreenGradStart, PremiumGreenGradEnd)
                                )
                            )
                            .padding(24.dp)
                    ) {
                        // Background decoration curves inside card
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .background(Color.White.copy(alpha = 0.05f), CircleShape)
                                .align(Alignment.BottomEnd)
                                .offset(x = 30.dp, y = 30.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Badge(
                                    containerColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    Text("OCR & AI SCANNING", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Scan Food Product",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 26.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Capture ingredients label or barcode",
                                    color = PaleSage.copy(alpha = 0.9f),
                                    fontSize = 12.sp
                                )
                            }
                            
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(Color.White.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Scan icon",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Section 3: Text input query as a robust fallback lookup
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = OrganicSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            "Type Food Name Or Search",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = OrganicPrimary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search e.g. Oreo cookies, granola...", fontSize = 13.sp) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = OrganicPrimary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = OrganicPrimary
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchQuery.trim().isNotEmpty()) {
                                        onSubmitTextQuery(searchQuery)
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_text_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FoodHealthy,
                                unfocusedBorderColor = OrganicTextMuted.copy(alpha = 0.3f),
                                focusedContainerColor = OrganicBackground,
                                unfocusedContainerColor = OrganicBackground
                            )
                        )
                        if (searchQuery.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onSubmitTextQuery(searchQuery)
                                    focusManager.clearFocus()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OrganicSecondary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("submit_search_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Analyze", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Loader State while analyzing food product
            if (isAnalyzing) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = OrganicSurface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = FoodHealthy, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    "Analyzing nutritional profile...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = OrganicPrimary
                                )
                                Text(
                                    "Gemini AI extracting ingredients, and score...",
                                    fontSize = 11.sp,
                                    color = OrganicTextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Error display
            if (analysisError != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = FoodUnhealthyLight),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Error, contentDescription = "Error", tint = FoodUnhealthy)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                analysisError,
                                color = FoodUnhealthy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section 4: History log title & count
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Scan History",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = OrganicPrimary
                    )
                    Text(
                        "${historyScans.size} item(s)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OrganicTextMuted
                    )
                }
            }

            // History elements
            if (historyScans.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Empty History",
                            tint = OrganicTextMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No products scanned yet",
                            fontWeight = FontWeight.Bold,
                            color = OrganicTextDark.copy(alpha = 0.7f),
                            fontSize = 15.sp
                        )
                        Text(
                            "Tap 'Scan Food Product' or search above to verify foods immediately.",
                            color = OrganicTextMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp).padding(top = 4.dp)
                        )
                    }
                }
            } else {
                items(historyScans, key = { it.id }) { scan ->
                    HistoryItemCard(
                        scan = scan,
                        onViewDetail = { onViewScanDetail(scan) },
                        onDelete = { onDeleteScan(scan.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun GoalCard(
    option: GoalOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) OrganicPrimary else OrganicSurface
        ),
        modifier = modifier
            .height(72.dp)
            .testTag("goal_card_${option.key.replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        if (isSelected) Color.White.copy(alpha = 0.15f) else OrganicBackground,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else OrganicPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    option.label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (isSelected) Color.White else OrganicTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    option.desc,
                    fontSize = 9.sp,
                    color = if (isSelected) PaleSage.copy(alpha = 0.9f) else OrganicTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    scan: ProductScan,
    onViewDetail: () -> Unit,
    onDelete: () -> Unit
) {
    val scoreColor = when (scan.classification.lowercase()) {
        "healthy" -> FoodHealthy
        "moderate" -> FoodModerate
        else -> FoodUnhealthy
    }

    val scoreBgColor = when (scan.classification.lowercase()) {
        "healthy" -> FoodHealthyLight
        "moderate" -> FoodModerateLight
        else -> FoodUnhealthyLight
    }

    val formatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
    val dateStr = formatter.format(Date(scan.timestamp))

    Card(
        onClick = onViewDetail,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = OrganicSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${scan.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visual Health Score circle badge
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(scoreBgColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        scan.healthScore.toString(),
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = scoreColor,
                        lineHeight = 18.sp
                    )
                    Text(
                        "SCORE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                        color = scoreColor,
                        lineHeight = 7.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    scan.productName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = OrganicTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Badge(
                        containerColor = scoreBgColor,
                        contentColor = scoreColor
                    ) {
                        Text(scan.classification.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Goal: ${scan.userGoal}",
                        fontSize = 10.sp,
                        color = OrganicTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Text(
                    dateStr,
                    fontSize = 9.sp,
                    color = OrganicTextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = OrganicTextMuted.copy(alpha = 0.5f)
                )
            }
        }
    }
}

// Support Structures
data class GoalOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val desc: String
)
