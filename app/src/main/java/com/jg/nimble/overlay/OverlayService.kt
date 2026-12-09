package com.jg.nimble.overlay

import android.app.DatePickerDialog
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.jg.nimble.MainActivity
import com.jg.nimble.R
import com.jg.nimble.data.AppDatabase
import com.jg.nimble.data.CalendarSyncHelper
import com.jg.nimble.data.Task
import com.jg.nimble.data.TaskRepository
import com.jg.nimble.ui.theme.NimbleBlack
import com.jg.nimble.ui.theme.NimbleGrayMuted
import com.jg.nimble.ui.theme.NimbleNotesTheme
import com.jg.nimble.ui.theme.NimbleWhite
import com.jg.nimble.ui.theme.NimbleYellow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class OverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private lateinit var layoutParams: WindowManager.LayoutParams

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var repository: TaskRepository
    private var isExpanded by mutableStateOf(false)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val db = AppDatabase.getInstance(applicationContext)
        val calendarHelper = CalendarSyncHelper(applicationContext)
        repository = TaskRepository(db.taskDao(), calendarHelper)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupOverlayWindow()

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun setupOverlayWindow() {
        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 220
        }

        val themedContext = ContextThemeWrapper(this, R.style.Theme_Nimble)
        overlayView = ComposeView(themedContext).apply {
            setViewTreeLifecycleOwner(this@OverlayService)
            setViewTreeSavedStateRegistryOwner(this@OverlayService)
            setContent {
                NimbleNotesTheme {
                    if (isExpanded) {
                        QuickNoteBarView(
                            context = themedContext,
                            onDismiss = { setExpandedState(false) },
                            onSave = { title, desc, dateTime ->
                                serviceScope.launch {
                                    repository.add(
                                        Task(
                                            title = title.trim(),
                                            description = desc?.trim()?.takeIf { it.isNotEmpty() },
                                            dateTime = dateTime
                                        )
                                    )
                                    setExpandedState(false)
                                }
                            }
                        )
                    } else {
                        EdgeHandleView(onClick = { setExpandedState(true) })
                    }
                }
            }
        }

        windowManager.addView(overlayView, layoutParams)
    }

    private fun setExpandedState(expand: Boolean) {
        isExpanded = expand
        if (expand) {
            layoutParams.flags = layoutParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT
        } else {
            layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            layoutParams.width = WindowManager.LayoutParams.WRAP_CONTENT
        }
        overlayView?.let { windowManager.updateViewLayout(it, layoutParams) }
    }

    private fun buildNotification(): Notification {
        val channelId = "nimble_overlay_channel"
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelId,
            "Acesso rápido Nimble Notes",
            NotificationManager.IMPORTANCE_MIN
        )
        manager.createNotificationChannel(channel)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Nimble Notes ativo")
            .setContentText("Toque no traço na borda para anotar rápido")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        overlayView?.let { windowManager.removeView(it) }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

@Composable
private fun EdgeHandleView(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(12.dp)
            .height(68.dp)
            .background(
                color = NimbleYellow.copy(alpha = 0.85f),
                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
            )
            .border(
                width = 1.5.dp,
                color = NimbleBlack,
                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
            )
            .clickable { onClick() }
    )
}

@Composable
private fun QuickNoteBarView(
    context: Context,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String?, dateTime: Long?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var hasSchedule by remember { mutableStateOf(false) }

    val calendar = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
    }
    var selectedDateTime by remember { mutableStateOf(calendar.timeInMillis) }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale("pt", "BR")) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NimbleWhite,
        border = BorderStroke(2.dp, NimbleBlack),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Anotação rápida",
                    style = MaterialTheme.typography.titleMedium,
                    color = NimbleBlack
                )

                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Fechar",
                    tint = NimbleBlack,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { onDismiss() }
                )
            }

            HorizontalDivider(thickness = 1.5.dp, color = NimbleBlack)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NimbleWhite, RectangleShape)
                    .border(1.5.dp, NimbleBlack, RectangleShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (title.isEmpty()) {
                    Text(
                        text = "Título",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NimbleGrayMuted
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = NimbleBlack),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NimbleWhite, RectangleShape)
                    .border(1.5.dp, NimbleBlack, RectangleShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (description.isEmpty()) {
                    Text(
                        text = "Descrição(opcional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NimbleGrayMuted
                    )
                }
                BasicTextField(
                    value = description,
                    onValueChange = { description = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = NimbleBlack),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Linha de agendamento opcional + botão de salvar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { hasSchedule = !hasSchedule }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(if (hasSchedule) NimbleYellow else NimbleWhite, RectangleShape)
                            .border(1.5.dp, NimbleBlack, RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasSchedule) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Agendar",
                                tint = NimbleBlack,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Adicionar a agenda",
                        style = MaterialTheme.typography.labelMedium,
                        color = NimbleBlack
                    )
                }

                if (!hasSchedule) {
                    Button(
                        onClick = { onSave(title, description, null) },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, NimbleBlack),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NimbleYellow,
                            contentColor = NimbleBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Salvar anotação",
                            tint = NimbleBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (hasSchedule) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateTime }
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    cal.set(year, month, dayOfMonth)
                                    selectedDateTime = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        shape = RectangleShape,
                        border = BorderStroke(1.5.dp, NimbleBlack),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = dateFormatter.format(Date(selectedDateTime)),
                            color = NimbleBlack,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateTime }
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                    cal.set(Calendar.MINUTE, minute)
                                    cal.set(Calendar.SECOND, 0)
                                    selectedDateTime = cal.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        shape = RectangleShape,
                        border = BorderStroke(1.5.dp, NimbleBlack),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text(
                            text = timeFormatter.format(Date(selectedDateTime)),
                            color = NimbleBlack,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Button(
                        onClick = { onSave(title, description, selectedDateTime) },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, NimbleBlack),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NimbleYellow,
                            contentColor = NimbleBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Salvar anotação",
                            tint = NimbleBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}