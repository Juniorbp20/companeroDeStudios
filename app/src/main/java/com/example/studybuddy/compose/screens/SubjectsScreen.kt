package com.example.studybuddy.compose.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.EmptyState
import com.example.studybuddy.compose.components.SectionHeader
import com.example.studybuddy.compose.components.appChipColors
import com.example.studybuddy.compose.components.rememberHaptics
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.ClassSession
import com.example.studybuddy.model.Exam
import com.example.studybuddy.model.Note
import com.example.studybuddy.model.categoryIconRes
import com.example.studybuddy.model.displayName
import com.example.studybuddy.subjects.SubjectTime
import com.example.studybuddy.subjects.SubjectViewModel
import com.example.studybuddy.util.DateUtils
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------
// Utilidades
// ---------------------------------------------------------------------------

/** Nombre del día (numeración de Calendar) en el idioma del dispositivo. */
fun weekdayLabel(weekday: Int): String =
    DateFormatSymbols.getInstance(Locale.getDefault()).weekdays[weekday]
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }

@Composable
private fun countdownText(daysLeft: Int): String = when {
    daysLeft < 0 -> stringResource(R.string.exam_past)
    daysLeft == 0 -> stringResource(R.string.exam_today)
    daysLeft == 1 -> stringResource(R.string.exam_tomorrow)
    else -> stringResource(R.string.exam_in_days, daysLeft)
}

@Composable
private fun urgencyColor(daysLeft: Int): Color = when (SubjectTime.urgency(daysLeft)) {
    SubjectTime.Urgency.PAST -> MaterialTheme.colorScheme.outline
    SubjectTime.Urgency.TODAY -> MaterialTheme.colorScheme.error
    SubjectTime.Urgency.SOON -> AppTheme.colors.warning
    SubjectTime.Urgency.UPCOMING -> AppTheme.colors.success
}

private val MONDAY_FIRST = listOf(
    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
    Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
)

private fun examDateText(date: Long): String =
    SimpleDateFormat("EEE d MMM · HH:mm", Locale.getDefault()).format(Date(date))

@Composable
private fun SubjectIcon(subject: CategoryEntity?, size: Int = 44) {
    val color = Color(subject?.color ?: CategoryEntity.DEFAULT_COLOR)
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.36f).dp)).background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        val res = subject?.icon?.categoryIconRes()
        if (res != null) Icon(painterResource(res), null, tint = color, modifier = Modifier.size((size * 0.5f).dp))
        else Text("📚")
    }
}

// ---------------------------------------------------------------------------
// Panel de asignaturas
// ---------------------------------------------------------------------------

@Composable
fun SubjectsRoute(onOpenSubject: (Int) -> Unit, contentPadding: PaddingValues, vm: SubjectViewModel = viewModel()) {
    val subjects by vm.subjects.observeAsState(emptyList())
    val classes by vm.allClasses.observeAsState(emptyList())
    val exams by vm.upcomingExams.observeAsState(emptyList())
    val noteCounts by vm.noteCounts.observeAsState(emptyList())
    var adding by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberHaptics()
    SubjectsScreen(
        subjects = subjects,
        classes = classes,
        exams = exams,
        noteCounts = noteCounts.associate { it.categoryId to it.count },
        now = System.currentTimeMillis(),
        onOpenSubject = onOpenSubject,
        onAddSubject = { adding = true },
        contentPadding = contentPadding
    )
    if (adding) {
        AddSubjectSheet(onDismiss = { adding = false }) { name, color ->
            adding = false
            haptics.confirm()
            vm.addSubject(name, color, "ic_cat_book") { onOpenSubject(it) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectsScreen(
    subjects: List<CategoryEntity>,
    classes: List<ClassSession>,
    exams: List<Exam>,
    noteCounts: Map<Int, Int>,
    now: Long,
    onOpenSubject: (Int) -> Unit,
    onAddSubject: () -> Unit,
    contentPadding: PaddingValues
) {
    val byId = subjects.associateBy { it.id }
    val today = SubjectTime.weekdayOf(now)
    val todayClasses = classes.filter { it.weekday == today }.sortedBy { it.startMinutes }
    val classCounts = classes.groupingBy { it.categoryId }.eachCount()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.subjects_title),
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onAddSubject,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.subjects_add))
                }
            }
        }
        item { SectionHeader(stringResource(R.string.subjects_upcoming_exams), Modifier.padding(horizontal = 16.dp)) }
        item {
            if (exams.isEmpty()) {
                Text(
                    stringResource(R.string.subjects_no_exams),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(exams, key = { it.id }) { exam ->
                        ExamCountdownCard(exam, byId[exam.categoryId], now, onClick = { onOpenSubject(exam.categoryId) })
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.subjects_today_classes), Modifier.padding(horizontal = 16.dp)) }
        if (todayClasses.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.subjects_no_classes_today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(todayClasses, key = { "c${it.id}" }) { c ->
                val s = byId[c.categoryId]
                ClassRow(
                    title = s?.let { it.displayName(LocalContext.current) } ?: "",
                    session = c,
                    color = Color(s?.color ?: CategoryEntity.DEFAULT_COLOR),
                    onClick = { onOpenSubject(c.categoryId) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        item { SectionHeader(stringResource(R.string.subjects_my_subjects), Modifier.padding(horizontal = 16.dp)) }
        if (subjects.isEmpty()) {
            item { EmptyState("📚", stringResource(R.string.subject_empty_schedule)) }
        } else {
            items(subjects.chunked(2), key = { row -> row.first().id }) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { s ->
                        SubjectCard(
                            subject = s,
                            classes = classCounts[s.id] ?: 0,
                            notes = noteCounts[s.id] ?: 0,
                            onClick = { onOpenSubject(s.id) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExamCountdownCard(exam: Exam, subject: CategoryEntity?, now: Long, onClick: () -> Unit) {
    val days = SubjectTime.daysUntil(now, exam.date)
    val accent = urgencyColor(days)
    val subjectColor = Color(subject?.color ?: CategoryEntity.DEFAULT_COLOR)
    Card(
        onClick = onClick,
        modifier = Modifier.width(200.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = subjectColor.copy(alpha = 0.12f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                subject?.displayName(LocalContext.current)?.uppercase(Locale.getDefault()) ?: "",
                style = MaterialTheme.typography.labelMedium,
                color = subjectColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                exam.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clip(CircleShape).background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(countdownText(days), style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                examDateText(exam.date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ClassRow(
    title: String,
    session: ClassSession,
    color: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null
) {
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(Modifier.padding(12.dp).height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).fillMaxHeight().clip(CircleShape).background(color))
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
                Text(SubjectTime.formatMinutes(session.startMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(SubjectTime.formatMinutes(session.endMinutes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (session.room.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MeetingRoom, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text(session.room, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SubjectCard(subject: CategoryEntity, classes: Int, notes: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = Color(subject.color)
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp)) {
            SubjectIcon(subject)
            Spacer(Modifier.height(12.dp))
            Text(
                subject.displayName(LocalContext.current),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.subjects_meta, classes, notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(color))
        }
    }
}

// ---------------------------------------------------------------------------
// Detalle de asignatura
// ---------------------------------------------------------------------------

@Composable
fun SubjectDetailRoute(id: Int, onBack: () -> Unit, vm: SubjectViewModel = viewModel()) {
    var subject by remember { mutableStateOf<CategoryEntity?>(null) }
    LaunchedEffect(id) { vm.loadSubject(id) { loaded -> if (loaded == null) onBack() else subject = loaded } }
    val classes by remember(id) { vm.classesFor(id) }.observeAsState(emptyList())
    val exams by remember(id) { vm.examsFor(id) }.observeAsState(emptyList())
    val notes by remember(id) { vm.notesFor(id) }.observeAsState(emptyList())
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Any?>(null) }
    val haptics = rememberHaptics()
    val s = subject ?: return

    SubjectDetailScreen(
        subject = s, classes = classes, exams = exams, notes = notes,
        now = System.currentTimeMillis(), tab = tab, onTab = { tab = it; haptics.tick() },
        onBack = onBack, onAdd = { adding = true },
        onDelete = { pendingDelete = it },
        onTogglePin = { vm.togglePin(it); haptics.tick() }
    )

    if (adding) {
        val done: () -> Unit = { adding = false; haptics.confirm() }
        when (tab) {
            1 -> AddExamSheet(onDismiss = { adding = false }) { title, date, notesText ->
                vm.addExam(Exam(categoryId = s.id, title = title, date = date, notes = notesText)); done()
            }
            2 -> AddNoteSheet(onDismiss = { adding = false }) { text ->
                vm.addNote(Note(categoryId = s.id, content = text)); done()
            }
            else -> AddClassSheet(onDismiss = { adding = false }) { weekday, start, end, room ->
                vm.addClass(ClassSession(categoryId = s.id, weekday = weekday, startMinutes = start, endMinutes = end, room = room)); done()
            }
        }
    }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            text = { Text(stringResource(R.string.item_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    when (item) {
                        is ClassSession -> vm.deleteClass(item)
                        is Exam -> vm.deleteExam(item)
                        is Note -> vm.deleteNote(item)
                    }
                    haptics.reject()
                    pendingDelete = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subject: CategoryEntity,
    classes: List<ClassSession>,
    exams: List<Exam>,
    notes: List<Note>,
    now: Long,
    tab: Int,
    onTab: (Int) -> Unit,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onDelete: (Any) -> Unit,
    onTogglePin: (Note) -> Unit
) {
    val color = Color(subject.color)
    val name = subject.displayName(LocalContext.current)
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = color.copy(alpha = 0.16f),
                    scrolledContainerColor = color.copy(alpha = 0.24f)
                ),
                scrollBehavior = scroll
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.subject_add_item)) },
                containerColor = color,
                contentColor = Color.White
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 96.dp)
        ) {
            item {
                Text(
                    stringResource(R.string.subject_summary, classes.size, exams.size, notes.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            item {
                val labels = listOf(R.string.subject_tab_schedule, R.string.subject_tab_exams, R.string.subject_tab_notes)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    labels.forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = tab == i,
                            onClick = { onTab(i) },
                            shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = color.copy(alpha = 0.2f),
                                activeContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) { Text(stringResource(label)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            item {
                AnimatedContent(tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "subjectTab") { t ->
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (t) {
                            1 -> if (exams.isEmpty()) EmptyState("📝", stringResource(R.string.subject_empty_exams))
                                else exams.forEach { e -> ExamRow(e, now, onDelete = { onDelete(e) }) }
                            2 -> if (notes.isEmpty()) EmptyState("🗒️", stringResource(R.string.subject_empty_notes))
                                else notes.sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt })
                                    .forEach { n -> NoteCard(n, color, onTogglePin = { onTogglePin(n) }, onDelete = { onDelete(n) }) }
                            else -> if (classes.isEmpty()) EmptyState("🏫", stringResource(R.string.subject_empty_schedule))
                                else classes.sortedWith(compareBy({ SubjectTime.mondayFirstIndex(it.weekday) }, { it.startMinutes }))
                                    .forEach { c ->
                                        ClassRow(weekdayLabel(c.weekday), c, color, onClick = null, onDelete = { onDelete(c) })
                                    }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamRow(exam: Exam, now: Long, onDelete: () -> Unit) {
    val days = SubjectTime.daysUntil(now, exam.date)
    val accent = urgencyColor(days)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(MaterialTheme.shapes.medium).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (days == 0) {
                    Text(stringResource(R.string.exam_today), style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Black)
                } else if (days in 1..99) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$days", style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Black)
                        Text(stringResource(R.string.exam_days_short), style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                } else {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = accent)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(exam.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${examDateText(exam.date)} · ${countdownText(days)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent
                )
                if (exam.notes.isNotBlank()) {
                    Text(exam.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NoteCard(note: Note, color: Color, onTogglePin: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (note.pinned) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text(note.content, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(note.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        Icons.Rounded.PushPin, stringResource(R.string.note_pin),
                        tint = if (note.pinned) color else MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hojas inferiores de alta
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormSheet(title: String, onDismiss: () -> Unit, onSave: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            content()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = onSave) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSubjectSheet(onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableIntStateOf(CategoryEntity.CUSTOM_COLORS.first()) }
    var error by remember { mutableStateOf(false) }
    FormSheet(
        title = stringResource(R.string.subjects_add),
        onDismiss = onDismiss,
        onSave = { if (name.isBlank()) error = true else onSave(name.trim(), color) }
    ) {
        OutlinedTextField(
            value = name, onValueChange = { name = it; error = false },
            label = { Text(stringResource(R.string.subject_name_hint)) },
            isError = error,
            supportingText = if (error) {{ Text(stringResource(R.string.subject_name_required)) }} else null,
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryEntity.CUSTOM_COLORS.forEach { c ->
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(c))
                        .border(if (color == c) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        .clickable { color = c }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddClassSheet(onDismiss: () -> Unit, onSave: (weekday: Int, start: Int, end: Int, room: String) -> Unit) {
    val today = remember { Calendar.getInstance().get(Calendar.DAY_OF_WEEK) }
    var weekday by rememberSaveable { mutableIntStateOf(today) }
    var start by rememberSaveable { mutableIntStateOf(8 * 60) }
    var end by rememberSaveable { mutableIntStateOf(9 * 60) }
    var room by rememberSaveable { mutableStateOf("") }
    var picking by remember { mutableIntStateOf(0) } // 0 nada, 1 inicio, 2 fin
    var error by remember { mutableStateOf(false) }
    FormSheet(
        title = stringResource(R.string.class_add_title),
        onDismiss = onDismiss,
        onSave = { if (end <= start) error = true else onSave(weekday, start, end, room.trim()) }
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MONDAY_FIRST.forEach { d ->
                FilterChip(
                    selected = weekday == d, onClick = { weekday = d },
                    label = { Text(weekdayLabel(d).take(3)) },
                    colors = appChipColors()
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { picking = 1 }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.class_start, SubjectTime.formatMinutes(start)))
            }
            OutlinedButton(onClick = { picking = 2 }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.class_end, SubjectTime.formatMinutes(end)))
            }
        }
        if (error) {
            Text(stringResource(R.string.class_invalid_time), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
            value = room, onValueChange = { room = it },
            label = { Text(stringResource(R.string.class_room_hint)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
    }
    if (picking != 0) {
        TimeDialog(
            initial = if (picking == 1) start else end,
            onDismiss = { picking = 0 }
        ) { m ->
            if (picking == 1) { start = m; if (end <= start) end = start + 60 } else end = m
            error = false
            picking = 0
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExamSheet(onDismiss: () -> Unit, onSave: (title: String, date: Long, notes: String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable {
        mutableLongStateOf(Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 7)
            set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis)
    }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    FormSheet(
        title = stringResource(R.string.exam_add_title),
        onDismiss = onDismiss,
        onSave = { if (title.isBlank()) error = true else onSave(title.trim(), date, notes.trim()) }
    ) {
        OutlinedTextField(
            value = title, onValueChange = { title = it; error = false },
            label = { Text(stringResource(R.string.exam_title_hint)) },
            isError = error,
            supportingText = if (error) {{ Text(stringResource(R.string.subject_name_required)) }} else null,
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(date)))
            }
            OutlinedButton(onClick = { showTime = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(date)))
            }
        }
        OutlinedTextField(
            value = notes, onValueChange = { notes = it },
            label = { Text(stringResource(R.string.exam_notes_hint)) },
            minLines = 2, modifier = Modifier.fillMaxWidth()
        )
    }
    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = localDateAsUtc(date))
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = withUtcDate(date, it) }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state) }
    }
    if (showTime) {
        val cal = Calendar.getInstance().apply { timeInMillis = date }
        TimeDialog(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE), onDismiss = { showTime = false }) { m ->
            date = Calendar.getInstance().apply {
                timeInMillis = date
                set(Calendar.HOUR_OF_DAY, m / 60); set(Calendar.MINUTE, m % 60)
            }.timeInMillis
            showTime = false
        }
    }
}

@Composable
private fun AddNoteSheet(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    FormSheet(
        title = stringResource(R.string.note_add_title),
        onDismiss = onDismiss,
        onSave = { if (text.isNotBlank()) onSave(text.trim()) }
    ) {
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            label = { Text(stringResource(R.string.note_hint)) },
            minLines = 4, modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: Int, onDismiss: () -> Unit, onPicked: (Int) -> Unit) {
    val state = rememberTimePickerState(initial / 60, initial % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(state) },
        confirmButton = { TextButton(onClick = { onPicked(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
