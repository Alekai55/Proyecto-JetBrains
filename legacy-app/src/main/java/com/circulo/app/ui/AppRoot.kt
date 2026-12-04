package com.circulo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.circulo.app.R
import com.circulo.app.ui.auth.AuthScreen
import com.circulo.app.ui.components.BarItem
import com.circulo.app.ui.components.CirculoBottomBar
import com.circulo.app.ui.contacts.AddContactScreen
import com.circulo.app.ui.contacts.ContactDetailScreen
import com.circulo.app.ui.contacts.ContactsScreen
import com.circulo.app.ui.feed.FeedScreen
import com.circulo.app.ui.feed.WeeklyMediaScreen
import com.circulo.app.ui.groups.GroupEditScreen
import com.circulo.app.ui.groups.GroupsScreen
import com.circulo.app.ui.groups.SharedCircleCreateScreen
import com.circulo.app.ui.groups.SharedCircleScreen
import com.circulo.app.ui.profile.EditProfileScreen
import com.circulo.app.ui.profile.MyDataScreen
import com.circulo.app.ui.onboarding.OnboardingScreen
import com.circulo.app.ui.profile.MyProfileScreen
import com.circulo.app.ui.privacy.PreviewAsScreen
import com.circulo.app.ui.settings.SettingsScreen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

object Routes {
    @Serializable object Home
    @Serializable data class Contact(val uid: String)
    @Serializable object EditProfile
    @Serializable object AddContact
    @Serializable data class GroupEdit(val id: String)
    @Serializable object WeeklyMedia
    @Serializable data class PreviewAs(val uid: String)
    @Serializable object SharedCreate
    @Serializable object MyData
    @Serializable data class Shared(val id: String)
}

// Orden = orden en la barra (izq → der). CIRCLES es el botón central.
private enum class Tab(val label: String, val icon: @Composable () -> Painter, val selected: @Composable () -> Painter) {
    FEED("Novedades", { rememberVectorPainter(Icons.Outlined.AutoAwesome) }, { rememberVectorPainter(Icons.Filled.AutoAwesome) }),
    CONTACTS("Contactos", { painterResource(R.drawable.nav_contacts) }, { painterResource(R.drawable.nav_contacts_sel) }),
    CIRCLES("Mis Círculos", { painterResource(R.drawable.nav_circles) }, { painterResource(R.drawable.nav_circles) }),
    ME("Yo", { painterResource(R.drawable.nav_me) }, { painterResource(R.drawable.nav_me_sel) }),
    SETTINGS("Ajustes", { rememberVectorPainter(Icons.Outlined.Settings) }, { rememberVectorPainter(Icons.Filled.Settings) }),
}

@Composable
fun AppRoot(vm: AppViewModel, pendingOpen: String?, onOpenConsumed: () -> Unit) {
    val auth by vm.authState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val onboardingDone by vm.onboardingDone.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        if (onboardingDone == false) {
            // Primera vez: guía de bienvenida antes de todo
            OnboardingScreen(onFinish = { vm.setOnboardingDone(true) })
        } else when (auth) {
            AuthState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            AuthState.SignedOut -> AuthScreen(vm)
            AuthState.NeedsProfile -> EditProfileScreen(vm, onboarding = true, onDone = {}, onBack = {})
            AuthState.Ready -> MainNav(vm, pendingOpen, onOpenConsumed)
        }
        // Alertas arriba: abajo tapaban la barra inferior
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp),
        ) { data ->
            Snackbar(data, shape = RoundedCornerShape(16.dp))
        }
    }
}

@Composable
private fun MainNav(vm: AppViewModel, pendingOpen: String?, onOpenConsumed: () -> Unit) {
    val nav = rememberNavController()
    val pager = rememberPagerState(initialPage = Tab.CIRCLES.ordinal) { Tab.entries.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pendingOpen) {
        when {
            pendingOpen == "media" -> nav.navigate(Routes.WeeklyMedia)
            pendingOpen == "feed" -> pager.scrollToPage(Tab.FEED.ordinal)
            pendingOpen?.startsWith("contact:") == true -> nav.navigate(Routes.Contact(pendingOpen.removePrefix("contact:")))
        }
        if (pendingOpen != null) onOpenConsumed()
    }

    // Refrescar novedades cada vez que se entra en la pestaña
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { if (it == Tab.FEED.ordinal) vm.refreshEvents() }
    }

    NavHost(nav, startDestination = Routes.Home) {
        composable<Routes.Home> {
            val reqs by vm.requests.collectAsStateWithLifecycle()
            Scaffold(
                bottomBar = {
                    val settings by vm.settings.collectAsStateWithLifecycle()
                    CirculoBottomBar(
                        items = Tab.entries.map {
                            BarItem(
                                it.label, it.icon(), it.selected(),
                                badge = if (it == Tab.CONTACTS) reqs.size else 0,
                            )
                        },
                        selected = pager.targetPage,
                        // Salto directo (sin pasar por las páginas intermedias)
                        onSelect = { scope.launch { pager.scrollToPage(it) } },
                        centerIndex = Tab.CIRCLES.ordinal,
                        showLabels = settings.showNavLabels,
                    )
                },
            ) { pad ->
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.padding(pad).fillMaxSize(),
                    beyondViewportPageCount = 1,
                    // Solo se cambia de pestaña con la barra inferior (al girar el dial se pasaba de pestaña sin querer)
                    userScrollEnabled = false,
                    key = { Tab.entries[it].name },
                ) { page ->
                    when (Tab.entries[page]) {
                        Tab.FEED -> FeedScreen(
                            vm,
                            onOpenContact = { nav.navigate(Routes.Contact(it)) },
                            onAddMedia = { nav.navigate(Routes.WeeklyMedia) },
                        )
                        Tab.CONTACTS -> ContactsScreen(
                            vm,
                            onOpen = { nav.navigate(Routes.Contact(it)) },
                            onAdd = { nav.navigate(Routes.AddContact) },
                        )
                        Tab.CIRCLES -> GroupsScreen(
                            vm,
                            onEdit = { nav.navigate(Routes.GroupEdit(it)) },
                            onOpenContact = { nav.navigate(Routes.Contact(it)) },
                            onCreateShared = { nav.navigate(Routes.SharedCreate) },
                            onOpenShared = { nav.navigate(Routes.Shared(it)) },
                        )
                        Tab.ME -> MyProfileScreen(
                            vm,
                            onMyData = { nav.navigate(Routes.MyData) },
                            onWeekly = { nav.navigate(Routes.WeeklyMedia) },
                            onPreviewAs = { nav.navigate(Routes.PreviewAs(it)) },
                        )
                        Tab.SETTINGS -> SettingsScreen(vm)
                    }
                }
            }
        }
        composable<Routes.Contact> {
            ContactDetailScreen(vm, it.toRoute<Routes.Contact>().uid, onBack = { nav.popBackStack() })
        }
        composable<Routes.EditProfile> {
            EditProfileScreen(vm, onboarding = false, onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() })
        }
        composable<Routes.AddContact> { AddContactScreen(vm, onBack = { nav.popBackStack() }) }
        composable<Routes.GroupEdit> {
            GroupEditScreen(vm, it.toRoute<Routes.GroupEdit>().id, onBack = { nav.popBackStack() })
        }
        composable<Routes.MyData> {
            MyDataScreen(vm, onBack = { nav.popBackStack() }, onEdit = { nav.navigate(Routes.EditProfile) })
        }
        composable<Routes.SharedCreate> {
            SharedCircleCreateScreen(vm, onBack = { nav.popBackStack() }, onCreated = { id ->
                nav.popBackStack()
                nav.navigate(Routes.Shared(id))
            })
        }
        composable<Routes.Shared> {
            SharedCircleScreen(
                vm, it.toRoute<Routes.Shared>().id,
                onBack = { nav.popBackStack() },
                onOpenContact = { uid -> nav.navigate(Routes.Contact(uid)) },
            )
        }
        composable<Routes.PreviewAs> {
            PreviewAsScreen(vm, it.toRoute<Routes.PreviewAs>().uid, onBack = { nav.popBackStack() })
        }
        composable<Routes.WeeklyMedia> { WeeklyMediaScreen(vm, onBack = { nav.popBackStack() }) }
    }
}
