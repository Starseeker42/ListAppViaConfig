package com.example.listappviaconfig

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.annotation.StringRes
import androidx.compose.material3.Button
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.listappviaconfig.data.DataClasses.SqlList
import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlTables
import com.example.listappviaconfig.data.ListRepositoryInterface
import com.example.listappviaconfig.data.LoginRepositoryInterface
import com.example.listappviaconfig.ui.ListAppUiState
import com.example.listappviaconfig.ui.ListCreate.ListCreateScreen
import com.example.listappviaconfig.ui.ListCreate.ListCreateViewmodel
import com.example.listappviaconfig.ui.ListView.ListViewScreen
import com.example.listappviaconfig.ui.ListView.ListViewViewModel
import com.example.listappviaconfig.ui.LogIn.LoginScreen
import com.example.listappviaconfig.ui.LogIn.LoginViewmodel
import com.example.listappviaconfig.ui.LogIn.RegisterScreen
import com.example.listappviaconfig.ui.LogIn.RegisterViewModel
import com.example.listappviaconfig.ui.SessionViewModel
import com.example.listappviaconfig.ui.SettingsDialog
import com.example.listappviaconfig.ui.StartScreen
import org.json.JSONObject

enum class Screens(val route: String, @StringRes val title: Int) {
    LogIn("login", R.string.login),
    Register("register", R.string.register),
    Start("start", R.string.app_name),
    ListCreate("listCreate", R.string.list_create),
    ListEdit("listEdit/{fileName}", R.string.list_edit),
    ListView("listView/{fileName}", R.string.list_view);

    companion object {
        fun listViewRoute(fileName: String) = "listView/${Uri.encode(fileName)}"
        fun listEditRoute(fileName: String) = "listEdit/${Uri.encode(fileName)}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBar(
    currentScreen: Screens,
    canNavigateBack: Boolean,
    navigateUp: () -> Unit,
    onSettingsClicked: () -> Unit,
    onToggleFilter: () -> Unit,
    onLogout: () -> Unit,
    filterVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = { Text(stringResource(currentScreen.title)) },
        //Navigation zu vorheriger Seite
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = navigateUp) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.img_back),
                        contentDescription = stringResource(R.string.back_button),
                    )
                }
            }
        },
        actions = {
            //Einstellungen
            if(currentScreen == Screens.Start || currentScreen == Screens.LogIn){
                IconButton(onClick = onSettingsClicked) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.icon_settings),
                        contentDescription = "Einstellungen"
                    )
                }
            }
            //Filter ein-/ausblenden
            if(currentScreen == Screens.ListView){
                if(filterVisible){
                    IconButton(onClick = onToggleFilter) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.icon_filter_off),
                            contentDescription = "Filterzeile ein-/ausblenden"
                        )
                    }
                } else {
                    IconButton(onClick = onToggleFilter) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.icon_filter_on),
                            contentDescription = "Filterzeile ein-/ausblenden"
                        )
                    }
                }

            }
            //Abmelden
            if (currentScreen != Screens.LogIn && currentScreen != Screens.Register) {
                Button(onClick = onLogout) {
                    Text("Abmelden")
                }
            }

        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier,
    )
}

@Composable
fun ListAppScreen(
    uiState: ListAppUiState,
    onListSelected: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadTables: () -> Unit,
    onSave: suspend (String, JSONObject) -> Unit,
    loadTableFields: suspend (SqlTables) -> List<SqlTableFields>,
    onListDeleteButtonClicked: () -> Unit,
    loadListFields: suspend (String) -> SqlList,
    onUpdate: suspend (String, JSONObject) -> String,
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp = 1200.dp,
    navController: NavHostController = rememberNavController(),
    onLogout : () -> Unit,
    benutzer: String?,
    listRepositoryInterface: ListRepositoryInterface,
    loginRepositoryInterface: LoginRepositoryInterface,
    loginViewModelFactory: ViewModelProvider.Factory
) {
    val backStackEntry by navController.currentBackStackEntryAsState()

    val currentScreen = Screens.entries.firstOrNull {
        it.route == backStackEntry?.destination?.route
    } ?: Screens.Start

    //Zurückspringen auf Anmeldebildschirm, wenn kein Benutzer eingetragen und ein anderer Bildschirm aktiv ist
    LaunchedEffect(currentScreen, benutzer) {
        val istAnmeldemaske =
            currentScreen == Screens.LogIn ||
                    currentScreen == Screens.Register

        if (benutzer == null && !istAnmeldemaske) {
            navController.navigate(Screens.LogIn.route) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }


    var settingsVisible by rememberSaveable { mutableStateOf(false) }

    if(settingsVisible){
        SettingsDialog(
            onDismiss = { settingsVisible = false},
            onSaved ={
                settingsVisible = false
                onRetry()
            }
        )
    }
    val entry = backStackEntry

    //ViewModel für ListViewScreen, wird für die TopBar benötigt
    val activeListViewModel: ListViewViewModel? =
        if (entry?.destination?.route == Screens.ListView.route) {
            val fileName = checkNotNull(entry.arguments?.getString("fileName"))

            viewModel(
                viewModelStoreOwner = entry,
                factory = ListViewViewModel.factory(
                    repository = listRepositoryInterface,
                    fileName = fileName,
                )
            )
        } else {
            null
        }


    //filterVisible holen, um für Button unterschiedliche Grafiken zu ermöglichen
    val filterVisible = if (activeListViewModel != null) {
        val listState by
        activeListViewModel.uiState.collectAsStateWithLifecycle()

        listState.filterVisible
    } else {
        false
    }

    //Container für TopBar und Navigation
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            AppBar(
                currentScreen = currentScreen,
                canNavigateBack = navController.previousBackStackEntry != null,
                onSettingsClicked = { settingsVisible = true },
                navigateUp = { navController.navigateUp() },
                onLogout = {
                    onLogout() //Benutzer zurücksetzen

                    navController.navigate(Screens.LogIn.route) {
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
                onToggleFilter = {
                    activeListViewModel?.toggleFilterVisibility()
                },
                filterVisible = filterVisible,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            //Anmeldebildschirm
            NavHost(
                navController = navController,
                startDestination = Screens.LogIn.route,
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth(),
            ) {
                composable(Screens.LogIn.route) {
                    val loginViewModel: LoginViewmodel = viewModel(
                        factory = loginViewModelFactory
                    )

                    val loginState by
                    loginViewModel.uiState.collectAsStateWithLifecycle()

                    LoginScreen(
                        isLoading = loginState.isLoading,
                        errorMessage = loginState.errorMessage,
                        onRegisterClicked = {
                            navController.navigate(Screens.Register.route)
                        },
                        onLogin = { benutzer, kennwort ->
                            loginViewModel.login(
                                benutzer = benutzer,
                                kennwort = kennwort,
                                onLoggedIn = {
                                    navController.navigate(Screens.Start.route) {
                                        popUpTo(Screens.LogIn.route) {
                                            inclusive = true
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    )
                }
                //Bildschirm zum Benutzer anlegen
                composable(Screens.Register.route) {
                    val registerViewModel: RegisterViewModel = viewModel(
                        factory = RegisterViewModel.factory(
                            loginRepositoryInterface
                        )
                    )

                    val registerState by  registerViewModel.uiState.collectAsStateWithLifecycle()

                    RegisterScreen (
                        isLoading = registerState.isLoading,
                        errorMessage = registerState.errorMessage,
                        onCancel = {
                            navController.popBackStack()
                        },
                        onRegister = { benutzer, kennwort ->
                            registerViewModel.register(
                                benutzer = benutzer,
                                kennwort = kennwort,
                                onRegistered = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    )
                }
                //Startbildschirm nach Anmeldung
                composable(Screens.Start.route) {
                    StartScreen(
                        uiState = uiState,
                        benutzer = benutzer.orEmpty(),
                        onListSelected = onListSelected,
                        onRetry = onRetry,
                        onListViewButtonClicked = { fileName ->
                            navController.navigate(Screens.listViewRoute(fileName)) {
                                launchSingleTop = true
                            }
                        },
                        onListCreateButtonClicked = {
                            navController.navigate(Screens.ListCreate.route) {
                                launchSingleTop = true
                            }
                        },
                        onListDeleteButtonClicked = onListDeleteButtonClicked,
                        onListUpdateButtonClicked = { fileName ->
                            navController.navigate(Screens.listEditRoute(fileName)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                //Bildschirm zur Listenerstellung
                composable(Screens.ListCreate.route) {
                    val createViewModel: ListCreateViewmodel = viewModel(
                        factory = ListCreateViewmodel.factory(
                            loadTableFields = loadTableFields,
                            saveRequest = onSave,
                            updateRequest = onUpdate,
                            loadListFields = loadListFields,
                        )
                    )
                    val createState by createViewModel.uiState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    LaunchedEffect(Unit) {
                        onLoadTables()
                    }
                    ListCreateScreen(
                        tables = uiState.tables,
                        tablesLoading = uiState.tablesLoading,
                        tablesError = uiState.tablesError,
                        onRetry = onLoadTables,
                        uiState = createState,
                        onListNameChange = createViewModel::changeListName,
                        onTableSearchChange = createViewModel::changeTableSearch,
                        onTableSearchFinished = createViewModel::finishTableSearch,
                        onTableSelected = createViewModel::selectTable,
                        onOpenColumns = createViewModel::openColumnDialog,
                        onDismissColumns = createViewModel::closeColumnDialog,
                        onReloadColumns = createViewModel::reloadColumns,
                        onConfirmColumns = createViewModel::confirmColumns,
                        onFieldChange = createViewModel::updateField,
                        onRemoveField = createViewModel::removeField,
                        onCancel = { navController.popBackStack() },
                        onSave = {
                            createViewModel.saveList(
                                onSaved = {
                                    onRetry() // Listen neu laden
                                    navController.popBackStack()
                                },
                                onValidationError = { message: String ->
                                    Toast.makeText(
                                        context,
                                        message,
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                benutzer = benutzer.orEmpty()
                            )
                        },
                        update = false,
                        existingLists = uiState.lists,
                        editingListFileName = null,
                        onSichtbarkeitChange = createViewModel::changeSichtbarkeit,
                        benutzer = benutzer.orEmpty()
                    )
                }
                //Bildschirm zum Liste ändern (Listenerstellung mit Schlüsselübergabe)
                composable(
                    route = Screens.ListEdit.route,
                    arguments = listOf(
                        navArgument("fileName") { type = NavType.StringType }
                    )
                ) {entry ->
                    val fileName = checkNotNull(entry.arguments?.getString("fileName"))

                    val createViewModel: ListCreateViewmodel = viewModel(
                        factory = ListCreateViewmodel.factory(
                            loadTableFields = loadTableFields,
                            saveRequest = onSave,
                            updateRequest = onUpdate,
                            loadListFields = loadListFields,
                            updateFileName = fileName
                        )
                    )

                    val createState by createViewModel.uiState.collectAsStateWithLifecycle()

                    val context = LocalContext.current

                    LaunchedEffect(fileName) {
                        createViewModel.loadListToUpdate(fileName)
                    }


                    ListCreateScreen(
                        tables = uiState.tables,
                        tablesLoading = uiState.tablesLoading,
                        tablesError = uiState.tablesError,
                        onRetry = onLoadTables,
                        uiState = createState,
                        onListNameChange = createViewModel::changeListName,
                        onTableSearchChange = createViewModel::changeTableSearch,
                        onTableSearchFinished = createViewModel::finishTableSearch,
                        onTableSelected = createViewModel::selectTable,
                        onOpenColumns = createViewModel::openColumnDialog,
                        onDismissColumns = createViewModel::closeColumnDialog,
                        onReloadColumns = createViewModel::reloadColumns,
                        onConfirmColumns = createViewModel::confirmColumns,
                        onFieldChange = createViewModel::updateField,
                        onRemoveField = createViewModel::removeField,
                        onCancel = { navController.popBackStack() },
                        onReloadList = {
                            createViewModel.loadListToUpdate(
                                fileName = fileName,
                                forceReload = true
                            )
                        },
                        onSave = {
                            createViewModel.saveList(
                                onSaved = {
                                    onRetry() // Listen neu laden
                                    navController.popBackStack()
                                },
                                onValidationError = { message: String ->
                                    Toast.makeText(
                                        context,
                                        message,
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                benutzer = benutzer.orEmpty()
                            )
                        },
                        update = true,
                        existingLists = uiState.lists,
                        editingListFileName = fileName,
                        onSichtbarkeitChange = createViewModel::changeSichtbarkeit,
                        benutzer = benutzer.orEmpty()
                    )
                }
                //Bildschirm zum Liste anzeigen
                composable(
                    route = Screens.ListView.route,
                    arguments = listOf(navArgument("fileName") { type = NavType.StringType }),
                ) { entry ->
                    val fileName = checkNotNull(entry.arguments?.getString("fileName"))

                    val listViewViewModel: ListViewViewModel = viewModel(
                        viewModelStoreOwner = entry,
                        factory = ListViewViewModel.factory(
                            repository = listRepositoryInterface,
                            fileName = fileName,
                        )
                    )

                    val contentState by listViewViewModel.uiState.collectAsStateWithLifecycle()
                    val rows = listViewViewModel.rows.collectAsLazyPagingItems()

                    // Das Sammeln von rows startet Paging.
                    ListViewScreen(
                        uiState = contentState,
                        rows = rows,
                        onSortChanged = listViewViewModel::changeSort,
                        onFilterInputChanged = listViewViewModel::changeFilterInput,
                        onFilterConfirmed = listViewViewModel::confirmFilter,
                        onFilterCleared = listViewViewModel::clearFilter
                    )
                }
            }
        }
    }
}