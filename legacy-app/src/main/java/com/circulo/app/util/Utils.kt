package com.circulo.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale

object Weeks {
    fun current(date: LocalDate = LocalDate.now()): String =
        "%d-W%02d".format(date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
}

/** Días para "Mi día": fecha ISO (yyyy-MM-dd), últimos 7 días y etiquetas Hoy / Ayer / "lunes 1 dic". */
object Days {
    private val es = Locale.forLanguageTag("es-ES")
    fun today(): String = LocalDate.now().toString()
    fun parse(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()
    fun isRecent(s: String, days: Long = 7): Boolean =
        parse(s)?.let { !it.isAfter(LocalDate.now()) && ChronoUnit.DAYS.between(it, LocalDate.now()) < days } ?: false
    fun label(s: String): String {
        val d = parse(s) ?: return ""
        return when (ChronoUnit.DAYS.between(d, LocalDate.now())) {
            0L -> "Hoy"
            1L -> "Ayer"
            else -> d.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", es)).replaceFirstChar { it.uppercase() }
        }
    }
}

object Birthdays {
    private val es = Locale.forLanguageTag("es-ES")

    fun parse(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()

    fun next(birthday: LocalDate, today: LocalDate = LocalDate.now()): LocalDate {
        val safe = { y: Int -> runCatching { birthday.withYear(y) }.getOrElse { LocalDate.of(y, 2, 28) } }
        val thisYear = safe(today.year)
        return if (thisYear.isBefore(today)) safe(today.year + 1) else thisYear
    }

    fun daysUntil(s: String): Long? = parse(s)?.let { ChronoUnit.DAYS.between(LocalDate.now(), next(it)) }

    fun isToday(s: String): Boolean = parse(s)?.let { it.monthValue == LocalDate.now().monthValue && it.dayOfMonth == LocalDate.now().dayOfMonth } ?: false

    fun pretty(s: String): String = parse(s)?.format(DateTimeFormatter.ofPattern("d 'de' MMMM", es)) ?: ""

    fun age(s: String): Int? = parse(s)?.let { ChronoUnit.YEARS.between(it, LocalDate.now()).toInt() }

    fun countdown(s: String): String = when (val d = daysUntil(s)) {
        null -> ""
        0L -> "¡Es hoy! 🎉"
        1L -> "Mañana"
        else -> "En $d días"
    }
}

/** Acciones que abren otras apps desde la tarjeta de contacto. */
object Actions {
    private fun Context.launch(i: Intent, fallback: Intent? = null) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            if (fallback != null) launch(fallback)
            else Toast.makeText(this, "No hay ninguna app para esto", Toast.LENGTH_SHORT).show()
        }
    }

    private fun clean(phone: String) = phone.filter { it.isDigit() || it == '+' }

    fun dialIntent(phone: String) = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${clean(phone)}"))

    fun call(ctx: Context, phone: String) = ctx.launch(dialIntent(phone))

    fun sms(ctx: Context, phone: String) = ctx.launch(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${clean(phone)}")))

    fun whatsapp(ctx: Context, phone: String) {
        val digits = clean(phone).removePrefix("+").let { if (it.length == 9) "34$it" else it }
        ctx.launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
    }

    fun maps(ctx: Context, address: String) {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(address)}")
        val google = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(address)}"))
        ctx.launch(google, fallback = Intent(Intent.ACTION_VIEW, uri).let { generic ->
            if (generic.resolveActivity(ctx.packageManager) != null) generic else web
        })
    }

    fun email(ctx: Context, email: String) = ctx.launch(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))

    /** Abre el calendario con un evento anual de día completo. */
    fun addBirthdayToCalendar(ctx: Context, name: String, birthday: String) {
        val date = Birthdays.parse(birthday) ?: return
        val next = Birthdays.next(date)
        val start = next.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val i = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, "🎂 Cumpleaños de $name")
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 86_400_000L)
            .putExtra(CalendarContract.Events.RRULE, "FREQ=YEARLY")
            .putExtra(CalendarContract.Events.DESCRIPTION, "Recordatorio creado con Círculo")
        ctx.launch(i)
    }

    fun shareText(ctx: Context, text: String) {
        ctx.launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Compartir"))
    }

    fun shareCode(ctx: Context, code: String, name: String) {
        val text = "¡Agrégame en Círculo! Mi código es $code — así siempre tendrás mis datos al día. ($name)"
        ctx.launch(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Compartir código"))
    }
}

/** Fotos de perfil: se reducen a 256 px y se guardan en Base64 en el propio perfil (sin Firebase Storage). */
object Images {
    fun uriToBase64(ctx: Context, uri: Uri, size: Int = 256): String? = runCatching {
        val src: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, _, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                d.setTargetSampleSize(4)
            }
        } else {
            @Suppress("DEPRECATION") MediaStore.Images.Media.getBitmap(ctx.contentResolver, uri)
        }
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, size, size, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

    fun decode(b64: String): Bitmap? = if (b64.isBlank()) null else runCatching {
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }
