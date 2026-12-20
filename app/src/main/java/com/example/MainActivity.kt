package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.app.navigation.StudySphereNavHost
import com.example.core.datastore.UserPreferences
import com.example.core.theme.StudySphereTheme
import com.example.core.utils.LocalAppStrings
import com.example.core.utils.stringsFor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as StudySphereApp).container

        setContent {
            val prefs by container.preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            val appStrings = stringsFor(prefs.appLanguage)

            CompositionLocalProvider(LocalAppStrings provides appStrings) {
                StudySphereTheme(themeMode = prefs.themeMode) {
                    StudySphereNavHost(container = container)
                }
            }
        }
    }
}
