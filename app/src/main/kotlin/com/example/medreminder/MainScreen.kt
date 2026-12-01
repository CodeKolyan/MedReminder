package com.example.medreminder

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    reminders: List<Reminder>,
    medicalProfile: MedicalProfileEntity?,
    wellBeingEntries: List<WellBeingEntity>,
    history: List<ReminderHistoryEntity>,
    onAddReminder: () -> Unit,
    onEditReminder: (Reminder) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    onToggleReminder: (Reminder) -> Unit,
    onUpdateProfile: (MedicalProfileEntity) -> Unit,
    onAddWellBeing: (Int, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = colorResource(id = R.color.surfaceLight),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .height(72.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(36.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    border = BorderStroke(0.5.dp, Color.LightGray.copy(alpha = 0.3f)),
                    shadowElevation = 15.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val navItems = listOf(
                            Triple(0, Icons.Default.Home, stringResource(R.string.nav_take)),
                            Triple(1, Icons.AutoMirrored.Filled.List, stringResource(R.string.nav_plan)),
                            Triple(2, Icons.Default.Favorite, stringResource(R.string.nav_assess)),
                            Triple(3, Icons.Default.Person, stringResource(R.string.nav_profile))
                        )

                        navItems.forEach { (index, icon, label) ->
                            val isSelected = selectedTab == index
                            val iconSize by animateDpAsState(if (isSelected) 30.dp else 24.dp, label = "size")
                            
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedTab = index },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.textSecondary).copy(alpha = 0.4f),
                                        modifier = Modifier.size(iconSize)
                                    )
                                    if (isSelected) {
                                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.primaryMain))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = onAddReminder,
                    containerColor = colorResource(id = R.color.primaryMain),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    elevation = FloatingActionButtonDefaults.elevation(8.dp),
                    modifier = Modifier.padding(bottom = 0.dp).height(64.dp) 
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_add), fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    ) { paddingValues ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(animationSpec = tween(300)) + scaleIn(initialScale = 0.95f)) togetherWith fadeOut(animationSpec = tween(200))
            },
            modifier = Modifier.padding(bottom = paddingValues.calculateBottomPadding()),
            label = "tabs"
        ) { targetTab ->
            when (targetTab) {
                0 -> ReminderList(reminders, medicalProfile, wellBeingEntries, { selectedTab = 3 }, onEditReminder, onDeleteReminder, onToggleReminder)
                1 -> PlanScreen(reminders, history)
                2 -> WellBeingScreen(wellBeingEntries, onAddWellBeing)
                3 -> MedicalProfileScreen(medicalProfile, onUpdateProfile)
            }
        }
    }
}

@Composable
fun LargeHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 40.dp, bottom = 16.dp).statusBarsPadding()) {
        Text(
            text = title,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
            color = colorResource(id = R.color.textPrimary),
            letterSpacing = (-1).sp
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.textSecondary).copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun DailyAdviceCard(profile: MedicalProfileEntity?, lastWellBeing: WellBeingEntity?) {
    val advice = remember(profile, lastWellBeing) {
        AdviceManager.getAdvice(profile, lastWellBeing)
    }

    Surface(
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = colorResource(id = R.color.primaryMain),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = stringResource(R.string.advice_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.textPrimary)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = advice,
                    fontSize = 14.sp,
                    color = colorResource(id = R.color.textSecondary),
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun ReminderList(
    reminders: List<Reminder>,
    medicalProfile: MedicalProfileEntity?,
    wellBeingEntries: List<WellBeingEntity>,
    onGoToProfile: () -> Unit,
    onEdit: (Reminder) -> Unit,
    onDelete: (Reminder) -> Unit,
    onToggle: (Reminder) -> Unit
) {
    val lastWellBeing = wellBeingEntries.sortedByDescending { it.timestamp }.firstOrNull()

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { LargeHeader(stringResource(R.string.header_my_meds)) }
        
        item { DailyAdviceCard(medicalProfile, lastWellBeing) }

        if (medicalProfile == null || medicalProfile.fullName.isBlank()) {
            item {
                Surface(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = colorResource(id = R.color.primaryMain),
                    onClick = onGoToProfile
                ) {
                    Row(modifier = Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.fill_profile_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.fill_profile_subtitle), color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White)
                    }
                }
            }
        }

        if (reminders.isEmpty()) {
            item { EmptyState() }
        } else {
            items(reminders, key = { it.id }) { reminder ->
                ReminderCard(reminder, { onEdit(reminder) }, { onDelete(reminder) }, { onToggle(reminder) })
            }
        }
        item { Spacer(Modifier.height(140.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderCard(reminder: Reminder, onEdit: () -> Unit, onDelete: () -> Unit, onToggle: () -> Unit) {
    val emoji = iconList.find { it.first == reminder.iconType }?.second ?: "💊"
    val dayLabel = getReminderDayLabel(reminder)

    Surface(
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .fillMaxWidth(),
        onClick = onEdit,
        shape = RoundedCornerShape(32.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(colorResource(id = R.color.surfaceLight), CircleShape),
                contentAlignment = Alignment.Center
            ) { Text(text = emoji, fontSize = 28.sp, modifier = Modifier.alpha(if (reminder.isActive) 1f else 0.5f)) }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (reminder.isActive) colorResource(id = R.color.textPrimary) else colorResource(id = R.color.textSecondary).copy(alpha = 0.5f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dayLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.textSecondary).copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(8.dp))
                
                // Отображение всех времен через FlowRow
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reminder.times.forEach { time ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (reminder.isActive) colorResource(id = R.color.primaryLight).copy(alpha = 0.12f) else Color.LightGray.copy(alpha = 0.1f),
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d", time.hour, time.minute),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = if (reminder.isActive) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.textSecondary).copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                    checked = reminder.isActive,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colorResource(id = R.color.primaryMain),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.LightGray.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.scale(0.8f)
                )
                
                Surface(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFEBEE), 
                    contentColor = Color(0xFFEF5350)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Delete,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun getReminderDayLabel(reminder: Reminder): String {
    return when (reminder.schedule) {
        CustomSchedule.EVERY_DAY -> stringResource(R.string.every_day)
        CustomSchedule.EVERY_OTHER_DAY -> stringResource(R.string.every_other_day)
        CustomSchedule.CUSTOM_DAYS -> {
            if (reminder.selectedDays.isEmpty()) {
                stringResource(R.string.not_set)
            } else {
                val daysLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
                reminder.selectedDays
                    .sorted()
                    .mapNotNull { daysLabels.getOrNull(it - 1) }
                    .joinToString(", ")
            }
        }
    }
}

@Composable
fun PlanScreen(reminders: List<Reminder>, history: List<ReminderHistoryEntity>) {
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    val days = remember { (-14..14).map { (Calendar.getInstance().clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, it) } } }
    val initialIndex = 14 
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex.coerceAtLeast(0))

    var showFullCalendar by remember { mutableStateOf(false) }

    if (showFullCalendar) {
        HistoryCalendarDialog(
            initialDate = selectedDate,
            reminders = reminders,
            history = history,
            onDateSelected = { 
                selectedDate = it
                showFullCalendar = false
            },
            onDismiss = { showFullCalendar = false }
        )
    }

    val streakCount = remember(history) {
        calculateStreak(history)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item { 
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LargeHeader(stringResource(R.string.header_schedule))
                    IconButton(
                        onClick = { showFullCalendar = true },
                        modifier = Modifier.padding(top = 24.dp).background(colorResource(id = R.color.primaryLight).copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(Icons.Default.DateRange, stringResource(R.string.calendar), tint = colorResource(id = R.color.primaryMain))
                    }
                }
            }
            item {
                LazyRow(
                    state = lazyListState,
                    contentPadding = PaddingValues(horizontal = 24.dp), 
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(days) { date ->
                        val isSelected = isSameDay(date, selectedDate)
                        
                        val dayStatus = remember(date, reminders, history) {
                            getDayStatus(date, reminders, history)
                        }

                        Column(
                            modifier = Modifier
                                .width(56.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) colorResource(id = R.color.textPrimary) else Color.White)
                                .clickable { selectedDate = date }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(SimpleDateFormat("EE", Locale("ru")).format(date.time).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White.copy(alpha = 0.7f) else colorResource(id = R.color.textSecondary))
                            Text(date.get(Calendar.DAY_OF_MONTH).toString(), fontSize = 20.sp, fontWeight = FontWeight.Black, color = if (isSelected) Color.White else colorResource(id = R.color.textPrimary))
                            
                            Spacer(Modifier.height(4.dp))
                            
                            if (dayStatus != null) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(dayStatus, CircleShape)
                                )
                            } else {
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            val filtered = reminders.filter { r -> 
                val createCal = Calendar.getInstance().apply { timeInMillis = r.createdAt }
                createCal.set(Calendar.HOUR_OF_DAY, 0); createCal.set(Calendar.MINUTE, 0); createCal.set(Calendar.SECOND, 0); createCal.set(Calendar.MILLISECOND, 0)
                val targetCal = (selectedDate.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
                
                if (targetCal.before(createCal)) return@filter false
                
                // УЧЕТ ВЫКЛЮЧЕННЫХ: Если лекарство выключено и по нему нет записей на этот день — скрываем из графика
                if (!r.isActive) {
                    val hasRecordOnDay = history.any { 
                        it.reminderId == r.id && isSameDay(selectedDate, Calendar.getInstance().apply { timeInMillis = it.timestamp }) 
                    }
                    if (!hasRecordOnDay) return@filter false
                }

                when(r.schedule) {
                    CustomSchedule.EVERY_DAY -> true
                    CustomSchedule.EVERY_OTHER_DAY -> {
                        val epoch = Calendar.getInstance().apply { set(2024, 0, 1) }.timeInMillis
                        val diff = (selectedDate.timeInMillis - epoch) / (86400000)
                        diff % 2 == 0L
                    }
                    CustomSchedule.CUSTOM_DAYS -> r.selectedDays.contains((selectedDate.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1)
                }
            }.flatMap { r -> r.times.map { t -> r to t } }.sortedWith(compareBy({ it.second.hour }, { it.second.minute }))

            item {
                val takenCount = filtered.count { (r, t) -> 
                    history.any { it.reminderId == r.id && it.hour == t.hour && it.minute == t.minute && it.status == "TAKEN" && isSameDay(selectedDate, Calendar.getInstance().apply { timeInMillis = it.timestamp }) }
                }
                if (filtered.isNotEmpty()) {
                    ProgressSummary(takenCount, filtered.size)
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(Modifier.fillParentMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_intakes), color = colorResource(id = R.color.textSecondary), fontSize = 18.sp)
                    }
                }
            } else {
                items(filtered) { (reminder, time) ->
                    val record = history.find { it.reminderId == reminder.id && it.hour == time.hour && it.minute == time.minute && isSameDay(selectedDate, Calendar.getInstance().apply { timeInMillis = it.timestamp }) }
                    val status = record?.status
                    
                    val now = Calendar.getInstance()
                    val isPast = selectedDate.get(Calendar.DAY_OF_YEAR) < now.get(Calendar.DAY_OF_YEAR) || 
                                (isSameDay(selectedDate, now) && (time.hour < now.get(Calendar.HOUR_OF_DAY) || (time.hour == now.get(Calendar.HOUR_OF_DAY) && time.minute < now.get(Calendar.MINUTE))))

                    val displayColors = when {
                        status == "TAKEN" -> Quad(Color(0xFFE8F5E9), Color.White, Color(0xFF43A047), Icons.Default.Check)
                        status == "SKIPPED" -> Quad(Color(0xFFFFF3E0), Color.White, Color(0xFFFB8C00), Icons.Default.Close)
                        isPast -> Quad(Color(0xFFFFEBEE), Color.White, Color(0xFFE53935), Icons.Default.Warning)
                        else -> Quad(Color(0xFFF5F7F9), Color.White, Color(0xFF90A4AE), null)
                    }

                    Surface(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(32.dp),
                        color = displayColors.first,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .background(displayColors.second, RoundedCornerShape(22.dp))
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d", time.hour, time.minute),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = displayColors.third,
                                modifier = Modifier.width(65.dp)
                            )
                            Text(
                                text = reminder.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = if (status != null || isPast) displayColors.third.copy(alpha = 0.8f) else colorResource(id = R.color.textPrimary),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            displayColors.fourth?.let { icon ->
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = displayColors.third,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(140.dp)) }
        }

        if (streakCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 100.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorResource(id = R.color.accentWarning),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Star, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.streak_label), fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.8f))
                        Text("$streakCount", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(stringResource(R.string.days_label), fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryCalendarDialog(
    initialDate: Calendar,
    reminders: List<Reminder>,
    history: List<ReminderHistoryEntity>,
    onDateSelected: (Calendar) -> Unit,
    onDismiss: () -> Unit
) {
    var currentMonth by remember { mutableStateOf(initialDate.clone() as Calendar) }
    var viewMode by remember { mutableStateOf("CALENDAR") } // "CALENDAR" or "YEARS"
    
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.clickable { 
                        viewMode = if(viewMode == "YEARS") "CALENDAR" else "YEARS" 
                    }) {
                        Text(
                            text = SimpleDateFormat("LLLL", Locale("ru")).format(currentMonth.time).replaceFirstChar { it.uppercase() },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = colorResource(id = R.color.textPrimary)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentMonth.get(Calendar.YEAR).toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorResource(id = R.color.primaryMain)
                            )
                            Icon(
                                if(viewMode == "YEARS") Icons.Default.KeyboardArrowUp else Icons.Default.ArrowDropDown,
                                null,
                                tint = colorResource(id = R.color.primaryMain),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    
                    if (viewMode == "CALENDAR") {
                        Row {
                            IconButton(onClick = { 
                                val newMonth = currentMonth.clone() as Calendar
                                newMonth.add(Calendar.MONTH, -1)
                                currentMonth = newMonth
                            }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, modifier = Modifier.size(28.dp))
                            }
                            IconButton(onClick = { 
                                val newMonth = currentMonth.clone() as Calendar
                                newMonth.add(Calendar.MONTH, 1)
                                currentMonth = newMonth
                            }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(24.dp))
                
                if (viewMode == "YEARS") {
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                    val years = remember { (1900..currentYear + 10).toList().reversed() }
                    
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(years) { year ->
                            val isSelected = year == currentMonth.get(Calendar.YEAR)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.surfaceLight))
                                    .clickable { 
                                        val newDate = currentMonth.clone() as Calendar
                                        newDate.set(Calendar.YEAR, year)
                                        currentMonth = newDate
                                        viewMode = "CALENDAR"
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    year.toString(),
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isSelected) Color.White else colorResource(id = R.color.textPrimary)
                                )
                            }
                        }
                    }
                } else {
                    // Days of week
                    Row(Modifier.fillMaxWidth()) {
                        val daysLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
                        daysLabels.forEach { day ->
                            Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = colorResource(id = R.color.textSecondary), fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(Modifier.height(12.dp))
                    
                    // Calendar Grid
                    val daysInMonth = getDaysInMonth(currentMonth, reminders, history)
                    
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(daysInMonth) { dayInfo ->
                            if (dayInfo == null) {
                                Box(Modifier.aspectRatio(1f))
                            } else {
                                val isSelected = isSameDay(dayInfo.date, initialDate)
                                val statusColor = dayInfo.statusColor
                                
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(statusColor ?: Color.Transparent)
                                        .border(if (isSelected) 3.dp else 0.dp, colorResource(id = R.color.primaryMain), CircleShape)
                                        .clickable { onDateSelected(dayInfo.date) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayInfo.date.get(Calendar.DAY_OF_MONTH).toString(),
                                        fontSize = 16.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                        color = if (statusColor != null) Color.White else colorResource(id = R.color.textPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onDismiss, 
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.surfaceLight), contentColor = colorResource(id = R.color.textPrimary))
                ) {
                    Text(stringResource(R.string.btn_close), fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

data class DayInfo(val date: Calendar, val statusColor: Color?)

fun getDaysInMonth(month: Calendar, reminders: List<Reminder>, history: List<ReminderHistoryEntity>): List<DayInfo?> {
    val result = mutableListOf<DayInfo?>()
    val firstDay = month.clone() as Calendar
    firstDay.set(Calendar.DAY_OF_MONTH, 1)
    
    // Пн = 1, Вс = 7
    val firstDayOfWeek = (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7
    repeat(firstDayOfWeek) { result.add(null) }
    
    val lastDay = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
    for (i in 1..lastDay) {
        val date = firstDay.clone() as Calendar
        date.set(Calendar.DAY_OF_MONTH, i)
        result.add(DayInfo(date, getDayStatus(date, reminders, history)))
    }
    return result
}

fun getDayStatus(date: Calendar, reminders: List<Reminder>, history: List<ReminderHistoryEntity>): Color? {
    val today = Calendar.getInstance()
    
    // Фильтруем список: учитываем только АКТИВНЫЕ напоминания для текущих/будущих проверок
    val plannedReminders = reminders.filter { r ->
        val createCal = Calendar.getInstance().apply { timeInMillis = r.createdAt }
        createCal.set(Calendar.HOUR_OF_DAY, 0); createCal.set(Calendar.MINUTE, 0); createCal.set(Calendar.SECOND, 0); createCal.set(Calendar.MILLISECOND, 0)
        val targetCal = (date.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        
        // Лекарство должно существовать на эту дату И быть активным (либо иметь запись в истории)
        val hasHistory = history.any { it.reminderId == r.id && isSameDay(date, Calendar.getInstance().apply { timeInMillis = it.timestamp }) }
        !targetCal.before(createCal) && (r.isActive || hasHistory)
    }.filter { r ->
        when (r.schedule) {
            CustomSchedule.EVERY_DAY -> true
            CustomSchedule.EVERY_OTHER_DAY -> {
                val epoch = Calendar.getInstance().apply { set(2024, 0, 1) }.timeInMillis
                val diff = (date.timeInMillis - epoch) / (86400000)
                diff % 2 == 0L
            }
            CustomSchedule.CUSTOM_DAYS -> r.selectedDays.contains((date.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1)
        }
    }

    if (plannedReminders.isEmpty()) return null

    var hasMissed = false
    var hasSkipped = false
    var totalPlanned = 0
    var totalTaken = 0

    plannedReminders.forEach { reminder ->
        reminder.times.forEach { time ->
            totalPlanned++
            val record = history.find { 
                it.reminderId == reminder.id && 
                it.hour == time.hour && 
                it.minute == time.minute && 
                isSameDay(date, Calendar.getInstance().apply { timeInMillis = it.timestamp }) 
            }

            when {
                record?.status == "TAKEN" -> totalTaken++
                record?.status == "SKIPPED" -> hasSkipped = true
                else -> {
                    val isPast = isSameDay(date, today) && 
                                (time.hour < today.get(Calendar.HOUR_OF_DAY) || 
                                (time.hour == today.get(Calendar.HOUR_OF_DAY) && time.minute < today.get(Calendar.MINUTE)))
                                || date.before(today)
                    // УЧИТЫВАЕМ ВЫКЛЮЧЕННЫЕ: Если лекарство выключено, оно не считается пропущенным (missed)
                    if (isPast && reminder.isActive) hasMissed = true
                }
            }
        }
    }

    return when {
        hasMissed -> Color(0xFFE53935)
        hasSkipped -> Color(0xFFFB8C00)
        totalTaken == totalPlanned && totalPlanned > 0 -> Color(0xFF43A047)
        else -> null
    }
}

data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun ProgressSummary(taken: Int, total: Int) {
    Surface(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                progress = { if (total > 0) taken.toFloat() / total else 0f },
                modifier = Modifier.size(48.dp),
                color = colorResource(id = R.color.primaryMain),
                strokeWidth = 6.dp,
                trackColor = colorResource(id = R.color.surfaceLight)
            )
            Spacer(Modifier.width(20.dp))
            Column {
                Text(stringResource(R.string.progress_title), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(stringResource(R.string.progress_status, taken, total), color = colorResource(id = R.color.textSecondary), fontSize = 14.sp)
            }
        }
    }
}

fun calculateStreak(history: List<ReminderHistoryEntity>): Int {
    if (history.isEmpty()) return 0
    
    val takenDates = history.filter { it.status == "TAKEN" }
        .map { 
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.timestamp
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }.distinct().sortedDescending()

    if (takenDates.isEmpty()) return 0

    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    var currentStreak = 0
    var expectedDate = takenDates.first()
    
    if (expectedDate < today - 86400000) return 0

    for (date in takenDates) {
        if (date == expectedDate) {
            currentStreak++
            expectedDate -= 86400000
        } else {
            break
        }
    }
    
    return currentStreak
}

@Composable
fun WellBeingScreen(entries: List<WellBeingEntity>, onAdd: (Int, String) -> Unit) {
    var rating by remember { mutableIntStateOf(3) }
    var note by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { LargeHeader(stringResource(R.string.header_status), stringResource(R.string.subtitle_diary)) }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(stringResource(R.string.how_do_you_feel), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("😫", "😕", "😐", "🙂", "😊").forEachIndexed { i, emoji ->
                            val score = i + 1
                            val isSelected = rating == score
                            Box(
                                modifier = Modifier.size(50.dp).clip(CircleShape).background(if (isSelected) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.surfaceLight)).clickable { rating = score },
                                contentAlignment = Alignment.Center
                            ) { Text(emoji, fontSize = 24.sp) }
                        }
                    }
                    Spacer(Modifier.height(24.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text(stringResource(R.string.note_placeholder)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorResource(id = R.color.surfaceLight).copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colorResource(id = R.color.primaryMain),
                            unfocusedBorderColor = colorResource(id = R.color.primaryMain).copy(alpha = 0.3f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { onAdd(rating, note); note = ""; rating = 3 },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.textPrimary))
                    ) { Text(stringResource(R.string.btn_save), fontWeight = FontWeight.Bold) }
                }
            }
        }
        item { Text(stringResource(R.string.history_label), fontSize = 13.sp, fontWeight = FontWeight.Black, color = colorResource(id = R.color.textSecondary), modifier = Modifier.padding(start = 28.dp, top = 32.dp, bottom = 12.dp), letterSpacing = 1.5.sp) }
        items(entries.sortedByDescending { it.timestamp }) { entry ->
            WellBeingItem(entry)
        }
        item { Spacer(Modifier.height(140.dp)) }
    }
}

@Composable
fun WellBeingItem(entry: WellBeingEntity) {
    Surface(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Color.White) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            val emoji = when(entry.rating) { 1->"😫" 2->"😕" 3->"😐" 4->"🙂" else->"😊" }
            Text(emoji, fontSize = 32.sp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(SimpleDateFormat("d MMMM, HH:mm", Locale("ru")).format(Date(entry.timestamp)), fontSize = 12.sp, color = colorResource(id = R.color.textSecondary), fontWeight = FontWeight.Bold)
                if (entry.note.isNotBlank()) Text(entry.note, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colorResource(id = R.color.textPrimary))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalProfileScreen(profile: MedicalProfileEntity?, onUpdate: (MedicalProfileEntity) -> Unit) {
    var isEditing by remember { mutableStateOf(profile == null || profile.fullName.isBlank()) }
    var fullName by remember(profile) { mutableStateOf(profile?.fullName ?: "") }
    var birthDate by remember(profile) { mutableStateOf(profile?.birthDate ?: "") }
    var bloodType by remember(profile) { mutableStateOf(profile?.bloodType ?: "O(I)+") }
    var gender by remember(profile) { mutableStateOf(profile?.gender ?: "Мужской") }
    var weight by remember(profile) { mutableStateOf(profile?.weight ?: "70") }
    var height by remember(profile) { mutableStateOf(profile?.height ?: "170") }
    var allergies by remember(profile) { mutableStateOf(profile?.allergies ?: "") }
    var chronicDiseases by remember(profile) { mutableStateOf(profile?.chronicDiseases ?: "") }
    var emergencyContact by remember(profile) { mutableStateOf(profile?.emergencyContact ?: "") }
    var emergencyContactName by remember(profile) { mutableStateOf(profile?.emergencyContactName ?: "") }

    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        HistoryCalendarDialog(
            initialDate = if (birthDate.isNotBlank()) {
                val cal = Calendar.getInstance()
                try {
                    val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    cal.time = sdf.parse(birthDate)!!
                    cal
                } catch (_: Exception) { Calendar.getInstance() }
            } else Calendar.getInstance(),
            reminders = emptyList(), // Для даты рождения история не нужна
            history = emptyList(),
            onDateSelected = { 
                val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                birthDate = sdf.format(it.time)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { LargeHeader(stringResource(R.string.header_profile)) }

        if (!isEditing && profile != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = 28.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.medical_card_title), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textPrimary))
                        IconButton(onClick = { isEditing = true }) {
                            Icon(Icons.Default.Edit, "Edit", tint = colorResource(id = R.color.primaryMain), modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(stringResource(R.string.medical_card_subtitle), fontSize = 15.sp, color = colorResource(id = R.color.textSecondary).copy(alpha = 0.6f))
                    Spacer(Modifier.height(24.dp))
                }
            }

            item {
                Surface(
                    modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White,
                    shadowElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(28.dp)) {
                        ProfileInfoRow(stringResource(R.string.label_fio), profile.fullName)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp).alpha(0.08f), thickness = 1.dp)
                        ProfileInfoRow(stringResource(R.string.label_birth_date), profile.birthDate)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp).alpha(0.08f), thickness = 1.dp)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) { ProfileInfoRow(stringResource(R.string.label_gender), profile.gender) }
                            Column(Modifier.weight(1f)) { ProfileInfoRow(stringResource(R.string.label_blood_type), profile.bloodType) }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp).alpha(0.08f), thickness = 1.dp)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) { ProfileInfoRow(stringResource(R.string.label_weight), "${profile.weight} кг") }
                            Column(Modifier.weight(1f)) { ProfileInfoRow(stringResource(R.string.label_height), "${profile.height} см") }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = colorResource(id = R.color.primaryMain).copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, colorResource(id = R.color.primaryMain).copy(alpha = 0.1f))
                ) {
                    Row(modifier = Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(52.dp).background(colorResource(id = R.color.primaryMain).copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Call, null, tint = colorResource(id = R.color.primaryMain), modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(stringResource(R.string.emergency_contact_label), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.primaryMain), letterSpacing = 1.sp)
                            Text(profile.emergencyContact.ifBlank { stringResource(R.string.not_set) }, fontSize = 24.sp, fontWeight = FontWeight.Black, color = colorResource(id = R.color.textPrimary))
                            if(profile.emergencyContactName.isNotBlank()) Text(profile.emergencyContactName, fontSize = 16.sp, color = colorResource(id = R.color.textSecondary), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            if (profile.allergies.isNotBlank() || profile.chronicDiseases.isNotBlank()) {
                item {
                    Column(Modifier.padding(horizontal = 28.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text("ОСОБЕННОСТИ", fontSize = 14.sp, fontWeight = FontWeight.Black, color = colorResource(id = R.color.textSecondary), letterSpacing = 1.5.sp)
                        if (profile.allergies.isNotBlank()) ProfileInfoRow(stringResource(R.string.label_allergies), profile.allergies)
                        if (profile.chronicDiseases.isNotBlank()) ProfileInfoRow(stringResource(R.string.label_diseases), profile.chronicDiseases)
                    }
                }
            }
        } else {
            item {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.edit_profile_title), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textPrimary))
                    Text(stringResource(R.string.edit_profile_subtitle), fontSize = 15.sp, color = colorResource(id = R.color.textSecondary).copy(alpha = 0.6f))
                    Spacer(Modifier.height(8.dp))

                    PremiumTextField(stringResource(R.string.label_fio), fullName) { fullName = it }
                    
                    Box(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                        PremiumTextField(
                            label = stringResource(R.string.label_birth_date),
                            value = birthDate,
                            placeholder = "Выберите дату",
                            onValueChange = {},
                            enabled = false
                        )
                    }

                    Text(stringResource(R.string.label_gender), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textSecondary), modifier = Modifier.padding(start = 8.dp))
                    GenderToggle(gender) { gender = it }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.label_weight), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textSecondary), modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
                            WheelPickerString((30..200).map { it.toString() }, weight) { weight = it }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.label_height), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textSecondary), modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
                            WheelPickerString((100..250).map { it.toString() }, height) { height = it }
                        }
                    }

                    Text(stringResource(R.string.label_blood_type), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textSecondary), modifier = Modifier.padding(start = 8.dp))
                    BloodTypePicker(bloodType) { bloodType = it }
                    
                    Column {
                        PremiumTextField(stringResource(R.string.label_allergies), allergies) { allergies = it }
                        SuggestionRow(listOf("Нет", "Пыльца", "Домашняя пыль", "Шерсть")) { allergies = if (allergies == "Нет" || allergies.isBlank()) it else "$allergies, $it" }
                    }

                    Column {
                        PremiumTextField(stringResource(R.string.label_diseases), chronicDiseases) { chronicDiseases = it }
                        SuggestionRow(listOf("Нет", "Гипертония", "Сахарный диабет", "Астма")) { chronicDiseases = if (chronicDiseases == "Нет" || chronicDiseases.isBlank()) it else "$chronicDiseases, $it" }
                    }

                    Text(stringResource(R.string.emergency_contact_label), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textPrimary))
                    PremiumTextField(
                        label = stringResource(R.string.label_phone), 
                        value = emergencyContact, 
                        keyboardType = KeyboardType.Number,
                        onValueChange = { 
                            if (it.all { char -> char.isDigit() || char == '+' }) emergencyContact = it 
                        }
                    )
                    PremiumTextField(stringResource(R.string.label_relation), emergencyContactName) { emergencyContactName = it }

                    Button(
                        onClick = {
                            onUpdate(MedicalProfileEntity(id=profile?.id?:1, fullName=fullName, birthDate=birthDate, bloodType=bloodType, allergies=allergies, chronicDiseases=chronicDiseases, weight=weight, height=height, gender=gender, emergencyContact=emergencyContact, emergencyContactName=emergencyContactName))
                            isEditing = false
                        },
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.primaryMain))
                    ) { Text(stringResource(R.string.btn_save_profile), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    
                    if (profile != null && profile.fullName.isNotBlank()) {
                        TextButton(onClick = { isEditing = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.btn_cancel), color = colorResource(id = R.color.textSecondary))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(140.dp)) }
    }
}

@Composable
fun GenderToggle(selected: String, onSelect: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("Мужской", "Женский").forEach { gender ->
            val isSelected = selected == gender
            Surface(
                modifier = Modifier.weight(1f).height(48.dp).clickable { onSelect(gender) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) colorResource(id = R.color.primaryMain) else Color.White,
                border = BorderStroke(1.dp, if (isSelected) colorResource(id = R.color.primaryMain) else Color.LightGray.copy(alpha = 0.5f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(gender, color = if (isSelected) Color.White else colorResource(id = R.color.textPrimary), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BloodTypePicker(selected: String, onSelect: (String) -> Unit) {
    val types = listOf("O(I)+", "O(I)-", "A(II)+", "A(II)-", "B(III)+", "B(III)-", "AB(IV)+", "AB(IV)-")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(types) { type ->
            val isSelected = selected == type
            Surface(
                modifier = Modifier.width(80.dp).height(44.dp).clickable { onSelect(type) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) colorResource(id = R.color.primaryMain) else Color.White,
                border = BorderStroke(1.dp, if (isSelected) colorResource(id = R.color.primaryMain) else Color.LightGray.copy(alpha = 0.5f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(type, color = if (isSelected) Color.White else colorResource(id = R.color.textPrimary), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun SuggestionRow(suggestions: List<String>, onSelect: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(suggestions) { text ->
            Surface(
                modifier = Modifier.clickable { onSelect(text) },
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
            ) {
                Text(text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 13.sp, color = colorResource(id = R.color.textPrimary))
            }
        }
    }
}

@Composable
fun ProfileInfoRow(label: String, value: String) {
    Column {
        Text(label.uppercase(), fontSize = 12.sp, color = colorResource(id = R.color.textSecondary).copy(alpha = 0.5f), fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(6.dp))
        Text(value.ifBlank { stringResource(R.string.not_set) }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textPrimary))
    }
}

@Composable
fun PremiumTextField(
    label: String, 
    value: String, 
    placeholder: String = "", 
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Color.LightGray) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorResource(id = R.color.textPrimary),
            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.8f),
            focusedLabelColor = colorResource(id = R.color.textPrimary),
            unfocusedLabelColor = colorResource(id = R.color.textSecondary).copy(alpha = 0.6f),
            disabledBorderColor = Color.LightGray.copy(alpha = 0.8f),
            disabledLabelColor = colorResource(id = R.color.textSecondary).copy(alpha = 0.6f),
            disabledTextColor = colorResource(id = R.color.textPrimary)
        )
    )
}

@Composable
fun WheelPickerString(options: List<String>, current: String, onValueChange: (String) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = options.indexOf(current).coerceAtLeast(0))
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex }.map { options.getOrNull(it) ?: options[0] }.distinctUntilChanged().collectLatest { onValueChange(it) }
    }
    Box(
        Modifier.height(110.dp).fillMaxWidth().background(colorResource(id = R.color.surfaceLight).copy(alpha = 0.3f), RoundedCornerShape(14.dp)), 
        contentAlignment = Alignment.Center
    ) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(36.dp), color = Color.White, shadowElevation = 1.dp, shape = RoundedCornerShape(8.dp)) {}
        LazyColumn(state = state, flingBehavior = rememberSnapFlingBehavior(state), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 37.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            items(options) { v ->
                Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                    Text(v, fontSize = if(v==current) 18.sp else 15.sp, fontWeight = if(v==current) FontWeight.ExtraBold else FontWeight.Medium, color = if(v==current) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.textPrimary).copy(alpha = 0.3f))
                }
            }
        }
    }
}

@Composable
fun EmptyState() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .background(colorResource(id = R.color.surfaceLight).copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) { 
            Text("💊", fontSize = 80.sp) 
        }
        Spacer(Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.empty_list),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colorResource(id = R.color.textPrimary)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_list_hint),
            fontSize = 16.sp,
            color = colorResource(id = R.color.textSecondary),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

fun isSameDay(c1: Calendar, c2: Calendar): Boolean {
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) && c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
