package com.jg.nimble

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jg.nimble.data.AppDatabase
import com.jg.nimble.data.CalendarSyncHelper
import com.jg.nimble.data.TaskRepository
import com.jg.nimble.overlay.OverlayService
import com.jg.nimble.ui.MainScreen
import com.jg.nimble.ui.TaskViewModel
import com.jg.nimble.ui.theme.NimbleNotesTheme

class MainActivity : ComponentActivity() {

    private val database by lazy { AppDatabase.getInstance(applicationContext) }
    private val calendarHelper by lazy { CalendarSyncHelper(applicationContext) }
    private val repository by lazy { TaskRepository(database.taskDao(), calendarHelper) }

    private val viewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var hasCalendarPermission by remember {
                mutableStateOf(calendarHelper.hasCalendarPermission())
            }
            var hasOverlayPermission by remember {
                mutableStateOf(Settings.canDrawOverlays(this))
            }

            val calendarPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                hasCalendarPermission = permissions.values.all { it }
            }

            // Atualiza as permissões e inicia o traço flutuante ao voltar das Configurações
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        hasCalendarPermission = calendarHelper.hasCalendarPermission()
                        hasOverlayPermission = Settings.canDrawOverlays(this@MainActivity)
                        if (hasOverlayPermission) {
                            OverlayService.start(this@MainActivity)
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // Inicia o serviço se já tiver permissão e pede acesso à Agenda na primeira abertura
            LaunchedEffect(Unit) {
                if (hasOverlayPermission) {
                    OverlayService.start(this@MainActivity)
                }
                if (!hasCalendarPermission) {
                    calendarPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR
                        )
                    )
                }
            }

            NimbleNotesTheme {
                MainScreen(
                    viewModel = viewModel,
                    hasCalendarPermission = hasCalendarPermission,
                    hasOverlayPermission = hasOverlayPermission,
                    onRequestCalendarPermission = {
                        calendarPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR
                            )
                        )
                    },
                    onRequestOverlayPermission = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            "package:$packageName".toUri()
                        )
                        startActivity(intent)
                    }
                )
            }
        }
    }
}