package com.example.ui.subjects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.SubjectEntity
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsScreen(
    viewModel: MainViewModel,
    onNavigateToChapters: (String, String) -> Unit
) {
    val subjects by viewModel.subjectsState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CBSE Class 9 Subjects", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (subjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(1), // Compact on small screens, adaptive lists on expand
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("subjects_grid"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(subjects) { subject ->
                    SubjectCard(
                        subject = subject,
                        onClick = {
                            viewModel.selectSubject(subject.id)
                            onNavigateToChapters(subject.id, subject.name)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SubjectCard(
    subject: SubjectEntity,
    onClick: () -> Unit
) {
    // Elegant specific colors and dynamic educational logos for each subject!
    val (cardColor, icon, tintColor) = when (subject.id) {
        "sub_science" -> Triple(Color(0xFFE8F5E9), Icons.Default.Science, Color(0xFF2E7D32))
        "sub_math" -> Triple(Color(0xFFE3F2FD), Icons.Default.Calculate, Color(0xFF1565C0))
        "sub_hindi" -> Triple(Color(0xFFFFF3E0), Icons.Default.Translate, Color(0xFFE65100))
        "sub_english" -> Triple(Color(0xFFF3E5F5), Icons.Default.MenuBook, Color(0xFF6A1B9A))
        "sub_sst" -> Triple(Color(0xFFEFEBE9), Icons.Default.Public, Color(0xFF4E342E))
        else -> Triple(Color(0xFFECEFF1), Icons.Default.Bookmark, Color(0xFF37474F))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("subject_card_${subject.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(12.dp),
                color = tintColor.copy(alpha = 0.15f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = tintColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = tintColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "NCERT Textbook: ${subject.bookName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray,
                    fontWeight = FontWeight.Normal
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "${subject.chapterCount} Chapters Available",
                    style = MaterialTheme.typography.bodySmall,
                    color = tintColor.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
            }

            Icon(
                imageVector = Icons.Default.ArrowForwardIos,
                contentDescription = "Open Subject Course",
                tint = tintColor.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
