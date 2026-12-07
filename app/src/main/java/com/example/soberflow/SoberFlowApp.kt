package com.example.soberflow

import android.app.Application
import com.example.soberflow.data.local.preferences.UserPreferencesRepository
import com.example.soberflow.data.local.preferences.userPreferencesDataStore

class SoberFlowApp : Application() {
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(userPreferencesDataStore)
    }
}
