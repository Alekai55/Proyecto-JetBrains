package com.circulo.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import androidx.work.*
import com.circulo.app.MainActivity
import com.circulo.app.R
import com.circulo.app.data.FeedEvent
import com.circulo.app.data.MediaType
import com.circulo.app.data.ServiceLocator
import com.circulo.app.util.Birthdays
import com.circulo.app.util.Weeks
import com.circulo.app.widget.GroupWidget
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

object Notifier {
    const val CH_CHANGES = "changes"
    const val CH_MEDIA = "media"
    const val CH_BIRTHDAY = "birthdays"
    const val CH_WEEKLY = "weekly"

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        listOf(
            NotificationChannel(CH_CHANGES, "Cambios de tus contactos", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CH_MEDIA, "Recomendaciones de tu círculo", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(CH_BIRTHDAY, "Cumpleaños", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CH_WEEKLY, "Pregunta diaria", NotificationManager.IMPORTANCE_DEFAULT),
        ).forEach(nm::createNotificationChannel)
    }

    fun show(ctx: Context, id: Int, channel: String, title: String, text: String, open: String) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) return
        val intent = Intent(ctx, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN, open)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = PendingIntent.getActivity(ctx, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            // Datos personales de contactos: no mostrarlos en la pantalla de bloqueo
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(ctx, channel)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("Círculo")
                    .setContentText("Tienes novedades en tu círculo")
                    .build(),
            )
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }
}

object Scheduler {
    private const val UPDATES = "updates"
    private const val WEEKLY = "weekly"
    private const val DAILY = "daily_reminder"

    fun scheduleAll(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)
        val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        wm.enqueueUniquePeriodicWork(
            UPDATES, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UpdatesWorker>(3, TimeUnit.HOURS).setConstraints(net).build(),
        )

        // Cada día a las 21:00: "¿qué has visto hoy?" (antes era semanal, el domingo)
        wm.cancelUniqueWork(WEEKLY)
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(21, 0)
        if (next.isBefore(now)) next = next.plusDays(1)
        wm.enqueueUniquePeriodicWork(
            DAILY, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeeklyReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES).build(),
        )
    }

    fun runNow(ctx: Context) {
        WorkManager.getInstance(ctx).enqueue(OneTimeWorkRequestBuilder<UpdatesWorker>().build())
    }
}

/** Revisa novedades de los contactos y genera notificaciones locales (no requiere servidor). */
class UpdatesWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        ServiceLocator.init(applicationContext)
        val repo = ServiceLocator.repo
        val store = ServiceLocator.settings
        if (repo.uid == null) return Result.success()
        val s = store.settings.first()
        val now = System.currentTimeMillis()
        val since = store.lastCheck().takeIf { it > 0 } ?: (now - 86_400_000L)

        return runCatching {
            val ids = repo.contactIds()
            val events = repo.eventsSince(since)
            val profiles = repo.contactProfiles(ids)
            val ctx = applicationContext

            if (s.notifyChanges) {
                val changes = events.filter { it.kind == FeedEvent.KIND_CHANGE }
                if (changes.size <= 4) changes.forEach {
                    Notifier.show(ctx, it.id.hashCode(), Notifier.CH_CHANGES, it.ownerName, it.text, "contact:${it.ownerUid}")
                } else Notifier.show(
                    ctx, 1001, Notifier.CH_CHANGES, "${changes.size} novedades en tu círculo",
                    changes.take(5).joinToString("\n") { it.text }, "feed",
                )
            }

            if (s.notifyMedia) {
                val week = Weeks.current()
                val groups = runCatching { repo.groups() }.getOrDefault(emptyList())
                events.filter { it.kind == FeedEvent.KIND_MEDIA }
                    .distinctBy { it.mediaTitle.lowercase() }
                    .take(3)
                    .forEach { e ->
                        val key = e.mediaTitle.lowercase()
                        val people = profiles.filter { p -> p.recentMedia.any { it.key == key } }
                        val type = MediaType.of(e.mediaType)
                        val text = if (people.size <= 1) e.text else {
                            val uids = people.map { it.uid }.toSet()
                            val g = groups.filter { gr -> uids.all { it in gr.memberIds } }.minByOrNull { it.memberIds.size }
                            val plural = type.verb.replace("ha ", "han ")
                            when {
                                g != null -> "Tu grupo ${g.emoji} ${g.name} $plural esta semana ${e.mediaTitle}"
                                else -> "${people.size} personas de tu círculo $plural esta semana ${e.mediaTitle}: " +
                                    people.take(3).joinToString(", ") { it.displayName }
                            }
                        }
                        Notifier.show(ctx, ("m" + key).hashCode(), Notifier.CH_MEDIA, "${type.emoji} Recomendación", text, "feed")
                    }
            }

            val today = LocalDate.now().toString()
            if (s.notifyBirthdays && store.lastBirthdayDay() != today) {
                profiles.filter { Birthdays.isToday(it.birthday) }.forEach { p ->
                    Notifier.show(
                        ctx, ("b" + p.uid).hashCode(), Notifier.CH_BIRTHDAY,
                        "🎂 Hoy es el cumpleaños de ${p.displayName}",
                        "¡Cumple ${(Birthdays.age(p.birthday) ?: 0)}! Toca para llamarle o escribirle.", "contact:${p.uid}",
                    )
                }
                store.setLastBirthdayDay(today)
            }

            store.setLastCheck(now)
            GroupWidget().updateAll(ctx)
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

/** "¿Has visto o jugado algo esta semana?" */
class WeeklyReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        ServiceLocator.init(applicationContext)
        val repo = ServiceLocator.repo
        val uid = repo.uid ?: return Result.success()
        if (!ServiceLocator.settings.settings.first().weeklyReminder) return Result.success()
        val me = runCatching { repo.myFullProfile() }.getOrNull()
        if (me?.recentMedia?.any { it.day == com.circulo.app.util.Days.today() } == true) return Result.success()
        Notifier.show(
            applicationContext, 2001, Notifier.CH_WEEKLY,
            "🍿 ¿Qué has visto o jugado hoy?",
            "Cuéntaselo a tu círculo y descubre qué recomiendan ellos.", "media",
        )
        return Result.success()
    }
}
