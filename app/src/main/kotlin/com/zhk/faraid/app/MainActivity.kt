package com.zhk.faraid.app

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.graphics.ColorUtils
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var preferences: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                ColorUtils.setAlphaComponent(android.graphics.Color.WHITE, 0xE6),
                ColorUtils.setAlphaComponent(android.graphics.Color.BLACK, 0xE6),
            ),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val prefs by preferences.preferences.collectAsState(initial = UserPreferences())
            FaraidTheme(darkTheme = prefs.isDarkTheme(isSystemInDarkTheme())) {
                FaraidNavHost()
            }
        }
    }
}
