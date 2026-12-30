package com.trousse.ui.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trousse.TrousseApplication
import com.trousse.data.PreferencesRepository
import com.trousse.data.UserPreferences
import com.trousse.tools.Tool
import com.trousse.tools.ToolCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(private val repository: PreferencesRepository) : ViewModel() {
    // Compose state, because a text field loses characters if its value takes a detour through a flow
    var query by mutableStateOf("")

    /** The only category to show, or null for all of them. */
    var category by mutableStateOf<ToolCategory?>(null)

    /** Null until loaded. */
    val preferences: StateFlow<UserPreferences?> =
        repository.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFavorite(tool: Tool, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(tool, favorite) }
    }

    fun setWallpaperColors(enabled: Boolean) {
        viewModelScope.launch { repository.setWallpaperColors(enabled) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DashboardViewModel((this[APPLICATION_KEY] as TrousseApplication).preferences) }
        }
    }
}
