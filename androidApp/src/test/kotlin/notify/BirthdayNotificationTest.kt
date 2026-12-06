package com.circulo.android.notify

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.circulo.domain.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** La notificación de cumpleaños: texto, botón de llamar y versión discreta para la pantalla de bloqueo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BirthdayNotificationTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun showsWhoAndOffersToCall() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val mama = UserProfile(uid = "mama", firstName = "Carmen", alias = "Mamá", phone = "600 000 001")
        BirthdayReminder.show(context, BirthdayToday(mama, age = 54))

        val notification = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications.single()
        assertEquals("Cumpleaños de Mamá", notification.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals("Hoy cumple 54 años.", notification.extras.getString(NotificationCompat.EXTRA_TEXT))
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, notification.visibility)
        assertEquals("Hoy hay un cumpleaños en tu gente", notification.publicVersion.extras.getString(NotificationCompat.EXTRA_TEXT))

        val call = notification.actions.single()
        assertEquals("Llamar", call.title)
        val intent = shadowOf(call.actionIntent).savedIntent
        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:600000001", intent.data.toString())
    }
}
