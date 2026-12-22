package com.example.kbt_kval_darbs

import android.os.Bundle
import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.kbt_kval_darbs.data.models.DiarySettings
import com.example.kbt_kval_darbs.data.models.DiaryTheme
import com.example.kbt_kval_darbs.data.transfer.DiaryDocuments
import com.example.kbt_kval_darbs.reminders.ReflectionReminder
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.kbt_kval_darbs.database.CbtDatabase
import com.example.kbt_kval_darbs.data.repository.CbtRepository
import com.example.kbt_kval_darbs.ui.theme.KBT_Kval_DarbsTheme
import com.example.kbt_kval_darbs.ui.viewmodels.CbtViewModel

class MainActivity : AppCompatActivity() {
    private val diary by lazy {
        ViewModelProvider(this, viewModelFactory {
            initializer {
                val repository = CbtRepository(CbtDatabase.getDatabase(applicationContext).cbtEntryDao())
                CbtViewModel(
                    repository,
                    getSharedPreferences(DiarySettings.PREFERENCES, Context.MODE_PRIVATE),
                    DiaryDocuments(contentResolver, repository)
                )
            }
        })[CbtViewModel::class.java]
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(diary::export) }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(diary::previewImport)
    }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) changeReminder(true) else showNotificationSettings()
    }

    private fun changeReminder(enabled: Boolean) {
        when {
            !enabled || ReflectionReminder.canNotify(this) ->
                diary.updateSettings { it.copy(remindersEnabled = enabled) }
            Build.VERSION.SDK_INT >= 33 &&
                !getPreferences(MODE_PRIVATE).getBoolean("notification_requested", false) ->
                requestNotifications()
            Build.VERSION.SDK_INT >= 33 &&
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) ->
                AlertDialog.Builder(this)
                    .setMessage(R.string.reminder_permission_explanation)
                    .setPositiveButton(R.string.ok) { _, _ -> requestNotifications() }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            else -> showNotificationSettings()
        }
    }

    private fun requestNotifications() {
        getPreferences(MODE_PRIVATE).edit().putBoolean("notification_requested", true).apply()
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun showNotificationSettings() {
        AlertDialog.Builder(this)
            .setMessage(R.string.reminder_permission_explanation)
            .setPositiveButton(R.string.open_notification_settings) { _, _ ->
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val viewModel = diary

        setContent {
            val settings by diary.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.remindersEnabled, settings.reminderMinutes) {
                ReflectionReminder.schedule(applicationContext, settings)
            }
            val dark = when (settings.theme) {
                DiaryTheme.DARK -> true
                DiaryTheme.LIGHT -> false
                DiaryTheme.SYSTEM -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(transparent)
                        else SystemBarStyle.light(transparent, transparent),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(transparent)
                        else SystemBarStyle.light(transparent, transparent)
                )
            }
            KBT_Kval_DarbsTheme(darkTheme = dark) {
                KBT_Kval_DarbsApp(
                    viewModel = viewModel,
                    onExport = { exportLauncher.launch("flower_cbt_diary.csv") },
                    onImport = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                    onRemindersChange = ::changeReminder
                )
            }
        }
    }
}
