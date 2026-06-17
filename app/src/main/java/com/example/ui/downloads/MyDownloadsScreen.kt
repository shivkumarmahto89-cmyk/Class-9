package com.example.ui.downloads

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.DownloadEntity
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDownloadsScreen(
    viewModel: MainViewModel,
    onOpenPdf: (String, String) -> Unit
) {
    val context = LocalContext.current
    val downloads by viewModel.downloadsState.collectAsState()

    // Sorting & Searching inputs
    var textSearch by remember { mutableStateOf("") }
    var sortByDate by remember { mutableStateOf(true) } // true = Date, false = Subject Name

    // Filter Chip states
    val categories = listOf("All", "Handwritten Notes", "Class Notes", "MCQs", "Important Questions", "Answers")
    val categoryTokens = listOf("ALL", "HANDWRITTEN_NOTES", "CLASS_NOTES", "MCQ", "IMPORTANT_QUESTIONS", "ANSWERS")
    var selectedCatIdx by remember { mutableIntStateOf(0) }

    // Filtering logic
    val filteredDownloads = remember(downloads, textSearch, selectedCatIdx, sortByDate) {
        downloads.filter { dl ->
            // Search match
            val matchesSearch = dl.title.lowercase().contains(textSearch.lowercase()) ||
                                dl.subjectName.lowercase().contains(textSearch.lowercase()) ||
                                dl.chapterName.lowercase().contains(textSearch.lowercase())
            
            // Category token match
            val token = categoryTokens[selectedCatIdx]
            val matchesCat = (token == "ALL") || (dl.type == token)

            matchesSearch && matchesCat
        }.sortedWith { dl1, dl2 ->
            if (sortByDate) {
                dl2.downloadDate.compareTo(dl1.downloadDate) // Latest first
            } else {
                dl1.subjectName.compareTo(dl2.subjectName) // Alphabetical subject order
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Saved Notes", fontWeight = FontWeight.Bold) },
                actions = {
                    // Sorting toggle button
                    IconButton(onClick = { sortByDate = !sortByDate }) {
                        Icon(
                            imageVector = if (sortByDate) Icons.Default.SortByAlpha else Icons.Default.CalendarToday,
                            contentDescription = if (sortByDate) "Sort alphabetically" else "Sort by date"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Local search input
            OutlinedTextField(
                value = textSearch,
                onValueChange = { textSearch = it },
                label = { Text("Search offline content...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("downloads_search_input")
            )

            // Category horizontally scrollable chips
            ScrollableTabRow(
                selectedTabIndex = selectedCatIdx,
                edgePadding = 12.dp,
                divider = {},
                indicator = {}
            ) {
                categories.forEachIndexed { idx, name ->
                    val selected = (idx == selectedCatIdx)
                    InputChip(
                        selected = selected,
                        onClick = { selectedCatIdx = idx },
                        label = { Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.padding(horizontal = 4.dp).testTag("download_category_chip_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredDownloads.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (downloads.isEmpty()) "No Offline Downloads Yet" else "No matches found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (downloads.isEmpty()) {
                                "CBSE PDFs downloaded from subject chapters will be preserved here for offline learning."
                            } else {
                                "Try adjusting your search keywords or filter category."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("downloads_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredDownloads, key = { it.id }) { dl ->
                        DownloadedItemCard(
                            download = dl,
                            onOpen = { onOpenPdf(dl.id, dl.title) },
                            onDelete = {
                                viewModel.deleteDownload(dl.id)
                                Toast.makeText(context, "Deleted from internal storage", Toast.LENGTH_SHORT).show()
                            },
                            onShare = {
                                // Standard platform share intent
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, dl.title)
                                    putExtra(Intent.EXTRA_TEXT, "Offline CBSE Class 9 Note: ${dl.title}\nPrepared by Class9 Free Study Hub.")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Study Note"))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadedItemCard(
    download: DownloadEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_card_${download.id}")
            .clickable { onOpen() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // PDF indicator
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = download.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${download.subjectName} • ${download.chapterName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action triggers: Delete, Share, Open
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_download_${download.id}")) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete PDF",
                        tint = MaterialTheme.colorScheme.error
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onShare, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }

                    Button(onClick = onOpen, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read")
                    }
                }
            }
        }
    }
}
