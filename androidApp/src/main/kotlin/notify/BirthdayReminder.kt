package com.circulo.android.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.circulo.android.BuildConfig
import com.circulo.android.MainActivity
import com.circulo.android.R
import com.circulo.android.circles.dialNumber
import com.circulo.data.Repositories
import com.circulo.data.SettingsStore
import com.circulo.domain.UserProfile
import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.Dates
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Un cumpleaños de hoy, listo para la notificación. */
data class BirthdayToday(val person: UserProfile, val age: Int?)

/** Contactos que cumplen años hoy. Quien nació un 29 de febrero lo celebra el 28 en los años no bisiestos. */
fun birthdaysToday(contacts: List<UserProfile>, today: LocalDate): List<BirthdayToday> = contacts.mapNotNull { person ->
    val birthday = Dates.parse(person.birthday) ?: return@mapNotNull null
    if (Birthdays.daysUntil(birthday, today) != 0) return@mapNotNull null
    BirthdayToday(person, Birthdays.nextAge(birthday, today).takeIf { it in 1..MAX_AGE })
}

/** "Hoy cumple 54 años." o "Hoy es su cumpleaños." si no se sabe el año. */
fun birthdayText(birthday: BirthdayToday): String = birthday.age?.let { "Hoy cumple $it años." } ?: "Hoy es su cumpleaños."

private const val MAX_AGE = 130

/** Recordatorio diario, a las 9:00, de los cumpleaños de tus contactos. Solo en el móvil, sin servidor. */
object BirthdayReminder {
    private const val WORK = "birthdays"
    private const val CHANNEL = "birthdays"
    private const val HOUR = 9

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        val next = now.toLocalDate().atTime(HOUR, 0).let { if (it.isAfter(now)) it else it.plusDays(1) }
        val request = PeriodicWorkRequestBuilder<BirthdayWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun canNotify(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, birthday: BirthdayToday) {
        if (!canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Cumpleaños", NotificationManager.IMPORTANCE_DEFAULT))
        val person = birthday.person
        val id = person.uid.hashCode()
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Cumpleaños de ${person.displayName}")
            .setContentText(birthdayText(birthday))
            .setContentIntent(open)
            .setAutoCancel(true)
            // En la pantalla de bloqueo no se ve de quién es el cumpleaños.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_launcher_monochrome)
                    .setContentTitle("Círculo")
                    .setContentText("Hoy hay un cumpleaños en tu gente")
                    .build(),
            )
        if (person.phone.isNotBlank()) {
            val dial = PendingIntent.getActivity(
                context,
                id + 1,
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${dialNumber(person.phone)}")),
                PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Llamar", dial)
        }
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}

/** Mira los contactos una vez al día; si no hay sesión o el aviso está apagado, no hace nada. */
class BirthdayWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!SettingsStore().appSettings.value.notifyBirthdays || !BirthdayReminder.canNotify(applicationContext)) return Result.success()
        val repository = Repositories.get(BuildConfig.USE_FIREBASE)
        repository.currentUid.first() ?: return Result.success()
        val contacts = withTimeoutOrNull(TIMEOUT_MS) { repository.contacts().first() } ?: return Result.retry()
        birthdaysToday(contacts, Dates.today()).forEach { BirthdayReminder.show(applicationContext, it) }
        return Result.success()
    }

    private companion object {
        const val TIMEOUT_MS = 20_000L
    }
}
