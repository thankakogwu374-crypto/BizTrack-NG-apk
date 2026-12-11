package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.BizTrackMainScaffold
import com.example.ui.screens.security.CreatePinScreen
import com.example.ui.screens.security.VerifyPinScreen
import com.example.ui.screens.setup.BusinessSetupScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.theme.BizTrackTheme
import com.example.ui.viewmodel.AppSessionViewModel
import com.example.ui.viewmodel.AppStartupDestination

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as BizTrackApplication).container

        setContent {
            val sessionVm: AppSessionViewModel = viewModel(
                factory = AppSessionViewModel.Factory(
                    appContainer.repository,
                    appContainer.sessionPreferences
                )
            )
            val destination by sessionVm.destination.collectAsStateWithLifecycle()
            val business by sessionVm.business.collectAsStateWithLifecycle()
            val prefs by sessionVm.preferences.collectAsStateWithLifecycle()
            val error by sessionVm.errorMessage.collectAsStateWithLifecycle()
            val isBusy by sessionVm.isBusy.collectAsStateWithLifecycle()

            BizTrackTheme(darkTheme = prefs.darkThemeEnabled) {
                when (destination) {
                    AppStartupDestination.Splash -> SplashScreen()

                    AppStartupDestination.BusinessSetup -> BusinessSetupScreen(
                        isBusy = isBusy,
                        errorMessage = error,
                        onSaveBusiness = sessionVm::saveInitialBusinessSetup
                    )

                    AppStartupDestination.CreatePin -> CreatePinScreen(
                        businessName = business?.businessName ?: "Your Store",
                        isBusy = isBusy,
                        errorMessage = error,
                        onPinConfirmed = sessionVm::createInitialPin,
                        onSkipPin = sessionVm::skipInitialPin
                    )

                    AppStartupDestination.VerifyPin -> VerifyPinScreen(
                        businessName = business?.businessName ?: "BizTrack NG",
                        isBusy = isBusy,
                        errorMessage = error,
                        onSubmitPin = sessionVm::verifyPin
                    )

                    AppStartupDestination.MainApp -> BizTrackMainScaffold(
                        container = appContainer,
                        onLockApp = sessionVm::lockApp
                    )
                }
            }
        }
    }
}
