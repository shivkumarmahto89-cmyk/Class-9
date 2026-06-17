package com.example.ui.admin

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.ChapterEntity
import com.example.database.ContentEntity
import com.example.database.DownloadEntity
import com.example.database.SubjectEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    
    // Core flows state collection
    val subjects by viewModel.subjects.collectAsState()
    val contents by viewModel.contents.collectAsState()
    val downloads by viewModel.downloads.collectAsState()
    val isLoggedIn by viewModel.adminLoggedIn.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Screen Guard/Redirect when session not authorized
    if (!isLoggedIn) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().widthIn(max = 450.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        "Admin Access Restricted",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        "Please return to the student portal and tap the study hub logo 7 times to prompt authentication.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Return to Hub")
                    }
                }
            }
        }
        return
    }

    // Interactive expansion toggles for the 6 requested administrator cards
    var expandUploadCard by remember { mutableStateOf(true) }
    var expandSubjectsCard by remember { mutableStateOf(false) }
    var expandChaptersCard by remember { mutableStateOf(false) }
    var expandContentCard by remember { mutableStateOf(false) }
    var expandDownloadsCard by remember { mutableStateOf(false) }
    var expandSettingsCard by remember { mutableStateOf(false) }

    // --- State helpers for card-specific forms ---
    // 1. Upload Resource PDF
    var uploadTitle by remember { mutableStateOf("") }
    var uploadPath by remember { mutableStateOf("assets/pdfs/custom/") }
    var uploadTypeIdx by remember { mutableIntStateOf(0) }
    val uploadTypes = listOf("HANDWRITTEN_NOTES", "CLASS_NOTES", "MCQ", "IMPORTANT_QUESTIONS", "ANSWERS")
    val selectedSubjectId by viewModel.selectedSubjectId.collectAsState()
    val chaptersOfSelectSub by viewModel.chaptersForSelectedSubject.collectAsState()
    var selectedChapterId by remember { mutableStateOf("") }

    LaunchedEffect(subjects) {
        if (subjects.isNotEmpty() && selectedSubjectId.isBlank()) {
            viewModel.selectSubject(subjects.first().id)
        }
    }

    LaunchedEffect(chaptersOfSelectSub) {
        if (chaptersOfSelectSub.isNotEmpty()) {
            selectedChapterId = chaptersOfSelectSub.first().id
        } else {
            selectedChapterId = ""
        }
    }

    // 2. Manage Subjects
    var newSubjectId by remember { mutableStateOf("") }
    var newSubjectName by remember { mutableStateOf("") }
    var newSubjectBook by remember { mutableStateOf("") }
    var newSubjectIcon by remember { mutableStateOf("ic_subject_general") }

    // 3. Manage Chapters
    var selectSubjectForChapterId by remember { mutableStateOf("") }
    var newChapterName by remember { mutableStateOf("") }
    var newChapterIndex by remember { mutableStateOf("1") }

    LaunchedEffect(subjects) {
        if (subjects.isNotEmpty() && selectSubjectForChapterId.isBlank()) {
            selectSubjectForChapterId = subjects.first().id
        }
    }

    // 4. Content Manager Metadata Dialog
    var showEditDialog by remember { mutableStateOf(false) }
    var editParamId by remember { mutableStateOf("") }
    var editParamTitle by remember { mutableStateOf("") }
    var editParamTypeIdx by remember { mutableIntStateOf(0) }

    // 5. Passcode settings
    var oldPassInput by remember { mutableStateOf("") }
    var newPassInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Hub Panel", fontWeight = FontWeight.Black, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.setLoggedIn(false)
                        Toast.makeText(context, "Logged out of admin panel", Toast.LENGTH_SHORT).show()
                        onBack()
                    }) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header status
                item {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text("Welcome, Curriculum Administrator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "CBSE NCERT Class 9 database engine • Full Offline Sync active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Metric Indicators row (Visual representation of DB contents)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricsBox(
                            title = "Subjects",
                            value = subjects.size.toString(),
                            icon = Icons.Default.Book,
                            modifier = Modifier.weight(1f)
                        )
                        MetricsBox(
                            title = "Chapters",
                            value = (subjects.sumOf { it.chapterCount }).toString(),
                            icon = Icons.Default.Segment,
                            modifier = Modifier.weight(1f)
                        )
                        MetricsBox(
                            title = "PDFs",
                            value = contents.size.toString(),
                            icon = Icons.Default.PictureAsPdf,
                            modifier = Modifier.weight(1f)
                        )
                        MetricsBox(
                            title = "Offline Cache",
                            value = downloads.size.toString(),
                            icon = Icons.Default.CloudQueue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Error Notification bar if any
                if (errorMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(errorMessage!!, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                IconButton(onClick = { viewModel.clearErrorMessage() }) {
                                    Icon(Icons.Default.Close, "Dismiss error", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                // CARD 1: Upload PDF Card
                item {
                    AdminCard(
                        title = "Upload PDF",
                        icon = Icons.Default.CloudUpload,
                        isExpanded = expandUploadCard,
                        onExpandToggle = { expandUploadCard = !expandUploadCard }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Map an NCERT standard or handwritten PDF into offline student memory.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)

                            OutlinedTextField(
                                value = uploadTitle,
                                onValueChange = { uploadTitle = it },
                                label = { Text("PDF Document Title") },
                                placeholder = { Text("e.g. Chapter 1 Formula Sheets") },
                                leadingIcon = { Icon(Icons.Default.Title, null) },
                                modifier = Modifier.fillMaxWidth().testTag("admin_upload_title"),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = uploadPath,
                                onValueChange = { uploadPath = it },
                                label = { Text("Local Folder Path / URI") },
                                placeholder = { Text("e.g. assets/pdfs/science/custom1.pdf") },
                                leadingIcon = { Icon(Icons.Default.Folder, null) },
                                supportingText = { Text("Points to Android internal memory assets.", fontSize = 10.sp) },
                                modifier = Modifier.fillMaxWidth().testTag("admin_upload_path"),
                                singleLine = true
                            )

                            // Subject choice
                            Text("Select Target Subject:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            if (subjects.isEmpty()) {
                                LoadingOrEmptyWarning("No subjects found. Create subjects under Manage Subjects first.")
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    subjects.forEach { sub ->
                                        val isSelected = selectedSubjectId == sub.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.selectSubject(sub.id) },
                                            label = { Text(sub.name, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("admin_subject_chip_${sub.id}")
                                        )
                                    }
                                }
                            }

                            // Dynamic Chapter selection
                            Text("Select Target Chapter:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            if (chaptersOfSelectSub.isEmpty()) {
                                LoadingOrEmptyWarning("No chapters registered under this subject yet.")
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    chaptersOfSelectSub.forEach { ch ->
                                        val isSelected = selectedChapterId == ch.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedChapterId = ch.id },
                                            label = { Text(ch.name.take(16) + if (ch.name.length > 16) ".." else "", fontSize = 10.sp) },
                                            modifier = Modifier.testTag("admin_chapter_chip_${ch.id}")
                                        )
                                    }
                                }
                            }

                            // Content categorization type
                            Text("Classification Type:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uploadTypes.take(3).forEachIndexed { i, type ->
                                    FilterChip(
                                        selected = uploadTypeIdx == i,
                                        onClick = { uploadTypeIdx = i },
                                        label = { Text(type.replace("_", " "), fontSize = 10.sp) },
                                        modifier = Modifier.testTag("admin_type_chip_$i")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uploadTypes.drop(3).forEachIndexed { index, type ->
                                    val actualIdx = index + 3
                                    FilterChip(
                                        selected = uploadTypeIdx == actualIdx,
                                        onClick = { uploadTypeIdx = actualIdx },
                                        label = { Text(type.replace("_", " "), fontSize = 10.sp) },
                                        modifier = Modifier.testTag("admin_type_chip_$actualIdx")
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (uploadTitle.isBlank() || selectedSubjectId.isEmpty() || selectedChapterId.isEmpty()) {
                                        Toast.makeText(context, "Verify that title, subject, and chapter choices are present!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    viewModel.addPdf(
                                        subjectId = selectedSubjectId,
                                        chapterId = selectedChapterId,
                                        title = uploadTitle,
                                        pdfPath = uploadPath,
                                        type = uploadTypes[uploadTypeIdx]
                                    ) { isOk ->
                                        if (isOk) {
                                            uploadTitle = ""
                                            uploadPath = "assets/pdfs/custom/"
                                            Toast.makeText(context, "Study Resource Assigned offline!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_button")
                            ) {
                                Icon(Icons.Default.CloudUpload, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Publish Study Material PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // CARD 2: Manage Subjects Card
                item {
                    AdminCard(
                        title = "Manage Subjects",
                        icon = Icons.Default.CollectionsBookmark,
                        isExpanded = expandSubjectsCard,
                        onExpandToggle = { expandSubjectsCard = !expandSubjectsCard }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Current Registered Subjects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (subjects.isEmpty()) {
                                LoadingOrEmptyWarning("No subjects available yet inside local memory database.")
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    subjects.forEach { sub ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Class, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                                                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                                                    Text(sub.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                    Text("${sub.bookName} • ${sub.id}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        viewModel.deleteSubject(sub.id)
                                                        Toast.makeText(context, "Deleted subject ${sub.name}", Toast.LENGTH_SHORT).show()
                                                    }
                                                ) {
                                                    Icon(Icons.Default.DeleteForever, "Delete Subject", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("Register New CBSE Subject", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                            OutlinedTextField(
                                value = newSubjectId,
                                onValueChange = { newSubjectId = it },
                                label = { Text("Subject ID Filter String") },
                                placeholder = { Text("e.g. sub_sci_science") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = newSubjectName,
                                onValueChange = { newSubjectName = it },
                                label = { Text("Subject Name") },
                                placeholder = { Text("e.g. Social Science") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = newSubjectBook,
                                onValueChange = { newSubjectBook = it },
                                label = { Text("Official Book Title") },
                                placeholder = { Text("e.g. India and the Contemporary World") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    if (newSubjectId.isBlank() || newSubjectName.isBlank() || newSubjectBook.isBlank()) {
                                        Toast.makeText(context, "Fill in all fields to add a subject!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    viewModel.addSubject(
                                        id = newSubjectId,
                                        name = newSubjectName,
                                        bookName = newSubjectBook,
                                        iconName = newSubjectIcon
                                    ) { isOk ->
                                        if (isOk) {
                                            newSubjectId = ""
                                            newSubjectName = ""
                                            newSubjectBook = ""
                                            Toast.makeText(context, "Subject Registered Successfully!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PlaylistAdd, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Subject Entity")
                            }
                        }
                    }
                }

                // CARD 3: Manage Chapters Card
                item {
                    AdminCard(
                        title = "Manage Chapters",
                        icon = Icons.Default.EditCalendar,
                        isExpanded = expandChaptersCard,
                        onExpandToggle = { expandChaptersCard = !expandChaptersCard }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Filter by Parent Subject:", style = MaterialTheme.typography.labelMedium)
                            if (subjects.isEmpty()) {
                                LoadingOrEmptyWarning("Create subjects first before arranging syllabus chapters.")
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    subjects.forEach { s ->
                                        FilterChip(
                                            selected = selectSubjectForChapterId == s.id,
                                            onClick = { selectSubjectForChapterId = s.id },
                                            label = { Text(s.name, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }

                            Text("Existing Chapters inside Selected Subject", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (chaptersOfSelectSub.isEmpty()) {
                                LoadingOrEmptyWarning("No chapters registered under this subject yet.")
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    chaptersOfSelectSub.forEach { ch ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Segment, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(horizontal = 4.dp))
                                                Text(
                                                    text = ch.name,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        viewModel.deleteChapter(ch.id)
                                                        Toast.makeText(context, "Deleted chapter ${ch.name}", Toast.LENGTH_SHORT).show()
                                                    }
                                                ) {
                                                    Icon(Icons.Default.RemoveCircleOutline, "Delete Chapter", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("Register New Syllabus Chapter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                            OutlinedTextField(
                                value = newChapterName,
                                onValueChange = { newChapterName = it },
                                label = { Text("Chapter Title") },
                                placeholder = { Text("e.g. Chapter 5: Working of Institutions") },
                                modifier = Modifier.fillMaxWidth().testTag("admin_chapter_name_input"),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = newChapterIndex,
                                onValueChange = { newChapterIndex = it },
                                label = { Text("Syllabus Ordering Index") },
                                placeholder = { Text("e.g. 5") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    if (newChapterName.isBlank() || selectSubjectForChapterId.isBlank()) {
                                        Toast.makeText(context, "Provide name and subject to register!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val orderIdx = newChapterIndex.toIntOrNull() ?: 1
                                    viewModel.addChapter(
                                        subjectId = selectSubjectForChapterId,
                                        name = newChapterName,
                                        orderIndex = orderIdx
                                    ) { isOk ->
                                        if (isOk) {
                                            newChapterName = ""
                                            Toast.makeText(context, "Chapter Syllabus Registered!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_create_chapter_submit")
                            ) {
                                Icon(Icons.Default.CalendarToday, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Chapter Entity")
                            }
                        }
                    }
                }

                // CARD 4: Manage Content Card (Metadata changes & removals)
                item {
                    AdminCard(
                        title = "Manage Content",
                        icon = Icons.Default.MenuBook,
                        isExpanded = expandContentCard,
                        onExpandToggle = { expandContentCard = !expandContentCard }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Registered Curriculum Resources", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (contents.isEmpty()) {
                                LoadingOrEmptyWarning("No content available yet in local study databases.")
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    contents.forEach { item ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Article, null, tint = MaterialTheme.colorScheme.primary)
                                                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                                                    Text(item.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                    Text("Type: ${item.type} • Subject: ${item.subjectId}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                                }
                                                Row {
                                                    IconButton(onClick = {
                                                        editParamId = item.id
                                                        editParamTitle = item.title
                                                        editParamTypeIdx = uploadTypes.indexOf(item.type).coerceIn(0, 4)
                                                        showEditDialog = true
                                                    }) {
                                                        Icon(Icons.Default.Edit, "Edit title", tint = MaterialTheme.colorScheme.secondary)
                                                    }
                                                    IconButton(onClick = {
                                                        viewModel.deletePdf(item.id)
                                                        Toast.makeText(context, "Document metadata retracted!", Toast.LENGTH_SHORT).show()
                                                    }, modifier = Modifier.testTag("admin_delete_${item.id}")) {
                                                        Icon(Icons.Default.Delete, "Delete Metadata", tint = MaterialTheme.colorScheme.error)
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

                // CARD 5: Downloads Management Card
                item {
                    AdminCard(
                        title = "Downloads Management",
                        icon = Icons.Default.CloudQueue,
                        isExpanded = expandDownloadsCard,
                        onExpandToggle = { expandDownloadsCard = !expandDownloadsCard }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Student Storage Offline Backups", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Directly manage assets currently saved offline inside internal device directories.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)

                            if (downloads.isEmpty()) {
                                LoadingOrEmptyWarning("No cached offline files registered currently.")
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    downloads.forEach { cached ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(cached.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text("Subject: ${cached.subjectName} • Chapter: ${cached.chapterName}", fontSize = 11.sp, color = colorSchemeVariant)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Size: ~250 KB (Mocked Local)", fontSize = 10.sp, color = Color.Gray)
                                                    Button(
                                                        onClick = {
                                                            viewModel.deleteDownload(cached.id)
                                                            Toast.makeText(context, "Cache file wiped successfully!", Toast.LENGTH_SHORT).show()
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Icon(Icons.Default.DeleteSweep, null, modifier = Modifier.size(12.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Wipe Storage Cache", fontSize = 10.sp)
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

                // CARD 6: Settings Card
                item {
                    AdminCard(
                        title = "Settings",
                        icon = Icons.Default.AdminPanelSettings,
                        isExpanded = expandSettingsCard,
                        onExpandToggle = { expandSettingsCard = !expandSettingsCard }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Change Security Passcode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                            OutlinedTextField(
                                value = oldPassInput,
                                onValueChange = { oldPassInput = it },
                                label = { Text("Current Key / Passcode") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = newPassInput,
                                onValueChange = { newPassInput = it },
                                label = { Text("New Security Passcode") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    if (oldPassInput.isBlank() || newPassInput.isBlank()) {
                                        Toast.makeText(context, "All passcode fields required!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    viewModel.changePasscode(oldPassInput, newPassInput) { success ->
                                        if (success) {
                                            oldPassInput = ""
                                            newPassInput = ""
                                            Toast.makeText(context, "Security Key updated successfully!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Current passcode match failed!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Security, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Update Administrative Locks")
                            }
                        }
                    }
                }

                // Bottom spacer
                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            // Beautiful centered dark frosted Loading Overlay
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(enabled = false) {}, // Intercept clicks
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.85f)),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("Updating local SQLite databases...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    // Interactive Admin Metadata Editor modal panel
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Curriculum Resource Metadata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editParamTitle,
                        onValueChange = { editParamTitle = it },
                        label = { Text("Display Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Classification Class:", style = MaterialTheme.typography.labelMedium)
                    uploadTypes.forEachIndexed { idx, type ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editParamTypeIdx = idx }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(selected = editParamTypeIdx == idx, onClick = { editParamTypeIdx = idx })
                            Text(type.replace("_", " "), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updatePdfMetadata(editParamId, editParamTitle, uploadTypes[editParamTypeIdx]) {
                        showEditDialog = false
                        Toast.makeText(context, "Curriculum Resource Metadata fully updated!", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Visual reusable elements
@Composable
fun MetricsBox(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
fun AdminCard(
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandToggle() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = Color.Gray
                )
            }
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    Divider(modifier = Modifier.padding(bottom = 12.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun LoadingOrEmptyWarning(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            color = Color.Red,
            fontWeight = FontWeight.Medium
        )
    }
}

// Context theme helpers
val colorSchemeVariant: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant
