package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.DonorRepository
import com.example.ui.AuthScreen
import com.example.ui.BloodLinkViewModel
import com.example.ui.DashboardScreen
import com.example.ui.FindDonorsScreen
import com.example.ui.HomeScreen
import com.example.ui.RegisterScreen
import com.example.ui.UiState
import com.example.ui.theme.BloodLinkTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class BloodLinkTab(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    FIND("find_donors", R.string.nav_find, Icons.Filled.Search, Icons.Outlined.Search),
    REGISTER("register", R.string.nav_register, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Filled.Person, Icons.Outlined.PersonOutline),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BloodLinkTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            BloodLinkAuthenticatedShell(user = user)
        }
    }
}

@Composable
private fun BloodLinkAuthenticatedShell(user: FirebaseUser) {
    val uid = user.uid
    val viewModel: BloodLinkViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing from CreationExtras" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BloodLinkViewModel(
                    repository = DonorRepository(db),
                    currentUserId = uid,
                    accountName = user.displayName.orEmpty(),
                    accountEmail = user.email.orEmpty(),
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    val currentProfile = (profileState as? UiState.Success)?.data
    var selectedTab by rememberSaveable(uid) { mutableStateOf(BloodLinkTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(actionState.feedbackMessageRes, actionState.errorMessage, actionState.errorMessageRes) {
        val message = when {
            actionState.feedbackMessageRes != null -> context.getString(actionState.feedbackMessageRes!!)
            actionState.errorMessageRes != null -> context.getString(actionState.errorMessageRes!!)
            !actionState.errorMessage.isNullOrBlank() -> actionState.errorMessage!!
            else -> null
        }
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedback()
        }
    }

    if (selectedTab != BloodLinkTab.HOME) {
        BackHandler { selectedTab = BloodLinkTab.HOME }
    }

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                        BloodLinkTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight()) {
                        BloodLinkTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }

                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val contentModifier = Modifier.fillMaxHeight().widthIn(max = 640.dp)
                    when (selectedTab) {
                        BloodLinkTab.HOME -> HomeScreen(
                            profile = currentProfile,
                            onFindDonorsClick = { selectedTab = BloodLinkTab.FIND },
                            onRegisterClick = { selectedTab = BloodLinkTab.REGISTER },
                            onDashboardClick = { selectedTab = BloodLinkTab.DASHBOARD },
                            modifier = contentModifier,
                        )
                        BloodLinkTab.FIND -> FindDonorsScreen(
                            searchState = searchState,
                            currentUserId = uid,
                            onSelectBloodGroup = viewModel::updateSelectedBloodGroup,
                            onCityQueryChange = viewModel::updateCityQuery,
                            onSearch = viewModel::searchDonors,
                            onToggleRevealContact = viewModel::toggleRevealContact,
                            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            modifier = contentModifier,
                        )
                        BloodLinkTab.REGISTER -> RegisterScreen(
                            existingProfile = currentProfile,
                            defaultName = viewModel.accountName,
                            defaultEmail = viewModel.accountEmail,
                            isSubmitting = actionState.isSubmitting,
                            onRegisterSubmit = { name, email, phone, bloodGroup, city, allowPhone ->
                                viewModel.registerDonor(name, email, phone, bloodGroup, city, allowPhone) {
                                    selectedTab = BloodLinkTab.DASHBOARD
                                }
                            },
                            onGoToDashboard = { selectedTab = BloodLinkTab.DASHBOARD },
                            modifier = contentModifier,
                        )
                        BloodLinkTab.DASHBOARD -> DashboardScreen(
                            profileState = profileState,
                            accountEmail = viewModel.accountEmail,
                            isSubmitting = actionState.isSubmitting,
                            onGoToRegister = { selectedTab = BloodLinkTab.REGISTER },
                            onToggleAvailability = viewModel::toggleAvailability,
                            onSaveEdit = { current, name, email, phone, group, city, allowPhone, onComplete ->
                                viewModel.updateProfile(current, name, email, phone, group, city, allowPhone, onComplete)
                            },
                            onDeleteAccount = { emailKey -> viewModel.deleteAccount(emailKey, onDeleted = performSignOut) },
                            onLogOut = performSignOut,
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }
    }
}
