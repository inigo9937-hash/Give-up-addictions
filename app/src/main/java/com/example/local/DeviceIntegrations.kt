package com.example.local

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.Calendar
import java.util.UUID

object NotificationHelper {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_SHIELD = "shield_alerts"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminders = NotificationChannel(
                CHANNEL_REMINDERS,
                "Recordatorios",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val shield = NotificationChannel(
                CHANNEL_SHIELD,
                "Modo Escudo y Geovallas",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(reminders)
            nm.createNotificationChannel(shield)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun showShieldAlert(context: Context, zoneLabel: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("activate_shield", true)
        }
        val pi = PendingIntent.getActivity(
            context, 1001, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SHIELD)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⚠️ Zona de riesgo detectada")
            .setContentText("$zoneLabel — Toca para activar Modo Escudo y respiración guiada.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(context).notify(zoneLabel.hashCode(), notification)
    }

    @SuppressLint("MissingPermission")
    fun showReminder(context: Context, message: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val openIntent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 1002, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Reborn")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(context).notify(2002, notification)
    }

    fun scheduleDailyReminder(context: Context, hour: Int, message: String) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra("message", message)
        }
        val pi = PendingIntent.getBroadcast(
            context, 3001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }
}

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            Log.w("GeofenceReceiver", "Geofence error: ${event.errorCode}")
            return
        }
        if (event.geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER) {
            val zoneName = event.triggeringGeofences?.firstOrNull()?.requestId ?: "Zona de riesgo"
            NotificationHelper.showShieldAlert(context, zoneName)
        }
    }
}

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val msg = intent.getStringExtra("message")
            ?: "Un día más cuidando tu Árbol de Vida en Reborn."
        NotificationHelper.showReminder(context, msg)
    }
}

object GeofenceManager {
    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val loc = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
                ?: client.lastLocation.await()
            loc?.let { it.latitude to it.longitude }
        } catch (e: Exception) {
            Log.w("GeofenceManager", "Unable to get location: ${e.message}")
            null
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun registerZone(context: Context, zone: GeofenceZoneEntity): Boolean {
        if (!hasLocationPermission(context)) return false
        return try {
            val client = LocationServices.getGeofencingClient(context)
            val geofence = Geofence.Builder()
                .setRequestId(zone.label)
                .setCircularRegion(zone.latitude, zone.longitude, zone.radiusMeters.coerceAtLeast(100f))
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build()
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofence(geofence)
                .build()
            val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                zone.label.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            client.addGeofences(request, pi).await()
            true
        } catch (e: Exception) {
            Log.w("GeofenceManager", "Geofence registration skipped on device: ${e.message}")
            false
        }
    }

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }
}

data class CalendarRiskEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val matchedKeyword: String,
)

object CalendarRiskScanner {
    fun hasCalendarPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun scanUpcomingRisks(context: Context, keywordsCsv: String): List<CalendarRiskEvent> {
        if (!hasCalendarPermission(context)) return emptyList()
        val keywords = keywordsCsv.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (keywords.isEmpty()) return emptyList()

        val now = System.currentTimeMillis()
        val twoWeeks = now + 14L * 86_400_000L
        val risks = mutableListOf<CalendarRiskEvent>()
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
        )
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val args = arrayOf(now.toString(), twoWeeks.toString())

        try {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                args,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                val startIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
                while (cursor.moveToNext() && risks.size < 15) {
                    val title = cursor.getString(titleIdx) ?: continue
                    val lower = title.lowercase()
                    val matched = keywords.firstOrNull { lower.contains(it) }
                    if (matched != null) {
                        risks.add(
                            CalendarRiskEvent(
                                id = cursor.getLong(idIdx),
                                title = title,
                                startMillis = cursor.getLong(startIdx),
                                matchedKeyword = matched,
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("CalendarRiskScanner", "Calendar scan failed: ${e.message}")
        }
        return risks
    }

    fun analyzeManualTitle(title: String, keywordsCsv: String): String? {
        val lower = title.lowercase()
        return keywordsCsv.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .firstOrNull { lower.contains(it) }
    }
}

object PhotoVaultStorage {
    fun copyUriToPrivateVault(context: Context, userId: String, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "reborn_photos/$userId").apply { mkdirs() }
            val outFile = File(dir, "photo_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            outFile.absolutePath
        } catch (e: Exception) {
            Log.w("PhotoVaultStorage", "Copy failed: ${e.message}")
            null
        }
    }

    fun wipeUserPhotos(context: Context, userId: String) {
        File(context.filesDir, "reborn_photos/$userId").deleteRecursively()
    }
}
