package com.bradleytenuta.stoutandabout

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.bradleytenuta.stoutandabout.data.preferences.UserPreferences
import com.bradleytenuta.stoutandabout.data.preferences.UserPreferencesRepository
import com.bradleytenuta.stoutandabout.domain.PuckModel
import com.bradleytenuta.stoutandabout.pages.MainScaffold
import com.bradleytenuta.stoutandabout.pages.welcome.WelcomeScreen
import com.bradleytenuta.stoutandabout.ui.theme.StoutAboutTheme
import com.mapbox.android.core.permissions.PermissionsListener
import com.mapbox.android.core.permissions.PermissionsManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), PermissionsListener {
    private lateinit var permissionsManager: PermissionsManager
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private var permissionGranted by mutableStateOf(false)
    private var permissionGrantedAtLaunch by mutableStateOf(false)
    private var sessionWelcomeCompleted by mutableStateOf(false)
    private var sessionSelectedPuckModel by mutableStateOf<PuckModel?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        userPreferencesRepository = AppDependencies.getUserPreferencesRepository(this)
        permissionGranted = PermissionsManager.areLocationPermissionsGranted(this)
        permissionGrantedAtLaunch = permissionGranted

        if (permissionGranted) {
            sessionWelcomeCompleted = true
            lifecycleScope.launch {
                userPreferencesRepository.setWelcomeCompleted(true)
            }
        } else {
            permissionsManager = PermissionsManager(this)
        }

        setContent {
            val userPrefs by userPreferencesRepository.userPreferences
                .collectAsState(initial = UserPreferences())
            val scope = rememberCoroutineScope()

            val effectiveSelectedModel = sessionSelectedPuckModel ?: userPrefs.selectedPuckModel
            val effectiveWelcomeCompleted =
                sessionWelcomeCompleted || userPrefs.isWelcomeCompleted || permissionGrantedAtLaunch

            StoutAboutTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (permissionGranted && effectiveWelcomeCompleted) {
                        MainScaffold(selectedPuckModel = effectiveSelectedModel)
                    } else {
                        WelcomeScreen().Content(
                            locationPermissionGranted = permissionGranted,
                            onGrantPermission = {
                                permissionsManager.requestLocationPermissionsFromManifest(this@MainActivity)
                            },
                            onCharacterSelected = { model ->
                                sessionSelectedPuckModel = model
                                scope.launch {
                                    userPreferencesRepository.setSelectedPuckModel(model)
                                }
                            },
                            onComplete = {
                                sessionWelcomeCompleted = true
                                scope.launch {
                                    userPreferencesRepository.setWelcomeCompleted(true)
                                }
                            }
                        )
                    }

                    // Translucent Status Bar Overlay matching forced Day/Night theme
                    StatusBarProtection().Content(color = MaterialTheme.colorScheme.background)
                }
            }
        }
    }

    override fun onExplanationNeeded(permissionsToExplain: List<String>) {
        Toast.makeText(this, "This app needs location access to track your pub visits.", Toast.LENGTH_LONG).show()
    }

    override fun onPermissionResult(granted: Boolean) {
        permissionGranted = granted
        if (!granted) {
            Toast.makeText(this, "Location permission is required to use the map.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (::permissionsManager.isInitialized) {
            permissionsManager.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
    }
}
