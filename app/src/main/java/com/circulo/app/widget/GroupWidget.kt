package com.circulo.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.circulo.app.MainActivity
import com.circulo.app.data.ContactGroup
import com.circulo.app.data.ServiceLocator
import com.circulo.app.data.UserProfile
import com.circulo.app.util.Actions
import com.circulo.app.util.Birthdays
import com.circulo.app.util.Images

/** Widget de pantalla de inicio: un grupo con botón de llamada por persona. */
class GroupWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        val GROUP_KEY = stringPreferencesKey("group_id")
    }

    private data class Member(val p: UserProfile, val avatar: Bitmap?)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        ServiceLocator.init(context)
        val repo = ServiceLocator.repo
        val groupId = getAppWidgetState<Preferences>(context, id)[GROUP_KEY]

        val group: ContactGroup? = if (repo.uid == null) null else runCatching {
            (groupId?.let { repo.group(it) }) ?: repo.groups().minByOrNull { it.name }
        }.getOrNull()
        val members = group?.memberIds.orEmpty().mapNotNull { uid ->
            runCatching { repo.getProfile(uid) }.getOrNull()
        }.sortedBy { it.displayName.lowercase() }.map { Member(it, Images.decode(it.photo)?.let(::circle)) }

        provideContent {
            GlanceTheme { Content(group, members) }
        }
    }

    @Composable
    private fun Content(group: ContactGroup?, members: List<Member>) {
        val ctx = LocalContext.current
        val openApp = actionStartActivity(Intent(ctx, MainActivity::class.java))
        Column(
            GlanceModifier.fillMaxSize().background(GlanceTheme.colors.widgetBackground).cornerRadius(24.dp).padding(12.dp),
        ) {
            Text(
                if (group == null) "Círculo" else "${group.emoji} ${group.name}",
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.clickable(openApp).padding(bottom = 8.dp),
            )
            when {
                group == null -> Text(
                    "Crea un grupo en la app y vuelve a añadir el widget",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.clickable(openApp),
                )
                members.isEmpty() -> Text("Este grupo no tiene miembros", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
                else -> LazyColumn {
                    items(members, itemId = { it.p.uid.hashCode().toLong() }) { m -> MemberRow(m) }
                }
            }
        }
    }

    @Composable
    private fun MemberRow(m: Member) {
        val ctx = LocalContext.current
        val open = actionStartActivity(
            Intent(ctx, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "contact:${m.p.uid}")
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        Row(
            GlanceModifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(GlanceModifier.defaultWeight().clickable(open), verticalAlignment = Alignment.CenterVertically) {
                if (m.avatar != null) {
                    Image(ImageProvider(m.avatar), m.p.displayName, GlanceModifier.size(36.dp))
                } else {
                    Box(
                        GlanceModifier.size(36.dp).cornerRadius(18.dp).background(GlanceTheme.colors.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(m.p.displayName.take(1).uppercase(), style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontWeight = FontWeight.Bold))
                    }
                }
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    Text(m.p.displayName, maxLines = 1, style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium))
                    val sub = if (Birthdays.daysUntil(m.p.birthday)?.let { it <= 7 } == true) "🎂 " + Birthdays.countdown(m.p.birthday) else m.p.status
                    if (sub.isNotBlank()) Text(sub, maxLines = 1, style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
                }
            }
            if (m.p.phone.isNotBlank()) {
                Box(
                    GlanceModifier.size(40.dp).cornerRadius(20.dp).background(GlanceTheme.colors.primary)
                        .clickable(actionStartActivity(Actions.dialIntent(m.p.phone))),
                    contentAlignment = Alignment.Center,
                ) { Text("📞", style = TextStyle(fontSize = 16.sp)) }
            }
        }
    }

    private fun circle(src: Bitmap): Bitmap {
        val size = minOf(src.width, src.height, 128)
        val scaled = Bitmap.createScaledBitmap(src, size, size, true)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
        Canvas(out).drawCircle(size / 2f, size / 2f, size / 2f, paint)
        return out
    }
}

class GroupWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GroupWidget()
}
