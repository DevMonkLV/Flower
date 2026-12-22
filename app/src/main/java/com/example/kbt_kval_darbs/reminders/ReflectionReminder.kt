package com.example.kbt_kval_darbs.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.annotation.SuppressLint
import androidx.core.content.ContextCompat
import com.example.kbt_kval_darbs.MainActivity
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.DiarySettings
import com.example.kbt_kval_darbs.database.CbtDatabase
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReflectionReminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(DiarySettings.PREFERENCES, Context.MODE_PRIVATE)
        val settings = DiarySettings.readFrom(prefs)
        schedule(context, settings)
        if (intent.action != ACTION_REMIND || !settings.remindersEnabled || !canNotify(context)) return

        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (CbtDatabase.getDatabase(app).cbtEntryDao().hasPending() &&
                    DiarySettings.readFrom(prefs).remindersEnabled && canNotify(app)
                ) {
                    notifyUser(app)
                }
            } catch (_: android.database.sqlite.SQLiteException) {
                // Storage may be unavailable. The next daily reminder is already scheduled.
            } catch (_: SecurityException) {
                // Notification permission may have changed since the preceding check.
            } catch (_: IllegalStateException) {
                // An unsupported database version must not be changed by background work.
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_REMIND = "com.example.kbt_kval_darbs.REFLECT"
        private const val CHANNEL = "reflection"
        private const val REMINDER_ID = 24

        fun canNotify(context: Context): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java)
            val granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            return granted && manager.areNotificationsEnabled() &&
                manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
        }

        fun schedule(context: Context, settings: DiarySettings) {
            val alarm = context.getSystemService(AlarmManager::class.java)
            val intent = Intent(context, ReflectionReminder::class.java).setAction(ACTION_REMIND)
            val operation = PendingIntent.getBroadcast(context, REMINDER_ID, intent, PendingIntent.FLAG_IMMUTABLE)
            if (!settings.remindersEnabled) {
                alarm.cancel(operation)
                context.getSystemService(NotificationManager::class.java).cancel(REMINDER_ID)
                return
            }
            val trigger = nextReminder(ZonedDateTime.now(), settings.reminderMinutes)
            alarm.set(AlarmManager.RTC_WAKEUP, trigger.toInstant().toEpochMilli(), operation)
        }

        internal fun nextReminder(now: ZonedDateTime, minutes: Int): ZonedDateTime {
            val today = now.toLocalDate()
            val time = java.time.LocalTime.of(minutes / 60, minutes % 60)
            val next = today.atTime(time).atZone(now.zone)
            return if (next.isAfter(now)) next else today.plusDays(1).atTime(time).atZone(now.zone)
        }

        @SuppressLint("MissingPermission")
        private fun notifyUser(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val title = context.getString(R.string.reflection_reminders)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, title, NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(
                context,
                REMINDER_ID,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            val notification = Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_flower_mark)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.reminder_notification))
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            manager.notify(REMINDER_ID, notification)
        }
    }
}
