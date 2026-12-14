package com.danielneira.setronomo

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.danielneira.setronomo.platform.SqliteRepositoryProvider
import com.danielneira.setronomo.state.AppSessionViewModel
import com.danielneira.setronomo.ui.AppNavHost

/*
 * The single activity (plan §6 "Modules", §9.1; roadmap P4.3). The session lives in
 * [AppSessionViewModel], above the NavHost, so both destinations read one session. Nothing is
 * composed until the session exists, so no destination can reach a half-built one.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val audioManager = getSystemService(AudioManager::class.java)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AppSessionViewModel(SqliteRepositoryProvider(applicationContext), audioManager) as T
        }
        val holder = ViewModelProvider(this, factory)[AppSessionViewModel::class.java]
        setContent {
            val session by holder.session.collectAsState()
            if (session != null) AppNavHost()
        }
    }
}
