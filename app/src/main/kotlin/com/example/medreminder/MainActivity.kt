package com.example.medreminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            MedReminderApp()
        }
    }
}

@Composable
fun MedReminderApp() {
    val context = LocalContext.current
    val viewModel: ReminderViewModel = viewModel()
    val lifecycleOwner = LocalLifecycleOwner.current
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    var showAddScreen by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<Reminder?>(null) }
    
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    var hasExactAlarmPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else true
        )
    }

    var canDrawOverlays by remember {
        mutableStateOf(Settings.canDrawOverlays(context))
    }

    var canUseFullScreenIntent by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                notificationManager.canUseFullScreenIntent()
            } else true
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    hasExactAlarmPermission = alarmManager.canScheduleExactAlarms()
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    canUseFullScreenIntent = notificationManager.canUseFullScreenIntent()
                }
                canDrawOverlays = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted -> hasNotificationPermission = isGranted }

    val shouldShowWarning = !hasNotificationPermission || !hasExactAlarmPermission || !canDrawOverlays || !canUseFullScreenIntent

    val reminderEntities by viewModel.allReminders.collectAsState(initial = emptyList())
    val reminders = remember(reminderEntities) {
        reminderEntities.map { viewModel.toReminder(it) }
    }
    
    // Используем State для отслеживания загрузки профиля
    val medicalProfile by viewModel.medicalProfile.collectAsState(initial = null)
    val wellBeingEntries by viewModel.allWellBeingEntries.collectAsState(initial = emptyList())
    val history by viewModel.todayHistory.collectAsState(initial = emptyList())

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showAddScreen || editingReminder != null) {
                    AddReminderScreen(
                        initialReminder = editingReminder,
                        onSave = { id, name, times, schedule, selectedDays, notificationType, soundName, iconType, doctorNote ->
                            val updatedReminder = Reminder(id, name, times, true, schedule, selectedDays, notificationType, soundName, doctorNote, iconType)
                            if (id == 0) viewModel.addReminder(viewModel.toEntity(updatedReminder))
                            else viewModel.updateReminder(viewModel.toEntity(updatedReminder))
                            showAddScreen = false
                            editingReminder = null
                        },
                        onCancel = { showAddScreen = false; editingReminder = null }
                    )
                } else {
                    MainScreen(
                        reminders = reminders,
                        medicalProfile = medicalProfile,
                        wellBeingEntries = wellBeingEntries,
                        history = history,
                        onAddReminder = { showAddScreen = true },
                        onEditReminder = { editingReminder = it },
                        onDeleteReminder = { reminder ->
                            val entity = reminderEntities.find { it.id == reminder.id }
                            entity?.let { viewModel.deleteReminder(it) }
                        },
                        onToggleReminder = { reminder ->
                            val entity = reminderEntities.find { it.id == reminder.id }
                            entity?.let { 
                                viewModel.updateReminder(it.copy(isActive = !it.isActive))
                            }
                        },
                        onUpdateProfile = { viewModel.updateProfile(it) },
                        onAddWellBeing = { rating, note -> viewModel.addWellBeingEntry(rating, note) }
                    )

                    AnimatedVisibility(
                        visible = shouldShowWarning,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        PermissionBanner(
                            hasNotification = hasNotificationPermission,
                            hasExactAlarm = hasExactAlarmPermission,
                            hasOverlay = canDrawOverlays,
                            hasFullScreen = canUseFullScreenIntent,
                            onGrant = {
                                when {
                                    !canDrawOverlays -> {
                                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                        context.startActivity(intent)
                                    }
                                    !canUseFullScreenIntent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                                        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))
                                        context.startActivity(intent)
                                    }
                                    !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    !hasExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                        context.startActivity(intent)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionBanner(
    hasNotification: Boolean,
    hasExactAlarm: Boolean,
    hasOverlay: Boolean,
    hasFullScreen: Boolean,
    onGrant: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .padding(top = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFFFEBEE),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Color(0xFFFFCDD2))
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onGrant)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.White, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Warning, null, tint = Color(0xFFD32F2F))
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                val missing = mutableListOf<String>()
                if (!hasOverlay) missing.add("Всегда сверху")
                if (!hasFullScreen) missing.add("Полный экран")
                if (!hasNotification) missing.add("Уведомления")
                
                Text(
                    "Настройка будильника",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFFB71C1C)
                )
                Text(
                    "Разрешите: ${missing.joinToString(", ")}",
                    fontSize = 13.sp,
                    color = Color(0xFFD32F2F)
                )
            }
            
            Text(
                "ИСПРАВИТЬ",
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                color = Color(0xFFD32F2F),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
