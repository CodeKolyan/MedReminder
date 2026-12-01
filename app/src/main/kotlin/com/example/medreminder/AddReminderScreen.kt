package com.example.medreminder

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderScreen(
    initialReminder: Reminder? = null,
    onSave: (id: Int, name: String, times: List<ReminderTime>, schedule: CustomSchedule, selectedDays: List<Int>, notificationType: NotificationType, soundName: String?, iconType: String, doctorNote: String) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialReminder?.name ?: "") }
    var doctorNote by remember { mutableStateOf(initialReminder?.doctorNote ?: "") }
    var selectedIcon by remember { mutableStateOf(initialReminder?.iconType ?: "pill") }
    
    val times = remember { 
        mutableStateListOf<ReminderTime>().apply {
            if (initialReminder != null) addAll(initialReminder.times)
            else add(ReminderTime(0, 8, 0))
        }
    }
    var scheduleType by remember { mutableStateOf(initialReminder?.schedule ?: CustomSchedule.EVERY_DAY) }
    var selectedDays by remember { mutableStateOf(initialReminder?.selectedDays ?: emptyList()) }
    var notificationType by remember { mutableStateOf(initialReminder?.notificationType ?: NotificationType.NORMAL) }
    var selectedSound by remember { mutableStateOf<String?>(initialReminder?.soundName) }
    
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    val scope = rememberCoroutineScope()
    var showSheet by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var editingTimeIndex by remember { mutableIntStateOf(-1) }
    var nameError by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colorResource(id = R.color.surfaceLight),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (initialReminder == null) "НОВОЕ НАЗНАЧЕНИЕ" else "РЕДАКТИРОВАНИЕ",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                        color = colorResource(id = R.color.textPrimary)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.White.copy(alpha = 0.9f)
                ),
                modifier = Modifier.shadow(1.dp)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            item {
                SectionHeader("ИКОНКА ПРЕПАРАТА")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(iconList) { (type, emoji) ->
                        val isSelected = selectedIcon == type
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isSelected) colorResource(id = R.color.primaryMain) 
                                    else colorResource(id = R.color.primaryLight).copy(alpha = 0.6f)
                                )
                                .clickable { selectedIcon = type },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 34.sp)
                        }
                    }
                }
            }

            item {
                SectionHeader("ЧТО ПРИНИМАЕМ?")
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { 
                            name = it
                            if (it.isNotBlank()) nameError = false
                        },
                        placeholder = { Text("Название (напр. Витамин C)", fontSize = 18.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        isError = nameError,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = colorResource(id = R.color.primaryMain),
                            unfocusedBorderColor = Color.Transparent,
                            errorBorderColor = colorResource(id = R.color.accentError)
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    )
                    
                    if (name.isBlank() || commonMedicines.any { it.startsWith(name, ignoreCase = true) && it != name }) {
                        val suggestions = commonMedicines.filter { it.startsWith(name, ignoreCase = true) }.take(5)
                        if (suggestions.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(suggestions) { suggestion ->
                                    SuggestionChip(
                                        onClick = { name = suggestion },
                                        label = { Text(suggestion, fontWeight = FontWeight.Bold) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader("РЕКОМЕНДАЦИЯ ВРАЧА / ДОЗИРОВКА")
                OutlinedTextField(
                    value = doctorNote,
                    onValueChange = { doctorNote = it },
                    placeholder = { Text("Напр. 1 таб. после еды", fontSize = 16.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = colorResource(id = R.color.primaryMain),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    leadingIcon = { Icon(Icons.Default.Edit, null, tint = colorResource(id = R.color.primaryMain)) }
                )
            }

            item {
                SectionHeader("ПЕРИОДИЧНОСТЬ")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        SelectionButtons(
                            options = listOf(
                                CustomSchedule.EVERY_DAY to "Ежедневно",
                                CustomSchedule.EVERY_OTHER_DAY to "Через день",
                                CustomSchedule.CUSTOM_DAYS to "Выбрать дни"
                            ),
                            selectedOption = scheduleType,
                            onOptionSelected = { scheduleType = it }
                        )

                        if (scheduleType == CustomSchedule.CUSTOM_DAYS) {
                            Spacer(Modifier.height(20.dp))
                            DayPicker(
                                selectedDays = selectedDays,
                                onDaysSelected = { selectedDays = it }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader("ГРАФИК ПРИЕМА")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        times.forEachIndexed { index, time ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colorResource(id = R.color.primaryLight).copy(alpha = 0.2f))
                                    .clickable { 
                                        editingTimeIndex = index
                                        showSheet = true
                                    }
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Прием ${index + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textSecondary))
                                    Text(
                                        text = String.format(Locale.getDefault(), "%02d:%02d", time.hour, time.minute),
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Black,
                                        color = colorResource(id = R.color.primaryMain)
                                    )
                                }
                                IconButton(
                                    onClick = { if (times.size > 1) times.removeAt(index) },
                                    modifier = Modifier.background(Color.White, CircleShape).size(36.dp)
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = colorResource(id = R.color.accentError), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        
                        TextButton(
                            onClick = { 
                                editingTimeIndex = -1
                                showSheet = true
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Добавить время", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            item {
                SectionHeader("ИНТЕНСИВНОСТЬ НАПОМИНАНИЯ")
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    NotificationTypeCard(
                        title = "Мягкое",
                        icon = "☁️",
                        desc = "Тихий пуш",
                        isSelected = notificationType == NotificationType.NORMAL,
                        onClick = { notificationType = NotificationType.NORMAL },
                        modifier = Modifier.weight(1f)
                    )
                    NotificationTypeCard(
                        title = "Громкое",
                        icon = "⚡",
                        desc = "Будильник",
                        isSelected = notificationType == NotificationType.LOUD,
                        onClick = { notificationType = NotificationType.LOUD },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (notificationType == NotificationType.LOUD) {
                item {
                    SectionHeader("ЗВУК")
                    Surface(
                        onClick = { showSoundDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val displaySound = soundList.find { it.first == selectedSound }?.second ?: "🔔 По умолчанию"
                            Box(modifier = Modifier.size(40.dp).background(colorResource(id = R.color.primaryLight).copy(alpha = 0.4f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Notifications, null, tint = colorResource(id = R.color.primaryMain), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(displaySound, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorResource(id = R.color.textPrimary), modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colorResource(id = R.color.textSecondary))
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { 
                        if (name.isBlank()) {
                            nameError = true
                            Toast.makeText(context, "Введите название препарата", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (scheduleType == CustomSchedule.CUSTOM_DAYS && selectedDays.isEmpty()) {
                            Toast.makeText(context, "Выберите дни приема", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        
                        onSave(
                            initialReminder?.id ?: 0, 
                            name.trim(), 
                            times.toList(), 
                            scheduleType, 
                            selectedDays, 
                            notificationType, 
                            if (notificationType == NotificationType.LOUD) selectedSound else null, 
                            selectedIcon, 
                            doctorNote.trim()
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.primaryMain)),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Text(if (initialReminder == null) "СОЗДАТЬ НАПОМИНАНИЕ" else "СОХРАНИТЬ ИЗМЕНЕНИЯ", fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle(color = colorResource(id = R.color.primaryLight)) }
        ) {
            TimePickerModern(
                initialHour = if (editingTimeIndex >= 0) times[editingTimeIndex].hour else 8,
                initialMinute = if (editingTimeIndex >= 0) times[editingTimeIndex].minute else 0,
                onTimeSelected = { h, m ->
                    if (editingTimeIndex >= 0) {
                        times[editingTimeIndex] = ReminderTime(times[editingTimeIndex].id, h, m)
                    } else {
                        times.add(ReminderTime(0, h, m))
                    }
                    scope.launch { sheetState.hide() }.invokeOnCompletion { showSheet = false }
                }
            )
        }
    }

    if (showSoundDialog) {
        SoundSelectionDialog(
            currentSound = selectedSound,
            onSoundSelected = { selectedSound = it },
            onDismiss = { showSoundDialog = false }
        )
    }
}

@Composable
fun NotificationTypeCard(title: String, icon: String, desc: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(110.dp),
        shape = RoundedCornerShape(24.dp),
        color = if (isSelected) colorResource(id = R.color.primaryMain) else Color.White,
        shadowElevation = if (isSelected) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, fontSize = 32.sp)
            Spacer(Modifier.height(4.dp))
            Text(title, fontWeight = FontWeight.Black, fontSize = 16.sp, color = if (isSelected) Color.White else colorResource(id = R.color.textPrimary))
            Text(desc, fontSize = 11.sp, color = if (isSelected) Color.White.copy(alpha = 0.8f) else colorResource(id = R.color.textSecondary))
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.2.sp,
        color = colorResource(id = R.color.textSecondary),
        modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
    )
}

@Composable
fun <T> SelectionButtons(
    options: List<Pair<T, String>>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { (option, label) ->
            val isSelected = option == selectedOption
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clickable { onOptionSelected(option) },
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) colorResource(id = R.color.primaryMain).copy(alpha = 0.1f) else colorResource(id = R.color.surfaceLight),
                border = if (isSelected) BorderStroke(2.dp, colorResource(id = R.color.primaryMain)) else null
            ) {
                Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        label, 
                        fontSize = 16.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        color = if (isSelected) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.textSecondary)
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Default.Check, 
                            null, 
                            tint = colorResource(id = R.color.primaryMain),
                            modifier = Modifier.align(Alignment.CenterEnd).size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayPicker(selectedDays: List<Int>, onDaysSelected: (List<Int>) -> Unit) {
    val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEachIndexed { index, day ->
            val dayNum = index + 1
            val isSelected = selectedDays.contains(dayNum)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.primaryLight).copy(alpha = 0.3f))
                    .clickable {
                        val newList = if (isSelected) selectedDays - dayNum else selectedDays + dayNum
                        onDaysSelected(newList)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(day, color = if (isSelected) Color.White else colorResource(id = R.color.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun TimePickerModern(
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (Int, Int) -> Unit
) {
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("УСТАНОВИТЕ ВРЕМЯ", fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = colorResource(id = R.color.textSecondary))
        Spacer(Modifier.height(32.dp))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            NumberWheel(range = 0..23, current = hour, onValueChange = { hour = it })
            Text(":", fontSize = 48.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 12.dp), color = colorResource(id = R.color.primaryMain))
            NumberWheel(range = 0..59, current = minute, onValueChange = { minute = it })
        }
        
        Spacer(Modifier.height(40.dp))
        Button(
            onClick = { onTimeSelected(hour, minute) },
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.primaryMain))
        ) {
            Text("ПРИМЕНИТЬ", fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun NumberWheel(
    range: IntRange,
    current: Int,
    onValueChange: (Int) -> Unit
) {
    val itemsList = remember(range) { range.toList() }
    val size = itemsList.size
    val count = 10000 
    
    val initialIndex = remember {
        val mid = count / 2
        mid - (mid % size) + itemsList.indexOf(current).coerceAtLeast(0)
    }
    
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .map { index -> itemsList[index % size] }
            .distinctUntilChanged()
            .collectLatest { newValue ->
                onValueChange(newValue)
            }
    }

    Box(modifier = Modifier.height(180.dp).width(120.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(64.dp), 
            color = colorResource(id = R.color.primaryLight).copy(alpha = 0.2f), 
            shape = RoundedCornerShape(16.dp)
        ) {}
        
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 58.dp)
        ) {
            items(count) { index ->
                val value = itemsList[index % size]
                val isSelected = value == current

                Box(modifier = Modifier.height(64.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = String.format("%02d", value),
                        fontSize = if (isSelected) 36.sp else 24.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        color = if (isSelected) colorResource(id = R.color.primaryMain) else colorResource(id = R.color.textSecondary).copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
