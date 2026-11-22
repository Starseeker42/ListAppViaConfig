package com.example.listappviaconfig

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.listappviaconfig.data.LoginRepository
import com.example.listappviaconfig.ui.StartViewmodel
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.listappviaconfig.data.ApiSettings
import com.example.listappviaconfig.data.RestListRepository
import com.example.listappviaconfig.ui.AuthActionException
import com.example.listappviaconfig.ui.LogIn.LoginViewmodel
import com.example.listappviaconfig.ui.SessionViewModel

@Composable
fun ListApp(
    windowSize: WindowWidthSizeClass,
    modifier: Modifier = Modifier,
    sessionViewModel: SessionViewModel = viewModel()
) {
    val context = LocalContext.current.applicationContext

    val settings = remember(context) {
        ApiSettings(context)
    }

    val loginRepository = remember(settings) {
        LoginRepository(
            baseURLProvider = { settings.baseUrl() }
        )
    }

    val listRepository = remember(settings, sessionViewModel) {
        RestListRepository(
            baseURLProvider = { settings.baseUrl() },
            tokenProvider = { sessionViewModel.token.value }
        )
    }

    val viewModel: StartViewmodel = viewModel(
        factory = StartViewmodel.factory(listRepository)
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val benutzer by sessionViewModel.benutzer
        .collectAsStateWithLifecycle()

    LaunchedEffect(benutzer) {
        benutzer?.let { viewModel.loadLists(it) }
    }

    ListAppScreen(
        uiState = uiState,
        onListSelected = viewModel::selectList,
        onRetry = { benutzer?.let { viewModel.loadLists(it) } },
        onLoadTables = viewModel::loadTables,
        onSave = viewModel::saveListRequest,
        loadTableFields = viewModel::getTableFields,
        onListDeleteButtonClicked = { benutzer?.let { viewModel.deleteList(it) } },
        loadListFields = viewModel::getListCompleteRequest,
        onUpdate = viewModel::updateListRequest,
        contentMaxWidth = contentMaxWidth(windowSize),
        benutzer = benutzer,
        modifier = modifier,
        onLogout  = { sessionViewModel.abmelden() },
        listRepositoryInterface = listRepository,
        loginRepositoryInterface = loginRepository,
        loginViewModelFactory = LoginViewmodel.factory(
            repositoryInterface = loginRepository,
            sessionViewModel = sessionViewModel
        )
    )
}

private fun contentMaxWidth(windowSize: WindowWidthSizeClass) = when (windowSize) {
    WindowWidthSizeClass.Compact -> 600.dp
    WindowWidthSizeClass.Medium -> 840.dp
    else -> 1200.dp
}

// Testbereich
@Preview(showBackground = true, widthDp = 360, heightDp = 740)
@Composable
fun ListAppPreview() = AppPreview(WindowWidthSizeClass.Compact)

@Preview(showBackground = true, widthDp = 700, heightDp = 900)
@Composable
fun ListAppMediumPreview() = AppPreview(WindowWidthSizeClass.Medium)

@Preview(showBackground = true, widthDp = 1000, heightDp = 800)
@Composable
fun ListAppLargePreview() = AppPreview(WindowWidthSizeClass.Expanded)

@Composable
private fun AppPreview(windowSize: WindowWidthSizeClass) {
    /*ListAppViaTableTheme(dynamicColor = false) {
        ListAppScreen(
            uiState = ListAppUiState(lists = DemoListRepository.sampleLists),
            onListSelected = {},
            onRetry = {},
            onLoadTables = {},
            loadTableFields = {
                listOf(
                    SqlTableFields("Artikelnummer", "varchar", 31, false),
                    SqlTableFields("Preis", "decimal", 9, true),
                )
            },
            onSave = {

            },
            contentMaxWidth = contentMaxWidth(windowSize),
            onListDeleteButtonClicked = {},
            onLoadListContent = {},
            loadListFields = {},
            onUpdate = 1,
            navController = TODO(),
            modifier = TODO(),
        )
    }*/
}


