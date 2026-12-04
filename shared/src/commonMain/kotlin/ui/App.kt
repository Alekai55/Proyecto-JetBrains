package com.circulo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.circulo.data.CirculoRepository
import com.circulo.data.DemoRepository
import com.circulo.data.ThemeMode
import com.circulo.ui.auth.AuthScreen
import com.circulo.ui.circles.CirclesScreen
import com.circulo.ui.circles.CreateCircleScreen
import com.circulo.ui.circles.PrivateCircleScreen
import com.circulo.ui.circles.SharedCircleScreen
import com.circulo.ui.components.DeviceContactsState
import com.circulo.ui.components.MessageBanner
import com.circulo.ui.components.TabBar
import com.circulo.ui.components.rememberDeviceContacts
import com.circulo.ui.contacts.AddContactScreen
import com.circulo.ui.contacts.AgendaContactScreen
import com.circulo.ui.contacts.ContactDetailScreen
import com.circulo.ui.contacts.ContactsScreen
import com.circulo.ui.contacts.DeviceAccessScreen
import com.circulo.ui.feed.FeedScreen
import com.circulo.ui.feed.MyDayScreen
import com.circulo.ui.onboarding.OnboardingScreen
import com.circulo.ui.profile.EditProfileScreen
import com.circulo.ui.profile.MeScreen
import com.circulo.ui.profile.PreviewAsScreen
import com.circulo.ui.settings.SettingsScreen
import com.circulo.ui.theme.CirculoTheme

/**
 * Raíz común de la interfaz en Android e iOS.
 *
 * @param repository datos de la app; sin él se usa [DemoRepository] para probarla sin Firebase.
 */
@Composable
fun App(repository: CirculoRepository? = null) {
    val repo = remember { repository ?: DemoRepository() }
    val viewModel = viewModel { AppViewModel(repo) }
    val settings by viewModel.settings.collectAsState()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CirculoTheme(darkTheme = dark) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding(),
        ) {
            val auth by viewModel.authState.collectAsState()
            if (!settings.onboardingDone) {
                OnboardingScreen(onFinish = { viewModel.updateSettings { it.copy(onboardingDone = true) } })
            } else {
                when (auth) {
                    AuthState.Loading -> CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    AuthState.SignedOut -> AuthScreen(viewModel)

                    AuthState.NeedsProfile -> EditProfileScreen(viewModel, isOnboarding = true, onDone = {}, onBack = null)

                    AuthState.Ready -> MainNavigation(viewModel)
                }
            }
            MessageBanner(viewModel.messages, Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun MainNavigation(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val deviceAgenda = rememberDeviceContacts()
    LaunchedEffect(deviceAgenda.hasAccess, deviceAgenda.contacts) {
        viewModel.onDeviceAgenda(deviceAgenda.hasAccess, deviceAgenda.contacts)
    }
    NavHost(navController, startDestination = Routes.Home) {
        composable<Routes.Home> { HomeTabs(viewModel, deviceAgenda, navController) }
        composable<Routes.AgendaContact> { entry ->
            AgendaContactScreen(viewModel, entry.toRoute<Routes.AgendaContact>().id, onBack = { navController.popBackStack() })
        }
        composable<Routes.AgendaAccess> {
            DeviceAccessScreen(deviceAgenda, onBack = { navController.popBackStack() })
        }
        composable<Routes.Contact> { entry ->
            ContactDetailScreen(
                viewModel = viewModel,
                uid = entry.toRoute<Routes.Contact>().uid,
                onBack = { navController.popBackStack() },
                onPreviewAs = { navController.navigate(Routes.PreviewAs(it)) },
            )
        }
        composable<Routes.AddContact> {
            AddContactScreen(viewModel, onBack = { navController.popBackStack() })
        }
        composable<Routes.EditProfile> {
            EditProfileScreen(
                viewModel = viewModel,
                isOnboarding = false,
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable<Routes.PreviewAs> { entry ->
            PreviewAsScreen(viewModel, entry.toRoute<Routes.PreviewAs>().uid, onBack = { navController.popBackStack() })
        }
        composable<Routes.Onboarding> { OnboardingScreen(onFinish = { navController.popBackStack() }) }
        composable<Routes.MyDay> { MyDayScreen(viewModel, onBack = { navController.popBackStack() }) }
        composable<Routes.SharedCircle> { entry ->
            SharedCircleScreen(
                viewModel = viewModel,
                circleId = entry.toRoute<Routes.SharedCircle>().id,
                onBack = { navController.popBackStack() },
                onOpenContact = { navController.navigate(Routes.Contact(it)) },
            )
        }
        composable<Routes.PrivateCircle> { entry ->
            PrivateCircleScreen(
                viewModel = viewModel,
                circleId = entry.toRoute<Routes.PrivateCircle>().id,
                onBack = { navController.popBackStack() },
                onOpenContact = { navController.navigate(Routes.Contact(it)) },
            )
        }
        composable<Routes.CreateCircle> { entry ->
            CreateCircleScreen(
                viewModel = viewModel,
                shared = entry.toRoute<Routes.CreateCircle>().shared,
                onBack = { navController.popBackStack() },
                onCreated = { id, _ ->
                    navController.popBackStack()
                    navController.navigate(Routes.SharedCircle(id))
                },
            )
        }
    }
}

@Composable
private fun HomeTabs(viewModel: AppViewModel, deviceAgenda: DeviceContactsState, navController: NavHostController) {
    var tab by rememberSaveable { mutableStateOf(Tab.CIRCLES) }
    val requests by viewModel.requests.collectAsState()
    val settings by viewModel.settings.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                Tab.NEWS -> FeedScreen(
                    viewModel = viewModel,
                    onOpenContact = { navController.navigate(Routes.Contact(it)) },
                    onShareMyDay = { navController.navigate(Routes.MyDay) },
                )

                Tab.CONTACTS -> ContactsScreen(
                    viewModel = viewModel,
                    deviceAgenda = deviceAgenda,
                    onOpen = { navController.navigate(Routes.Contact(it)) },
                    onOpenAgenda = { navController.navigate(Routes.AgendaContact(it)) },
                    onConnectAgenda = { navController.navigate(Routes.AgendaAccess) },
                    onAdd = { navController.navigate(Routes.AddContact) },
                )

                Tab.CIRCLES -> CirclesScreen(
                    viewModel = viewModel,
                    onOpenShared = { navController.navigate(Routes.SharedCircle(it)) },
                    onOpenPrivate = { navController.navigate(Routes.PrivateCircle(it)) },
                    onCreate = { navController.navigate(Routes.CreateCircle(it)) },
                )

                Tab.ME -> MeScreen(
                    viewModel = viewModel,
                    onEdit = { navController.navigate(Routes.EditProfile) },
                    onPreviewAs = { navController.navigate(Routes.PreviewAs(it)) },
                    onMyDay = { navController.navigate(Routes.MyDay) },
                )

                Tab.SETTINGS -> SettingsScreen(
                    viewModel = viewModel,
                    deviceAgenda = deviceAgenda,
                    onShowGuide = { navController.navigate(Routes.Onboarding) },
                    onOpenAgendaAccess = { navController.navigate(Routes.AgendaAccess) },
                )
            }
        }
        TabBar(
            selected = tab,
            onSelect = { tab = it },
            showLabels = settings.showTabLabels,
            badges = mapOf(Tab.CONTACTS to requests.size),
        )
    }
}
