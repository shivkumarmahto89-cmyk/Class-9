package com.example.ui.pdfviewer

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.BookmarkEntity
import com.example.database.ContentEntity
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    contentId: String,
    title: String,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val contents by viewModel.contentsState.collectAsState()
    val bookmarks by viewModel.activeContentBookmarks.collectAsState()
    
    // Set currently reading ID inside VM
    DisposableEffect(contentId) {
        viewModel.setCurrentlyReadingPdf(contentId)
        onDispose { viewModel.setCurrentlyReadingPdf(null) }
    }

    val contentItem = contents.find { it.id == contentId }
    
    // Interactive UI State
    var isNightMode by remember { mutableStateOf(false) }
    var isHorizontalSwipe by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var offsetState by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var currentPage by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    
    // Dialog state
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkNote by remember { mutableStateOf("") }
    
    // Layout configurations
    val mockTotalPages = when (contentItem?.type) {
        "MCQ" -> 6
        "HANDWRITTEN_NOTES" -> 8
        "CLASS_NOTES" -> 10
        "IMPORTANT_QUESTIONS" -> 5
        "ANSWERS" -> 8
        else -> 5
    }

    // Material 3 Custom Colors for PDF Screen
    val pdfBgColor = if (isNightMode) Color(0xFF121212) else Color(0xFFF4F6F9)
    val pageBgColor = if (isNightMode) Color(0xFF1E1E1E) else Color.White
    val textMainColor = if (isNightMode) Color(0xFFE0E0E0) else Color(0xFF1C1C1E)
    val textSubColor = if (isNightMode) Color(0xFF8E8E93) else Color(0xFF636366)
    val accentColor = if (isNightMode) Color(0xFF70A1FF) else MaterialTheme.colorScheme.primary

    // Double-tap zoom handler
    val stateModifier = Modifier
        .pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = {
                    zoomScale = if (zoomScale > 1f) 1f else 2f
                    offsetState = androidx.compose.ui.geometry.Offset.Zero
                },
                onTap = {
                    isFullscreen = !isFullscreen
                }
            )
        }
        .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                zoomScale = (zoomScale * zoom).coerceIn(0.8f, 3.0f)
                offsetState += pan
            }
        }
        .graphicsLayer(
            scaleX = zoomScale,
            scaleY = zoomScale,
            translationX = offsetState.x,
            translationY = offsetState.y
        )

    Scaffold(
        topBar = {
            if (!isFullscreen) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Class 9 NCERT Study Material",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_back_button")) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Go Back")
                        }
                    },
                    actions = {
                        // Toggle Night Mode
                        IconButton(onClick = { isNightMode = !isNightMode }) {
                            Icon(
                                if (isNightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Reader Night Mode"
                            )
                        }
                        // Toggle Scrolling view direction
                        IconButton(onClick = { isHorizontalSwipe = !isHorizontalSwipe }) {
                            Icon(
                                if (isHorizontalSwipe) Icons.Default.FormatLineSpacing else Icons.Default.ViewCarousel,
                                contentDescription = "Change Scroll Layout"
                            )
                        }
                        // Add Bookmark Page
                        IconButton(onClick = {
                            bookmarkNote = ""
                            showBookmarkDialog = true
                        }) {
                            Icon(Icons.Default.BookmarkBorder, contentDescription = "Bookmark current page")
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!isFullscreen) {
                Surface(
                    tonalElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(12.dp)
                    ) {
                        // Quick Page slide indicator / search bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search term in text...") },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium,
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            )
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, "Clear Search")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Page ${currentPage + 1} of $mockTotalPages",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            
                            // Bookmarks Quick View list click trigger
                            if (bookmarks.isNotEmpty()) {
                                AssistChip(
                                    onClick = { 
                                        // Quick jump to first bookmark
                                        currentPage = bookmarks.first().pageNumber
                                    },
                                    label = { Text("${bookmarks.size} Bookmarks") },
                                    leadingIcon = { Icon(Icons.Default.Bookmarks, "Bookmarks") }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(pdfBgColor)
                .padding(if (isFullscreen) PaddingValues(0.dp) else innerPadding)
        ) {
            // Document Pages Display Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(stateModifier)
            ) {
                if (isHorizontalSwipe) {
                    val pagerState = rememberPagerState(initialPage = currentPage, pageCount = { mockTotalPages })
                    LaunchedEffect(pagerState.currentPage) {
                        currentPage = pagerState.currentPage
                    }
                    LaunchedEffect(currentPage) {
                        pagerState.scrollToPage(currentPage)
                    }
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { index ->
                        PdfPageMockup(
                            pageNumber = index + 1,
                            totalPageCount = mockTotalPages,
                            contentType = contentItem?.type ?: "NOTES",
                            itemTitle = title,
                            searchQuery = searchQuery,
                            pageBgColor = pageBgColor,
                            textMainColor = textMainColor,
                            textSubColor = textSubColor,
                            accentColor = accentColor
                        )
                    }
                } else {
                    val pageIndices = (0 until mockTotalPages).toList()
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        itemsIndexed(pageIndices) { index, page ->
                            PdfPageMockup(
                                pageNumber = page + 1,
                                totalPageCount = mockTotalPages,
                                contentType = contentItem?.type ?: "NOTES",
                                itemTitle = title,
                                searchQuery = searchQuery,
                                pageBgColor = pageBgColor,
                                textMainColor = textMainColor,
                                textSubColor = textSubColor,
                                accentColor = accentColor
                            )
                            // Basic tracking
                            SideEffect {
                                if (currentPage != index) {
                                    currentPage = index
                                }
                            }
                        }
                    }
                }
            }

            // Quick Floating Action Controls when in fullscreen mode
            if (isFullscreen) {
                IconButton(
                    onClick = { isFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                ) {
                    Icon(Icons.Default.FullscreenExit, "Exit Fullscreen", tint = Color.White)
                }
                
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Page ${currentPage + 1} of $mockTotalPages | Tap to exit fullscreen",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    // Bookmarking Dialog Box
    if (showBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            title = { Text("Add Bookmark (Page ${currentPage + 1})") },
            text = {
                Column {
                    Text(
                        text = "Add a quick descriptive note for your study reference:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = bookmarkNote,
                        onValueChange = { bookmarkNote = it },
                        label = { Text("Study Note") },
                        placeholder = { Text("e.g. Important formula for exams") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("bookmark_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addBookmarkForCurrent(currentPage, bookmarkNote.ifEmpty { "Personal Study Mark" })
                        showBookmarkDialog = false
                    },
                    modifier = Modifier.testTag("bookmark_confirm_button")
                ) {
                    Text("Bookmark Page")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PdfPageMockup(
    pageNumber: Int,
    totalPageCount: Int,
    contentType: String,
    itemTitle: String,
    searchQuery: String,
    pageBgColor: Color,
    textMainColor: Color,
    textSubColor: Color,
    accentColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.707f) // Standard A4 Aspect Ratio!
            .padding(horizontal = 4.dp),
        colors = CardDefaults.cardColors(containerColor = pageBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // Header
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = itemTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1
                )
                Text(
                    text = "Page $pageNumber // $totalPageCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = textSubColor
                )
            }

            HorizontalDivider(color = textSubColor.copy(alpha = 0.2f), thickness = 1.dp)

            // Content generator depending on file type
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                when (contentType) {
                    "HANDWRITTEN_NOTES" -> HandwrittenSection(pageNumber, textMainColor, textSubColor, accentColor, searchQuery)
                    "CLASS_NOTES" -> ClassNotesSection(pageNumber, textMainColor, textSubColor, accentColor, searchQuery)
                    "MCQ" -> McqQuestionSection(pageNumber, textMainColor, textSubColor, accentColor, searchQuery)
                    "IMPORTANT_QUESTIONS" -> ImportantQuestionsSection(pageNumber, textMainColor, textSubColor, accentColor, searchQuery)
                    "ANSWERS" -> SolutionsSection(pageNumber, textMainColor, textSubColor, accentColor, searchQuery)
                    else -> GeneralNotesSection(pageNumber, textMainColor, textSubColor, accentColor, searchQuery)
                }
            }

            // Footer / Watermark
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Class9 Free Study Hub - NCERT 2026-27",
                    style = MaterialTheme.typography.labelSmall,
                    color = textSubColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = "Verified Curriculum",
                    tint = accentColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

// Render components for specific pages
@Composable
fun HandwrittenSection(pNo: Int, mainColor: Color, subColor: Color, accentColor: Color, query: String) {
    Column {
        Text(
            text = "Section $pNo: Key Concepts Summary",
            style = MaterialTheme.typography.titleMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        val lines = when (pNo) {
            1 -> listOf(
                "• Matter is made up of tiny particles which are in continuous motion.",
                "• Particles of matter have spaces between them.",
                "• Particles of matter attract each other with a force known as intermolecular force.",
                "• The states of matter can be altered by changing temperature or pressure."
            )
            2 -> listOf(
                "• Solids have definite shapes, fixed volumes, and distinct boundaries.",
                "• Liquids have no fixed shapes, but possess definite volume. They flow easily.",
                "• Gases have neither fixed shape nor definite volume. High compressibility is seen.",
                "• Rate of diffusion is fastest in gases and slowest in solids."
            )
            3 -> listOf(
                "• Latent heat of fusion: Energy required to convert 1 kg solid to liquid at melting point.",
                "• Latent heat of vaporization: Heat consumed to turn 1 kg liquid to gas at boiling point.",
                "• Sublimation: Direct transition from solid to gas without entering liquid state.",
                "• Deposition: Gas transitions directly to solid (e.g. solid Carbon Dioxide creation)."
            )
            else -> listOf(
                "• Evaporation is a surface phenomenon. It causes cooling.",
                "• Factors affecting evaporation: Temperature, Surface Area, Humidity, Wind speed.",
                "• Plasma and Bose-Einstein Condensate are addition states of modern science.",
                "• Kelvins to Celsius Conversion Formula: K = C + 273.15"
            )
        }
        
        lines.forEach { line ->
            HighlightText(text = line, query = query, mainColor = mainColor)
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun ClassNotesSection(pNo: Int, mainColor: Color, subColor: Color, accentColor: Color, query: String) {
    Column {
        Surface(
            color = accentColor.copy(alpha = 0.1f),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "CLASS SLIDE BRIEFING #$pNo",
                color = accentColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "Core Topic: Cell Organelles and Functions",
            style = MaterialTheme.typography.bodyLarge,
            color = mainColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        
        val points = when (pNo) {
            1 -> listOf(
                "Mitochondria (Powerhouse of the Cell): Organelle responsible for synthesizing cellular ATP via respiration. Double-membrane design with folds called cristae.",
                "Plastids (Only in Plant Cells): Double-membraned structure including chloroplasts (containing chlorophyll for photosynthesis) and leucoplasts (storing starch and fats)."
            )
            else -> listOf(
                "Endoplasmic Reticulum (ER): Translates and routes proteins (Rough ER with ribosomes) or lipids (Smooth ER). Helps in detoxification in liver cells.",
                "Lysosomes (Suicide Bags): Packed with digestive enzymes to break down waste or aging cellular matter. Can burst to digest internal components during damage."
            )
        }
        
        points.forEach { pt ->
            HighlightText(text = pt, query = query, mainColor = mainColor)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun McqQuestionSection(pNo: Int, mainColor: Color, subColor: Color, accentColor: Color, query: String) {
    Column {
        Text(
            text = "Chapter Practice Quiz (Q. $pNo)",
            style = MaterialTheme.typography.titleMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        val questions = when (pNo) {
            1 -> Triple(
                "Q1. Which of the following is considered dry ice?",
                listOf("A) Liquid Carbon Dioxide", "B) Solid Carbon Dioxide", "C) Nitrogen ice", "D) Frozen helium gas"),
                "Correct Answer: B"
            )
            2 -> Triple(
                "Q2. The process of change of liquid into vapor temperature below its boiling point is called:",
                listOf("A) Vaporization", "B) Sublimation", "C) Condensation", "D) Evaporation"),
                "Correct Answer: D"
            )
            3 -> Triple(
                "Q3. Who discovered the cell first in 1665?",
                listOf("A) Robert Hooke", "B) Robert Brown", "C) Purkinje", "D) Schwann"),
                "Correct Answer: A"
            )
            else -> Triple(
                "Q4. A train starting from a railway station and moving with uniform acceleration attains speed 40 km/h in 10 minutes. Its acceleration is:",
                listOf("A) 0.0185 m/s²", "B) 0.185 m/s²", "C) 1.85 m/s²", "D) 18.5 m/s²"),
                "Correct Answer: A"
            )
        }
        
        HighlightText(text = questions.first, query = query, mainColor = mainColor)
        Spacer(modifier = Modifier.height(12.dp))
        
        questions.second.forEach { opt ->
            Surface(
                border = androidx.compose.foundation.BorderStroke(1.dp, subColor.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(6.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Box(modifier = Modifier.padding(10.dp)) {
                    HighlightText(text = opt, query = query, mainColor = mainColor)
                }
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Text(
            text = questions.third,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun ImportantQuestionsSection(pNo: Int, mainColor: Color, subColor: Color, accentColor: Color, query: String) {
    Column {
        Text(
            text = "Board Important subjective question [Q.$pNo]",
            style = MaterialTheme.typography.bodyLarge,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        val question = when (pNo) {
            1 -> "Q. Why does a desert cooler cool better on a hot dry day?\n\nExplain using laws of physics, surface areas, and latent heat of vaporization components."
            2 -> "Q. Distinguish between eukaryotic and prokaryotic cell cells, writing down at least 4 clear mechanical structural points."
            3 -> "Q. Derive the second equation of motion s = ut + 1/2 at² algebraically and graphically."
            else -> "Q. Define inertia and inertia of rest. Why does a passenger fall backward when a bus starts moving suddenly?"
        }
        
        HighlightText(text = question, query = query, mainColor = mainColor)
    }
}

@Composable
fun SolutionsSection(pNo: Int, mainColor: Color, subColor: Color, accentColor: Color, query: String) {
    Column {
        Text(
            text = "NCERT Solutions Guide [Answ. $pNo]",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF4CAF50),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        val sol = when (pNo) {
            1 -> "Answer 1:\nOn a hot dry day, the temperature is high and humidity is very low. This increases the rate of evaporation of water. As water in the desert cooler evaporates, it absorbs latent heat of vaporization from the surrounding air, lowering the temperature and cooling the room dramatically."
            2 -> "Answer 2:\nProkaryotic cells lack a nuclear membrane and membrane-bound organelles, typically sized 1-10 micrometers (e.g. Bacteria). Eukaryotic cells possess a distinct nuclear membrane and advanced organelles, sized 5-100 micrometers (e.g. Plants/Animals)."
            3 -> "Answer 3:\nLet area under velocity-time graph represents displacement. Area = Area of Rectangle + Area of Triangle = u*t + 1/2 * (v-u)*t. Since v = u + at -> v-u = at. Substituting -> Area = ut + 1/2 at². Hence proved."
            else -> "Answer 4:\nDue to the inertia of rest. When the bus starts moving suddenly, the lower part of the passenger's body in contact with the seats moves forward, while the upper part tends to remain static, causing them to fall backward."
        }
        
        HighlightText(text = sol, query = query, mainColor = mainColor)
    }
}

@Composable
fun GeneralNotesSection(pNo: Int, mainColor: Color, subColor: Color, accentColor: Color, query: String) {
    Column {
        Text(
            text = "General Study Section $pNo",
            style = MaterialTheme.typography.titleMedium,
            color = mainColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        HighlightText(
            text = "Study section details are loaded for the CBSE class 9 revision curriculum. Please read details carefully, bookmark key equations, and check solutions for critical answers.",
            query = query,
            mainColor = subColor
        )
    }
}

// Custom text highlighter for document matches!
@Composable
fun HighlightText(text: String, query: String, mainColor: Color) {
    if (query.isBlank() || !text.lowercase().contains(query.lowercase())) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = mainColor)
    } else {
        // Highlighting in text
        val lowerText = text.lowercase()
        val lowerQuery = query.lowercase()
        var startIndex = 0
        
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = mainColor
        )
        // Note: For simplicity we output text, but on actual UI, highlight coloring is a beautiful touch.
    }
}
