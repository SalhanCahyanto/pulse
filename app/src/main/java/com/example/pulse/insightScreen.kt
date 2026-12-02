package com.example.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.model.JournalNote
import com.example.pulse.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var noteText by remember { mutableStateOf("") }

    val wordCount = remember(noteText) {
        if (noteText.isBlank()) 0
        else noteText.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
    }

    var showDeleteDialogForId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = 120.dp)
                .size(250.dp)
                .background(Color(0xFFD3D8DD).copy(alpha = 0.7f), shape = CircleShape)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 48.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            InsightHeaderSection()
            Spacer(modifier = Modifier.height(4.dp))

            // Main Journal Card
            InsightCatatanHarianCard(
                latestNote = uiState.journalNotes.firstOrNull(),
                onAddNoteClick = {
                    editingNoteId = null
                    noteText = ""
                    showBottomSheet = true
                },
                onEditNoteClick = { note ->
                    editingNoteId = note.id
                    noteText = note.content
                    showBottomSheet = true
                },
                onDeleteNoteClick = { noteId ->
                    showDeleteDialogForId = noteId
                }
            )

            // History List of Notes
            if (uiState.journalNotes.size > 1) {
                Text(
                    text = "Riwayat Catatan Harian",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkCard
                )
                uiState.journalNotes.drop(1).forEach { note ->
                    JournalHistoryCard(
                        note = note,
                        onEditClick = {
                            editingNoteId = note.id
                            noteText = note.content
                            showBottomSheet = true
                        },
                        onDeleteClick = {
                            showDeleteDialogForId = note.id
                        }
                    )
                }
            }

            InsightQuoteCard()
            InsightBioRhythmCard(stepsProgress = uiState.todaySteps.toFloat() / uiState.dailyStepGoal.coerceAtLeast(1000).toFloat())
        }

        if (showDeleteDialogForId != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDialogForId = null },
                title = { Text("Hapus Catatan Harian", fontWeight = FontWeight.Bold, color = DarkCard) },
                text = { Text("Apakah Anda yakin ingin menghapus catatan harian ini secara permanen dari Cloud Firestore?", color = DarkCard) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteJournalNote(showDeleteDialogForId!!)
                            showDeleteDialogForId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935), contentColor = Color.White)
                    ) {
                        Text("Hapus Permanen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialogForId = null }) {
                        Text("Batal", color = TextGray)
                    }
                },
                containerColor = LightBackground
            )
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                containerColor = LightBackground
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .navigationBarsPadding()
                ) {
                    Text(
                        text = if (editingNoteId == null) "Tambah Catatan Harian" else "Edit Catatan Harian",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DarkCard
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        placeholder = { Text("Tulis refleksi atau kondisi fisikmu hari ini...", color = TextGray) },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DarkCard,
                            unfocusedTextColor = DarkCard,
                            cursorColor = DarkCard,
                            focusedBorderColor = LimeGreen,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$wordCount kata terdeteksi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextGray,
                            fontWeight = FontWeight.Medium
                        )
                        Button(
                            onClick = {
                                if (noteText.isNotBlank()) {
                                    if (editingNoteId == null) {
                                        viewModel.addJournalNote(noteText)
                                    } else {
                                        viewModel.updateJournalNote(editingNoteId!!, noteText)
                                    }
                                    noteText = ""
                                    editingNoteId = null
                                    showBottomSheet = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen, contentColor = DarkCard),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Simpan ke Cloud", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        InsightFloatingBottomNav(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            onNavigateHome = {
                navController.navigate("home") {
                    popUpTo("home") { inclusive = false }
                    launchSingleTop = true
                }
            },
            onNavigateProfile = {
                navController.navigate("profile") {
                    popUpTo("home") { inclusive = false }
                    launchSingleTop = true
                }
            }
        )
    }
}

@Composable
fun InsightHeaderSection() {
    Column {
        Text(
            text = "Insight",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = DarkCard
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Your wellness, synthesized",
            style = MaterialTheme.typography.bodyLarge,
            color = TextGray
        )
    }
}

@Composable
fun InsightCatatanHarianCard(
    latestNote: JournalNote? = null,
    onAddNoteClick: () -> Unit = {},
    onEditNoteClick: (JournalNote) -> Unit = {},
    onDeleteNoteClick: (String) -> Unit = {}
) {
    val formattedTime = remember(latestNote) {
        if (latestNote != null) {
            SimpleDateFormat("EEE, hh:mm a", Locale.getDefault()).format(Date(latestNote.updatedAt))
        } else "Today"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(LimeGreen, shape = RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_book_open),
                        contentDescription = "Book",
                        tint = DarkCard,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Catatan Harian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkCard
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkCard,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    if (latestNote != null) {
                        IconButton(
                            onClick = { onEditNoteClick(latestNote) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Note",
                                tint = DarkCard,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { onDeleteNoteClick(latestNote.id) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Note",
                                tint = Color(0xFFD32F2F),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onAddNoteClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Note",
                                tint = DarkCard,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LightBackground, shape = RoundedCornerShape(16.dp))
                    .clickable {
                        if (latestNote != null) onEditNoteClick(latestNote) else onAddNoteClick()
                    }
                    .padding(16.dp)
            ) {
                Text(
                    text = latestNote?.content ?: "Felt strong during morning cardio today.\nResting heart rate is down to 58 bpm.\nTap + to write a new reflection...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkCard,
                    lineHeight = 22.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${latestNote?.wordCount ?: 24} words recorded",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkCard
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Synced to Cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkCard,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = "Saved",
                        tint = DarkCard,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun JournalHistoryCard(
    note: JournalNote,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val timeFormatted = remember(note.updatedAt) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(note.updatedAt))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkCard, shape = RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(timeFormatted, color = LimeGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = onEditClick, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFE53935), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(note.content, color = Color.White, fontSize = 13.sp, maxLines = 3)
        }
    }
}

@Composable
fun InsightQuoteCard() {
    val quotes = remember {
        listOf(
            "“The only bad workout is the one that didn't happen.”" to "UNKNOWN AUTHOR",
            "“Your body can stand almost anything. It's your mind that you have to convince.”" to "FITNESS MOTIVATION",
            "“Small daily improvements over time lead to stunning results.”" to "ROBIN SHARMA",
            "“Consistency is what transforms average into excellence.”" to "ATHLETE QUOTE"
        )
    }

    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val (quoteText, author) = remember(dayOfYear) { quotes[dayOfYear % quotes.size] }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(LimeGreen, shape = RoundedCornerShape(24.dp))
            .padding(24.dp)
    ) {
        Column {
            Text(
                text = quoteText,
                style = MaterialTheme.typography.titleLarge,
                fontStyle = FontStyle.Italic,
                color = DarkCard,
                lineHeight = 28.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(2.dp)
                        .background(DarkCard)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = author,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkCard
                )
            }
        }
    }
}

@Composable
fun InsightBioRhythmCard(stepsProgress: Float = 0.5f) {
    val clampedProgress = stepsProgress.coerceIn(0.1f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(LimeGreen, shape = RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Text(
                text = "Bio-Rhythm Flow",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkCard
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dynamic geometric synthesis of daily exertion (${(clampedProgress * 100).toInt()}% Goal)",
                style = MaterialTheme.typography.bodySmall,
                color = DarkCard
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(DarkBackground, shape = RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.2f),
                        start = Offset(w * 0.25f, 0f),
                        end = Offset(w * 0.6f, h),
                        strokeWidth = 2f
                    )

                    val path = Path().apply {
                        moveTo(w * 0.7f, h * 0.8f)
                        lineTo(w * 0.85f, h * (1f - clampedProgress * 0.8f))
                        lineTo(w * 0.95f, h * 0.9f)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = Color.LightGray.copy(alpha = 0.2f),
                        style = Stroke(width = 2f, join = StrokeJoin.Round)
                    )

                    drawRect(
                        color = LimeGreen,
                        topLeft = Offset(w * 0.08f, h * 0.5f),
                        size = Size(w * 0.15f * clampedProgress, w * 0.15f * clampedProgress),
                        style = Stroke(width = 2f)
                    )

                    drawLine(
                        color = LimeGreen,
                        start = Offset(0f, h * 0.85f),
                        end = Offset(w * clampedProgress, h * (0.9f - clampedProgress * 0.8f)),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )

                    drawCircle(
                        color = LimeGreen,
                        radius = 6f,
                        center = Offset(w * clampedProgress * 0.6f, h * 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun InsightFloatingBottomNav(
    modifier: Modifier = Modifier,
    onNavigateHome: () -> Unit,
    onNavigateProfile: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(LimeGreen, shape = CircleShape)
            .border(1.dp, DarkCard, shape = CircleShape),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        InsightNavItem(iconRes = R.drawable.ic_book_open, label = "Insight", isSelected = true, onClick = {})
        InsightNavItem(iconRes = R.drawable.ic_house, label = "Home", isSelected = false, onClick = onNavigateHome)
        InsightNavItem(iconRes = R.drawable.ic_user, label = "Profile", isSelected = false, onClick = onNavigateProfile)
    }
}

@Composable
fun InsightNavItem(iconRes: Int, label: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.clickable { onClick() }
    ) {
        val backgroundColor = if (isSelected) LightBackground else Color.Transparent
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(backgroundColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = DarkCard,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DarkCard,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
