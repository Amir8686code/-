package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.HamyarDatabase
import com.example.data.preferences.SessionPreferences
import com.example.data.repository.HamyarRepository
import com.example.ui.HamyarViewModel
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ClassifiedsScreen
import com.example.ui.screens.DoctorsScreen
import com.example.ui.screens.TransportScreen
import com.example.ui.theme.HamyarRoostaTheme

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = HamyarDatabase.getInstance(applicationContext)
        val prefs = SessionPreferences(applicationContext)
        val repository = HamyarRepository(applicationContext, db.dao(), prefs)

        setContent {
            val viewModel: HamyarViewModel = viewModel(factory = HamyarViewModel.Factory(repository))
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            HamyarRoostaTheme(
                largeTextMode = state.session.largeTextMode,
                brandPrimaryHex = state.config.primaryHex
            ) {
                HamyarAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun HamyarAppShell(viewModel: HamyarViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = remember {
        listOf(
            NavTab("ads", "آگهی‌ها", Icons.Filled.Storefront, Icons.Outlined.Storefront),
            NavTab("transport", "حمل‌ونقل", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
            NavTab("doctors", "پزشک", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
            NavTab("chat", "گفت‌وگو", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
            NavTab("account", "حساب من", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> ClassifiedsScreen(
                            state = state,
                            onSearchChange = viewModel::updateSearch,
                            onSelectVillage = viewModel::selectVillage,
                            onSelectCategory = viewModel::selectCategory,
                            onRequireLogin = { selectedTab = 4 },
                            onCreateListing = viewModel::createListing,
                            onDeleteListing = { viewModel.deleteListing(it) },
                            onStartChat = { listing, body ->
                                viewModel.sendChatMessage(listing, body) {
                                    selectedTab = 3
                                }
                            }
                        )

                        1 -> TransportScreen(
                            state = state,
                            onRequireLogin = { selectedTab = 4 },
                            onCreateRequest = viewModel::createTransportRequest,
                            onAcceptRequest = viewModel::acceptTransportRequest,
                            onRegisterDriver = viewModel::registerDriver
                        )

                        2 -> DoctorsScreen(
                            state = state,
                            onRequireLogin = { selectedTab = 4 },
                            onRegisterDoctor = viewModel::registerDoctor,
                            onAddSlot = viewModel::addDoctorSlot,
                            onBookSlot = viewModel::bookDoctorSlot
                        )

                        3 -> ChatScreen(
                            state = state,
                            onRequireLogin = { selectedTab = 4 },
                            onReply = { sample, body -> viewModel.replyInThread(sample, body) }
                        )

                        4 -> AccountScreen(
                            state = state,
                            onRegister = { name, phone, pass, done ->
                                viewModel.register(name, phone, pass) {
                                    done()
                                    selectedTab = 0
                                }
                            },
                            onLogin = { phone, pass, done ->
                                viewModel.login(phone, pass) {
                                    done()
                                    selectedTab = 0
                                }
                            },
                            onLogout = viewModel::logout,
                            onDeleteAccount = { done ->
                                viewModel.deleteAccount {
                                    done()
                                    selectedTab = 0
                                }
                            },
                            onToggleLargeText = viewModel::setLargeTextMode,
                            onSaveServerUrl = viewModel::saveServerUrl
                        )
                    }
                }
            }
        }
    }
}
