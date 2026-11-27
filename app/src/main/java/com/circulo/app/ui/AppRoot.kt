package com.circulo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.annotation.DrawableRes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.circulo.app.ui.profile.EditProfileScreen
import com.circulo.app.ui.profile.MyProfileScreen
import com.circulo.app.ui.settings.SettingsScreen
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

object Routes {
    @Serializable object Home
    @Serializable data class Contact(val uid: String)
    @Serializable object EditProfile
    @Serializable object AddContact
    @Serializable data class GroupEdit(val id: String)
    @Serializable object WeeklyMedia
}

// Orden = orden en la barra (izq → der). CIRCLES es el botón central.
private enum class Tab(val label: String, @DrawableRes val icon: Int, @DrawableRes val selected: Int) {
    FEED("Novedades", R.drawable.nav_feed, R.drawable.nav_feed_sel),
    CONTACTS("Contactos", R.drawable.nav_contacts, R.drawable.nav_contacts_sel),
    CIRCLES("Mis Círculos", R.drawable.ic_launcher_monochrome, R.drawable.ic_launcher_monochrome),
    ME("Yo", R.drawable.nav_me, R.drawable.nav_me_sel),
    SETTINGS("Ajustes", R.drawable.nav_settings, R.drawable.nav_settings_sel),
}

@Composable
fun AppRoot(vm: AppViewModel, pendingOpen: String?, onOpenConsumed: () -> Unit) {
    val auth by vm.authState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, contentWindowInsets = WindowInsets(0)) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (auth) {
                AuthState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                AuthState.SignedOut -> AuthScreen(vm)
                AuthState.NeedsProfile -> EditProfileScreen(vm, onboarding = true, onDone = {}, onBack = {})
                AuthState.Ready -> MainNav(vm, pendingOpen, onOpenConsumed)
            }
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

    NavHost(nav, startDestination = Routes.Home) {
        composable<Routes.Home> {
            val reqs by vm.requests.collectAsStateWithLifecycle()
            Scaffold(
                bottomBar = {
                    CirculoBottomBar(
                        items = Tab.entries.map {
                            BarItem(
                                it.label, painterResource(it.icon), painterResource(it.selected),
                                badge = if (it == Tab.CONTACTS) reqs.size else 0,
                            )
                        },
                        position = pager.currentPage + pager.currentPageOffsetFraction,
                        onSelect = { scope.launch { pager.animateScrollToPage(it) } },
                        // Deslizar el dedo por la barra arrastra las páginas en vivo
                        onScrub = { p ->
                            val page = p.roundToInt()
                            scope.launch { pager.scrollToPage(page, p - page) }
                        },
                        onScrubEnd = { scope.launch { pager.animateScrollToPage(pager.currentPage) } },
                        centerIndex = Tab.CIRCLES.ordinal,
                        centerPainter = painterResource(R.drawable.ic_launcher_monochrome),
                    )
                },
            ) { pad ->
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.padding(pad).fillMaxSize(),
                    beyondViewportPageCount = 1,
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
                        )
                        Tab.ME -> MyProfileScreen(
                            vm,
                            onEdit = { nav.navigate(Routes.EditProfile) },
                            onWeekly = { nav.navigate(Routes.WeeklyMedia) },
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
        composable<Routes.WeeklyMedia> { WeeklyMediaScreen(vm, onBack = { nav.popBackStack() }) }
    }
}
