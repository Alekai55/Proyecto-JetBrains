package com.circulo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.circulo.app.ui.auth.AuthScreen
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
import kotlinx.serialization.Serializable

object Routes {
    @Serializable object Home
    @Serializable data class Contact(val uid: String)
    @Serializable object EditProfile
    @Serializable object AddContact
    @Serializable data class GroupEdit(val id: String)
    @Serializable object Settings
    @Serializable object WeeklyMedia
}

private enum class Tab(val label: String, val icon: ImageVector, val selected: ImageVector) {
    CONTACTS("Contactos", Icons.Outlined.People, Icons.Filled.People),
    FEED("Novedades", Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    GROUPS("Grupos", Icons.Outlined.Workspaces, Icons.Filled.Workspaces),
    ME("Yo", Icons.Outlined.AccountCircle, Icons.Filled.AccountCircle),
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
    var tab by rememberSaveable { mutableStateOf(Tab.CONTACTS) }

    LaunchedEffect(pendingOpen) {
        when {
            pendingOpen == "media" -> nav.navigate(Routes.WeeklyMedia)
            pendingOpen == "feed" -> tab = Tab.FEED
            pendingOpen?.startsWith("contact:") == true -> nav.navigate(Routes.Contact(pendingOpen.removePrefix("contact:")))
        }
        if (pendingOpen != null) onOpenConsumed()
    }

    NavHost(nav, startDestination = Routes.Home) {
        composable<Routes.Home> {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        val reqs by vm.requests.collectAsStateWithLifecycle()
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                label = { Text(t.label) },
                                icon = {
                                    BadgedBox(badge = { if (t == Tab.CONTACTS && reqs.isNotEmpty()) Badge { Text("${reqs.size}") } }) {
                                        Icon(if (tab == t) t.selected else t.icon, t.label)
                                    }
                                },
                            )
                        }
                    }
                },
            ) { pad ->
                Box(Modifier.padding(pad)) {
                    when (tab) {
                        Tab.CONTACTS -> ContactsScreen(
                            vm,
                            onOpen = { nav.navigate(Routes.Contact(it)) },
                            onAdd = { nav.navigate(Routes.AddContact) },
                        )
                        Tab.FEED -> FeedScreen(
                            vm,
                            onOpenContact = { nav.navigate(Routes.Contact(it)) },
                            onAddMedia = { nav.navigate(Routes.WeeklyMedia) },
                        )
                        Tab.GROUPS -> GroupsScreen(
                            vm,
                            onEdit = { nav.navigate(Routes.GroupEdit(it)) },
                            onOpenContact = { nav.navigate(Routes.Contact(it)) },
                        )
                        Tab.ME -> MyProfileScreen(
                            vm,
                            onEdit = { nav.navigate(Routes.EditProfile) },
                            onSettings = { nav.navigate(Routes.Settings) },
                            onWeekly = { nav.navigate(Routes.WeeklyMedia) },
                        )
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
        composable<Routes.Settings> { SettingsScreen(vm, onBack = { nav.popBackStack() }) }
        composable<Routes.WeeklyMedia> { WeeklyMediaScreen(vm, onBack = { nav.popBackStack() }) }
    }
}
