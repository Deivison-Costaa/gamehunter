package com.dealhunter.app

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.notifications.PriceMonitorService
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.navigation.BottomNavBar
import com.dealhunter.app.navigation.DealHunterNavGraph
import com.dealhunter.app.navigation.Screen
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var userPreferences: UserPreferencesDataStore

    @Inject lateinit var notificationConfigDataStore: NotificationConfigDataStore

    // Exposto para que o Composable registre o NavController — necessário para
    // onNewIntent propagar deep links com o app já aberto.
    var appNavController: NavHostController? = null

    private var onStartJob: kotlinx.coroutines.Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        // dark=true: app é dark-only — força ícones brancos na status bar independente
        // do tema do sistema, evitando ícones escuros invisíveis em fundo escuro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            AppContent(
                dynamicColorsFlow = userPreferences.getDynamicColorsEnabled().catch { emit(false) },
                activity = this,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        appNavController?.handleDeepLink(intent)
    }

    override fun onStart() {
        super.onStart()
        // Cancela job anterior antes de criar novo — onStart pode ser chamado várias
        // vezes (rotação, background→foreground) e acumular coroutines paralelas que
        // chamariam startForegroundService simultaneamente.
        onStartJob?.cancel()
        onStartJob = lifecycleScope.launch {
            val pushEnabled = runCatching { notificationConfigDataStore.isPushEnabled().first() }.getOrDefault(false)
            if (pushEnabled) PriceMonitorService.start(this@MainActivity)
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun AppContent(
    dynamicColorsFlow: Flow<Boolean> = flowOf(false),
    activity: MainActivity? = null,
) {
    val dynamicColors by dynamicColorsFlow.collectAsStateWithLifecycle(initialValue = false)
    DealHunterTheme(darkTheme = true, dynamicColors = dynamicColors) {
        val snackbarHostState = remember { SnackbarHostState() }
        val context = LocalContext.current

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notificationPermission = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)

            LaunchedEffect(notificationPermission.status) {
                when {
                    notificationPermission.status.isGranted -> Unit
                    notificationPermission.status.shouldShowRationale -> {
                        // Usuário negou antes: mostrar explicação com ação para Settings.
                        val result = snackbarHostState.showSnackbar(
                            message = "Ative as notificações para receber alertas de preço",
                            actionLabel = "Configurações",
                            withDismissAction = true,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            val settingsIntent = Intent(
                                android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS,
                            ).apply {
                                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            context.startActivity(settingsIntent)
                        }
                    }
                    else -> notificationPermission.launchPermissionRequest()
                }
            }
        }

        val navController = rememberNavController()

        // Registra o navController na Activity para que onNewIntent propague deep links.
        DisposableEffect(navController) {
            activity?.appNavController = navController
            onDispose {
                if (activity?.appNavController === navController) {
                    activity.appNavController = null
                }
            }
        }

        // Esconde a BottomNavBar em rotas fullscreen de mídia ou durante overlay de imagem
        val currentRoute = navController
            .currentBackStackEntryAsState()
            .value
            ?.destination
            ?.route
        var bottomBarHiddenByOverlay by remember { mutableStateOf(false) }
        val showBottomBar = currentRoute != Screen.MediaViewer.route && !bottomBarHiddenByOverlay

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) BottomNavBar(navController = navController)
            },
        ) { innerPadding ->
            DealHunterNavGraph(
                navController = navController,
                onHideBottomBar = { bottomBarHiddenByOverlay = true },
                onShowBottomBar = { bottomBarHiddenByOverlay = false },
                modifier =
                    Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppContentPreview() {
    AppContent()
}
